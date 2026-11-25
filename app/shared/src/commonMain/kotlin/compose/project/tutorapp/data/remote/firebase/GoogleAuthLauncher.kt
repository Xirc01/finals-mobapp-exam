package compose.project.tutorapp.data.remote.firebase

const val FIREBASE_WEB_CLIENT_ID = "639061772915-6d99scgmo9prdpbgrqc6j5d7dc9b7v25.apps.googleusercontent.com"

expect class GoogleAuthLauncher() {
    suspend fun signIn(): Result<AuthUser>
}
