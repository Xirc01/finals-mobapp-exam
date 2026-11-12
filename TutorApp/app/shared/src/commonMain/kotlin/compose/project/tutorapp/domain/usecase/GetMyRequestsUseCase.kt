package compose.project.tutorapp.domain.usecase

import compose.project.tutorapp.domain.model.TutorRequest
import compose.project.tutorapp.domain.repository.RequestRepository

class GetMyRequestsUseCase(private val repository: RequestRepository) {
    operator fun invoke(studentName: String): List<TutorRequest> =
        repository.getRequests().filter { it.studentName == studentName }
}
