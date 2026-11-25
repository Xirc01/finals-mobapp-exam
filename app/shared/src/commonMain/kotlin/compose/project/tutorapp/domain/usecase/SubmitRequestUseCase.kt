package compose.project.tutorapp.domain.usecase

import compose.project.tutorapp.domain.model.RequestStatus
import compose.project.tutorapp.domain.model.Tutor
import compose.project.tutorapp.domain.model.TutorRequest
import compose.project.tutorapp.domain.repository.RequestRepository
import compose.project.tutorapp.domain.validation.RequestValidator
import kotlin.time.Clock

class SubmitRequestUseCase(private val repository: RequestRepository) {
    operator fun invoke(
        studentName: String,
        tutor: Tutor,
        acceptingRequests: Boolean,
        subject: String,
        topic: String,
        details: String,
        date: String,
        time: String,
        studentId: String = ""
    ): TutorRequest {
        RequestValidator.validateSubmission(tutor, acceptingRequests, subject, topic, details, date, time)
        val request = TutorRequest(
            id = repository.nextRequestId(),
            studentName = studentName,
            tutorId = tutor.id,
            tutorName = tutor.name,
            subject = subject.trim(),
            topic = topic.trim(),
            details = details.trim(),
            preferredTime = listOf(date.trim(), time.trim())
                .filter(String::isNotEmpty)
                .joinToString(" ")
                .ifBlank { "Flexible" },
            status = RequestStatus.OPEN,
            createdAt = Clock.System.now().toEpochMilliseconds(),
            studentId = studentId.trim()
        )
        repository.saveRequests(repository.getRequests() + request)
        return request
    }
}
