package compose.project.tutorapp.presentation

import compose.project.tutorapp.data.local.AppStorage
import compose.project.tutorapp.di.AppContainer
import compose.project.tutorapp.domain.model.RequestStatus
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
