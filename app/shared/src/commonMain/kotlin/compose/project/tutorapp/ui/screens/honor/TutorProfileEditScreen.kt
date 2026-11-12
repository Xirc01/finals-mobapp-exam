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
fun TutorProfileEditScreen(
    state: AppState,
    errorMessage: String,
    onSave: (String, List<String>, String, String) -> Unit,
    onSignOut: () -> Unit
) {
    var bio by remember { mutableStateOf(state.tutorBio) }
    var subjects by remember { mutableStateOf(state.tutorSubjects.joinToString(", ")) }
    var availability by remember { mutableStateOf(state.tutorAvailability) }
    var mode by remember { mutableStateOf(state.tutorMode) }

    PageContent {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(state.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            StatusBadge("Honor Society")
        }
        AppField("Short bio (optional)", bio, { bio = it }, minLines = 3, maxLength = 300)
        SectionTitle("Subjects")
        AppField("Subjects, separated by commas", subjects, { subjects = it }, minLines = 2)
        SectionTitle("Availability")
        AppField("Days and times", availability, { availability = it }, singleLine = true)
        SectionTitle("Mode")
        ChoiceRow(listOf("Online", "On campus", "Both"), mode) { mode = it }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Accepting requests", fontWeight = FontWeight.SemiBold)
            Switch(checked = state.acceptingRequests, onCheckedChange = state::updateAcceptingRequests)
        }
        Text("Your profile only shows your display nickname.", style = MaterialTheme.typography.bodySmall)
        if (errorMessage.isNotBlank()) ErrorText(errorMessage)
        Button(
            onClick = {
                onSave(bio, subjects.split(',').map(String::trim).filter(String::isNotEmpty), availability, mode)
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Save changes") }
        OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth()) {
            Text("Sign out")
        }
    }
}
