package compose.project.tutorapp.ui.screens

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
fun MyRequestsScreen(
    state: AppState,
    onRequest: (TutorRequest) -> Unit,
    onCancelRequest: (TutorRequest) -> Unit
) {
    var mainFilter by remember { mutableStateOf("All") }
    var pastSubFilter by remember { mutableStateOf("All Past") }

    val myRequests = state.myRequests()
    val displayed = myRequests.filter { request ->
        when (mainFilter) {
            "Pending" -> request.status == RequestStatus.OPEN
            "Accepted" -> request.status == RequestStatus.ACCEPTED
            "Past" -> when (pastSubFilter) {
                "Completed" -> request.status == RequestStatus.COMPLETED
                "Declined" -> request.status == RequestStatus.DECLINED
                "Cancelled" -> request.status == RequestStatus.CANCELLED
                else -> request.status in listOf(RequestStatus.COMPLETED, RequestStatus.DECLINED, RequestStatus.CANCELLED)
            }
            else -> true
        }
    }.sortedByDescending { it.createdAt }
    var reminderStates by remember(myRequests) {
        mutableStateOf(myRequests.associate { it.id to state.reminderEnabled(it.id) })
    }

    PageContent {
        ChoiceRow(listOf("All", "Pending", "Accepted", "Past"), mainFilter) { mainFilter = it }

        if (mainFilter == "Past") {
            ChoiceRow(listOf("All Past", "Completed", "Declined", "Cancelled"), pastSubFilter) { pastSubFilter = it }
        }

        if (displayed.isEmpty()) {
            EmptyState(
                if (myRequests.isEmpty()) "No requests yet" else "Nothing in ${if (mainFilter == "Past") pastSubFilter else mainFilter}",
                if (myRequests.isEmpty()) "Find a tutor and send your first help request." else "Your requests will appear here."
            )
        } else {
            displayed.forEach { request ->
                RequestCard(request, secondary = request.tutorName, onClick = { onRequest(request) }) {
                    when (request.status) {
                        RequestStatus.OPEN -> TextButton(onClick = {
                            onCancelRequest(request)
                        }) { Text("Cancel request") }

                        RequestStatus.ACCEPTED -> OutlinedButton(onClick = { onRequest(request) }) {
                            Text("Session details")
                        }

                        else -> Unit
                    }
                    if (request.status == RequestStatus.ACCEPTED) {
                        TextButton(onClick = {
                            val enabled = reminderStates[request.id] != true
                            state.setReminderEnabled(request.id, enabled)
                            reminderStates = reminderStates + (request.id to enabled)
                        }) {
                            Text(if (reminderStates[request.id] == true) "Reminder saved" else "Save reminder")
                        }
                    }
                }
            }
        }
    }
}
