package compose.project.tutorapp.data.remote.firebase

import compose.project.tutorapp.domain.model.TutorRequest

actual object FirestoreSync {
    actual fun syncUser(email: String, name: String, role: String?) {}
    actual fun syncRequest(request: TutorRequest) {}
}
