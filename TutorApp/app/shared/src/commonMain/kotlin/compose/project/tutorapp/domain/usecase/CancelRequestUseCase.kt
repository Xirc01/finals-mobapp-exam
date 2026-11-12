package compose.project.tutorapp.domain.usecase

import compose.project.tutorapp.domain.model.RequestStatus
import compose.project.tutorapp.domain.repository.RequestRepository

class CancelRequestUseCase(repository: RequestRepository) {
    private val respondToRequest = RespondToRequestUseCase(repository)

    operator fun invoke(id: String) {
        respondToRequest(id, RequestStatus.CANCELLED)
    }
}
