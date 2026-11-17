package compose.project.tutorapp.data.remote.firebase

actual class GoogleAuthLauncher {
    actual suspend fun signIn(): Result<AuthUser> {
        return DesktopGoogleAuth().signInWithBrowser()
    }
}
