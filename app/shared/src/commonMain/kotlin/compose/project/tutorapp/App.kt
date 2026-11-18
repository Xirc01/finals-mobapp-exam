package compose.project.tutorapp

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import compose.project.tutorapp.data.remote.firebase.GoogleAuthLauncher
import compose.project.tutorapp.domain.model.Tutor
import compose.project.tutorapp.domain.model.UserRole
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
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.readBytes
import kotlinx.coroutines.launch

@Composable
fun App() {
    val state = remember { AppContainer.createAppState() }
    val scope = rememberCoroutineScope()
    TutorAppTheme(darkTheme = state.themeDark) {
        var screen by remember {
            mutableStateOf(
                when {
                    state.isAdmin -> AppScreen.ADMIN_REVIEW
                    state.role == UserRole.TUTOR && state.applicationStatus == "REJECTED" -> AppScreen.PROFILE_SETUP
                    state.role == UserRole.TUTOR && state.applicationStatus != "APPROVED" -> AppScreen.TUTOR_APPLICATION
                    state.role != null -> homeScreen(state.role)
                    else -> AppScreen.LOGIN
                }
            )
        }
        var selectedTutor by remember { mutableStateOf<Tutor?>(null) }
        var selectedRole by remember { mutableStateOf<UserRole?>(null) }
        var activeRequestId by remember { mutableStateOf("") }
        var errorMessage by remember { mutableStateOf("") }

        LaunchedEffect(Unit) {
            if (state.userId.isNotBlank() && state.role == null && !state.isAdmin) {
                try {
                    screen = cloudEntryScreen(state.cloudEntry(), state.role)
                } catch (error: Exception) {
                    errorMessage = error.message ?: "Could not load your Firebase account data."
                }
            }
        }

        LaunchedEffect(state.userId, state.role, state.isAdmin) {
            if (state.userId.isNotBlank()) {
                try {
                    if (state.isAdmin) {
                        state.refreshPendingApplications()
                    } else if (state.role != null &&
                        (state.role != UserRole.TUTOR || state.applicationStatus == "APPROVED")
                    ) {
                        state.refreshCloudData()
                    }
                } catch (error: Exception) {
                    errorMessage = error.message ?: "Could not load your Firebase account data."
                }
            }
        }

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

        fun signOut() {
            scope.launch {
                try {
                    state.signOutGoogle()
                    navigate(AppScreen.LOGIN)
                } catch (error: Exception) {
                    errorMessage = error.message ?: "Could not sign out."
                }
            }
        }

        when (screen) {
            AppScreen.LOGIN -> LoginScreen(
                errorMessage = errorMessage,
                onGoogleSignInClick = {
                    scope.launch {
                        try {
                            val authLauncher = GoogleAuthLauncher()
                            val user = authLauncher.signIn().getOrElse { throw it }
                            val email = user.email
                                ?: throw IllegalArgumentException("Email not found from Google account.")
                            state.signInWithGoogleEmail(email, user.uid)
                            val destination = state.cloudEntry()
                            navigate(cloudEntryScreen(destination, state.role))
                        } catch (e: Exception) {
                            errorMessage = e.message ?: "Google Sign-In failed."
                        }
                    }

                },
                onContinueAsGuest = {
                    handleError {
                        val guestNickname = state.name.ifBlank { "Guest Student" }
                        state.start(UserRole.STUDENT, guestNickname)
                        navigate(homeScreen(UserRole.STUDENT))
                    }
                }
            )

            AppScreen.ROLE_SELECTION -> RoleSelectionScreen { role ->
                selectedRole = role
                navigate(AppScreen.PROFILE_SETUP)
            }

            AppScreen.PROFILE_SETUP -> {
                val role = selectedRole ?: state.role
                if (role == null) {
                    navigate(AppScreen.ROLE_SELECTION)
                } else {
                    ProfileSetupScreen(
                        role = role,
                        initialNickname = state.name.ifBlank { state.userEmail.substringBefore("@").replace(".", " ") },
                        errorMessage = errorMessage,
                        onSubmit = { nickname, program, yearLevel, bio, subjects, availability, mode, enrollmentFile, recordFile ->
                            scope.launch {
                                try {
                                    state.completeCloudProfile(
                                        role = role,
                                        nickname = nickname,
                                        program = program,
                                        yearLevel = yearLevel,
                                        bio = bio,
                                        subjects = subjects,
                                        availability = availability,
                                        mode = mode,
                                        enrollmentFileName = enrollmentFile?.name,
                                        enrollmentBytes = enrollmentFile?.readBytes(),
                                        academicRecordFileName = recordFile?.name,
                                        academicRecordBytes = recordFile?.readBytes()
                                    )
                                    if (role == UserRole.TUTOR) {
                                        navigate(AppScreen.TUTOR_APPLICATION)
                                    } else {
                                        state.refreshCloudData()
                                        navigate(homeScreen(role))
                                    }
                                } catch (error: Exception) {
                                    errorMessage = error.message ?: "Could not save your profile."
                                }
                            }
                        }
                    )
                }
            }

            AppScreen.TUTOR_APPLICATION -> TutorApplicationPendingScreen(
                status = state.applicationStatus,
                reviewNote = state.applicationReviewNote,
                onSignOut = ::signOut
            )

            AppScreen.ADMIN_REVIEW -> AdminReviewScreen(
                applications = state.pendingApplications,
                errorMessage = errorMessage,
                onRefresh = {
                    scope.launch {
                        try {
                            state.refreshPendingApplications()
                            errorMessage = ""
                        } catch (error: Exception) {
                            errorMessage = error.message ?: "Could not load tutor applications."
                        }
                    }
                },
                onReview = { uid, approved, note ->
                    scope.launch {
                        try {
                            state.reviewTutorApplication(uid, approved, note)
                            errorMessage = ""
                        } catch (error: Exception) {
                            errorMessage = error.message ?: "Could not review this application."
                        }
                    }
                },
                getFileUrl = state::applicationFileUrl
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
                                if (state.isCloudUser) {
                                    scope.launch {
                                        try {
                                            activeRequestId = state.submitCloudRequest(tutor, subject, topic, details, date, time)
                                            navigate(AppScreen.MY_REQUESTS)
                                        } catch (error: Exception) {
                                            errorMessage = error.message ?: "Could not send your request."
                                        }
                                    }
                                } else {
                                    handleError {
                                        activeRequestId = state.submitRequest(tutor, subject, topic, details, date, time)
                                        navigate(AppScreen.MY_REQUESTS)
                                    }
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
                    onNickname = { nickname ->
                        if (state.isCloudUser) {
                            scope.launch {
                                try {
                                    state.updateNicknameOnline(nickname)
                                    errorMessage = ""
                                } catch (error: Exception) {
                                    errorMessage = error.message ?: "Could not update your name."
                                }
                            }
                        } else {
                            handleError { state.updateNickname(nickname) }
                        }
                    },
                    onSignOut = {
                        signOut()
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
                                if (state.isCloudUser) {
                                    scope.launch {
                                        try {
                                            state.updateCloudRequestStatus(request.id, status, reason)
                                            if (state.role == UserRole.TUTOR) navigate(AppScreen.HELP_REQUESTS)
                                        } catch (error: Exception) {
                                            errorMessage = error.message ?: "Could not update this request."
                                        }
                                    }
                                } else {
                                    handleError {
                                        state.updateRequestStatus(request.id, status, reason)
                                        if (state.role == UserRole.TUTOR) navigate(AppScreen.HELP_REQUESTS)
                                    }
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
                        if (state.isCloudUser) {
                            scope.launch {
                                try {
                                    state.updateTutorProfileOnline(bio, subjects, availability, mode)
                                    errorMessage = ""
                                } catch (error: Exception) {
                                    errorMessage = error.message ?: "Could not save your tutor profile."
                                }
                            }
                        } else {
                            handleError { state.updateTutorProfile(bio, subjects, availability, mode) }
                        }
                    },
                    onSignOut = {
                        signOut()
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

private fun cloudEntryScreen(destination: String, role: UserRole?): AppScreen = when (destination) {
    "ADMIN" -> AppScreen.ADMIN_REVIEW
    "ROLE" -> AppScreen.ROLE_SELECTION
    "PROFILE" -> AppScreen.PROFILE_SETUP
    "PENDING" -> AppScreen.TUTOR_APPLICATION
    else -> homeScreen(role)
}
