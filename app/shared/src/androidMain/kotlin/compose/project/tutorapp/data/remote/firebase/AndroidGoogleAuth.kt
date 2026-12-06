package compose.project.tutorapp.data.remote.firebase

import android.app.Activity
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.OAuthProvider
import compose.project.tutorapp.domain.validation.AuthValidator
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.GoogleAuthProvider
import dev.gitlive.firebase.auth.auth
import kotlinx.coroutines.tasks.await

class AndroidGoogleAuth(private val activity: Activity) {
    suspend fun signInWithGoogle(webClientId: String): Result<AuthUser> {
        return try {
            val googleIdOption = GetGoogleIdOption.Builder()
                .setServerClientId(webClientId)
                .setFilterByAuthorizedAccounts(false)
                .setAutoSelectEnabled(false)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val credentialManager = CredentialManager.create(activity)
            val result = credentialManager.getCredential(activity, request)
            val credential = result.credential

            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val idToken = googleIdTokenCredential.idToken

                val firebaseCredential = GoogleAuthProvider.credential(idToken, null)
                val authResult = Firebase.auth.signInWithCredential(firebaseCredential)
                val user = authResult.user

                if (user != null) {
                    val authUser = user.toAuthUser()
                    AuthValidator.validateStudentEmail(authUser.email)
                    return Result.success(authUser)
                }
            }
            throw Exception("Credential Manager did not return Google ID token.")
        } catch (_: Exception) {
            // Fallback to Google OAuth Web Provider via Firebase Auth
            try {
                val provider = OAuthProvider.newBuilder("google.com")
                    .addCustomParameter("hd", "s.ubaguio.edu")
                    .build()
                val firebaseAuth = FirebaseAuth.getInstance()
                val pendingTask = firebaseAuth.pendingAuthResult
                val authResult = if (pendingTask != null) {
                    pendingTask.await()
                } else {
                    firebaseAuth.startActivityForSignInWithProvider(activity, provider).await()
                }
                val user = authResult.user
                val email = user?.email
                AuthValidator.validateStudentEmail(email)
                val displayName = user?.displayName ?: email?.substringBefore("@")
                Result.success(
                    AuthUser(
                        uid = user?.uid ?: "user",
                        email = email ?: "",
                        displayName = displayName,
                        photoUrl = user?.photoUrl?.toString()
                    )
                )
            } catch (e: Exception) {
                try { Firebase.auth.signOut() } catch (_: Exception) {}
                val msg = e.message.orEmpty()
                if (msg.contains("s.ubaguio.edu", ignoreCase = true) ||
                    msg.contains("Access Denied", ignoreCase = true) ||
                    msg.contains("Must use", ignoreCase = true) ||
                    msg.contains("internal error", ignoreCase = true) ||
                    msg.contains("provider", ignoreCase = true)
                ) {
                    Result.failure(Exception("Access Denied ! Must use university of Baguio student email."))
                } else {
                    Result.failure(e)
                }
            }
        }
    }
}
