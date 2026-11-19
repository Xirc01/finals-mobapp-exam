package compose.project.tutorapp.data.remote.firebase

import compose.project.tutorapp.domain.model.TutorRequest
import kotlinx.coroutines.flow.Flow

expect object FirestoreSync {
    fun syncUser(email: String, name: String, role: String?)
    fun syncRequest(request: TutorRequest)
    fun observeStudentRequests(studentName: String): Flow<List<TutorRequest>>
}
