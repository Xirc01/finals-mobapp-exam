# Peer Tutor Application - Full Codebase & Function Documentation

**Project Name:** Peer Tutor  
**Architecture:** Clean Architecture + MVI / MVVM  
**Platform Support:** Kotlin Multiplatform (Android & Desktop JVM)  
**UI Framework:** Jetpack Compose Multiplatform & Material 3  
**Security & Database:** Google OAuth 2.0 (`@s.ubaguio.edu`), Firebase Auth, Cloud Firestore  

---

## Folder Hierarchy Overview

```text
app/shared/src/
├── commonMain/kotlin/compose/project/tutorapp/
│   ├── data/
│   │   ├── local/              # Local storage adapters & record encoders
│   │   ├── remote/firebase/    # Firebase Auth, Firestore sync & Google Auth
│   │   └── repository/         # Repository implementations & sample catalog
│   ├── di/                     # Dependency Injection (AppContainer)
│   ├── domain/
│   │   ├── model/              # Pure Kotlin data models & enums
│   │   ├── repository/         # Domain repository interfaces
│   │   ├── usecase/            # Application business use cases
│   │   └── validation/         # Input & institutional security validators
│   ├── presentation/           # State management (AppState)
│   └── ui/
│       ├── components/         # Reusable Compose UI components
│       ├── navigation/         # Page scaffold & tab navigation graph
│       ├── screens/            # Main student & login screens
│       │   └── honor/          # Tutor-specific screens
│       └── theme/              # Material 3 color palette & typography
├── androidMain/kotlin/...      # Android Credential Manager & SharedPreferences
└── jvmMain/kotlin/...          # Desktop Ktor Netty OAuth & Java Preferences
```

---

## 1. Domain Layer (`domain/`)

### 📁 `domain/validation/`

#### 📄 [AuthValidator.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/commonMain/kotlin/compose/project/tutorapp/domain/validation/AuthValidator.kt)
**Role:** Validates institutional student email accounts.

```kotlin
object AuthValidator {
    const val ALLOWED_DOMAIN = "@s.ubaguio.edu"

    fun isValidStudentEmail(email: String?): Boolean {
        if (email.isNullOrBlank()) return false
        val trimmed = email.trim().lowercase()
        return trimmed.contains("@") && 
               trimmed.endsWith(ALLOWED_DOMAIN) && 
               trimmed.indexOf('@') > 0 &&
               trimmed.length > ALLOWED_DOMAIN.length
    }

    fun validateStudentEmail(email: String?) {
        require(isValidStudentEmail(email)) {
            "Access restricted: A valid institutional student email ending in $ALLOWED_DOMAIN is required to log in."
        }
    }
}
```
* **Functions & Roles:**
  * `isValidStudentEmail()`: Returns `true` only if the email is a valid email format ending with `@s.ubaguio.edu`.
  * `validateStudentEmail()`: Throws an exception blocking access if an email does not belong to `@s.ubaguio.edu`.

---

#### 📄 [RequestValidator.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/commonMain/kotlin/compose/project/tutorapp/domain/validation/RequestValidator.kt)
**Role:** Validates help request inputs and tutor profiles.

```kotlin
object RequestValidator {
    fun validateSubmission(
        tutor: Tutor,
        acceptingRequests: Boolean,
        subject: String,
        topic: String,
        details: String
    ) {
        require(tutor.id != "self" || acceptingRequests) { "This tutor is not accepting new requests." }
        require(subject.isNotBlank()) { "Choose a subject." }
        require(topic.isNotBlank()) { "Add a topic for your request." }
        require(topic.length <= 120) { "Keep the topic to 120 characters or fewer." }
        require(details.length <= 300) { "Keep the message to 300 characters or fewer." }
    }
}
```
* **Functions & Roles:**
  * `validateSubmission()`: Ensures required fields are filled out and topic/detail lengths remain within limits.

---

### 📁 `domain/model/`

