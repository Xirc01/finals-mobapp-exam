package compose.project.tutorapp.presentation

import compose.project.tutorapp.data.local.AppStorage
import compose.project.tutorapp.data.local.RecordCodec
import compose.project.tutorapp.di.AppContainer
import compose.project.tutorapp.domain.model.RequestStatus
import compose.project.tutorapp.domain.model.TutorRequest
import compose.project.tutorapp.domain.model.UserRole
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class AppStateTest {
    @Test
    fun guestStudentRoleAndNameArePersisted() {
        val storage = MemoryStorage()
        val state = AppContainer.createAppState(storage)
        state.start(UserRole.STUDENT, "Guest")

        val restoredState = AppContainer.createAppState(storage)
        assertEquals(UserRole.STUDENT, restoredState.role)
        assertEquals("Guest", restoredState.name)
    }

    @Test
    fun signOutReturnsBothRolesToWelcomeWithoutDeletingLocalData() {
        UserRole.values().forEach { role ->
            val storage = MemoryStorage()
            val state = AppContainer.createAppState(storage)
            state.start(role, "Alex")
            state.signOut()

            assertEquals(null, state.role)
            assertEquals("Alex", state.name)
            assertEquals("Alex", AppContainer.createAppState(storage).name)
        }
    }

    @Test
    fun nicknamePersistsAfterSignOutAndRestart() {
        val storage = MemoryStorage()
        val state = AppContainer.createAppState(storage)
        state.start(UserRole.STUDENT, "Original Name")
        state.updateNickname("My Nickname")
        state.signOut()

        assertEquals("My Nickname", AppContainer.createAppState(storage).name)
    }

    @Test
    fun acceptedSessionsPreventOverlappingRequestsAndPersistStatus() {
        val storage = MemoryStorage()
        val state = AppContainer.createAppState(storage)
        state.start(UserRole.TUTOR, "Maya")
        val tutor = state.tutors.first()
        val acceptedId = state.submitRequest(tutor, "Mathematics", "Limits", "", "Sat", "3:00 PM")
        state.updateRequestStatus(acceptedId, RequestStatus.ACCEPTED)

        val conflictingId = state.submitRequest(tutor, "Mathematics", "Derivatives", "", "Sat", "3:30 PM")
        val conflictingRequest = state.requests.first { it.id == conflictingId }
        assertTrue(state.hasTimeConflict(conflictingRequest))
        assertFailsWith<IllegalArgumentException> {
            state.updateRequestStatus(conflictingId, RequestStatus.ACCEPTED)
        }

        state.updateRequestStatus(acceptedId, RequestStatus.COMPLETED)
        state.updateRequestStatus(conflictingId, RequestStatus.ACCEPTED)
        assertEquals(RequestStatus.ACCEPTED, state.requests.first { it.id == conflictingId }.status)
        assertEquals(
            state.requests,
            AppContainer.createAppState(storage).requests
        )
    }

    @Test
    fun completingSessionImmediatelyMovesItFromUpcomingToPastData() {
        val state = AppContainer.createAppState(MemoryStorage())
        state.start(UserRole.STUDENT, "Alex")
        val tutor = state.tutors.first()
        val requestId = state.submitRequest(tutor, "Mathematics", "Limits", "", "Tomorrow", "3:00 PM")
        state.updateRequestStatus(requestId, RequestStatus.ACCEPTED)

        assertEquals(RequestStatus.ACCEPTED, state.sessions().single().status)

        state.updateRequestStatus(requestId, RequestStatus.COMPLETED)

        assertEquals(RequestStatus.COMPLETED, state.sessions().single().status)
    }

    @Test
    fun remoteRequestFromAnotherStudentCannotReplaceLocalRequestWithSameId() {
        val storage = MemoryStorage()
        val localRequest = TutorRequest(
            id = "request-1",
            studentName = "Alex",
            tutorId = "tutor-1",
            tutorName = "Maya",
            subject = "Math",
            topic = "Algebra",
            details = "",
            preferredTime = "Tomorrow",
            status = RequestStatus.OPEN
        )
        storage.put("request.ids", RecordCodec.encode(listOf(localRequest.id)))
        storage.put(
            "requests.${localRequest.id}",
            RecordCodec.encode(
                listOf(
                    localRequest.id,
                    localRequest.studentName,
                    localRequest.tutorId,
                    localRequest.tutorName,
                    localRequest.subject,
                    localRequest.topic,
                    localRequest.details,
                    localRequest.preferredTime,
                    localRequest.status.name,
                    localRequest.declineReason
                )
            )
        )
        val state = AppContainer.createAppState(storage)
        state.start(UserRole.STUDENT, "Alex")

        state.updateRequestsFromRemote(
            listOf(localRequest.copy(studentName = "Another Student", topic = "Geometry"))
        )

        assertEquals(localRequest, state.requests.single())
    }

    @Test
    fun staleOpenRemoteRequestCannotUndoLocalAcceptance() {
        val storage = MemoryStorage()
        val localRequest = TutorRequest(
            id = "request-1",
            studentName = "Alex",
            tutorId = "tutor-1",
            tutorName = "Maya",
            subject = "Math",
            topic = "Algebra",
            details = "",
            preferredTime = "Tomorrow",
            status = RequestStatus.OPEN
        )
        storage.put("request.ids", RecordCodec.encode(listOf(localRequest.id)))
        storage.put(
            "requests.${localRequest.id}",
            RecordCodec.encode(
                listOf(
                    localRequest.id,
                    localRequest.studentName,
                    localRequest.tutorId,
                    localRequest.tutorName,
                    localRequest.subject,
                    localRequest.topic,
                    localRequest.details,
                    localRequest.preferredTime,
                    localRequest.status.name,
                    localRequest.declineReason
                )
            )
        )
        val state = AppContainer.createAppState(storage)
        state.start(UserRole.TUTOR, "Maya")
        val acceptedRequest = localRequest.copy(status = RequestStatus.ACCEPTED)

        state.updateRequestsFromRemote(listOf(acceptedRequest))
        state.updateRequestsFromRemote(listOf(localRequest))

        assertEquals(RequestStatus.ACCEPTED, state.requests.single().status)
    }

    @Test
    fun disabledTutorCannotReceiveNewRequests() {
        val state = AppContainer.createAppState(MemoryStorage())
        state.start(UserRole.TUTOR, "Maya")
        state.updateTutorProfile(
            bio = "Math tutor",
            subjects = listOf("Mathematics"),
            availability = "Mon-Fri, 3-5 PM",
            mode = "Online"
        )
        state.updateAcceptingRequests(false)

        val disabledTutor = state.tutor("self")!!
        assertFailsWith<IllegalArgumentException> {
            state.submitRequest(disabledTutor, "Mathematics", "Limits", "", "Tomorrow", "3:00 PM")
        }
    }

    private class MemoryStorage : AppStorage {
        private val values = mutableMapOf<String, String>()

        override fun get(key: String): String? = values[key]

        override fun put(key: String, value: String) {
            values[key] = value
        }

        override fun remove(key: String) {
            values.remove(key)
        }
    }
}
