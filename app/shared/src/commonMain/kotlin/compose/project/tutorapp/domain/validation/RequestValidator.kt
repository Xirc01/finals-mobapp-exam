package compose.project.tutorapp.domain.validation

import compose.project.tutorapp.domain.model.Tutor

object RequestValidator {
    fun validateSubmission(
        tutor: Tutor,
        acceptingRequests: Boolean,
        subject: String,
        topic: String,
        details: String,
        date: String,
        time: String
    ) {
        require(tutor.id != "self" || acceptingRequests) {
            "This tutor is not accepting new requests."
        }
        require(subject.isNotBlank()) { "Choose a subject." }
        require(topic.isNotBlank()) { "Add a topic for your request." }
        require(topic.length <= 120) { "Keep the topic to 120 characters or fewer." }
        require(details.length <= 300) { "Keep the message to 300 characters or fewer." }
        require(date.isNotBlank()) { "Select a date." }
        require(time.isNotBlank()) { "Select a time." }
    }

    fun validateTutorProfile(subjects: List<String>) {
        require(subjects.any(String::isNotBlank)) { "Add at least one subject you can tutor." }
    }
}
