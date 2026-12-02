package compose.project.tutorapp.domain.usecase

import compose.project.tutorapp.domain.model.Tutor
import compose.project.tutorapp.domain.repository.TutorRepository
import compose.project.tutorapp.domain.validation.RequestValidator

class UpdateTutorProfileUseCase(private val repository: TutorRepository) {
    operator fun invoke(
        name: String,
        bio: String,
        subjects: List<String>,
        availability: String,
        mode: String,
        acceptingRequests: Boolean = true
    ) {
        val cleanSubjects = subjects.map(String::trim).filter(String::isNotEmpty).distinct()
        val cleanAvailability = availability.trim().ifBlank { "Message me to find a time" }
        RequestValidator.validateTutorProfile(cleanSubjects, cleanAvailability, acceptingRequests)
        val tutor = Tutor(
            id = SELF_TUTOR_ID,
            name = name,
            school = "University of Baguio",
            subjects = cleanSubjects,
            rating = "Peer Tutor",
            bio = bio.trim().ifBlank { "Ready to help classmates reach their goals." },
            availability = cleanAvailability,
            mode = mode,
            acceptingRequests = acceptingRequests
        )
        repository.saveTutors(repository.getTutors().filterNot { it.id == SELF_TUTOR_ID } + tutor)
    }

    private companion object {
        const val SELF_TUTOR_ID = "self"
    }
}
