package compose.project.tutorapp.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import compose.project.tutorapp.domain.model.UserRole
import compose.project.tutorapp.ui.components.AppField
import compose.project.tutorapp.ui.components.ChoiceRow
import compose.project.tutorapp.ui.components.ErrorText
import compose.project.tutorapp.ui.components.PageContent
import compose.project.tutorapp.ui.components.SectionTitle
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.readBytes
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher

private val applicationFileType = FileKitType.File(extensions = listOf("pdf", "png", "jpg", "jpeg"))

@Composable
fun ProfileSetupScreen(
    role: UserRole,
    initialNickname: String,
    errorMessage: String,
    onSubmit: (
        nickname: String,
        program: String,
        yearLevel: String,
        bio: String,
        subjects: List<String>,
        availability: String,
        mode: String,
        enrollmentFile: PlatformFile?,
        academicRecordFile: PlatformFile?
    ) -> Unit
) {
    var nickname by remember { mutableStateOf(initialNickname) }
    var program by remember { mutableStateOf("") }
    var yearLevel by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }
    var subjectInput by remember { mutableStateOf("") }
    var availability by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf("Online") }
    var enrollmentFile by remember { mutableStateOf<PlatformFile?>(null) }
    var academicRecordFile by remember { mutableStateOf<PlatformFile?>(null) }
    val enrollmentPicker = rememberFilePickerLauncher(type = applicationFileType) { enrollmentFile = it }
    val academicRecordPicker = rememberFilePickerLauncher(type = applicationFileType) { academicRecordFile = it }

    PageContent {
        Text(
            if (role == UserRole.STUDENT) "Set up your student profile" else "Set up your tutor profile",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        AppField("Display nickname", nickname, { nickname = it }, singleLine = true)
        AppField("Program / department", program, { program = it }, singleLine = true)
        AppField("Year level", yearLevel, { yearLevel = it }, singleLine = true)

        if (role == UserRole.TUTOR) {
            SectionTitle("Tutor details")
            AppField("Subjects (separated by commas)", subjectInput, { subjectInput = it }, minLines = 2)
            AppField("Short bio", bio, { bio = it }, minLines = 3, maxLength = 300)
            AppField("Availability", availability, { availability = it }, singleLine = true)
            Text("Session format", fontWeight = FontWeight.SemiBold)
            ChoiceRow(listOf("Online", "On campus", "Both"), mode) { mode = it }
            SectionTitle("Required application files")
            Text(
                "Upload proof of current enrollment and an academic record for admin review. PDF or image, up to 10 MB each.",
                style = MaterialTheme.typography.bodySmall
            )
            TextButton(onClick = enrollmentPicker::launch, modifier = Modifier.fillMaxWidth()) {
                Text(enrollmentFile?.name ?: "Choose proof of current enrollment")
            }
            TextButton(onClick = academicRecordPicker::launch, modifier = Modifier.fillMaxWidth()) {
                Text(academicRecordFile?.name ?: "Choose academic record / transcript")
            }
        }

        Text(
            "Your account email is used for sign-in. Your public profile uses your nickname.",
            style = MaterialTheme.typography.bodySmall
        )
        if (errorMessage.isNotBlank()) ErrorText(errorMessage)
        Button(
            onClick = {
                onSubmit(
                    nickname,
                    program,
                    yearLevel,
                    bio,
                    subjectInput.split(',').map(String::trim).filter(String::isNotEmpty),
                    availability,
                    mode,
                    enrollmentFile,
                    academicRecordFile
                )
            },
            enabled = nickname.isNotBlank() && program.isNotBlank() && yearLevel.isNotBlank() &&
                (role == UserRole.STUDENT || (
                    subjectInput.isNotBlank() && availability.isNotBlank() &&
                        enrollmentFile != null && academicRecordFile != null
                    )),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (role == UserRole.TUTOR) "Submit tutor application" else "Save student profile")
        }
    }
}

@Composable
fun TutorApplicationPendingScreen(status: String, reviewNote: String, onSignOut: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Tutor application", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(
            when (status) {
                "APPROVED" -> "Your tutor application is approved."
                "REJECTED" -> "Your application needs changes before it can be approved."
                else -> "Your application and files are waiting for admin review."
            }
        )
        if (reviewNote.isNotBlank()) Text("Admin note: $reviewNote")
        Text("You can sign out while your application is being reviewed.", style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onSignOut) { Text("Sign out") }
    }
}
