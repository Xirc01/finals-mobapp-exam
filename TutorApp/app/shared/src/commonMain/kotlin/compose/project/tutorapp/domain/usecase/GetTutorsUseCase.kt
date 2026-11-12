package compose.project.tutorapp.domain.usecase

import compose.project.tutorapp.domain.model.Tutor
import compose.project.tutorapp.domain.repository.TutorRepository

class GetTutorsUseCase(private val repository: TutorRepository) {
    operator fun invoke(): List<Tutor> = repository.getTutors()
}
