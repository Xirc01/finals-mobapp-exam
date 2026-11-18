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
import androidx.compose.material3.ExperimentalMaterial3Api
import compose.project.tutorapp.domain.model.RequestStatus
import compose.project.tutorapp.domain.model.Tutor
import compose.project.tutorapp.domain.model.TutorRequest
import compose.project.tutorapp.domain.model.UserRole
import compose.project.tutorapp.presentation.AppState
import compose.project.tutorapp.presentation.TutorSort
import compose.project.tutorapp.ui.components.*

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun RequestHelpScreen(
    tutor: Tutor,
    errorMessage: String,
    onSubmit: (String, String, String, String, String) -> Unit
) {
    var subject by remember(tutor.id) { mutableStateOf(tutor.subjects.firstOrNull().orEmpty()) }
    var topic by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("") }
    var time by remember { mutableStateOf("") }
    var details by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimeMenu by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState()

    PageContent {
        InfoPanel("Requesting help from ${tutor.name}", "Complete the details below so your tutor can prepare.")
        FilterDropdown("Subject", subject, tutor.subjects) { subject = it }
        AppField("Topic (what do you need help with?)", topic, { topic = it }, singleLine = true, maxLength = 120)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = { showDatePicker = true },
                modifier = Modifier.weight(1f).heightIn(min = 56.dp)
            ) {
                Text(if (date.isBlank()) "Select date" else date)
            }
            Box(modifier = Modifier.weight(1f)) {
                OutlinedButton(
                    onClick = { showTimeMenu = true },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                ) {
                    Text(if (time.isBlank()) "Select time" else time)
                }
                DropdownMenu(
                    expanded = showTimeMenu,
                    onDismissRequest = { showTimeMenu = false },
                    modifier = Modifier.heightIn(max = 320.dp)
                ) {
                    timeOptions.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option) },
                            onClick = {
                                time = option
                                showTimeMenu = false
                            }
                        )
                    }
                }
            }
        }
        AppField("Message (optional)", details, { details = it }, minLines = 4, maxLength = 300)
        Text(
            "Your nickname is shared with the tutor. Never include a student number.",
            style = MaterialTheme.typography.bodySmall
        )
        if (errorMessage.isNotBlank()) ErrorText(errorMessage)
        Button(
            onClick = { onSubmit(subject, topic, details, date, time) },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Send request") }
    }

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { date = formatSelectedDate(it) }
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

private fun formatSelectedDate(selectedDateMillis: Long): String {
    val epochDays = selectedDateMillis / MILLIS_PER_DAY
    val shiftedDays = epochDays + DAYS_TO_UNIX_EPOCH
    val era = shiftedDays / DAYS_PER_ERA
    val dayOfEra = (shiftedDays - era * DAYS_PER_ERA).toInt()
    val yearOfEra = (dayOfEra - dayOfEra / 1460 + dayOfEra / 36524 - dayOfEra / 146096) / 365
    var year = yearOfEra + era.toInt() * 400
    val dayOfYear = dayOfEra - (365 * yearOfEra + yearOfEra / 4 - yearOfEra / 100)
    val monthPrime = (5 * dayOfYear + 2) / 153
    val day = dayOfYear - (153 * monthPrime + 2) / 5 + 1
    val month = monthPrime + if (monthPrime < 10) 3 else -9
    if (month <= 2) year += 1
    return "${year.toString().padStart(4, '0')}-${month.toString().padStart(2, '0')}-${day.toString().padStart(2, '0')}"
}

private const val MILLIS_PER_DAY = 86_400_000L
private const val DAYS_TO_UNIX_EPOCH = 719_468L
private const val DAYS_PER_ERA = 146_097L

private val timeOptions = buildList {
    for (minutes in 8 * 60 until 21 * 60 step 30) {
        val hour24 = minutes / 60
        val minute = minutes % 60
        val period = if (hour24 >= 12) "PM" else "AM"
        val hour12 = hour24 % 12
        add("${if (hour12 == 0) 12 else hour12}:${minute.toString().padStart(2, '0')} $period")
    }
}
