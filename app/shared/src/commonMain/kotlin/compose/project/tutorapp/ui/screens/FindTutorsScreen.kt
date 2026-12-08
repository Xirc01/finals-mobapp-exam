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
import compose.project.tutorapp.domain.validation.RequestValidator
import compose.project.tutorapp.presentation.AppState
import compose.project.tutorapp.presentation.TutorSort
import compose.project.tutorapp.ui.components.*

@Composable
fun FindTutorsScreen(tutors: List<Tutor>, sort: TutorSort, onTutor: (Tutor) -> Unit) {
    var query by remember { mutableStateOf("") }
    var selectedSubject by remember { mutableStateOf("All subjects") }
    var selectedDay by remember { mutableStateOf("Any day") }
    var selectedMode by remember { mutableStateOf("Any mode") }
    var availableOnly by remember { mutableStateOf(false) }

    val subjects = listOf("All subjects") + tutors.flatMap { it.subjects }.distinct().sorted()
    val days = listOf("Any day", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    val modes = listOf("Any mode", "Online", "On campus", "Both")

    val filtered = tutors
        .filter { tutor -> selectedSubject == "All subjects" || selectedSubject in tutor.subjects }
        .filter { tutor ->
            selectedDay == "Any day" || tutor.availability.contains(selectedDay, ignoreCase = true)
        }
        .filter { tutor ->
            matchesMode(tutor.mode, selectedMode)
        }
        .filter { tutor -> !availableOnly || RequestValidator.isTutorAcceptingRequests(tutor) }
        .filter { tutor ->
            query.isBlank() || tutor.name.contains(query, true) ||
                    tutor.subjects.any { it.contains(query, true) }
        }
        .let { matches ->
            when (sort) {
                TutorSort.NAME -> matches.sortedBy { it.name }
                TutorSort.AVAILABILITY -> matches.sortedBy { it.availability }
            }
        }

    PageContent {
        InfoPanel(
            "Find your study match",
            "Browse peer tutors by subject, availability, and preferred session mode."
        )
        AppField("Search name or subject", query, { query = it }, singleLine = true)
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterDropdown("Subject", selectedSubject, subjects) { selectedSubject = it }
            FilterDropdown("Day", selectedDay, days) { selectedDay = it }
            FilterDropdown("Mode", selectedMode, modes) { selectedMode = it }
            OutlinedButton(onClick = { availableOnly = !availableOnly }) {
                Text(if (availableOnly) "Accepting ✓" else "Accepting")
            }
        }
        Text(
            "${filtered.size} peer tutor${if (filtered.size == 1) "" else "s"} ready to help",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (filtered.isEmpty()) {
            EmptyState("No tutors found", "Try changing the search or filters.")
        } else {
            filtered.forEach { tutor ->
                TutorListCard(tutor, onClick = { onTutor(tutor) })
            }
        }
    }
}

private fun matchesMode(tutorMode: String, selectedMode: String): Boolean {
    if (selectedMode == "Any mode") return true
    val modeLower = tutorMode.lowercase().trim()
    val filterLower = selectedMode.lowercase().trim()

    return when (filterLower) {
        "online" -> modeLower == "online" || modeLower == "both" || modeLower.contains("online")
        "on campus" -> modeLower == "on campus" || modeLower == "both" || modeLower.contains("campus")
        "both" -> modeLower == "both"
        else -> modeLower == filterLower || modeLower.contains(filterLower)
    }
}

@Composable
fun TutorListCard(tutor: Tutor, onClick: () -> Unit) {
    val isAvailable = RequestValidator.isTutorAcceptingRequests(tutor)
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Avatar(tutor.name)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(tutor.name, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(
                    if (tutor.subjects.isNotEmpty()) tutor.subjects.take(2).joinToString(" · ") else "Peer Tutor",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    if (isAvailable) "${tutor.availability}  ·  ${tutor.mode}" else "Not accepting requests",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isAvailable) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
