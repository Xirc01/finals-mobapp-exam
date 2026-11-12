# Peer Tutor

A Kotlin Multiplatform app for students to find peer tutors and for honor-society
tutors to manage help requests and sessions. The shared Compose UI follows the
screens in `Peer-Tutor-Wireframes-Student_and_Honor_Society.pdf`.

## Features

- Choose a student or tutor role and set a display nickname.
- Search tutors by name or subject; filter by subject, availability, and meeting mode.
- View tutor bios, subjects, schedules, and meeting modes, then send a help request.
- Review, accept, decline, or cancel requests. Conflicting accepted sessions cannot
  be booked at overlapping times.
- Track upcoming and completed sessions, save a reminder preference, and keep session notes.
- Edit a tutor profile and manage accepting requests.
- Filter request lists and adjust the app theme, tutor sorting, and nickname.

The app runs locally with sample tutor profiles. Requests, profile settings, and
session notes are stored on the device; there is no account sign-in or remote
sync. The app does not collect student numbers or passwords.

## Build and test

- Android: `.\gradlew.bat :app:androidApp:assembleDebug`
- Shared/Desktop tests: `.\gradlew.bat :app:shared:jvmTest`
- Desktop: `.\gradlew.bat :app:desktopApp:run`
- iOS: open `app/iosApp` in Xcode on macOS.

Shared Compose code is in `app/shared/src/commonMain`. Local preferences use
Android SharedPreferences, iOS UserDefaults, and Java Preferences on desktop.

## Code organization

- `data/local` and `data/repository` load and save app data through the platform
  storage adapter.
- `domain/model`, `domain/repository`, `domain/usecase`, and `domain/validation`
  contain the app's business types, operations, and input rules.
- `presentation` holds the shared app state; `di/AppContainer` wires it to the
  local repositories.
- `ui/screens`, `ui/navigation`, `ui/components`, and `ui/theme` contain the
  Compose interface.

Remote APIs and Room database folders are intentionally unused: this version
uses local preferences and does not have a configured backend or Room dependency.
