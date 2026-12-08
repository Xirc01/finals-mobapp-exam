# DataFlowDoc - Peer Tutor Complete Data Flow, Firebase Architecture & Function Reference

**Project Name:** Peer Tutor  
**Framework:** Kotlin Multiplatform (Android & Desktop JVM)  
**Document Purpose:** Complete architectural guide detailing every function, separated data flows for Student and Tutor, file paths, and Firebase Cloud Firestore database mechanics.

---

## 1. Firebase Connection & Data Architecture

### A. Cloud Firestore REST Connection
The application communicates with **Firebase Cloud Firestore** using a Kotlin Multiplatform `expect` / `actual` HTTP REST architecture. No bulky SDK dependencies are needed on Desktop; network calls execute directly via standard HTTP connection dispatchers (`Dispatchers.IO`).

* **Project Database ID:** `project-peer-tutor-37d06`
* **Base REST Endpoint:**  
  `https://firestore.googleapis.com/v1/projects/project-peer-tutor-37d06/databases/(default)/documents`
* **HTTP Methods Used:**
  * `GET`: Fetching live accounts, tutors, and booking requests.
  * `POST`: Submitting new requests and records.
  * `PATCH`: Upserting and updating user profiles, booking statuses, and transaction receipts.

---

### B. The 3 Cloud Firestore Collections

#### 1. 📂 `users` Collection (Account Identity & Roles)
* **Path:** `.../documents/users/{email_id}`
* **Fields:** `email`, `displayName`, `role` (`STUDENT` or `TUTOR`).
* **Purpose:** Stores registered account credentials and roles. Used for account existence checks (`checkUserExists`) and domain security validation.

#### 2. 📂 `tutors` Collection (Peer Tutor Teaching Profiles)
* **Path:** `.../documents/tutors/{tutor_id}`
* **Fields:** `id`, `email`, `name`, `bio`, `subjects`, `availability`, `mode`, `acceptingRequests` (`booleanValue`).
* **Purpose:** Stores teaching profiles configured by peer tutors. Serves the student catalog in **Find tutors**.

#### 3. 📂 `requests` Collection (Help Bookings & Receipts)
* **Path:** `.../documents/requests/{request_id}`
* **Fields:** `id`, `studentName`, `tutorId`, `tutorName`, `subject`, `topic`, `details`, `preferredTime`, `status` (`OPEN`, `ACCEPTED`, `DECLINED`, `COMPLETED`, `CANCELLED`), `transactionId` (`TXN-8F32A91C`).
* **Purpose:** Stores all tutoring bookings, session statuses, and completion receipt IDs.

---

### C. Where and How Data is Saved

Data uses a **Hybrid Dual-Layer Persistence System**:
1. **Local Disk Storage**: Saved immediately to local device disk storage:
   * **Android:** `SharedPreferences` via **[LocalStorage.android.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/androidMain/kotlin/compose/project/tutorapp/data/local/LocalStorage.android.kt)**.
   * **Desktop JVM:** Java `Preferences` API via **[LocalStorage.jvm.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/jvmMain/kotlin/compose/project/tutorapp/data/remote/firebase/FirestoreSync.jvm.kt)**.
   * **Record Encoding:** Delimiter serialization via **[RecordCodec.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/commonMain/kotlin/compose/project/tutorapp/data/local/RecordCodec.kt)**.
2. **Cloud Database Sync**: Pushed asynchronously to Firebase Cloud Firestore via **[FirestoreSync.jvm.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/jvmMain/kotlin/compose/project/tutorapp/data/remote/firebase/FirestoreSync.jvm.kt)** and **[FirestoreSync.android.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/androidMain/kotlin/compose/project/tutorapp/data/remote/firebase/FirestoreSync.android.kt)**.

---

## 2. Shared Entry & Authentication Flow

```text
[Launch App] ──► [LoginScreen] ──► [Google OAuth 2.0] ──► [AuthValidator @s.ubaguio.edu Check] ──► [WelcomeScreen Role Selection]
```

