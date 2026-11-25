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
fun RequestDetailScreen(
    state: AppState,
    request: TutorRequest,
    errorMessage: String,
    onStatus: (RequestStatus, String) -> Unit
) {
    var declineReason by remember(request.id) { mutableStateOf("") }
    val conflict = state.hasTimeConflict(request)
    PageContent {
        val otherPersonName = if (state.role == UserRole.TUTOR) request.studentName else request.tutorName
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(otherPersonName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            StatusBadge(request.status)
        }
        Text("Nicknames only. No student numbers are shown.", style = MaterialTheme.typography.bodySmall)
        val txnId = if (request.transactionId.isNotBlank()) request.transactionId else "TXN-${abs(request.id.hashCode()).toString(16).uppercase().padStart(8, '0').take(8)}"
        OutlinedCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DetailLine("Receipt / Transaction ID", txnId)
                DetailLine("Subject", request.subject)
                DetailLine("Topic", request.topic)
                DetailLine("Time", request.preferredTime)
                DetailLine("Message", request.details.ifBlank { "No message added." })
                if (request.declineReason.isNotBlank()) DetailLine("Tutor note", request.declineReason)
            }
        }
        if (conflict && request.status == RequestStatus.OPEN) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                Text(
                    "Conflict: you already have an accepted session at ${request.preferredTime}.",
                    Modifier.padding(14.dp),
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }
        if (state.role == UserRole.TUTOR && request.status == RequestStatus.OPEN) {
            AppField("Reason if declining (optional)", declineReason, { declineReason = it }, minLines = 2)
            if (errorMessage.isNotBlank()) ErrorText(errorMessage)
            Button(
                onClick = { onStatus(RequestStatus.ACCEPTED, "") },
                enabled = !conflict && state.acceptingRequests,
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (conflict) "Resolve time conflict to accept" else "Accept") }
            OutlinedButton(
                onClick = { onStatus(RequestStatus.DECLINED, declineReason) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Decline") }
        } else if (state.role != UserRole.TUTOR && request.status == RequestStatus.OPEN) {
            OutlinedButton(
                onClick = { onStatus(RequestStatus.CANCELLED, "") },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Cancel request") }
        } else if (request.status == RequestStatus.ACCEPTED) {
            Text(
                "Your session is scheduled. Add notes from the Sessions tab.",
                style = MaterialTheme.typography.bodyMedium
            )
            if (state.role == UserRole.TUTOR) {
                Button(
                    onClick = { onStatus(RequestStatus.COMPLETED, "") },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Mark complete") }
                OutlinedButton(
                    onClick = { onStatus(RequestStatus.CANCELLED, "") },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Cancel session") }
            }
        }
    }
}
