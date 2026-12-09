package compose.project.tutorapp

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Job
import compose.project.tutorapp.data.remote.firebase.FirestoreSync
import compose.project.tutorapp.data.remote.firebase.GoogleAuthLauncher
import compose.project.tutorapp.domain.model.RequestStatus
import compose.project.tutorapp.domain.model.Tutor
import compose.project.tutorapp.domain.model.UserRole
import compose.project.tutorapp.domain.validation.AuthValidator
import compose.project.tutorapp.domain.validation.RequestValidator
import compose.project.tutorapp.di.AppContainer
import compose.project.tutorapp.ui.components.EmptyState
import compose.project.tutorapp.ui.navigation.AppPage
import compose.project.tutorapp.ui.navigation.AppScreen
import compose.project.tutorapp.ui.navigation.SystemBackHandler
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
        val backStack = remember { mutableStateListOf<AppScreen>() }
        var selectedTutor by remember { mutableStateOf<Tutor?>(null) }
        var activeRequestId by remember { mutableStateOf("") }
        var tutorRequestFilter by remember { mutableStateOf("New") }
        var errorMessage by remember { mutableStateOf("") }
        var isLoggingIn by remember { mutableStateOf(false) }
        var isRefreshing by remember { mutableStateOf(false) }
        var loginJob by remember { mutableStateOf<Job?>(null) }
        var loginAttemptId by remember { mutableStateOf(0) }
        var confirmationTitle by remember { mutableStateOf("") }
        var confirmationMessage by remember { mutableStateOf<String?>(null) }

        val handleManualRefresh: () -> Unit = {
            scope.launch {
                isRefreshing = true
                try {
                    state.refreshRemoteTutors()
                    state.refreshRemoteRequests()
                } catch (_: Exception) {
                } finally {
                    isRefreshing = false
                }
            }
        }

        fun navigate(next: AppScreen, addToBackStack: Boolean = true) {
            if (next != screen && addToBackStack) {
                backStack.add(screen)
            }
            errorMessage = ""
            screen = next
        }

        fun navigateBack() {
            errorMessage = ""
            when {
                screen == AppScreen.Login && isLoggingIn -> {
                    loginAttemptId++
                    loginJob?.cancel()
                    loginJob = null
                    isLoggingIn = false
                }
                backStack.isNotEmpty() -> screen = backStack.removeAt(backStack.lastIndex)
                screen == AppScreen.Welcome -> screen = AppScreen.Login
                screen != AppScreen.Login -> screen = homeScreen(state.role)
            }
        }

        fun navigateBackTo(target: AppScreen) {
            val targetIndex = backStack.indexOfLast { it == target }
            if (targetIndex >= 0) {
                while (backStack.lastIndex >= targetIndex) {
                    backStack.removeAt(backStack.lastIndex)
                }
            } else {
                backStack.clear()
            }
            errorMessage = ""
            screen = target
        }

        SystemBackHandler(onBack = ::navigateBack)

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
                        backStack.clear()
                        errorMessage = "Account was deleted from database. Please register again to log in."
                        navigate(AppScreen.Login, addToBackStack = false)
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
            if (state.role != UserRole.STUDENT) return@LaunchedEffect
            var previousStatuses = state.myRequests().associate { it.id to it.status }
            while (state.role == UserRole.STUDENT) {
                delay(2000)
                val currentMyRequests = state.myRequests()
                val currentStatuses = currentMyRequests.associate { it.id to it.status }
                
                val newlyAccepted = currentMyRequests.filter { req ->
                    req.status == RequestStatus.ACCEPTED && previousStatuses[req.id] == RequestStatus.OPEN
                }
                val newlyDeclined = currentMyRequests.filter { req ->
                    req.status == RequestStatus.DECLINED && previousStatuses[req.id] == RequestStatus.OPEN
                }
                val newlyCompleted = currentMyRequests.filter { req ->
                    req.status == RequestStatus.COMPLETED && previousStatuses[req.id] == RequestStatus.ACCEPTED
                }
                
                if (newlyAccepted.isNotEmpty()) {
                    confirmationTitle = "Request Accepted!"
                    confirmationMessage = newlyAccepted.joinToString("\n") { 
                        "Great news! ${it.tutorName} has accepted your tutoring request for ${it.subject} (${it.preferredTime})." 
                    }
                } else if (newlyDeclined.isNotEmpty()) {
                    confirmationTitle = "Request Declined"
                    confirmationMessage = newlyDeclined.joinToString("\n") { 
                        "${it.tutorName} declined your tutoring request for ${it.subject}." 
                    }
                } else if (newlyCompleted.isNotEmpty()) {
                    confirmationTitle = "Session Completed"
                    confirmationMessage = newlyCompleted.joinToString("\n") { 
                        "${it.tutorName} marked your session for ${it.subject} as completed." 
                    }
                }
                
                previousStatuses = currentStatuses
            }
        }

        when (screen) {
            is AppScreen.Login -> LoginScreen(
                errorMessage = errorMessage,
                isLoading = isLoggingIn,
                onGoogleSignInClick = {
                    loginJob?.cancel()
                    val attemptId = ++loginAttemptId
                    isLoggingIn = true
                    loginJob = scope.launch {
                        try {
                            val authLauncher = GoogleAuthLauncher()
                            val result = authLauncher.signIn()
                            if (attemptId != loginAttemptId) return@launch
                            val user = result.getOrThrow()
                            val email = user.email
                                ?: throw IllegalArgumentException("Email not found from Google account.")
                            AuthValidator.validateStudentEmail(email)
                            val existsInFirestore = FirestoreSync.checkUserExists(email)
                            if (attemptId != loginAttemptId) return@launch
                            state.signInWithGoogleEmail(email, user.displayName, user.uid)
                            if (!existsInFirestore || state.role == null) {
                                navigate(AppScreen.Welcome)
                            } else {
                                backStack.clear()
                                navigate(homeScreen(state.role), addToBackStack = false)
                            }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            if (attemptId == loginAttemptId) {
                                errorMessage = e.message ?: "Google Sign-In failed."
                            }
                        } finally {
                            if (attemptId == loginAttemptId) {
                                isLoggingIn = false
                                loginJob = null
                            }
                        }
                    }
                },
                onCancelGoogleSignIn = {
                    loginAttemptId++
                    loginJob?.cancel()
                    loginJob = null
                    isLoggingIn = false
                },
                onExitApp = {
                    FirestoreSync.exitApp()
                }
            )

            is AppScreen.Welcome -> WelcomeScreen(
                googleName = state.name,
                googleEmail = state.userEmail,
                errorMessage = errorMessage,
                onSelectRole = { role ->
                    handleError {
                        if (role == UserRole.TUTOR) {
                            navigate(AppScreen.TutorQualification)
                        } else {
                            state.selectRole(role)
                            backStack.clear()
                            navigate(homeScreen(role), addToBackStack = false)
                        }
                    }
                }
            )

            is AppScreen.TutorQualification -> AppPage(
                title = "Tutor qualification",
                back = { navigateBackTo(AppScreen.Welcome) }
            ) {
                TutorQualificationScreen(
                    state = state,
                    errorMessage = errorMessage,
                    onPassed = {
                        backStack.clear()
                        navigate(homeScreen(UserRole.TUTOR), addToBackStack = false)
                    },
                    onFailed = { reason ->
                        errorMessage = reason
                    }
                )
            }

            is AppScreen.Tutors -> AppPage(
                title = "Find tutors",
                selectedTab = "Tutors",
                tabs = listOf("Tutors", "Requests", "Sessions", "Settings"),
                isRefreshing = isRefreshing,
                isOffline = state.isOffline,
                onRefresh = handleManualRefresh,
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
                val tutor = selectedTutor?.let { state.tutor(it.id) ?: it }
                if (tutor == null) {
                    AppPage(
                        "Find tutors", selectedTab = "Tutors", tabs = listOf("Tutors", "Requests", "Sessions", "Settings"),
                        isRefreshing = isRefreshing, isOffline = state.isOffline, onRefresh = handleManualRefresh,
                        onTab = { navigate(studentTab(it)) }) {
                        EmptyState("Tutor not found", "Go back and choose a tutor from the list.")
                    }
                } else {
                    val canRequest = RequestValidator.isTutorAcceptingRequests(tutor)
                    val hasPending = state.hasPendingRequestWithTutor(tutor)
                    AppPage("Tutor profile", back = { navigateBackTo(AppScreen.Tutors) }) {
                        TutorProfileScreen(tutor, canRequest = canRequest, hasPending = hasPending) {
                            navigate(AppScreen.RequestHelp)
                        }
                    }
                }
            }

            is AppScreen.RequestHelp -> {
                val tutor = selectedTutor?.let { state.tutor(it.id) ?: it }
                if (tutor == null) {
                    AppPage("Request help", back = { navigate(AppScreen.Tutors) }) {
                        EmptyState("Tutor not found", "Go back and choose a tutor from the list.")
                    }
                } else {
                    val canRequest = RequestValidator.isTutorAcceptingRequests(tutor)
                    AppPage("Request help", back = { navigate(AppScreen.TutorProfile) }) {
                        RequestHelpScreen(
                            tutor = tutor,
                            canRequest = canRequest,
                            errorMessage = errorMessage,
                            onSubmit = { subject, topic, details, date, time ->
                                scope.launch {
                                    if (!state.refreshRemoteTutors()) {
                                        errorMessage = "Couldn't verify this tutor's current availability. Check your connection and try again."
                                        return@launch
                                    }
                                    handleError {
                                        // Recheck the shared tutor profile immediately before saving;
                                        // the profile shown on this screen may be stale.
                                        val currentTutor = state.tutors.firstOrNull {
                                            it.id.equals(tutor.id, ignoreCase = true)
                                        } ?: throw IllegalArgumentException(
                                            "Couldn't verify this tutor's current availability. Please try again later."
                                        )
                                        activeRequestId = state.submitRequest(
                                            currentTutor, subject, topic, details, date, time
                                        )
                                        navigate(AppScreen.MyRequests)
                                        confirmationTitle = "Request sent"
                                        confirmationMessage = "Your request has been sent to ${currentTutor.name}."
                                    }
                                }
                            }
                        )
                    }
                }
            }

            is AppScreen.MyRequests -> AppPage(
                title = "My requests",
                selectedTab = "Requests",
                tabs = listOf("Tutors", "Requests", "Sessions", "Settings"),
                isRefreshing = isRefreshing,
                isOffline = state.isOffline,
                onRefresh = handleManualRefresh,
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
                tabs = if (state.role == UserRole.TUTOR) listOf("Requests", "Sessions", "Profile", "Settings") else listOf("Tutors", "Requests", "Sessions", "Settings"),
                isRefreshing = isRefreshing,
                isOffline = state.isOffline,
                onRefresh = handleManualRefresh,
                onTab = { tab -> navigate(if (state.role == UserRole.TUTOR) tutorTab(tab) else studentTab(tab)) }
            ) {
                SettingsScreen(
                    state = state,
                    errorMessage = errorMessage,
                    onNickname = {
                        handleError {
                            state.updateNickname(it)
                            confirmationTitle = "Nickname saved"
                            confirmationMessage = "Your display nickname has been saved."
                        }
                    },
                    onSignOut = {
                        state.signOut()
                        backStack.clear()
                        navigate(AppScreen.Login, addToBackStack = false)
                    }
                )
            }

            is AppScreen.HelpRequests -> AppPage(
                title = "Help requests",
                selectedTab = "Requests",
                tabs = listOf("Requests", "Sessions", "Profile", "Settings"),
                isRefreshing = isRefreshing,
                isOffline = state.isOffline,
                onRefresh = handleManualRefresh,
                onTab = { tab -> navigate(tutorTab(tab)) }
            ) {
                HelpRequestsScreen(
                    state = state,
                    filter = tutorRequestFilter,
                    onFilterChange = { tutorRequestFilter = it },
                    onRequest = { request ->
                        activeRequestId = request.id
                        navigate(AppScreen.RequestDetail)
                    }
                )
            }

            is AppScreen.RequestDetail -> {
                val request = state.requests.firstOrNull { it.id == activeRequestId }
                val backScreen = if (state.role == UserRole.TUTOR) AppScreen.HelpRequests else AppScreen.MyRequests
                if (request == null) {
                    AppPage("Request", back = { navigateBackTo(backScreen) }) {
                        EmptyState("Request not found", "It may have been removed.")
                    }
                } else {
                    AppPage("Request", back = { navigateBackTo(backScreen) }) {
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
                                    if (state.role == UserRole.TUTOR) {
                                        tutorRequestFilter = when (status) {
                                            RequestStatus.ACCEPTED -> "Accepted"
                                            RequestStatus.COMPLETED,
                                            RequestStatus.DECLINED -> "Past"
                                            else -> tutorRequestFilter
                                        }
                                        navigateBackTo(AppScreen.HelpRequests)
                                    }
                                }
                            }
                        )
                    }
                }
            }

            is AppScreen.Sessions -> AppPage(
                title = "Sessions",
                selectedTab = "Sessions",
                tabs = if (state.role == UserRole.TUTOR) listOf("Requests", "Sessions", "Profile", "Settings") else listOf("Tutors", "Requests", "Sessions", "Settings"),
                isRefreshing = isRefreshing,
                isOffline = state.isOffline,
                onRefresh = handleManualRefresh,
                onTab = { tab -> navigate(if (state.role == UserRole.TUTOR) tutorTab(tab) else studentTab(tab)) }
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
                isRefreshing = isRefreshing,
                isOffline = state.isOffline,
                onRefresh = handleManualRefresh,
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
                    }
                )
            }

            is AppScreen.SessionNotes -> {
                val request = state.requests.firstOrNull { it.id == activeRequestId }
                AppPage("Session", back = { navigateBackTo(AppScreen.Sessions) }) {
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
