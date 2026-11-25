package compose.project.tutorapp.domain.model

data class TutorRequest(
    val id: String,
    val studentName: String,
    val tutorId: String,
    val tutorName: String,
    val subject: String,
    val topic: String,
    val details: String,
    val preferredTime: String,
    val status: RequestStatus,
    val declineReason: String = "",
    val transactionId: String = "",
    val createdAt: Long = 0L,
    val studentId: String = ""
)
