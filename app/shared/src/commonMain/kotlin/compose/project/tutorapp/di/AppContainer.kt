package compose.project.tutorapp.di

import compose.project.tutorapp.data.local.AppStorage
import compose.project.tutorapp.data.local.LocalStorage
import compose.project.tutorapp.data.remote.firebase.FirebaseAppRepository
import compose.project.tutorapp.data.repository.RequestRepositoryImpl
import compose.project.tutorapp.data.repository.TutorRepositoryImpl
import compose.project.tutorapp.data.repository.sampleTutors
import compose.project.tutorapp.presentation.AppState

object AppContainer {
    fun createAppState(storage: AppStorage = LocalStorage): AppState {
        val tutorRepository = TutorRepositoryImpl(storage, sampleTutors)
        val requestRepository = RequestRepositoryImpl(storage)
        return AppState(storage, tutorRepository, requestRepository, FirebaseAppRepository())
    }
}