### Function 2.1: Google OAuth 2.0 Sign-In & Domain Validation
* **File Destinations:**
  * **[GoogleAuthLauncher.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/commonMain/kotlin/compose/project/tutorapp/data/remote/firebase/GoogleAuthLauncher.kt)** (`commonMain`)
  * **[AndroidGoogleAuth.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/androidMain/kotlin/compose/project/tutorapp/data/remote/firebase/AndroidGoogleAuth.kt)** (`androidMain`)
  * **[DesktopGoogleAuth.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/jvmMain/kotlin/compose/project/tutorapp/data/remote/firebase/DesktopGoogleAuth.kt)** (`jvmMain`)
  * **[AuthValidator.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/commonMain/kotlin/compose/project/tutorapp/domain/validation/AuthValidator.kt)** (`commonMain/domain/validation/`)
* **Code Responsibility:**
  1. On Android, launches native Credential Manager (`GetGoogleIdOption`). If unavailable, falls back to `FirebaseAuth.startActivityForSignInWithProvider`.
  2. On Desktop, launches an embedded Ktor Netty OAuth redirect server on `localhost:8080`.
  3. **Domain Security Check (`AuthValidator.validateStudentEmail`)**: Ensures the account ends in `@s.ubaguio.edu`. Non-UB accounts are rejected with error: *"Access Denied ! Must use university of Baguio student email."*

### Function 2.2: Welcome Role Selection
* **File Destination:** **[WelcomeScreen.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/commonMain/kotlin/compose/project/tutorapp/ui/screens/WelcomeScreen.kt)**
* **Code Responsibility:** Allows authenticated users to select between **"I'm looking for a tutor"** (`UserRole.STUDENT`) or **"I'm a peer tutor"** (`UserRole.TUTOR`).

---

## 3. STUDENT DATA FLOW (End-to-End)

```text
[Find Tutors Catalog] ──► [View Tutor Profile] ──► [Request Help Form] ──► [My Requests Tab] ──► [Sessions & Receipt]
```

### Function 3.1: Searching & Filtering the Tutor Catalog
* **File Destination:** **[FindTutorsScreen.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/commonMain/kotlin/compose/project/tutorapp/ui/screens/FindTutorsScreen.kt)**
* **Code Responsibility:**
  * **Search Bar**: Query text input with clear button (`✕`).
  * **Filters**: Filters tutors by **Subject**, **Day of Week** (`Mon`–`Sun`), **Session Mode** (`Online`, `On campus`, `Both` via `matchesMode()`), and **Availability**.
  * Tutors with `acceptingRequests == false` remain visible in the catalog with red subtitle: *"Not accepting requests at the moment"*.

### Function 3.2: Viewing Tutor Profile
* **File Destination:** **[TutorProfileScreen.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/commonMain/kotlin/compose/project/tutorapp/ui/screens/TutorProfileScreen.kt)**
* **Code Responsibility:** Displays tutor bio, school, schedule, mode, and subject chips (`ChipRow(tutor.subjects)`). If `acceptingRequests == false`, the **Request help** button is disabled with notice: *"This tutor is currently not accepting requests at the moment."*

### Function 3.3: Booking a Tutor
* **File Destination:** **[RequestHelpScreen.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/commonMain/kotlin/compose/project/tutorapp/ui/screens/RequestHelpScreen.kt)**
* **Code Responsibility:**
  * Displays **Select Subject** choice pills populated strictly from the tutor's saved subjects (`ChoiceRow`).
  * Date selector (`DatePickerDialog`) & time slot selector (`AvailabilityTimeSlots`).
  * Validates inputs using **[RequestValidator.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/commonMain/kotlin/compose/project/tutorapp/domain/validation/RequestValidator.kt)**.
  * Submits request via `AppState.submitRequest()`. Saves locally to disk (`RequestRepositoryImpl`) and pushes `status: OPEN` to Cloud Firestore `requests` collection (`FirestoreSync.syncRequest`).

