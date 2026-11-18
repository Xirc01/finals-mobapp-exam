package compose.project.tutorapp.data.remote.firebase

import compose.project.tutorapp.data.local.getAppActivity

actual class GoogleAuthLauncher {
    actual suspend fun signIn(): Result<AuthUser> {
        val context = getAppActivity()
        val resourceId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        if (resourceId == 0) {
            return Result.failure(IllegalStateException(
                "Google sign-in is not configured. Check the Firebase Android app and google-services.json."
            ))
        }
        val webClientId = context.getString(resourceId)
        val androidGoogleAuth = AndroidGoogleAuth(context)
        return androidGoogleAuth.signInWithGoogle(webClientId)
    }
}
