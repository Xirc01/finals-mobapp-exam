package compose.project.tutorapp.ui.screens.honor

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import compose.project.tutorapp.domain.model.RequestStatus
import compose.project.tutorapp.domain.model.TutorRequest
import compose.project.tutorapp.presentation.AppState
import compose.project.tutorapp.ui.components.*

@Composable
fun HelpRequestsScreen(state: AppState, onRequest: (TutorRequest) -> Unit) {
    var filter by remember { mutableStateOf("New") }
    // Strict tutor account isolation: only show requests booked specifically for this tutor's name/email
    val incoming = state.requests.filter { request ->
        val isMyTutorAccount = request.tutorName.equals(state.name, ignoreCase = true) || 
                               request.tutorName.equals(state.userEmail, ignoreCase = true) ||
                               request.tutorId.equals(state.name, ignoreCase = true)
        isMyTutorAccount && request.status != RequestStatus.CANCELLED
    }

    val displayed = incoming.filter { request ->
        when (filter) {
            "New" -> request.status == RequestStatus.OPEN
            "Accepted" -> request.status == RequestStatus.ACCEPTED
            else -> request.status in listOf(RequestStatus.DECLINED, RequestStatus.COMPLETED)
        }
    }.reversed()

    PageContent {
        ChoiceRow(
            listOf("New", "Accepted", "Past"),
            filter,
            labels = mapOf("New" to "New (${incoming.count { it.status == RequestStatus.OPEN }})")
        ) { filter = it }
        Text(
            if (state.acceptingRequests) "Requests sent specifically to your tutor profile" else "You're not accepting new requests",
            style = MaterialTheme.typography.bodyMedium
        )
        if (displayed.isEmpty()) {
            EmptyState(
                if (incoming.isEmpty()) "No help requests yet" else "Nothing in $filter",
                if (incoming.isEmpty()) "New requests booked specifically with your tutor account will appear here." else "Requests in this category will appear here."
            )
        } else {
            displayed.forEach { request ->
                RequestCard(request, secondary = request.studentName, onClick = { onRequest(request) }) {
                    if (request.status == RequestStatus.OPEN) {
                        TextButton(onClick = { onRequest(request) }) { Text("Review request") }
                    }
                }
            }
        }
    }
}
