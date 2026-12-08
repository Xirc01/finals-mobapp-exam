# Peer Tutor Data Flow

## Overview

The app keeps its working data on the device. It also sends Google user data and tutoring requests to Firebase so request updates can be shared.

```mermaid
flowchart LR
    User[User action] --> UI[Compose screen]
    UI --> State[AppState]
    State --> UseCase[Use case]
    UseCase --> Repository[Repository]
    Repository --> Local[Local storage]
    Repository --> Firebase[Firebase sync when applicable]
```

## 1. App startup

```mermaid
flowchart TD
    Start[App starts] --> Activity[MainActivity initializes SharedPreferences]
    Activity --> State[AppState loads saved data]
    State --> Role{Saved role exists?}
    Role -->|No| Login[Open Login]
    Role -->|Yes| Home[Open saved role home screen]
```

## 2. Google sign in

```mermaid
flowchart TD
    Login[Login screen] --> Launcher[GoogleAuthLauncher]
    Launcher --> Picker[Google account picker]
    Picker --> Account[User selects account]
    Account --> Auth[Firebase Authentication]
    Auth --> Check{Email ends in @s.ubaguio.edu?}
    Check -->|No| Error[Show access error]
    Check -->|Yes| Save[Save email and display name locally]
    Save --> UserSync[Sync user to Firebase]
    UserSync --> Role[Choose Student or Tutor role]
```

Guest users skip Google sign-in and start as a local Student user named `Guest`.

## 3. Student request flow

```mermaid
flowchart TD
    Tutor[Student selects tutor] --> Form[Fill Request help form]
    Form --> Validate[RequestValidator]
    Validate --> Valid{Valid input?}
    Valid -->|No| FormError[Show validation error]
    Valid -->|Yes| Create[SubmitRequestUseCase creates request]
    Create --> SaveRequest[Save request locally]
    SaveRequest --> SyncRequest[Sync request to Firebase]
    SyncRequest --> MyRequests[Show request in My requests]
```

## 4. Tutor response flow

```mermaid
flowchart TD
    Help[Open Help requests] --> Action[Accept, decline, complete, or cancel]
    Action --> Status[Update request status]
    Status --> Save[Save updated request locally]
    Save --> Sync[Sync request to Firebase]
    Sync --> Refresh[Refresh request lists and sessions]
```

Before accepting a request, the app checks for time conflicts with accepted sessions.

## 5. Firebase request updates

```mermaid
flowchart TD
    SignedIn[Student is signed in] --> Listen[Listen to matching Firebase requests]
    Listen --> Update[Firebase sends update]
    Update --> Merge[AppState merges remote requests]
    Merge --> Changed{Status changed?}
    Changed -->|Yes| Dialog[Show status-update dialog]
    Changed -->|No| List[Refresh request list]
```

## 6. Tutor profile flow

```mermaid
flowchart TD
    Edit[Tutor edits profile] --> State[AppState updates profile]
    State --> TutorRepo[TutorRepository saves tutor record]
    State --> Preferences[SharedPreferences saves settings]
    TutorRepo --> Refresh[Refresh tutor list]
```

## 7. Settings and session data

```mermaid
flowchart LR
    Settings[Nickname, preferences, reminders, notes] --> State[AppState]
    State --> Preferences[SharedPreferences]
    Preferences --> Restore[Restore on next app launch]
```

## Data locations

| Data | Main location | Firebase copy |
| --- | --- | --- |
| Role, nickname, email | SharedPreferences | User record after Google sign-in |
| Tutor profile | SharedPreferences and local tutor repository | No direct tutor-profile sync in current flow |
| Tutoring requests | Local request repository | Firebase `requests` collection |
| Session notes and reminders | SharedPreferences | No |
| Theme and tutor sorting | SharedPreferences | No |

## Important rule

The app uses the locally saved data first. Firebase is used for user/request synchronization and student request-status updates.
