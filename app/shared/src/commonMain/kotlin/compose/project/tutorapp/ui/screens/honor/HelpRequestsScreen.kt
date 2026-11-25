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
fun HelpRequestsScreen(
    state: AppState,
    filter: String = "New",
    onFilterChange: (String) -> Unit = {},
    onRequest: (TutorRequest) -> Unit
) {
    var mainFilter by remember(filter) { mutableStateOf(filter) }
    var pastSubFilter by remember { mutableStateOf("All Past") }

    val tutorIdForAccount = state.userEmail.trim().lowercase().replace(".", "_")
    val incoming = state.requests.filter { request ->
        if (state.userEmail.isNotBlank()) {
            request.tutorId.equals(tutorIdForAccount, ignoreCase = true)
        } else {
            request.tutorId.equals(state.name, ignoreCase = true)
        }
    }

    val displayed = incoming.filter { request ->
        when (mainFilter) {
            "New" -> request.status == RequestStatus.OPEN
            "Accepted" -> request.status == RequestStatus.ACCEPTED
            else -> when (pastSubFilter) {
                "Completed" -> request.status == RequestStatus.COMPLETED
                "Declined" -> request.status == RequestStatus.DECLINED
                "Cancelled" -> request.status == RequestStatus.CANCELLED
                else -> request.status in listOf(RequestStatus.COMPLETED, RequestStatus.DECLINED, RequestStatus.CANCELLED)
            }
        }
    }.reversed()

    PageContent {
        ChoiceRow(
            listOf("New", "Accepted", "Past"),
            mainFilter,
            labels = mapOf("New" to "New (${incoming.count { it.status == RequestStatus.OPEN }})")
        ) { 
            mainFilter = it
            onFilterChange(it)
        }

        if (mainFilter == "Past") {
            ChoiceRow(
                listOf("All Past", "Completed", "Declined", "Cancelled"),
                pastSubFilter
            ) { pastSubFilter = it }
        }

        Text(
            if (state.acceptingRequests) "Requests sent specifically to your tutor profile" else "You're not accepting new requests",
            style = MaterialTheme.typography.bodyMedium
        )
        if (displayed.isEmpty()) {
            EmptyState(
                if (incoming.isEmpty()) "No help requests yet" else "Nothing in ${if (mainFilter == "Past") pastSubFilter else mainFilter}",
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
