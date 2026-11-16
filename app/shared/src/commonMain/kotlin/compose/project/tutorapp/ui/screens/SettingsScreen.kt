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
fun SettingsScreen(
    state: AppState,
    errorMessage: String,
    onNickname: (String) -> Unit,
    onSignOut: () -> Unit
) {
    var nickname by remember(state.name) { mutableStateOf(state.name) }

    PageContent {
        SectionTitle("Display nickname")
        AppField("Nickname shown on requests", nickname, { nickname = it }, singleLine = true)
        OutlinedButton(onClick = { onNickname(nickname) }, modifier = Modifier.fillMaxWidth()) {
            Text("Save nickname")
        }
        SectionTitle("Appearance")
        Text(
            "Choose the look that feels best for you.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium
        )
        ChoiceRow(listOf("Light", "Dark"), if (state.themeDark) "Dark" else "Light") {
            state.updateTheme(it == "Dark")
        }
        SectionTitle("Sort tutors by")
        ChoiceRow(listOf("Name", "Availability"), if (state.tutorSort == TutorSort.NAME) "Name" else "Availability") {
            state.updateTutorSort(if (it == "Name") TutorSort.NAME else TutorSort.AVAILABILITY)
        }
        Text("Tutor results update when you return to Find tutors.", style = MaterialTheme.typography.bodyMedium)
        Text(
            "This app uses sample tutor data and stores your requests on this device. No student numbers or passwords are collected.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (errorMessage.isNotBlank()) ErrorText(errorMessage)
        OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth()) {
            Text("Sign out")
        }
    }
}
