package compose.project.tutorapp.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import compose.project.tutorapp.domain.model.UserRole

@Composable
fun RoleSelectionScreen(onSelect: (UserRole) -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("How will you use Peer Tutor?", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Text("Choose your role to set up the right profile.")
        Spacer(Modifier.height(28.dp))
        Button(onClick = { onSelect(UserRole.STUDENT) }, modifier = Modifier.fillMaxWidth()) {
            Text("I'm looking for a tutor")
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = { onSelect(UserRole.TUTOR) }, modifier = Modifier.fillMaxWidth()) {
            Text("I want to become a tutor")
        }
    }
}
