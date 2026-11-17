package compose.project.tutorapp.data.remote.firebase

actual class GoogleAuthLauncher {
    actual suspend fun signIn(): Result<AuthUser> {
        return Result.failure(Exception("Google Sign-In on iOS requires GIDSignIn SDK."))
    }
}
