package compose.project.tutorapp.domain.usecase

import compose.project.tutorapp.domain.model.Tutor
import compose.project.tutorapp.domain.repository.TutorRepository

class GetTutorUseCase(private val repository: TutorRepository) {
    operator fun invoke(id: String): Tutor? = repository.getTutors().firstOrNull { it.id == id }
}
