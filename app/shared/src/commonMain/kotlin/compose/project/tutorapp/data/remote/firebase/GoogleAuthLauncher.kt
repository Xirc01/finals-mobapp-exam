package compose.project.tutorapp.data.remote.firebase

expect class GoogleAuthLauncher() {
    suspend fun signIn(): Result<AuthUser>
}
