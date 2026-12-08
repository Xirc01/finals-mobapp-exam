package compose.project.tutorapp.data.remote.firebase

import android.app.Activity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.OAuthProvider
import compose.project.tutorapp.domain.validation.AuthValidator
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import kotlinx.coroutines.tasks.await

class AndroidGoogleAuth(private val activity: Activity) {
    suspend fun signInWithGoogle(webClientId: String): Result<AuthUser> {
        return try {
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
                msg.contains("provider", ignoreCase = true) ||
                msg.contains("certificate hash", ignoreCase = true)
            ) {
                Result.failure(Exception("Access Denied ! Must use university of Baguio student email."))
            } else {
                Result.failure(e)
            }
        }
    }
}
