package compose.project.tutorapp.domain.repository

import compose.project.tutorapp.domain.model.TutorRequest

interface RequestRepository {
    fun getRequests(): List<TutorRequest>
    fun saveRequests(requests: List<TutorRequest>)
    fun nextRequestId(): String
    fun clearAllRequests()
}
