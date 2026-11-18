package compose.project.tutorapp

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import compose.project.tutorapp.data.remote.firebase.GoogleAuthLauncher
import compose.project.tutorapp.domain.model.Tutor
import compose.project.tutorapp.domain.model.UserRole
import compose.project.tutorapp.domain.validation.AuthValidator
import compose.project.tutorapp.di.AppContainer
import compose.project.tutorapp.ui.components.EmptyState
import compose.project.tutorapp.ui.navigation.AppPage
import compose.project.tutorapp.ui.navigation.AppScreen
import compose.project.tutorapp.ui.navigation.homeScreen
import compose.project.tutorapp.ui.navigation.studentTab
import compose.project.tutorapp.ui.navigation.tutorTab
import compose.project.tutorapp.ui.screens.*
import compose.project.tutorapp.ui.screens.honor.*
import compose.project.tutorapp.ui.theme.TutorAppTheme
import kotlinx.coroutines.launch

@Composable
fun App() {
    val state = remember { AppContainer.createAppState() }
    val scope = rememberCoroutineScope()
    TutorAppTheme(darkTheme = state.themeDark) {
        var screen by remember { mutableStateOf(if (state.role == null) AppScreen.LOGIN else homeScreen(state.role)) }
        var selectedTutor by remember { mutableStateOf<Tutor?>(null) }
        var activeRequestId by remember { mutableStateOf("") }
        var errorMessage by remember { mutableStateOf("") }

        fun navigate(next: AppScreen) {
            errorMessage = ""
            screen = next
        }

        fun handleError(action: () -> Unit) {
            try {
                action()
                errorMessage = ""
            } catch (error: IllegalArgumentException) {
                errorMessage = error.message ?: "Please check your information."
            }
        }

        when (screen) {
            AppScreen.LOGIN -> LoginScreen(
                errorMessage = errorMessage,
                onGoogleSignInClick = {
                    scope.launch {
                        try {
                            val authLauncher = GoogleAuthLauncher()
                            val result = authLauncher.signIn()
                            result.onSuccess { user ->
                                val email = user.email ?: throw IllegalArgumentException("Email not found from Google account.")
                                AuthValidator.validateStudentEmail(email)
                                state.signInWithGoogleEmail(email, user.displayName)
                                if (state.role == null) {
                                    navigate(AppScreen.WELCOME)
                                } else {
                                    navigate(homeScreen(state.role))
                                }
                            }.onFailure { e ->
                                errorMessage = e.message ?: "Google Sign-In failed."
                            }
                        } catch (e: Exception) {
                            errorMessage = e.message ?: "Google Sign-In failed."
                        }
                    }
                },
                onContinueAsGuest = { _ ->
                    navigate(AppScreen.WELCOME)
                }
            )

            AppScreen.WELCOME -> WelcomeScreen(
                googleName = state.name,
                googleEmail = state.userEmail,
                errorMessage = errorMessage,
                onSelectRole = { role ->
                    handleError {
                        state.selectRole(role)
                        navigate(homeScreen(role))
                    }
                }
            )

            AppScreen.TUTORS -> AppPage(
                title = "Find tutors",
                selectedTab = "Tutors",
                tabs = listOf("Tutors", "Requests", "Settings"),
                onTab = { tab -> navigate(studentTab(tab)) }
            ) {
                FindTutorsScreen(
                    state.tutors.filter { it.id != "self" || state.acceptingRequests },
                    state.tutorSort
                ) { selected ->
                    selectedTutor = state.tutor(selected.id)
                    navigate(AppScreen.TUTOR_PROFILE)
                }
            }

            AppScreen.TUTOR_PROFILE -> {
                val tutor = selectedTutor
                if (tutor == null) {
                    AppPage(
                        "Find tutors", selectedTab = "Tutors", tabs = listOf("Tutors", "Requests", "Settings"),
                        onTab = { navigate(studentTab(it)) }) {
                        EmptyState("Tutor not found", "Go back and choose a tutor from the list.")
                    }
                } else {
                    AppPage("Tutor profile", back = { navigate(AppScreen.TUTORS) }) {
                        TutorProfileScreen(tutor, canRequest = tutor.id != "self" || state.acceptingRequests) {
                            navigate(AppScreen.REQUEST_HELP)
                        }
                    }
                }
            }

            AppScreen.REQUEST_HELP -> {
                val tutor = selectedTutor
                if (tutor == null) {
                    AppPage("Request help", back = { navigate(AppScreen.TUTORS) }) {
                        EmptyState("Tutor not found", "Go back and choose a tutor from the list.")
                    }
                } else {
                    AppPage("Request help", back = { navigate(AppScreen.TUTOR_PROFILE) }) {
                        RequestHelpScreen(
                            tutor = tutor,
                            errorMessage = errorMessage,
                            onSubmit = { subject, topic, details, date, time ->
                                handleError {
                                    activeRequestId = state.submitRequest(tutor, subject, topic, details, date, time)
                                    navigate(AppScreen.MY_REQUESTS)
                                }
                            }
                        )
                    }
                }
            }

            AppScreen.MY_REQUESTS -> AppPage(
                title = "My requests",
                selectedTab = "Requests",
                tabs = listOf("Tutors", "Requests", "Settings"),
                onTab = { tab -> navigate(studentTab(tab)) }
            ) {
                MyRequestsScreen(state, onRequest = { request ->
                    activeRequestId = request.id
                    navigate(AppScreen.REQUEST_DETAIL)
                })
            }

            AppScreen.SETTINGS -> AppPage(
                title = "Settings",
                selectedTab = "Settings",
                tabs = listOf("Tutors", "Requests", "Settings"),
                onTab = { tab -> navigate(studentTab(tab)) }
            ) {
                SettingsScreen(
                    state = state,
                    errorMessage = errorMessage,
                    onNickname = { handleError { state.updateNickname(it) } },
                    onSignOut = {
                        state.signOut()
                        navigate(AppScreen.LOGIN)
                    }
                )
            }

            AppScreen.HELP_REQUESTS -> AppPage(
                title = "Help requests",
                selectedTab = "Requests",
                tabs = listOf("Requests", "Sessions", "Profile"),
                onTab = { tab -> navigate(tutorTab(tab)) }
            ) {
                HelpRequestsScreen(state) { request ->
                    activeRequestId = request.id
                    navigate(AppScreen.REQUEST_DETAIL)
                }
            }

            AppScreen.REQUEST_DETAIL -> {
                val request = state.requests.firstOrNull { it.id == activeRequestId }
                val backScreen = if (state.role == UserRole.TUTOR) AppScreen.HELP_REQUESTS else AppScreen.MY_REQUESTS
                if (request == null) {
                    AppPage("Request", back = { navigate(backScreen) }) {
                        EmptyState("Request not found", "It may have been removed.")
                    }
                } else {
                    AppPage("Request", back = { navigate(backScreen) }) {
                        RequestDetailScreen(
                            state = state,
                            request = request,
                            errorMessage = errorMessage,
                            onStatus = { status, reason ->
                                handleError {
                                    state.updateRequestStatus(request.id, status, reason)
                                    if (state.role == UserRole.TUTOR) navigate(AppScreen.HELP_REQUESTS)
                                }
                            }
                        )
                    }
                }
            }

            AppScreen.SESSIONS -> AppPage(
                title = "Sessions",
                selectedTab = "Sessions",
                tabs = listOf("Requests", "Sessions", "Profile"),
                onTab = { tab -> navigate(tutorTab(tab)) }
            ) {
                SessionsScreen(state) { request ->
                    activeRequestId = request.id
                    navigate(AppScreen.SESSION_NOTES)
                }
            }

            AppScreen.TUTOR_PROFILE_EDIT -> AppPage(
                title = "My tutor profile",
                selectedTab = "Profile",
                tabs = listOf("Requests", "Sessions", "Profile"),
                onTab = { tab -> navigate(tutorTab(tab)) }
            ) {
                TutorProfileEditScreen(
                    state = state,
                    errorMessage = errorMessage,
                    onSave = { bio, subjects, availability, mode ->
                        handleError { state.updateTutorProfile(bio, subjects, availability, mode) }
                    },
                    onSignOut = {
                        state.signOut()
                        navigate(AppScreen.LOGIN)
                    }
                )
            }

            AppScreen.SESSION_NOTES -> {
                val request = state.requests.firstOrNull { it.id == activeRequestId }
                AppPage("Session", back = { navigate(AppScreen.SESSIONS) }) {
                    if (request != null) {
                        SessionNotesScreen(state, request)
                    } else {
                        EmptyState("Session not found", "Choose a session from your list.")
                    }
                }
            }
        }
    }
}
