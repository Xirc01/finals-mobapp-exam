package compose.project.tutorapp.data.remote.firebase

const val FIREBASE_WEB_CLIENT_ID = "798758410530-upeho7etak6dshcta06fato09d513u8t.apps.googleusercontent.com"

expect class GoogleAuthLauncher() {
    suspend fun signIn(): Result<AuthUser>
}
