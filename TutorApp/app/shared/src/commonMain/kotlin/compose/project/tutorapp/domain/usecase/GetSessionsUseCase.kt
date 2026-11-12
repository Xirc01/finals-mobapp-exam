package compose.project.tutorapp.domain.usecase

import compose.project.tutorapp.domain.model.RequestStatus
import compose.project.tutorapp.domain.model.TutorRequest
import compose.project.tutorapp.domain.model.UserRole
import compose.project.tutorapp.domain.repository.RequestRepository

class GetSessionsUseCase(private val repository: RequestRepository) {
    operator fun invoke(name: String, role: UserRole?): List<TutorRequest> =
        repository.getRequests().filter { request ->
            val belongsToUser = if (role == UserRole.TUTOR) {
                request.tutorName == name || request.tutorId == SELF_TUTOR_ID
            } else {
                request.studentName == name
            }
            belongsToUser && request.status in SESSION_STATUSES
        }.reversed()

    private companion object {
        const val SELF_TUTOR_ID = "self"
        val SESSION_STATUSES = setOf(
            RequestStatus.ACCEPTED,
            RequestStatus.COMPLETED,
            RequestStatus.CANCELLED
        )
    }
}
