package compose.project.tutorapp.domain.usecase

import compose.project.tutorapp.domain.model.RequestStatus
import compose.project.tutorapp.domain.model.TutorRequest
import compose.project.tutorapp.domain.model.UserRole

class GetSessionsUseCase {
    operator fun invoke(
        requests: List<TutorRequest>,
        name: String,
        role: UserRole?,
        accountId: String = ""
    ): List<TutorRequest> =
        requests.filter { request ->
            val belongsToTutor = if (accountId.isNotBlank() && role == UserRole.TUTOR) {
                request.tutorId.equals(accountId, ignoreCase = true)
            } else {
                request.tutorId.equals(name, ignoreCase = true)
            }
            val belongsToStudent = if (accountId.isNotBlank()) {
                request.studentId == accountId
            } else {
                request.studentId.isBlank() && request.studentName.equals(name, ignoreCase = true)
            }
            val belongsToUser = if (role == UserRole.TUTOR) belongsToTutor else belongsToStudent
            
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