#### 📄 [TutorRequest.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/commonMain/kotlin/compose/project/tutorapp/domain/model/TutorRequest.kt) & [RequestStatus.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/commonMain/kotlin/compose/project/tutorapp/domain/model/RequestStatus.kt)
**Role:** Defines the tutoring schedule model and status lifecycle.

```kotlin
enum class RequestStatus {
    OPEN, ACCEPTED, DECLINED, COMPLETED, CANCELLED
}

data class TutorRequest(
    val id: String,
    val studentName: String,
    val tutorId: String,
    val tutorName: String,
    val subject: String,
    val topic: String,
    val details: String,
    val preferredTime: String,
    val status: RequestStatus = RequestStatus.OPEN,
    val declineReason: String = ""
)
```

---

### 📁 `domain/usecase/`

#### 📄 [RespondToRequestUseCase.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/commonMain/kotlin/compose/project/tutorapp/domain/usecase/RespondToRequestUseCase.kt)
**Role:** Manages accepting/declining requests and preventing time conflicts.

```kotlin
class RespondToRequestUseCase(private val repository: RequestRepository) {
    operator fun invoke(requestId: String, status: RequestStatus, declineReason: String = "") {
        val requests = repository.getRequests()
        val target = requests.firstOrNull { it.id == requestId } ?: return
        if (status == RequestStatus.ACCEPTED) {
            require(!hasTimeConflict(target)) {
                "Time conflict: You already have an accepted session at ${target.preferredTime}."
            }
        }
        val updated = requests.map { request ->
            if (request.id == requestId) request.copy(status = status, declineReason = declineReason) else request
        }
        repository.saveRequests(updated)
    }

    fun hasTimeConflict(target: TutorRequest): Boolean {
        return repository.getRequests().any {
            it.id != target.id && it.status == RequestStatus.ACCEPTED && it.preferredTime == target.preferredTime
        }
    }
}
```
* **Functions & Roles:**
  * `invoke()`: Updates request status in the database.
  * `hasTimeConflict()`: Checks if an accepted session already exists at the requested date and time.

---

## 2. Data Layer (`data/`)

### 📁 `data/remote/firebase/`

#### 📄 [FirestoreSync.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/commonMain/kotlin/compose/project/tutorapp/data/remote/firebase/FirestoreSync.kt)
**Role:** Multiplatform contract for syncing user accounts and schedules to Cloud Firestore.

```kotlin
expect object FirestoreSync {
    fun syncUser(email: String, name: String, role: String?)
    fun syncRequest(request: TutorRequest)
    fun observeStudentRequests(studentName: String): Flow<List<TutorRequest>>
}
```

#### 📄 [FirestoreSync.jvm.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/jvmMain/kotlin/compose/project/tutorapp/data/remote/firebase/FirestoreSync.jvm.kt) (Desktop) & [FirestoreSync.android.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/androidMain/kotlin/compose/project/tutorapp/data/remote/firebase/FirestoreSync.android.kt) (Android)
**Role:** Pushes user accounts and schedules directly to Firebase Cloud Firestore.

```kotlin
actual object FirestoreSync {
    private const val PROJECT_ID = "project-peer-tutor"
    private const val API_KEY = "AIzaSyBriQ0lTfYNncJtKoFeElBaelzhXiM9ubk"
    private const val BASE_URL = "https://firestore.googleapis.com/v1/projects/$PROJECT_ID/databases/(default)/documents"

    actual fun syncUser(email: String, name: String, role: String?) {
        if (email.isBlank()) return
        CoroutineScope(Dispatchers.IO).launch {
            val docId = email.trim().lowercase().replace(".", "_")
            val url = URL("$BASE_URL/users?documentId=$docId&key=$API_KEY")
            val jsonBody = """
                {
                  "fields": {
                    "email": { "stringValue": "$email" },
                    "displayName": { "stringValue": "$name" },
                    "role": { "stringValue": "${role ?: "STUDENT"}" }
                  }
                }
            """.trimIndent()
            sendHttpRequest(url, jsonBody)
        }
    }
}
```
* **Functions & Roles:**
  * `syncUser()`: Serializes user accounts and writes them to the `users` collection in Cloud Firestore.
  * `syncRequest()`: Serializes tutoring schedules and writes them to the `requests` collection in Cloud Firestore.

