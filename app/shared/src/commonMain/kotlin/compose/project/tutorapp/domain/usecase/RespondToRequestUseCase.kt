package compose.project.tutorapp.domain.usecase

import compose.project.tutorapp.domain.model.RequestStatus
import compose.project.tutorapp.domain.model.TutorRequest
import compose.project.tutorapp.domain.repository.RequestRepository

class RespondToRequestUseCase(private val repository: RequestRepository) {
    operator fun invoke(id: String, status: RequestStatus, declineReason: String = "") {
        val requests = repository.getRequests()
        val request = requests.firstOrNull { it.id == id } ?: return
        require(status != RequestStatus.ACCEPTED || !hasTimeConflict(request, requests)) {
            "This time overlaps an accepted session."
        }
        val allowed = when (status) {
            RequestStatus.ACCEPTED, RequestStatus.DECLINED -> request.status == RequestStatus.OPEN
            RequestStatus.CANCELLED -> request.status in setOf(RequestStatus.OPEN, RequestStatus.ACCEPTED)
            RequestStatus.COMPLETED -> request.status == RequestStatus.ACCEPTED
            RequestStatus.OPEN -> false
        }
        if (!allowed) return
        repository.saveRequests(requests.map {
            if (it.id == id) it.copy(status = status, declineReason = declineReason.trim()) else it
        })
    }

    fun hasTimeConflict(request: TutorRequest): Boolean =
        hasTimeConflict(request, repository.getRequests())

    private fun hasTimeConflict(request: TutorRequest, requests: List<TutorRequest>): Boolean =
        requests.any { accepted ->
            if (accepted.id == request.id || accepted.tutorId != request.tutorId ||
                accepted.status != RequestStatus.ACCEPTED
            ) {
                false
            } else {
                val requestedTime = parseTime(request.preferredTime)
                val acceptedTime = parseTime(accepted.preferredTime)
                if (requestedTime == null || acceptedTime == null) {
                    request.preferredTime.equals(accepted.preferredTime, ignoreCase = true)
                } else {
                    val requestedDate = request.preferredTime.substringBefore(requestedTime.first).trim()
                    val acceptedDate = accepted.preferredTime.substringBefore(acceptedTime.first).trim()
                    requestedDate.equals(acceptedDate, ignoreCase = true) &&
                        kotlin.math.abs(requestedTime.second - acceptedTime.second) < SESSION_DURATION_MINUTES
                }
            }
        }

    private fun parseTime(value: String): Pair<String, Int>? {
        val match = TIME_PATTERN.find(value) ?: return null
        val hour = match.groupValues[1].toIntOrNull() ?: return null
        val minute = match.groupValues[2].ifBlank { "0" }.toIntOrNull() ?: return null
        val period = match.groupValues[3].lowercase()
        if (hour !in 1..12 || minute !in 0..59) return null
        val minutes = (hour % 12 + if (period == "pm") 12 else 0) * 60 + minute
        return match.value to minutes
    }

    private companion object {
        const val SESSION_DURATION_MINUTES = 60
        val TIME_PATTERN = Regex("""(?i)\b(\d{1,2})(?::(\d{2}))?\s*(am|pm)\b""")
    }
}
