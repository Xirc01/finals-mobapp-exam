package compose.project.tutorapp.domain.model

data class Tutor(
    val id: String,
    val name: String,
    val school: String,
    val subjects: List<String>,
    val rating: String,
    val bio: String,
    val availability: String,
    val mode: String,
    val acceptingRequests: Boolean = true
)
