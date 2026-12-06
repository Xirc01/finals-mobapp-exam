package compose.project.tutorapp.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import compose.project.tutorapp.domain.model.UserRole

fun homeScreen(role: UserRole?): AppScreen =
    if (role == UserRole.TUTOR) AppScreen.HelpRequests else AppScreen.Tutors

fun studentTab(tab: String): AppScreen = when (tab) {
    "Requests" -> AppScreen.MyRequests
    "Sessions" -> AppScreen.Sessions
    "Settings" -> AppScreen.Settings
    else -> AppScreen.Tutors
}

fun tutorTab(tab: String): AppScreen = when (tab) {
    "Sessions" -> AppScreen.Sessions
    "Profile" -> AppScreen.TutorProfileEdit
    "Settings" -> AppScreen.Settings
    else -> AppScreen.HelpRequests
}

@Composable
fun AppPage(
    title: String,
    selectedTab: String? = null,
    tabs: List<String> = emptyList(),
    back: (() -> Unit)? = null,
    isRefreshing: Boolean = false,
    isOffline: Boolean = false,
    onRefresh: (() -> Unit)? = null,
    onTab: (String) -> Unit = {},
    content: @Composable () -> Unit
) {
    Scaffold(
        topBar = {
            Column {
                if (isOffline) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                "📶 Offline Mode — Showing cached data. Reconnect Wi-Fi to sync live.",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        if (back != null) {
                            TextButton(onClick = back, contentPadding = PaddingValues(0.dp)) {
                                Text("←  Back", fontSize = 15.sp)
                            }
                        }
                        Text(
                            text = if (back == null) "Peer Tutor · $title" else title,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(start = if (back == null) 0.dp else 16.dp)
                        )
                    }
                    if (onRefresh != null) {
                        IconButton(
                            onClick = onRefresh,
                            enabled = !isRefreshing
                        ) {
                            if (isRefreshing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text(
                                    "↻",
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            }
        },
        bottomBar = {
            if (tabs.isNotEmpty()) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)) {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = selectedTab == tab,
                            onClick = { onTab(tab) },
                            icon = { Text(tabIcon(tab), fontSize = 18.sp) },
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

private fun tabIcon(tab: String): String = when (tab) {
    "Tutors" -> "⌕"
    "Requests", "Sessions" -> "◷"
    "Settings" -> "⚙"
    "Help" -> "✦"
    "Profile" -> "◉"
    else -> "•"
}
