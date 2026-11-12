package compose.project.tutorapp.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import compose.project.tutorapp.domain.model.UserRole

fun homeScreen(role: UserRole?): AppScreen =
    if (role == UserRole.TUTOR) AppScreen.HELP_REQUESTS else AppScreen.TUTORS

fun studentTab(tab: String): AppScreen = when (tab) {
    "Requests" -> AppScreen.MY_REQUESTS
    "Settings" -> AppScreen.SETTINGS
    else -> AppScreen.TUTORS
}

fun tutorTab(tab: String): AppScreen = when (tab) {
    "Sessions" -> AppScreen.SESSIONS
    "Profile" -> AppScreen.TUTOR_PROFILE_EDIT
    else -> AppScreen.HELP_REQUESTS
}

@Composable
fun AppPage(
    title: String,
    selectedTab: String? = null,
    tabs: List<String> = emptyList(),
    back: (() -> Unit)? = null,
    onTab: (String) -> Unit = {},
    content: @Composable () -> Unit
) {
    Scaffold(
        topBar = {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                if (back != null) {
                    TextButton(onClick = back, contentPadding = PaddingValues(0.dp)) {
                        Text("←  Back", fontSize = 15.sp)
                    }
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        bottomBar = {
            if (tabs.isNotEmpty()) {
                NavigationBar {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = selectedTab == tab,
                            onClick = { onTab(tab) },
                            icon = {},
                            label = { Text(tab) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            content()
        }
    }
}
