package compose.project.tutorapp.domain.repository

import compose.project.tutorapp.domain.model.Tutor

interface TutorRepository {
    fun getTutors(): List<Tutor>
    fun saveTutors(tutors: List<Tutor>)
}