---

### 📁 `data/remote/firebase/` (OAuth Launchers)

#### 📄 [DesktopGoogleAuth.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/jvmMain/kotlin/compose/project/tutorapp/data/remote/firebase/DesktopGoogleAuth.kt)
**Role:** Runs Desktop Netty HTTP server on port `8080` for browser Google OAuth.

```kotlin
class DesktopGoogleAuth {
    suspend fun signInWithBrowser(): Result<AuthUser> = withContext(Dispatchers.IO) {
        // Launches system browser to accounts.google.com, receives OAuth callback on http://localhost:8080/,
        // queries Google UserInfo API, and returns real Google user name and email.
    }
}
```

#### 📄 [GoogleAuthLauncher.android.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/androidMain/kotlin/compose/project/tutorapp/data/remote/firebase/GoogleAuthLauncher.android.kt)
**Role:** Android Jetpack Credential Manager launcher.

```kotlin
actual class GoogleAuthLauncher {
    actual suspend fun signIn(): Result<AuthUser> {
        val context = getAppContext()
        val resourceId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        val webClientId = if (resourceId != 0) context.getString(resourceId) else ""
        return AndroidGoogleAuth(context).signInWithGoogle(webClientId)
    }
}
```

---

## 3. Presentation Layer (`presentation/`)

### 📄 [AppState.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/commonMain/kotlin/compose/project/tutorapp/presentation/AppState.kt)

**Role:** Central state manager for reactive UI updates and user session persistence.

```kotlin
class AppState(
    private val storage: AppStorage,
    private val tutorRepository: TutorRepository,
    private val requestRepository: RequestRepository
) {
    var role by mutableStateOf(storage.get(KEY_ROLE)?.let { runCatching { UserRole.valueOf(it) }.getOrNull() })
    var name by mutableStateOf(storage.get(KEY_NAME).orEmpty())
    var userEmail by mutableStateOf(storage.get(KEY_EMAIL).orEmpty())

    fun signInWithGoogleEmail(email: String, displayName: String? = null) {
        AuthValidator.validateStudentEmail(email)
        val cleanedEmail = email.trim().lowercase()
        this.userEmail = cleanedEmail
        storage.put(KEY_EMAIL, cleanedEmail)

        val handle = cleanedEmail.substringBefore("@").replace(".", " ").trim()
        val formattedHandle = if (handle.all { it.isDigit() }) "Student $handle" else handle.split(" ").joinToString(" ") { it.capitalize() }
        val googleName = displayName?.trim()?.ifBlank { null } ?: formattedHandle
        this.name = googleName
        storage.put(KEY_NAME, googleName)

        val savedRole = storage.get("user.role.$cleanedEmail")?.let { runCatching { UserRole.valueOf(it) }.getOrNull() }
        if (savedRole != null) {
            this.role = savedRole
            storage.put(KEY_ROLE, savedRole.name)
        }
        FirestoreSync.syncUser(cleanedEmail, googleName, this.role?.name)
    }

    fun selectRole(role: UserRole) {
        this.role = role
        storage.put(KEY_ROLE, role.name)
        if (this.userEmail.isNotBlank()) {
            storage.put("user.role.${this.userEmail}", role.name)
            FirestoreSync.syncUser(this.userEmail, this.name, role.name)
        }
    }
}
```
* **Functions & Roles:**
  * `signInWithGoogleEmail()`: Validates student email, extracts Google name dynamically, auto-restores saved user role if previously selected.
  * `selectRole()`: Saves role to persistent storage and Firestore database.

---

## 4. UI & Screen Layer (`ui/`)

### 📁 `ui/screens/`

#### 📄 [LoginScreen.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/commonMain/kotlin/compose/project/tutorapp/ui/screens/LoginScreen.kt)
**Role:** Entry login screen.

