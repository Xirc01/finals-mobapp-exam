package compose.project.tutorapp.data.remote.firebase

import compose.project.tutorapp.data.local.getAppContext
import compose.project.tutorapp.data.local.getCurrentActivity

actual class GoogleAuthLauncher {
    actual suspend fun signIn(): Result<AuthUser> {
        val context = getAppContext()
        val resourceId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        val webClientId = if (resourceId != 0 && context.getString(resourceId).isNotBlank()) {
            context.getString(resourceId)
        } else {
            FIREBASE_WEB_CLIENT_ID
        }
        require(webClientId.isNotBlank()) { "Google Sign-In Web Client ID is missing." }
        val androidGoogleAuth = AndroidGoogleAuth(getCurrentActivity())
        return androidGoogleAuth.signInWithGoogle(webClientId)
    }
}
