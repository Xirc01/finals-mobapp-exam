package compose.project.tutorapp.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Brush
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
fun WelcomeScreen(
    initialNickname: String,
    errorMessage: String,
    onStart: (UserRole, String) -> Unit
) {
    var nickname by remember(initialNickname) { mutableStateOf(initialNickname) }
    Column(
        Modifier.fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.background)
                )
            )
            .verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            color = MaterialTheme.colorScheme.primary,
            shape = RoundedCornerShape(18.dp)
        ) {
            Text(
                "PEER TUTOR",
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                color = MaterialTheme.colorScheme.onPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        }
        Spacer(Modifier.height(18.dp))
        Text("Study better, together.", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text("Find a peer tutor or share what you know in a safe, friendly space.", style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(28.dp))
        AppField("Display nickname", nickname, { nickname = it }, singleLine = true)
        Text("Use a nickname only. No student numbers or passwords.", style = MaterialTheme.typography.bodySmall)
        if (errorMessage.isNotBlank()) ErrorText(errorMessage)
        Spacer(Modifier.height(12.dp))
        Button(onClick = { onStart(UserRole.STUDENT, nickname) }, modifier = Modifier.fillMaxWidth()) {
            Text("I'm looking for a tutor")
        }
        OutlinedButton(onClick = { onStart(UserRole.TUTOR, nickname) }, modifier = Modifier.fillMaxWidth()) {
            Text("I'm a peer tutor")
        }
    }
}
