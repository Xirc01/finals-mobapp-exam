package compose.project.tutorapp

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import compose.project.tutorapp.data.remote.firebase.FirestoreSync
import compose.project.tutorapp.data.remote.firebase.GoogleAuthLauncher
import compose.project.tutorapp.domain.model.RequestStatus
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun App() {
    val state = remember { AppContainer.createAppState() }
    val scope = rememberCoroutineScope()
    TutorAppTheme(darkTheme = state.themeDark) {
        var screen by remember { mutableStateOf<AppScreen>(if (state.role == null) AppScreen.Login else homeScreen(state.role)) }
        var selectedTutor by remember { mutableStateOf<Tutor?>(null) }
        var activeRequestId by remember { mutableStateOf("") }
        var errorMessage by remember { mutableStateOf("") }
        var isLoggingIn by remember { mutableStateOf(false) }
        var confirmationTitle by remember { mutableStateOf("") }
        var confirmationMessage by remember { mutableStateOf<String?>(null) }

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

        LaunchedEffect(state.userEmail) {
            while (state.userEmail.isNotBlank()) {
                if (screen != AppScreen.Login && screen != AppScreen.Welcome) {
                    val exists = FirestoreSync.checkUserExists(state.userEmail)
                    if (!exists) {
                        state.signOut()
                        errorMessage = "Account was deleted from database. Please register again to log in."
                        navigate(AppScreen.Login)
                        break
                    } else {
                        state.refreshRemoteTutors()
                        state.refreshRemoteRequests()
                    }
                }
                delay(3000)
            }
        }

        LaunchedEffect(state.role, state.name, state.userEmail) {
            if (state.role != UserRole.STUDENT || state.name.isBlank() || state.userEmail.isBlank()) {
                return@LaunchedEffect
            }

            var previousStatuses: Map<String, RequestStatus>? = null
            try {
                FirestoreSync.observeStudentRequests(state.name).collect { remoteRequests ->
                    val oldStatuses = previousStatuses
                    if (oldStatuses != null) {
                        val localStatuses = state.requests.associate { it.id to it.status }
                        val changedRequests = remoteRequests.filter { request ->
                            oldStatuses[request.id]?.let { oldStatus ->
                                oldStatus != request.status && localStatuses[request.id] != request.status
                            } == true
                        }
                        if (changedRequests.isNotEmpty()) {
                            confirmationTitle = "Request updates"
                            confirmationMessage = changedRequests.joinToString("\n") { request ->
                                when (request.status) {
                                    RequestStatus.ACCEPTED -> "${request.tutorName} accepted your request."
                                    RequestStatus.DECLINED -> "${request.tutorName} declined your request."
                                    RequestStatus.COMPLETED -> "${request.tutorName} marked your session complete."
                                    RequestStatus.CANCELLED -> "${request.tutorName} cancelled your request or session."
                                    RequestStatus.OPEN -> ""
                                }
                            }
                        }
                    }
                    previousStatuses = remoteRequests.associate { it.id to it.status }
                    state.updateRequestsFromRemote(remoteRequests)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                confirmationTitle = "Request updates unavailable"
                confirmationMessage = error.message ?: "Unable to receive live request updates."
            }
        }

        when (screen) {
            is AppScreen.Login -> LoginScreen(
                errorMessage = errorMessage,
                isLoading = isLoggingIn,
                onGoogleSignInClick = {
                    isLoggingIn = true
                    scope.launch {
                        try {
                            val authLauncher = GoogleAuthLauncher()
                            val result = authLauncher.signIn()
                            result.onSuccess { user ->
                                val email = user.email ?: throw IllegalArgumentException("Email not found from Google account.")
                                AuthValidator.validateStudentEmail(email)
                                val existsInFirestore = FirestoreSync.checkUserExists(email)
                                state.signInWithGoogleEmail(email, user.displayName)
                                isLoggingIn = false
                                if (!existsInFirestore) {
                                    navigate(AppScreen.Welcome)
                                } else if (state.role == null) {
                                    navigate(AppScreen.Welcome)
                                } else {
                                    navigate(homeScreen(state.role))
                                }
                            }.onFailure { e ->
                                isLoggingIn = false
                                errorMessage = e.message ?: "Google Sign-In failed."
                            }
                        } catch (e: Exception) {
                            isLoggingIn = false
                            errorMessage = e.message ?: "Google Sign-In failed."
                        }
                    }
                },
                onContinueAsGuest = {
                    state.start(UserRole.STUDENT, "Guest")
                    navigate(homeScreen(UserRole.STUDENT))
                }
            )

            is AppScreen.Welcome -> WelcomeScreen(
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

            is AppScreen.Tutors -> AppPage(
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
                    navigate(AppScreen.TutorProfile)
                }
            }

            is AppScreen.TutorProfile -> {
                val tutor = selectedTutor
                if (tutor == null) {
                    AppPage(
                        "Find tutors", selectedTab = "Tutors", tabs = listOf("Tutors", "Requests", "Settings"),
                        onTab = { navigate(studentTab(it)) }) {
                        EmptyState("Tutor not found", "Go back and choose a tutor from the list.")
                    }
                } else {
                    AppPage("Tutor profile", back = { navigate(AppScreen.Tutors) }) {
                        TutorProfileScreen(tutor, canRequest = tutor.id != "self" || state.acceptingRequests) {
                            navigate(AppScreen.RequestHelp)
                        }
                    }
                }
            }

            is AppScreen.RequestHelp -> {
                val tutor = selectedTutor
                if (tutor == null) {
                    AppPage("Request help", back = { navigate(AppScreen.Tutors) }) {
                        EmptyState("Tutor not found", "Go back and choose a tutor from the list.")
                    }
                } else {
                    AppPage("Request help", back = { navigate(AppScreen.TutorProfile) }) {
                        RequestHelpScreen(
                            tutor = tutor,
                            errorMessage = errorMessage,
                            onSubmit = { subject, topic, details, date, time ->
                                handleError {
                                    activeRequestId = state.submitRequest(tutor, subject, topic, details, date, time)
                                    navigate(AppScreen.MyRequests)
                                    confirmationTitle = "Request sent"
                                    confirmationMessage = "Your request has been sent to ${tutor.name}."
                                }
                            }
                        )
                    }
                }
            }

            is AppScreen.MyRequests -> AppPage(
                title = "My requests",
                selectedTab = "Requests",
                tabs = listOf("Tutors", "Requests", "Settings"),
                onTab = { tab -> navigate(studentTab(tab)) }
            ) {
                MyRequestsScreen(
                    state = state,
                    onRequest = { request ->
                        activeRequestId = request.id
                        navigate(AppScreen.RequestDetail)
                    },
                    onCancelRequest = { request ->
                        handleError {
                            state.updateRequestStatus(request.id, RequestStatus.CANCELLED)
                            if (state.requests.firstOrNull { it.id == request.id }?.status ==
                                RequestStatus.CANCELLED
                            ) {
                                confirmationTitle = "Cancellation confirmed"
                                confirmationMessage = "Your request to ${request.tutorName} has been cancelled."
                            }
                        }
                    }
                )
            }

            is AppScreen.Settings -> AppPage(
                title = "Settings",
                selectedTab = "Settings",
                tabs = if (state.role == UserRole.TUTOR) listOf("Requests", "Sessions", "Profile", "Settings") else listOf("Tutors", "Requests", "Settings"),
                onTab = { tab -> navigate(if (state.role == UserRole.TUTOR) tutorTab(tab) else studentTab(tab)) }
            ) {
                SettingsScreen(
                    state = state,
                    errorMessage = errorMessage,
                    onNickname = { handleError { state.updateNickname(it) } },
                    onSignOut = {
                        state.signOut()
                        navigate(AppScreen.Login)
                    }
                )
            }

            is AppScreen.HelpRequests -> AppPage(
                title = "Help requests",
                selectedTab = "Requests",
                tabs = listOf("Requests", "Sessions", "Profile", "Settings"),
                onTab = { tab -> navigate(tutorTab(tab)) }
            ) {
                HelpRequestsScreen(state) { request ->
                    activeRequestId = request.id
                    navigate(AppScreen.RequestDetail)
                }
            }

            is AppScreen.RequestDetail -> {
                val request = state.requests.firstOrNull { it.id == activeRequestId }
                val backScreen = if (state.role == UserRole.TUTOR) AppScreen.HelpRequests else AppScreen.MyRequests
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
                                    if (status == RequestStatus.CANCELLED &&
                                        state.requests.firstOrNull { it.id == request.id }?.status ==
                                        RequestStatus.CANCELLED
                                    ) {
                                        confirmationTitle = "Cancellation confirmed"
                                        confirmationMessage = if (state.role == UserRole.TUTOR) {
                                            "The session has been cancelled."
                                        } else {
                                            "Your request has been cancelled."
                                        }
                                    }
                                    if (status == RequestStatus.COMPLETED &&
                                        state.requests.firstOrNull { it.id == request.id }?.status ==
                                        RequestStatus.COMPLETED
                                    ) {
                                        confirmationTitle = "Request completed"
                                        confirmationMessage = "The session has been marked complete."
                                    }
                                    if (status == RequestStatus.ACCEPTED &&
                                        state.requests.firstOrNull { it.id == request.id }?.status ==
                                        RequestStatus.ACCEPTED
                                    ) {
                                        confirmationTitle = "Request accepted"
                                        confirmationMessage = "You accepted this tutoring request."
                                    }
                                    if (status == RequestStatus.DECLINED &&
                                        state.requests.firstOrNull { it.id == request.id }?.status ==
                                        RequestStatus.DECLINED
                                    ) {
                                        confirmationTitle = "Request declined"
                                        confirmationMessage = "You declined this tutoring request."
                                    }
                                    if (state.role == UserRole.TUTOR) navigate(AppScreen.HelpRequests)
                                }
                            }
                        )
                    }
                }
            }

            is AppScreen.Sessions -> AppPage(
                title = "Sessions",
                selectedTab = "Sessions",
                tabs = listOf("Requests", "Sessions", "Profile", "Settings"),
                onTab = { tab -> navigate(tutorTab(tab)) }
            ) {
                SessionsScreen(state) { request ->
                    activeRequestId = request.id
                    navigate(AppScreen.SessionNotes)
                }
            }

            is AppScreen.TutorProfileEdit -> AppPage(
                title = "My tutor profile",
                selectedTab = "Profile",
                tabs = listOf("Requests", "Sessions", "Profile", "Settings"),
                onTab = { tab -> navigate(tutorTab(tab)) }
            ) {
                TutorProfileEditScreen(
                    state = state,
                    errorMessage = errorMessage,
                    onSave = { bio, subjects, availability, mode ->
                        handleError {
                            state.updateTutorProfile(bio, subjects, availability, mode)
                            confirmationTitle = "Profile updated"
                            confirmationMessage = "Your tutor profile changes have been saved."
                        }
                    },
                    onSignOut = {
                        state.signOut()
                        navigate(AppScreen.Login)
                    }
                )
            }

            is AppScreen.SessionNotes -> {
                val request = state.requests.firstOrNull { it.id == activeRequestId }
                AppPage("Session", back = { navigate(AppScreen.Sessions) }) {
                    if (request != null) {
                        SessionNotesScreen(state, request)
                    } else {
                        EmptyState("Session not found", "Choose a session from your list.")
                    }
                }
            }
        }

        confirmationMessage?.let { message ->
            AlertDialog(
                onDismissRequest = { confirmationMessage = null },
                title = { Text(confirmationTitle) },
                text = { Text(message) },
                confirmButton = {
                    TextButton(onClick = { confirmationMessage = null }) {
                        Text("OK")
                    }
                }
            )
        }
    }
}
