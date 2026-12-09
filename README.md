# Peer Tutor

A Kotlin Multiplatform app for students to find peer tutors and for honor-society
tutors to manage help requests and sessions. The shared Compose UI follows the
screens in `Peer-Tutor-Wireframes-Student_and_Honor_Society.pdf`.

## Features

- Choose a student or tutor role and set a display nickname.
- Search tutors by name or subject; filter by subject, weekday, meeting mode, and accepting-request status.
- View tutor bios, subjects, schedules, and meeting modes, then send a help request.
- Review, accept, decline, or cancel requests. Conflicting accepted sessions cannot
  be booked at overlapping times.
- Track upcoming and completed sessions, save a reminder preference, and keep session notes.
- Edit a tutor profile and manage accepting requests.
- Filter request lists and adjust the app theme, tutor sorting, and nickname.

The app uses Google sign-in with an `@s.ubaguio.edu` email on supported
platforms. User, tutor-profile, and request data are stored on-device and are
also synchronized with Firestore on Android and desktop. Session notes and
reminder preferences remain on-device. iOS authentication and Firestore
integration are not implemented yet. The app does not collect student numbers
or passwords.

## Build and test

- Android: `.\gradlew.bat :androidApp:assembleDebug`
- Shared/Desktop tests: `.\gradlew.bat :shared:jvmTest`
- Desktop: `.\gradlew.bat :desktopApp:run`
- iOS: open `app/iosApp` in Xcode on macOS.

Shared Compose code is in `app/shared/src/commonMain`. Local preferences use
Android SharedPreferences, iOS UserDefaults, and Java Preferences on desktop.
See [PROJECT_DOCUMENTATION.md](PROJECT_DOCUMENTATION.md) for a walkthrough from
the welcome page through request creation, storage, and Firestore sync, plus
the current platform limitations.
See [CAPSTONE_DEFENSE_QA.md](CAPSTONE_DEFENSE_QA.md) for likely defense
questions and project-specific suggested answers.

Watch the narrated [data-flow video](PROJECT_DATA_FLOW.mp4) or open the
[PowerPoint source deck](PROJECT_DATA_FLOW.pptx) to follow the walkthrough
slide by slide.

## Code organization

- `data/local` and `data/repository` load and save app data through the platform
  preferences adapter.
- `data/remote/firebase` contains the Google sign-in and Firestore sync
  implementations. Remote functionality differs by platform.
- `domain/model`, `domain/repository`, `domain/usecase`, and `domain/validation`
  contain the app's business types, operations, and input rules.
- `presentation` holds the shared app state; `di/AppContainer` wires it to the
  local repositories.
- `ui/screens`, `ui/navigation`, `ui/components`, and `ui/theme` contain the
  Compose interface.

This project does not use Room or SQL. It uses platform preferences locally and
Firestore documents for remote user, tutor, and request data on Android and
desktop. The `server` module is a separate Ktor greeting endpoint, not the
backend used by the app's repositories.
