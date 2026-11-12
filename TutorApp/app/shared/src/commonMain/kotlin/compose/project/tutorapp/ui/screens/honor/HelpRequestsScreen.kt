package compose.project.tutorapp.ui.screens.honor

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import compose.project.tutorapp.domain.model.RequestStatus
import compose.project.tutorapp.domain.model.Tutor
import compose.project.tutorapp.domain.model.TutorRequest
import compose.project.tutorapp.domain.model.UserRole
import compose.project.tutorapp.presentation.AppState
import compose.project.tutorapp.presentation.TutorSort
import compose.project.tutorapp.ui.components.*

@Composable
fun HelpRequestsScreen(state: AppState, onRequest: (TutorRequest) -> Unit) {
    var filter by remember { mutableStateOf("New") }
    val incoming = state.requests.filter { it.tutorName == state.name || it.tutorId == "self" }
    val displayed = incoming.filter { request ->
        when (filter) {
            "New" -> request.status == RequestStatus.OPEN
            "Accepted" -> request.status == RequestStatus.ACCEPTED
            else -> request.status in listOf(
                RequestStatus.DECLINED, RequestStatus.COMPLETED, RequestStatus.CANCELLED
            )
        }
    }.reversed()

    PageContent {
        ChoiceRow(
            listOf("New", "Accepted", "Past"),
            filter,
            labels = mapOf("New" to "New (${incoming.count { it.status == RequestStatus.OPEN }})")
        ) { filter = it }
        Text(
            if (state.acceptingRequests) "Requests sent to your tutor profile" else "You're not accepting new requests",
            style = MaterialTheme.typography.bodyMedium
        )
        if (displayed.isEmpty()) {
            EmptyState(
                if (incoming.isEmpty()) "No help requests yet" else "Nothing in $filter",
                if (incoming.isEmpty()) "New requests sent to your profile will appear here." else "Requests in this category will appear here."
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
