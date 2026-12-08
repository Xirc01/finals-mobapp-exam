package compose.project.tutorapp.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.material3.ExperimentalMaterial3Api
import compose.project.tutorapp.domain.model.Tutor
import compose.project.tutorapp.domain.validation.AvailabilityTimeSlots
import compose.project.tutorapp.domain.validation.RequestDate
import compose.project.tutorapp.ui.components.*

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun RequestHelpScreen(
    tutor: Tutor,
    canRequest: Boolean = true,
    errorMessage: String,
    onSubmit: (String, String, String, String, String) -> Unit
) {
    val tutorAvailable = tutor.acceptingRequests && canRequest
    val tutorSubjects = remember(tutor.id, tutor.subjects) {
        tutor.subjects.map(String::trim).filter(String::isNotEmpty).distinct()
    }

    var subject by remember(tutor.id, tutorSubjects) {
        mutableStateOf(tutorSubjects.firstOrNull().orEmpty())
    }
    var topic by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("") }
    var time by remember { mutableStateOf("") }
    var details by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimeMenu by remember { mutableStateOf(false) }
    val availableTimes = remember(tutor.id, tutor.availability) {
        AvailabilityTimeSlots.fromAvailability(tutor.availability)
    }
    val todayEpochDay = RequestDate.todayEpochDay()
    val datePickerState = rememberDatePickerState(
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                utcTimeMillis / MILLIS_PER_DAY >= todayEpochDay
        }
    )

    PageContent {
        InfoPanel("Requesting help from ${tutor.name}", "Complete the details below so your tutor can prepare.")

        if (!tutorAvailable) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "${tutor.name} is currently not accepting new requests at the moment.",
                    modifier = Modifier.padding(14.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        SectionTitle("Select Subject")
        if (tutorSubjects.isNotEmpty()) {
            ChoiceRow(
                choices = tutorSubjects,
                selected = subject,
                labels = tutorSubjects.associateWith { it }
            ) { selected ->
                subject = selected
            }
        } else {
            Text(
                "This tutor hasn't listed specific subjects yet. Enter the subject below:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            AppField("Subject (e.g. AI Prompting, Mathematics)", subject, { subject = it }, singleLine = true)
        }

        AppField("Topic (what do you need help with?)", topic, { topic = it }, singleLine = true, maxLength = 120)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = { showDatePicker = true },
                enabled = tutorAvailable,
                modifier = Modifier.weight(1f).heightIn(min = 56.dp)
            ) {
                Text(date.ifBlank { "Select date" })
            }
            Box(Modifier.weight(1f)) {
                OutlinedButton(
                    onClick = { showTimeMenu = true },
                    enabled = tutorAvailable && availableTimes.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                ) {
                    Text(time.ifBlank { "Select time" })
                }
                DropdownMenu(expanded = showTimeMenu, onDismissRequest = { showTimeMenu = false }) {
                    availableTimes.forEach { availableTime ->
                        DropdownMenuItem(
                            text = { Text(availableTime) },
                            onClick = {
                                time = availableTime
                                showTimeMenu = false
                            }
                        )
                    }
                }
            }
        }
        if (tutorAvailable && availableTimes.isEmpty()) {
            Text(
                "This tutor hasn't listed available hours yet. Ask them to add hours such as 3–5 PM.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
        AppField("Message (optional)", details, { details = it }, minLines = 4, maxLength = 300)
        Text(
            "Your nickname is shared with the tutor. Never include a student number.",
            style = MaterialTheme.typography.bodySmall
        )
        if (errorMessage.isNotBlank()) ErrorText(errorMessage)
        Button(
            onClick = { onSubmit(subject, topic, details, date, time) },
            enabled = tutorAvailable,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (tutorAvailable) "Send request" else "Not accepting requests at the moment")
        }
    }

    if (showDatePicker && tutorAvailable) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { date = RequestDate.formatDateMillis(it) }
                        showDatePicker = false
                    },
                    enabled = datePickerState.selectedDateMillis != null
                ) {
                    Text("Select")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

private const val MILLIS_PER_DAY = 86_400_000L
