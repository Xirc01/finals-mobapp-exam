package compose.project.tutorapp.data.remote.firebase

import compose.project.tutorapp.domain.model.Tutor
import compose.project.tutorapp.domain.model.TutorRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

actual object FirestoreSync {
    actual fun syncUser(email: String, name: String, role: String?) {}
    actual fun syncTutorProfile(
        email: String,
        name: String,
        bio: String,
        subjects: List<String>,
        availability: String,
        mode: String,
        acceptingRequests: Boolean
    ) {}
    actual fun syncRequest(request: TutorRequest) {}
    actual fun observeStudentRequests(studentId: String): Flow<List<TutorRequest>> = emptyFlow()
    actual suspend fun checkUserExists(email: String): Boolean = false
    actual suspend fun fetchUserDisplayName(email: String): String = ""
    actual suspend fun fetchRegisteredTutors(): List<Tutor> =
        error("Remote tutor availability checks are not implemented on iOS.")
    actual suspend fun fetchRequestsFromFirestore(): List<TutorRequest> = emptyList()
    actual fun exitApp() {}
}
