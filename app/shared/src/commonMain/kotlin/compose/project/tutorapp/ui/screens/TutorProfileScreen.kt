package compose.project.tutorapp.ui.screens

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
fun TutorProfileScreen(tutor: Tutor, canRequest: Boolean, onRequest: () -> Unit) {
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
                    Text("${tutor.school}  ·  ★ ${tutor.rating}", color = MaterialTheme.colorScheme.onPrimaryContainer)
                    StatusBadge("Peer tutor")
                }
            }
        }
        SectionTitle("About")
        Text(tutor.bio)
        SectionTitle("Subjects")
        ChipRow(tutor.subjects)
        SectionTitle("Availability")
        Text(tutor.availability)
        SectionTitle("Mode")
        Text(tutor.mode)
        Spacer(Modifier.height(10.dp))
        Button(onClick = onRequest, enabled = canRequest, modifier = Modifier.fillMaxWidth()) {
            Text(
                if (canRequest) "Request help" else "Not accepting requests",
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }
    }
}
