package compose.project.tutorapp.ui.screens.honor

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import compose.project.tutorapp.presentation.AppState
import compose.project.tutorapp.ui.components.*

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun TutorProfileEditScreen(
    state: AppState,
    errorMessage: String,
    onSave: (String, List<String>, String, String) -> Unit,
    onSignOut: () -> Unit
) {
    var bio by remember { mutableStateOf(state.tutorBio) }
    var newSubjectInput by remember { mutableStateOf("") }
    var subjectList by remember { mutableStateOf(state.tutorSubjects) }
    var mode by remember { mutableStateOf(state.tutorMode) }

    // Parse initial availability into days & time range
    val allDays = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    val initialAvailability = state.tutorAvailability.ifBlank { "Mon, Wed, Fri · 9:00 AM - 5:00 PM" }
    val initialDays = allDays.filter { initialAvailability.contains(it, ignoreCase = true) }.toSet()
    val defaultDays = if (state.tutorAvailability.isBlank() && initialDays.isEmpty()) {
        setOf("Mon", "Wed", "Fri")
    } else {
        initialDays
    }

    var selectedDays by remember { mutableStateOf(defaultDays) }
    var startTime by remember { mutableStateOf("9:00 AM") }
    var endTime by remember { mutableStateOf("5:00 PM") }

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

        SectionTitle("Subjects Taught")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f)) {
                AppField("Add a subject (e.g.  PROGIT1, DATASG1)", newSubjectInput, { newSubjectInput = it }, singleLine = true)
            }
            Button(
                onClick = {
                    val clean = newSubjectInput.trim()
                    if (clean.isNotBlank() && !subjectList.any { it.equals(clean, ignoreCase = true) }) {
                        subjectList = subjectList + clean
                        newSubjectInput = ""
                    }
                },
                modifier = Modifier.height(56.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("+ Add")
            }
        }

        if (subjectList.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                subjectList.forEach { sub ->
                    InputChip(
                        selected = true,
                        onClick = { subjectList = subjectList.filterNot { it == sub } },
                        label = { Text("$sub  ✕", fontWeight = FontWeight.Bold) }
                    )
                }
            }
        } else {
            Text(
                "No subjects added yet. Type a subject above and tap '+ Add'.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        SectionTitle("Available Days")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            allDays.forEach { day ->
                val isSelected = selectedDays.contains(day)
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        selectedDays = if (isSelected) selectedDays - day else selectedDays + day
                    },
                    label = { Text(day, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) }
                )
            }
        }

        SectionTitle("Available Hours")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.weight(1f)) {
                AppField("Start time", startTime, { startTime = it }, singleLine = true)
            }
            Text("to", fontWeight = FontWeight.Bold)
            Box(Modifier.weight(1f)) {
                AppField("End time", endTime, { endTime = it }, singleLine = true)
            }
        }

        // Preset Time Quick Buttons
        Text("Quick time presets:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AssistChip(
                onClick = { startTime = "8:00 AM"; endTime = "12:00 PM" },
                label = { Text("Morning (8am-12pm)") }
            )
            AssistChip(
                onClick = { startTime = "1:00 PM"; endTime = "5:00 PM" },
                label = { Text("Afternoon (1pm-5pm)") }
            )
            AssistChip(
                onClick = { startTime = "5:00 PM"; endTime = "9:00 PM" },
                label = { Text("Evening (5pm-9pm)") }
            )
            AssistChip(
                onClick = { startTime = "9:00 AM"; endTime = "5:00 PM" },
                label = { Text("Full Day (9am-5pm)") }
            )
        }

        // Live preview of formatted availability
        val formattedAvailability = if (selectedDays.isEmpty()) {
            "Not available"
        } else {
            "${allDays.filter { selectedDays.contains(it) }.joinToString(", ")} · $startTime - $endTime"
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
        ) {
            Column(Modifier.padding(14.dp)) {
                Text("Schedule Preview:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text(formattedAvailability, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            }
        }

        SectionTitle("Mode")
        ChoiceRow(listOf("Online", "On campus", "Both"), mode) { mode = it }

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Accepting requests", fontWeight = FontWeight.SemiBold)
                Text(
                    if (state.acceptingRequests) "Students can send you requests" else "Disabled — students cannot send requests",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (state.acceptingRequests) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
                )
            }
            Switch(checked = state.acceptingRequests, onCheckedChange = state::updateAcceptingRequests)
        }

        if (errorMessage.isNotBlank()) ErrorText(errorMessage)

        Button(
            onClick = {
                onSave(
                    bio,
                    subjectList,
                    formattedAvailability,
                    mode
                )
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Save changes")
        }

        OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth()) {
            Text("Sign out")
        }
    }
}