```kotlin
@Composable
fun LoginScreen(
    errorMessage: String = "",
    onGoogleSignInClick: () -> Unit = {},
    onContinueAsGuest: (UserRole) -> Unit = {}
) {
    // Displays PEER TUTOR brand badge, "Continue with Google" button, and guest entry options.
}
```

---

#### 📄 [WelcomeScreen.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/commonMain/kotlin/compose/project/tutorapp/ui/screens/WelcomeScreen.kt)
**Role:** Mandatory role selection screen right after Google Sign-In.

```kotlin
@Composable
fun WelcomeScreen(
    googleName: String,
    googleEmail: String,
    errorMessage: String,
    onSelectRole: (UserRole) -> Unit
) {
    // Greets student with their Google Name & Email and displays mandatory buttons:
    // 1. "I'm looking for a tutor" (Student)
    // 2. "I'm a peer tutor" (Tutor)
}
```

---

#### 📄 [TutorProfileEditScreen.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/commonMain/kotlin/compose/project/tutorapp/ui/screens/honor/TutorProfileEditScreen.kt)
**Role:** Tutor profile editor with interactive Day & Time picker.

```kotlin
@Composable
fun TutorProfileEditScreen(...) {
    // Interactive Day Chips (Mon - Sun)
    // Start & End Time Fields (9:00 AM - 5:00 PM)
    // Quick Preset Chips (Morning, Afternoon, Evening, Full Day)
    // Real-Time Schedule Preview Card
}
```
* **Functions & Roles:** Allows peer tutors to select available days and hours interactively with a live preview card before saving.

---

### 📁 `ui/navigation/`

#### 📄 [AppNavigation.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/commonMain/kotlin/compose/project/tutorapp/ui/navigation/AppNavigation.kt)
**Role:** Bottom navigation bar routing graph.

```kotlin
fun studentTab(tab: String): AppScreen = when (tab) {
    "Requests" -> AppScreen.MY_REQUESTS
    "Settings" -> AppScreen.SETTINGS
    else -> AppScreen.TUTORS
}

fun tutorTab(tab: String): AppScreen = when (tab) {
    "Sessions" -> AppScreen.SESSIONS
    "Profile" -> AppScreen.TUTOR_PROFILE_EDIT
    "Settings" -> AppScreen.SETTINGS
    else -> AppScreen.HELP_REQUESTS
}
```
* **Functions & Roles:** Maps tab clicks for both Students (`Tutors`, `Requests`, `Settings`) and Tutors (`Requests`, `Sessions`, `Profile`, `Settings`) to their respective screen destinations.

---

## 5. Root Application Entry (`App.kt`)

### 📄 [App.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/commonMain/kotlin/compose/project/tutorapp/App.kt)

**Role:** Root application composable that handles routing, coroutines, and theme state.

```kotlin
@Composable
fun App() {
    val state = remember { AppContainer.createAppState() }
    val scope = rememberCoroutineScope()
    TutorAppTheme(darkTheme = state.themeDark) {
        var screen by remember { mutableStateOf(if (state.role == null) AppScreen.LOGIN else homeScreen(state.role)) }

        when (screen) {
            AppScreen.LOGIN -> LoginScreen(
                onGoogleSignInClick = {
                    scope.launch {
                        val authLauncher = GoogleAuthLauncher()
                        val result = authLauncher.signIn()
                        result.onSuccess { user ->
                            val email = user.email ?: return@onSuccess
                            AuthValidator.validateStudentEmail(email)
                            state.signInWithGoogleEmail(email, user.displayName)
                            if (state.role == null) {
                                navigate(AppScreen.WELCOME)
                            } else {
                                navigate(homeScreen(state.role))
                            }
                        }
                    }
                }
            )
            // ... Handles WELCOME, TUTORS, MY_REQUESTS, HELP_REQUESTS, SESSIONS, TUTOR_PROFILE_EDIT, SETTINGS
        }
    }
}
```
* **Functions & Roles:** Connects UI user interactions with Google Authentication, validates student email domains, and navigates between screens based on user session state.
