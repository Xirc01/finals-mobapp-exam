package compose.project.tutorapp.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import compose.project.tutorapp.data.remote.firebase.TutorApplication
import compose.project.tutorapp.ui.components.AppField
import compose.project.tutorapp.ui.components.ErrorText
import compose.project.tutorapp.ui.components.PageContent
import compose.project.tutorapp.ui.components.SectionTitle
import kotlinx.coroutines.launch

@Composable
fun AdminReviewScreen(
    applications: List<TutorApplication>,
    errorMessage: String,
    onRefresh: () -> Unit,
    onReview: (uid: String, approved: Boolean, note: String) -> Unit,
    getFileUrl: suspend (String) -> String
) {
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    var fileError by remember { mutableStateOf("") }

    PageContent {
        Text("Tutor applications", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Review submitted files before approving tutor profiles.")
        OutlinedButton(onClick = onRefresh, modifier = Modifier.fillMaxWidth()) { Text("Refresh applications") }
        if (errorMessage.isNotBlank()) ErrorText(errorMessage)
        if (fileError.isNotBlank()) ErrorText(fileError)
        if (applications.isEmpty()) {
            Text("No pending tutor applications.")
        }
        applications.forEach { application ->
            ApplicationCard(application, onReview) { path ->
                scope.launch {
                    try {
                        uriHandler.openUri(getFileUrl(path))
                        fileError = ""
                    } catch (error: Exception) {
                        fileError = error.message ?: "Could not open the application file."
                    }
                }
            }
        }
    }
}

@Composable
private fun ApplicationCard(
    application: TutorApplication,
    onReview: (String, Boolean, String) -> Unit,
    onOpenFile: (String) -> Unit
) {
    var reviewNote by remember(application.uid) { mutableStateOf("") }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionTitle(application.nickname)
            Text(application.email)
            Text("${application.program} · ${application.yearLevel}")
            Text("Subjects: ${application.subjects.joinToString()}")
            Text("Availability: ${application.availability} · ${application.mode}")
            if (application.bio.isNotBlank()) Text(application.bio)
            OutlinedButton(onClick = { onOpenFile(application.enrollmentFilePath) }) {
                Text("Review enrollment proof")
            }
            OutlinedButton(onClick = { onOpenFile(application.academicRecordFilePath) }) {
                Text("Review academic record")
            }
            AppField("Review note (required when rejecting)", reviewNote, { reviewNote = it }, minLines = 2)
            Button(
                onClick = { onReview(application.uid, true, reviewNote) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Approve tutor")
            }
            OutlinedButton(
                onClick = { onReview(application.uid, false, reviewNote) },
                enabled = reviewNote.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Reject application")
            }
        }
    }
}
