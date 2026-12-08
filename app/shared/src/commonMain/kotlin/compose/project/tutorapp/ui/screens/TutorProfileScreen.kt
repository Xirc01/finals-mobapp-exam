package compose.project.tutorapp.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import compose.project.tutorapp.domain.model.Tutor
import compose.project.tutorapp.ui.components.*

@Composable
fun TutorProfileScreen(
    tutor: Tutor,
    canRequest: Boolean,
    hasPending: Boolean = false,
    onRequest: () -> Unit
) {
    val isAccepting = tutor.acceptingRequests && canRequest && !hasPending
    PageContent {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(20.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Avatar(tutor.name, large = true)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(tutor.name, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text(tutor.school, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    StatusBadge("Peer tutor")
                }
            }
        }

        if (hasPending) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "You already have a pending request with ${tutor.name}. Please wait for them to accept or decline before sending another request.",
                    modifier = Modifier.padding(14.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.SemiBold
                )
            }
        } else if (!canRequest || !tutor.acceptingRequests) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "This tutor is currently not accepting requests at the moment.",
                    modifier = Modifier.padding(14.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        SectionTitle("About")
        Text(tutor.bio.ifBlank { "Registered Peer Tutor at University of Baguio." })
        SectionTitle("Subjects")
        if (tutor.subjects.isNotEmpty()) {
            ChipRow(tutor.subjects)
        } else {
            Text("No subjects listed yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        SectionTitle("Availability")
        Text(tutor.availability.ifBlank { "Flexible schedule" })
        SectionTitle("Mode")
        Text(tutor.mode.ifBlank { "Both" })
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = onRequest,
            enabled = isAccepting,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                when {
                    hasPending -> "Pending request awaiting response"
                    !isAccepting -> "Not accepting requests at the moment"
                    else -> "Request help"
                },
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }
    }
}
