package compose.project.tutorapp.data.remote.firebase

import compose.project.tutorapp.domain.model.TutorRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

actual object FirestoreSync {
    actual fun syncUser(email: String, name: String, role: String?) {}
    actual fun syncRequest(request: TutorRequest) {}
    actual fun observeStudentRequests(studentName: String): Flow<List<TutorRequest>> = emptyFlow()
}
