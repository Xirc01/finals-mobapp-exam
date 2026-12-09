# Peer Tutor - System Cheatsheet & Code Map

**Framework:** Kotlin Multiplatform (Android & Desktop JVM)  
**Database:** Firebase Cloud Firestore (`project-peer-tutor-37d06`)  
**Security:** Google OAuth 2.0 (`@s.ubaguio.edu` domain restriction)

---

## 1. 🗺️ System Architecture Map

```text
[UI Layer (Compose M3)] ──► [AppState (Reactive State)] ──► [Use Cases / Business Logic]
                                     │                                  │
                                     ▼                                  ▼
                         [AppStorage (Local Disk)]        [FirestoreSync (Cloud REST)]
                         • Android: SharedPreferences     • users Collection
                         • Desktop: Java Preferences      • tutors Collection
                                                          • requests Collection
```

---

## 2. 🧩 Code Map & Functions (Modules 6–9)

### 📘 Module 06: KMP & Clean Architecture Basics

| File Path | Responsible Code / Function | What It Does |
| :--- | :--- | :--- |
| **[TutorRequest.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/commonMain/kotlin/compose/project/tutorapp/domain/model/TutorRequest.kt)** | `data class TutorRequest(...)` | Data model for help bookings, statuses, and receipt `transactionId`. |
| **[Tutor.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/commonMain/kotlin/compose/project/tutorapp/domain/model/Tutor.kt)** | `data class Tutor(...)` | Data model for peer tutor profiles (`subjects`, `availability`, `mode`, `acceptingRequests`). |
| **[SubmitRequestUseCase.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/commonMain/kotlin/compose/project/tutorapp/domain/usecase/SubmitRequestUseCase.kt)** | `invoke(...)` | Validates booking rules and creates new help requests. |
| **[RespondToRequestUseCase.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/commonMain/kotlin/compose/project/tutorapp/domain/usecase/RespondToRequestUseCase.kt)** | `hasTimeConflict(...)` | Enforces schedule time conflict checks when accepting sessions. |
| **[AppContainer.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/commonMain/kotlin/compose/project/tutorapp/di/AppContainer.kt)** | `createAppState()` | Dependency Injection container instantiating repository singletons. |

---

### 📘 Module 07: Advanced KMP Concepts & State Management

| File Path | Responsible Code / Function | What It Does |
| :--- | :--- | :--- |
| **[AppStorage.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/commonMain/kotlin/compose/project/tutorapp/data/local/AppStorage.kt)** | `expect object AppStorage` | Declares KMP platform-native local storage contract. |
| **[LocalStorage.android.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/androidMain/kotlin/compose/project/tutorapp/data/local/LocalStorage.android.kt)** | `actual object LocalStorage` | Implements `AppStorage` on Android using native `SharedPreferences`. |
| **[LocalStorage.jvm.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/jvmMain/kotlin/compose/project/tutorapp/data/local/LocalStorage.jvm.kt)** | `actual object LocalStorage` | Implements `AppStorage` on Desktop using Java `Preferences` API. |
| **[AppState.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/commonMain/kotlin/compose/project/tutorapp/presentation/AppState.kt)** | `mutableStateOf(...)` | Central state holder managing `role`, `name`, `userEmail`, `tutors`, `requests`, `isOffline`. |

---

### 📘 Module 08: UI Integration & Navigation Graph

| File Path | Responsible Code / Function | What It Does |
| :--- | :--- | :--- |
| **[Destination.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/commonMain/kotlin/compose/project/tutorapp/ui/navigation/Destination.kt)** | `sealed interface AppScreen` | Type-safe route definitions (`Login`, `Tutors`, `MyRequests`, `Settings`, etc.). |
| **[AppNavigation.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/commonMain/kotlin/compose/project/tutorapp/ui/navigation/AppNavigation.kt)** | `AppPage(...)` | Scaffold wrapper with top bar refresh `↻`, offline banner, and navigation tabs. |
| **[AppComponents.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/commonMain/kotlin/compose/project/tutorapp/ui/components/AppComponents.kt)** | `AppField(...)`, `RequestCard(...)` | Material 3 component library (`AppField` with clear button `✕`, `Receipt ID` badge). |
| **[App.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/commonMain/kotlin/compose/project/tutorapp/App.kt)** | `when (screen) { ... }` | Main app UI router & 3-second real-time Cloud Firestore poll loop. |
| **[TutorQualificationScreen.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/commonMain/kotlin/compose/project/tutorapp/ui/screens/honor/TutorQualificationScreen.kt)** | `TutorQualificationScreen(...)` | Mandatory 4-question Yes/No tutor eligibility screening form. |

---

### 📘 Module 09: Networking, Security & Data Persistence

| File Path | Responsible Code / Function | What It Does |
| :--- | :--- | :--- |
| **[AuthValidator.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/commonMain/kotlin/compose/project/tutorapp/domain/validation/AuthValidator.kt)** | `validateStudentEmail(...)` | Domain security check restricting logins exclusively to `@s.ubaguio.edu`. |
| **[RecordCodec.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/commonMain/kotlin/compose/project/tutorapp/data/local/RecordCodec.kt)** | `encode()`, `decode()` | Delimiter-separated record serializer for local disk caching. |
| **[FirestoreSync.jvm.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/jvmMain/kotlin/compose/project/tutorapp/data/remote/firebase/FirestoreSync.jvm.kt)** | `syncUser()`, `syncTutorProfile()`, `syncRequest()` | Cloud Firestore REST API HTTP client (`GET`, `POST`, `PATCH`). |
| **[AppState.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/commonMain/kotlin/compose/project/tutorapp/presentation/AppState.kt#L210)** | `generatedTxnId` | Auto-generates unique 8-character hex transaction receipt ID on completion (`TXN-8F32A91C`). |

---

## 3. 🎯 Quick Defense Cheat Reference

* **Local Data Persistence**: Implemented via KMP `expect`/`actual` `AppStorage` using Android `SharedPreferences` and Desktop Java `Preferences` API.
* **Auto Session Restoration**: `AppState` reads `KEY_ROLE` and `KEY_EMAIL` on launch. If saved, `App.kt` bypasses the login screen and opens directly to the home dashboard.
* **Offline Mode Resilience**: When internet is disconnected, `checkUserExists` catches the network exception, sets `isOffline = true`, displays top banner, and reads cached disk storage without logging out the user.
* **Cloud Database Sync**: Real-time HTTP REST sync with Firebase Cloud Firestore (`project-peer-tutor-37d06`).
