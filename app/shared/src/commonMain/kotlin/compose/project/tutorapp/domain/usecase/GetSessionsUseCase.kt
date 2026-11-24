package compose.project.tutorapp.domain.usecase

import compose.project.tutorapp.domain.model.RequestStatus
import compose.project.tutorapp.domain.model.TutorRequest
import compose.project.tutorapp.domain.model.UserRole

class GetSessionsUseCase {
    operator fun invoke(
        requests: List<TutorRequest>,
        name: String,
        role: UserRole?
    ): List<TutorRequest> =
        requests.filter { request ->
            val belongsToTutor = request.tutorName.equals(name, ignoreCase = true) || 
                                 request.tutorId.equals(name, ignoreCase = true)
            val belongsToUser = if (role == UserRole.TUTOR) belongsToTutor else request.studentName.equals(name, ignoreCase = true)
            
            // Exclude CANCELLED requests for tutors so only active/completed booked sessions are shown
            belongsToUser && request.status in SESSION_STATUSES
        }.reversed()

    private companion object {
        val SESSION_STATUSES = setOf(
            RequestStatus.ACCEPTED,
            RequestStatus.COMPLETED
        )
    }
}
