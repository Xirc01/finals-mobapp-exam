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
        require(RequestDate.isValidAndNotPast(date)) { "Choose today or a future date." }
        require(AvailabilityTimeSlots.fromAvailability(tutor.availability).contains(time)) {
            "Choose a time within the tutor's available hours."
        }
    }

    fun validateTutorProfile(subjects: List<String>, availability: String) {
        require(subjects.any(String::isNotBlank)) { "Add at least one subject you can tutor." }
        require(AvailabilityTimeSlots.fromAvailability(availability).isNotEmpty()) {
            "Add available hours, for example Mon–Fri, 3–5 PM."
        }
    }
}
