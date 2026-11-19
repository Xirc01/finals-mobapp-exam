package compose.project.tutorapp.ui.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import compose.project.tutorapp.presentation.AppState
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
