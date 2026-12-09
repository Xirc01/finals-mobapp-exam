package compose.project.tutorapp.data.remote.firebase

import compose.project.tutorapp.domain.model.Tutor
import compose.project.tutorapp.domain.model.TutorRequest
import kotlinx.coroutines.flow.Flow

expect object FirestoreSync {
    fun syncUser(email: String, name: String, role: String?)
    fun syncTutorProfile(
        email: String,
        name: String,
        bio: String,
        subjects: List<String>,
        availability: String,
        mode: String,
        acceptingRequests: Boolean = true
    )
    fun syncRequest(request: TutorRequest)
    fun observeStudentRequests(studentId: String): Flow<List<TutorRequest>>
    suspend fun checkUserExists(email: String): Boolean
    suspend fun fetchUserDisplayName(email: String): String
    suspend fun fetchRegisteredTutors(): List<Tutor>
    suspend fun fetchRequestsFromFirestore(): List<TutorRequest>
    fun exitApp()
}
