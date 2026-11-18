package compose.project.tutorapp.ui.navigation

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import compose.project.tutorapp.domain.model.UserRole
import compose.project.tutorapp.ui.components.EmptyState

enum class AppScreen {
    LOGIN,
    ROLE_SELECTION,
    PROFILE_SETUP,
    TUTOR_APPLICATION,
    ADMIN_REVIEW,
    TUTORS,
    TUTOR_PROFILE,
    REQUEST_HELP,
    MY_REQUESTS,
    SETTINGS,
    HELP_REQUESTS,
    REQUEST_DETAIL,
    SESSIONS,
    TUTOR_PROFILE_EDIT,
    SESSION_NOTES
}
