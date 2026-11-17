package compose.project.tutorapp.data.remote.firebase

import compose.project.tutorapp.domain.validation.AuthValidator
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.FirebaseAuth
import dev.gitlive.firebase.auth.FirebaseUser
import dev.gitlive.firebase.auth.auth

data class AuthUser(
    val uid: String,
    val email: String?,
    val displayName: String?,
    val photoUrl: String?
)

class AuthRepository(
    private val auth: FirebaseAuth = Firebase.auth
) {
    val currentUser: AuthUser?
        get() = auth.currentUser?.toAuthUser()

    fun validateUserDomain(user: AuthUser) {
        AuthValidator.validateStudentEmail(user.email)
    }

    suspend fun validateOrSignOut(user: AuthUser): Result<AuthUser> {
        return try {
            AuthValidator.validateStudentEmail(user.email)
            Result.success(user)
        } catch (e: IllegalArgumentException) {
            signOut()
            Result.failure(e)
        }
    }

    suspend fun signOut() {
        auth.signOut()
    }
}

fun FirebaseUser.toAuthUser(): AuthUser = AuthUser(
    uid = uid,
    email = email,
    displayName = displayName,
    photoUrl = null
)
