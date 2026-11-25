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
import kotlin.math.abs

@Composable
fun SessionsScreen(state: AppState, onSession: (TutorRequest) -> Unit) {
    val sessions = state.sessions()
    val upcoming = sessions.filter { it.status == RequestStatus.ACCEPTED }
    val past = sessions.filter { it.status != RequestStatus.ACCEPTED }

    PageContent {
        SectionTitle("Upcoming")
        if (upcoming.isEmpty()) EmptyState("No upcoming sessions", "Accepted sessions will show up here.")
        upcoming.forEach { request ->
            SessionCard(state, request, onOpen = { onSession(request) }) {
                OutlinedButton(onClick = {
                    state.updateRequestStatus(request.id, RequestStatus.COMPLETED)
                }) { Text("Mark completed") }
                TextButton(onClick = { state.updateRequestStatus(request.id, RequestStatus.CANCELLED) }) {
                    Text("Cancel")
                }
            }
        }
        if (past.isNotEmpty()) {
            SectionTitle("Past")
            past.forEach { request ->
                SessionCard(state, request, onOpen = { onSession(request) }) {}
            }
        }
    }
}

@Composable
fun SessionCard(
    state: AppState,
    request: TutorRequest,
    onOpen: () -> Unit,
    actions: @Composable RowScope.() -> Unit
) {
    OutlinedCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(request.preferredTime, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                StatusBadge(request.status)
            }
            val otherPerson = if (state.role == UserRole.TUTOR) request.studentName else request.tutorName
            val mode = state.tutors.firstOrNull { it.id == request.tutorId }?.mode ?: "Online"
            val txnId = if (request.transactionId.isNotBlank()) request.transactionId else "TXN-${abs(request.id.hashCode()).toString(16).uppercase().padStart(8, '0').take(8)}"
            
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${request.subject}  ·  $otherPerson  ·  $mode", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                ) {
                    Text(
                        "Receipt: $txnId",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                content = actions
            )
            TextButton(onClick = onOpen, contentPadding = PaddingValues(0.dp)) { Text("Session notes") }
        }
    }
}

@Composable
fun SessionNotesScreen(state: AppState, request: TutorRequest) {
    var notes by remember(request.id) { mutableStateOf(state.sessionNotes(request.id)) }

    PageContent {
        StatusBadge(request.status)
        Text(request.preferredTime, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text("${request.subject}  ·  ${if (state.role == UserRole.TUTOR) request.studentName else request.tutorName}")
        Text(
            "${state.tutors.firstOrNull { it.id == request.tutorId }?.mode ?: "Online"} session",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        SectionTitle("Notes")
        AppField("Write down what you'd like to cover", notes, { notes = it }, minLines = 5, maxLength = 1000)
        Button(onClick = { state.saveSessionNotes(request.id, notes) }, modifier = Modifier.fillMaxWidth()) {
            Text("Save notes")
        }
    }
}
