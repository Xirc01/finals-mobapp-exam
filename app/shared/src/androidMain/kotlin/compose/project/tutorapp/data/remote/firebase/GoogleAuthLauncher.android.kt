package compose.project.tutorapp.data.remote.firebase

import compose.project.tutorapp.data.local.getAppContext

actual class GoogleAuthLauncher {
    actual suspend fun signIn(): Result<AuthUser> {
        val context = getAppContext()
        val resourceId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        val webClientId = if (resourceId != 0) context.getString(resourceId) else ""
        val androidGoogleAuth = AndroidGoogleAuth(context)
        return androidGoogleAuth.signInWithGoogle(webClientId)
    }
}