### Function 3.4: Tracking Requests & Sub-Filters
* **File Destination:** **[MyRequestsScreen.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/commonMain/kotlin/compose/project/tutorapp/ui/screens/MyRequestsScreen.kt)**
* **Code Responsibility:** Displays student's requests organized by tabs: **`All`**, **`Pending`**, **`Accepted`**, **`Past`**. Past tab includes sub-filters: **`All Past`**, **`Completed`**, **`Declined`**, **`Cancelled`**. Displays **`Receipt ID: TXN-8F32A91C`** badge on every card.

### Function 3.5: Real-Time Acceptance Alert & Sessions View
* **File Destination:** **[App.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/commonMain/kotlin/compose/project/tutorapp/App.kt)** & **[SessionsScreen.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/commonMain/kotlin/compose/project/tutorapp/ui/screens/honor/SessionScreen.kt)**
* **Code Responsibility:** As soon as a tutor accepts a request, the background listener triggers a real-time popup alert: *"Great news! [Tutor Name] accepted your tutoring request."* The request moves to **`Sessions`**.

---

## 4. PEER TUTOR DATA FLOW (End-to-End)

```text
[Select Tutor Role] ──► [4-Question Qualification Survey] ──► [Setup Profile & Availability] ──► [Help Requests Inbox] ──► [Accept/Decline] ──► [Mark Completed & Receipt]
```

### Function 4.1: Mandatory 4-Question Qualification Survey
* **File Destination:** **[TutorQualificationScreen.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/commonMain/kotlin/compose/project/tutorapp/ui/screens/honor/TutorQualificationScreen.kt)**
* **Code Responsibility:** Screening form verifying UB enrollment, GPA 85%+, 2–4 hrs/week commitment, and no academic probation. All 4 criteria must pass to grant peer tutor access.

### Function 4.2: Managing Tutor Profile & Schedule Builder
* **File Destination:** **[TutorProfileEditScreen.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/commonMain/kotlin/compose/project/tutorapp/ui/screens/honor/TutorProfileEditScreen.kt)**
* **Code Responsibility:**
  * **Interactive Subject Builder**: Type subject name and tap **`+ Add`** to create removable subject chips (`[ AI Prompting ✕ ]`).
  * **Schedule Picker**: Select day chips (`Mon`–`Sun`), start/end times, and time presets.
  * **Accepting Requests Switch**: Toggling off sets `acceptingRequests = false`.
  * Tapping **`Save changes`** updates local storage (`TutorRepositoryImpl`) and syncs profile live to Cloud Firestore `tutors` collection (`FirestoreSync.syncTutorProfile`).

### Function 4.3: Receiving & Reviewing Help Requests
* **File Destination:** **[HelpRequestsScreen.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/commonMain/kotlin/compose/project/tutorapp/ui/screens/honor/HelpRequestsScreen.kt)**
* **Code Responsibility:** **Strict Account Isolation** filters incoming requests so tutors ONLY see requests booked specifically for their account name/email. Organized into **`New`**, **`Accepted`**, **`Past`** tabs with **`All Past`**, **`Completed`**, **`Declined`**, **`Cancelled`** sub-filters.

