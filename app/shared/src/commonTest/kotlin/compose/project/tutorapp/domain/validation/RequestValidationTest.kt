package compose.project.tutorapp.domain.validation

import compose.project.tutorapp.domain.model.Tutor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RequestValidationTest {
    @Test
    fun availabilityRangesProduceHalfHourStartTimes() {
        assertEquals(
            listOf("3:00 PM", "3:30 PM", "4:00 PM", "4:30 PM"),
            AvailabilityTimeSlots.fromAvailability("Mon–Fri, 3–5 PM")
        )
        assertEquals(
            listOf("9:00 AM", "9:30 AM", "10:00 AM", "10:30 AM"),
            AvailabilityTimeSlots.fromAvailability("9 AM–11 AM")
        )
    }

    @Test
    fun requestsRequireFutureDateAndAnAvailableTime() {
        val tutor = Tutor(
            id = "tutor-1",
            name = "Maya",
            school = "School",
            subjects = listOf("Math"),
            rating = "5.0",
            bio = "",
            availability = "Mon–Fri, 3–5 PM",
            mode = "Online"
        )

        assertTrue(RequestDate.isValidAndNotPast("2099-12-31"))
        assertFalse(RequestDate.isValidAndNotPast("2000-01-01"))
        assertFalse(RequestDate.isValidAndNotPast("2099-02-29"))

        assertFailsWith<IllegalArgumentException> {
            RequestValidator.validateSubmission(
                tutor, true, "Math", "Algebra", "", "2000-01-01", "3:00 PM"
            )
        }
        assertFailsWith<IllegalArgumentException> {
            RequestValidator.validateSubmission(
                tutor, true, "Math", "Algebra", "", "2099-12-31", "5:00 PM"
            )
        }
        RequestValidator.validateSubmission(
            tutor, true, "Math", "Algebra", "", "2099-12-31", "4:30 PM"
        )
    }

    @Test
    fun requestsAreBlockedWhenTutorDisablesAvailability() {
        val unavailableTutor = Tutor(
            id = "tutor_2",
            name = "Alex",
            school = "School",
            subjects = listOf("Math"),
            rating = "5.0",
            bio = "",
            availability = "Mon–Fri, 3–5 PM",
            mode = "Online",
            acceptingRequests = false
        )

        assertFalse(RequestValidator.isTutorAcceptingRequests(unavailableTutor))
        assertFailsWith<IllegalArgumentException> {
            RequestValidator.validateSubmission(
                unavailableTutor, true, "Math", "Algebra", "", "2099-12-31", "3:00 PM"
            )
        }

        val noDaysTutor = unavailableTutor.copy(
            availability = "Not available",
            acceptingRequests = true
        )
        assertFalse(RequestValidator.isTutorAcceptingRequests(noDaysTutor))
        assertFailsWith<IllegalArgumentException> {
            RequestValidator.validateSubmission(
                noDaysTutor, true, "Math", "Algebra", "", "2099-12-31", "3:00 PM"
            )
        }
    }
}
