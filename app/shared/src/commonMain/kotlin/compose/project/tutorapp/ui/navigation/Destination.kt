package compose.project.tutorapp.ui.navigation

sealed interface AppScreen {
    data object Login : AppScreen
    data object Welcome : AppScreen
    data object TutorQualification : AppScreen
    data object Tutors : AppScreen
    data object TutorProfile : AppScreen
    data object RequestHelp : AppScreen
    data object MyRequests : AppScreen
    data object Settings : AppScreen
    data object HelpRequests : AppScreen
    data object RequestDetail : AppScreen
    data object Sessions : AppScreen
    data object TutorProfileEdit : AppScreen
    data object SessionNotes : AppScreen
}