### Function 4.4: Accepting / Declining Requests & Schedule Conflict Check
* **File Destination:** **[AppState.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/commonMain/kotlin/compose/project/tutorapp/presentation/AppState.kt#L210)** & **[RespondToRequestUseCase.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/commonMain/kotlin/compose/project/tutorapp/domain/usecase/RespondToRequestUseCase.kt)**
* **Code Responsibility:** `updateRequestStatus()` verifies schedule time conflicts (`hasTimeConflict`), updates state in memory and disk, and pushes `status: ACCEPTED` or `DECLINED` to Cloud Firestore `requests` collection.

### Function 4.5: Marking Completed & Generating Digital Transaction Receipt
* **File Destination:** **[AppState.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/commonMain/kotlin/compose/project/tutorapp/presentation/AppState.kt#L215)** & **[RequestDetailScreen.kt](file:///C:/Users/Terence/Downloads/Project-Tutor/app/shared/src/commonMain/kotlin/compose/project/tutorapp/ui/screens/honor/RequestDetailScreen.kt)**
* **Code Responsibility:**
  * When tutor taps **`Mark complete`**, `AppState.updateRequestStatus()` generates a unique 8-character hex transaction receipt ID:
    ```kotlin
    val generatedTxnId = if (status == RequestStatus.COMPLETED && target.transactionId.isBlank()) {
        val hash = abs((target.id + target.studentName + target.tutorName + target.preferredTime).hashCode())
        "TXN-${hash.toString(16).uppercase().padStart(8, '0').take(8)}"
    } else {
        target.transactionId
    }
    ```
  * Syncs `status: COMPLETED` and `transactionId` to Cloud Firestore.
  * Displays the **Official Completed Receipt Card** in the details view for both student and tutor.

---

## 5. Complete File Destination Index

| Feature / Function | File Path |
| :--- | :--- |
| **Domain Models** | `app/shared/src/commonMain/kotlin/compose/project/tutorapp/domain/model/` |
| **Domain Validation** | `app/shared/src/commonMain/kotlin/compose/project/tutorapp/domain/validation/AuthValidator.kt` |
| **Local Disk Storage** | `app/shared/src/commonMain/kotlin/compose/project/tutorapp/data/local/AppStorage.kt` |
| **Android Disk Storage** | `app/shared/src/androidMain/kotlin/compose/project/tutorapp/data/local/LocalStorage.android.kt` |
| **Desktop Disk Storage** | `app/shared/src/jvmMain/kotlin/compose/project/tutorapp/data/local/LocalStorage.jvm.kt` |
| **Cloud Firestore Android** | `app/shared/src/androidMain/kotlin/compose/project/tutorapp/data/remote/firebase/FirestoreSync.android.kt` |
| **Cloud Firestore Desktop** | `app/shared/src/jvmMain/kotlin/compose/project/tutorapp/data/remote/firebase/FirestoreSync.jvm.kt` |
| **Central State Manager** | `app/shared/src/commonMain/kotlin/compose/project/tutorapp/presentation/AppState.kt` |
| **Type-Safe Routing Graph** | `app/shared/src/commonMain/kotlin/compose/project/tutorapp/ui/navigation/Destination.kt` |
| **Scaffold & Refresh Bar** | `app/shared/src/commonMain/kotlin/compose/project/tutorapp/ui/navigation/AppNavigation.kt` |
| **Main App Router & Poller** | `app/shared/src/commonMain/kotlin/compose/project/tutorapp/App.kt` |
| **Find Tutors Catalog** | `app/shared/src/commonMain/kotlin/compose/project/tutorapp/ui/screens/FindTutorsScreen.kt` |
| **My Requests Screen** | `app/shared/src/commonMain/kotlin/compose/project/tutorapp/ui/screens/MyRequestsScreen.kt` |
| **Tutor Qualification Form** | `app/shared/src/commonMain/kotlin/compose/project/tutorapp/ui/screens/honor/TutorQualificationScreen.kt` |
| **Tutor Profile Editor** | `app/shared/src/commonMain/kotlin/compose/project/tutorapp/ui/screens/honor/TutorProfileEditScreen.kt` |
| **Help Requests Inbox** | `app/shared/src/commonMain/kotlin/compose/project/tutorapp/ui/screens/honor/HelpRequestsScreen.kt` |
| **Request Details & Receipts** | `app/shared/src/commonMain/kotlin/compose/project/tutorapp/ui/screens/honor/RequestDetailScreen.kt` |
| **Sessions Screen** | `app/shared/src/commonMain/kotlin/compose/project/tutorapp/ui/screens/honor/SessionScreen.kt` |
