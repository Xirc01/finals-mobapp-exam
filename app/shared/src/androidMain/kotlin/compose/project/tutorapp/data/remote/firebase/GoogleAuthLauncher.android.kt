package compose.project.tutorapp.data.remote.firebase

import compose.project.tutorapp.data.local.getAppContext
import compose.project.tutorapp.data.local.getCurrentActivity

actual class GoogleAuthLauncher {
    actual suspend fun signIn(): Result<AuthUser> {
        val context = getCurrentActivity() ?: getAppContext()
        val resourceId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        val webClientId = if (resourceId != 0 && context.getString(resourceId).isNotBlank()) {
            context.getString(resourceId)
        } else {
            "798758410530-upeho7etak6dshcta06fato09d513u8t.apps.googleusercontent.com"
        }
        val androidGoogleAuth = AndroidGoogleAuth(context)
        return androidGoogleAuth.signInWithGoogle(webClientId)
    }
}
