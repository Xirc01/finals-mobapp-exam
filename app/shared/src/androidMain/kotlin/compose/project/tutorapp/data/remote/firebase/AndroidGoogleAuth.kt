package compose.project.tutorapp.data.remote.firebase

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import compose.project.tutorapp.domain.validation.AuthValidator
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.GoogleAuthProvider
import dev.gitlive.firebase.auth.auth

class AndroidGoogleAuth(private val context: Context) {
    suspend fun signInWithGoogle(webClientId: String): Result<AuthUser> {
        return try {
            val googleIdOption = GetGoogleIdOption.Builder()
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(false)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val credentialManager = CredentialManager.create(context)
            val result = credentialManager.getCredential(context, request)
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
                    Result.success(authUser)
                } else {
                    Result.failure(Exception("Firebase user authentication failed."))
                }
            } else {
                Result.failure(Exception("Invalid credential type received."))
            }
        } catch (e: Exception) {
            try { Firebase.auth.signOut() } catch (_: Exception) {}
            val friendlyError = if (e.message?.contains("No credentials", ignoreCase = true) == true) {
                Exception("No Google account found on this device. Please sign into a Google account in Android Settings (Settings -> Passwords & accounts).")
            } else {
                e
            }
            Result.failure(friendlyError)
        }
    }
}
