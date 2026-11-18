package compose.project.tutorapp.presentation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import compose.project.tutorapp.data.local.AppStorage
import compose.project.tutorapp.data.local.RecordCodec
import compose.project.tutorapp.data.remote.firebase.CloudUserProfile
import compose.project.tutorapp.data.remote.firebase.FirebaseAppRepository
import compose.project.tutorapp.data.remote.firebase.TutorApplication
import compose.project.tutorapp.domain.model.RequestStatus
import compose.project.tutorapp.domain.model.Tutor
import compose.project.tutorapp.domain.model.TutorRequest
import compose.project.tutorapp.domain.model.UserRole
import compose.project.tutorapp.domain.repository.RequestRepository
import compose.project.tutorapp.domain.repository.TutorRepository
import compose.project.tutorapp.domain.usecase.CancelRequestUseCase
import compose.project.tutorapp.domain.usecase.GetMyRequestsUseCase
import compose.project.tutorapp.domain.usecase.GetSessionsUseCase
import compose.project.tutorapp.domain.usecase.GetTutorUseCase
import compose.project.tutorapp.domain.usecase.GetTutorsUseCase
import compose.project.tutorapp.domain.usecase.RespondToRequestUseCase
import compose.project.tutorapp.domain.usecase.SubmitRequestUseCase
import compose.project.tutorapp.domain.usecase.UpdateTutorProfileUseCase
import compose.project.tutorapp.domain.validation.AuthValidator
import compose.project.tutorapp.domain.validation.RequestValidator

enum class TutorSort {
    NAME,
    AVAILABILITY
}

class AppState(
    private val storage: AppStorage,
    private val tutorRepository: TutorRepository,
    private val requestRepository: RequestRepository,
    private val firebaseRepository: FirebaseAppRepository? = null
) {
    private val getTutors = GetTutorsUseCase(tutorRepository)
    private val getTutor = GetTutorUseCase(tutorRepository)
    private val getMyRequests = GetMyRequestsUseCase(requestRepository)
    private val getSessions = GetSessionsUseCase(requestRepository)
    private val submitRequestUseCase = SubmitRequestUseCase(requestRepository)
    private val respondToRequest = RespondToRequestUseCase(requestRepository)
    private val cancelRequest = CancelRequestUseCase(requestRepository)
    private val updateTutorProfileUseCase = UpdateTutorProfileUseCase(tutorRepository)

    var role by mutableStateOf(storage.get(KEY_ROLE)?.let { runCatching { UserRole.valueOf(it) }.getOrNull() })
        private set
    var name by mutableStateOf(storage.get(KEY_NAME).orEmpty())
        private set
    var tutors by mutableStateOf(getTutors())
        private set
    var requests by mutableStateOf(requestRepository.getRequests())
        private set
    var themeDark by mutableStateOf(storage.get(KEY_THEME) == "dark")
        private set
    var tutorSort by mutableStateOf(
        storage.get(KEY_SORT)?.let { runCatching { TutorSort.valueOf(it) }.getOrNull() } ?: TutorSort.NAME
    )
        private set
    var tutorBio by mutableStateOf(storage.get(KEY_BIO).orEmpty())
        private set
    var tutorSubjects by mutableStateOf(loadSubjects())
        private set
    var tutorAvailability by mutableStateOf(storage.get(KEY_AVAILABILITY).orEmpty())
        private set
    var tutorMode by mutableStateOf(storage.get(KEY_MODE) ?: "Online")
        private set
    var acceptingRequests by mutableStateOf(storage.get(KEY_ACCEPTING) != "false")
        private set
    var userEmail by mutableStateOf(storage.get(KEY_EMAIL).orEmpty())
        private set
    var userId by mutableStateOf(storage.get(KEY_UID).orEmpty())
        private set
    var applicationStatus by mutableStateOf(storage.get(KEY_APPLICATION_STATUS).orEmpty())
        private set
    var isAdmin by mutableStateOf(storage.get(KEY_IS_ADMIN) == "true")
        private set
    var applicationReviewNote by mutableStateOf("")
        private set
    var pendingApplications by mutableStateOf<List<TutorApplication>>(emptyList())
        private set

    val isCloudUser: Boolean get() = userId.isNotBlank()

    fun signInWithGoogleEmail(email: String, uid: String) {
        AuthValidator.validateStudentEmail(email)
        val cleanedEmail = email.trim().lowercase()
        require(uid.isNotBlank()) { "Google account ID is missing. Sign in again." }
        this.userEmail = cleanedEmail
        this.userId = uid
        this.role = null
        this.name = ""
        this.applicationStatus = ""
        this.applicationReviewNote = ""
        this.isAdmin = false
        storage.put(KEY_EMAIL, cleanedEmail)
        storage.put(KEY_UID, uid)
        storage.remove(KEY_ROLE)
        storage.remove(KEY_NAME)
        storage.remove(KEY_APPLICATION_STATUS)
        storage.remove(KEY_IS_ADMIN)
    }

    suspend fun cloudEntry(): String {
        val repository = requireNotNull(firebaseRepository) { "Firebase is not configured for this app." }
        require(userId.isNotBlank()) { "Google account information is missing. Sign in again." }
        if (repository.isAdmin(userId)) {
            isAdmin = true
            storage.put(KEY_IS_ADMIN, "true")
            return "ADMIN"
        }
        isAdmin = false
        storage.remove(KEY_IS_ADMIN)
        val profile = repository.loadProfile(userId) ?: return "ROLE"
        role = profile.role
        name = profile.nickname
        userEmail = profile.email
        tutorBio = profile.tutorBio
        tutorSubjects = profile.tutorSubjects
        tutorAvailability = profile.tutorAvailability
        tutorMode = profile.tutorMode
        applicationStatus = profile.applicationStatus
        storage.put(KEY_ROLE, profile.role.name)
        storage.put(KEY_NAME, profile.nickname)
        storage.put(KEY_APPLICATION_STATUS, profile.applicationStatus)
        val application = repository.loadOwnApplication(userId)
        applicationReviewNote = application?.reviewNote.orEmpty()
        return if (profile.role == UserRole.TUTOR && profile.applicationStatus != "APPROVED") {
            if (profile.applicationStatus == "REJECTED") "PROFILE" else "PENDING"
        } else {
            "HOME"
        }
    }

    suspend fun refreshCloudData() {
        val repository = requireNotNull(firebaseRepository) { "Firebase is not configured for this app." }
        val currentRole = requireNotNull(role) { "Choose a profile role first." }
        tutors = repository.loadApprovedTutors()
        requests = repository.loadRequests(userId, currentRole)
        requestRepository.saveRequests(requests)
    }

    suspend fun completeCloudProfile(
        role: UserRole,
        nickname: String,
        program: String,
        yearLevel: String,
        bio: String,
        subjects: List<String>,
        availability: String,
        mode: String,
        enrollmentFileName: String?,
        enrollmentBytes: ByteArray?,
        academicRecordFileName: String?,
        academicRecordBytes: ByteArray?
    ) {
        val repository = requireNotNull(firebaseRepository) { "Firebase is not configured for this app." }
        require(userId.isNotBlank()) { "Sign in with Google before creating a profile." }
        val cleanNickname = nickname.trim()
        require(cleanNickname.isNotEmpty()) { "Enter a display nickname." }
        require(program.isNotBlank()) { "Enter your program or department." }
        require(yearLevel.isNotBlank()) { "Enter your year level." }

        val status = if (role == UserRole.TUTOR) "PENDING" else ""
        val profile = CloudUserProfile(
            uid = userId,
            email = userEmail,
            role = role,
            nickname = cleanNickname,
            program = program.trim(),
            yearLevel = yearLevel.trim(),
            tutorBio = bio.trim(),
            tutorSubjects = subjects.map(String::trim).filter(String::isNotEmpty).distinct(),
            tutorAvailability = availability.trim(),
            tutorMode = mode,
            applicationStatus = status
        )

        if (role == UserRole.TUTOR) {
            RequestValidator.validateTutorProfile(profile.tutorSubjects)
            require(availability.isNotBlank()) { "Enter your availability." }
            val enrollmentName = requireNotNull(enrollmentFileName) { "Upload proof of current enrollment." }
            val enrollmentData = requireNotNull(enrollmentBytes) { "Upload proof of current enrollment." }
            val recordName = requireNotNull(academicRecordFileName) { "Upload an academic record or transcript." }
            val recordData = requireNotNull(academicRecordBytes) { "Upload an academic record or transcript." }
            val enrollmentPath = repository.uploadApplicationFile(userId, "enrollment", enrollmentName, enrollmentData)
            val academicRecordPath = repository.uploadApplicationFile(userId, "academic-record", recordName, recordData)
            repository.saveProfile(profile)
            repository.submitTutorApplication(
                TutorApplication(
                    uid = userId,
                    nickname = cleanNickname,
                    email = userEmail,
                    program = program.trim(),
                    yearLevel = yearLevel.trim(),
                    bio = bio.trim(),
                    subjects = profile.tutorSubjects,
                    availability = availability.trim(),
                    mode = mode,
                    enrollmentFilePath = enrollmentPath,
                    academicRecordFilePath = academicRecordPath,
                    status = status,
                    reviewNote = ""
                )
            )
        } else {
            repository.saveProfile(profile)
        }

        start(role, cleanNickname)
        tutorBio = profile.tutorBio
        tutorSubjects = profile.tutorSubjects
        tutorAvailability = profile.tutorAvailability
        tutorMode = profile.tutorMode
        applicationStatus = status
        storage.put(KEY_APPLICATION_STATUS, status)
        applicationReviewNote = ""
    }

    suspend fun refreshPendingApplications() {
        pendingApplications = requireNotNull(firebaseRepository) {
            "Firebase is not configured for this app."
        }.loadPendingApplications()
    }

    suspend fun reviewTutorApplication(uid: String, approved: Boolean, reviewNote: String) {
        require(!approved || reviewNote.isBlank()) { "Approval notes are not supported." }
        require(approved || reviewNote.isNotBlank()) { "Add a note when rejecting an application." }
        requireNotNull(firebaseRepository) { "Firebase is not configured for this app." }
            .reviewApplication(uid, approved, reviewNote)
        refreshPendingApplications()
    }

    suspend fun applicationFileUrl(path: String): String =
        requireNotNull(firebaseRepository) { "Firebase is not configured for this app." }
            .getApplicationFileUrl(path)

    suspend fun signOutGoogle() {
        if (userId.isNotBlank()) firebaseRepository?.signOut()
        signOut()
    }

    suspend fun submitCloudRequest(
        tutor: Tutor,
        subject: String,
        topic: String,
        details: String,
        date: String,
        time: String
    ): String {
        val repository = requireNotNull(firebaseRepository) { "Firebase is not configured for this app." }
        require(userId.isNotBlank()) { "Sign in with Google before sending a request." }
        val localId = submitRequest(tutor, subject, topic, details, date, time)
        val localRequest = requests.first { it.id == localId }
        val cloudRequest = repository.saveRequest(localRequest, userId, tutor.id)
        val updated = requests.map { if (it.id == localId) cloudRequest else it }
        requestRepository.saveRequests(updated)
        requests = updated
        return cloudRequest.id
    }

    suspend fun updateCloudRequestStatus(id: String, status: RequestStatus, declineReason: String = "") {
        updateRequestStatus(id, status, declineReason)
        val request = requests.firstOrNull { it.id == id } ?: return
        requireNotNull(firebaseRepository) { "Firebase is not configured for this app." }.updateRequest(request)
    }

    suspend fun updateNicknameOnline(nickname: String) {
        updateNickname(nickname)
        if (userId.isNotBlank()) {
            val repository = requireNotNull(firebaseRepository) { "Firebase is not configured for this app." }
            repository.updateNickname(
                uid = userId,
                nickname = name,
                role = role ?: UserRole.STUDENT,
                tutorApproved = applicationStatus == "APPROVED"
            )
            if (role == UserRole.TUTOR && applicationStatus == "APPROVED") {
                tutors = repository.loadApprovedTutors()
            }
        }
    }

    suspend fun updateTutorProfileOnline(bio: String, subjects: List<String>, availability: String, mode: String) {
        updateTutorProfile(bio, subjects, availability, mode)
        if (userId.isNotBlank() && applicationStatus == "APPROVED") {
            val repository = requireNotNull(firebaseRepository) { "Firebase is not configured for this app." }
            repository.updateApprovedTutor(
                uid = userId,
                nickname = name,
                bio = tutorBio,
                subjects = tutorSubjects,
                availability = tutorAvailability,
                mode = tutorMode
            )
            tutors = repository.loadApprovedTutors()
        }
    }

    fun start(role: UserRole, name: String) {
        val cleanedName = name.trim()
        require(cleanedName.isNotEmpty()) { "Enter a nickname to continue." }
        this.role = role
        this.name = cleanedName
        storage.put(KEY_ROLE, role.name)
        storage.put(KEY_NAME, cleanedName)
    }

    fun signOut() {
        role = null
        userEmail = ""
        userId = ""
        applicationStatus = ""
        isAdmin = false
        applicationReviewNote = ""
        storage.remove(KEY_ROLE)
        storage.remove(KEY_EMAIL)
        storage.remove(KEY_UID)
        storage.remove(KEY_APPLICATION_STATUS)
        storage.remove(KEY_IS_ADMIN)
    }

    fun updateNickname(nickname: String) {
        val cleanedName = nickname.trim()
        require(cleanedName.isNotEmpty()) { "Enter a nickname." }
        val previousName = name
        name = cleanedName
        storage.put(KEY_NAME, cleanedName)
        val updatedRequests = requests.map { request ->
            request.copy(
                studentName = if (request.studentName == previousName) cleanedName else request.studentName,
                tutorName = if (role == UserRole.TUTOR && request.tutorName == previousName) {
                    cleanedName
                } else {
                    request.tutorName
                }
            )
        }
        if (updatedRequests != requests) {
            requests = updatedRequests
            requestRepository.saveRequests(updatedRequests)
        }
        if (role == UserRole.TUTOR) {
            tutors = tutors.map { if (it.id == SELF_TUTOR_ID) it.copy(name = cleanedName) else it }
            tutorRepository.saveTutors(tutors)
        }
    }

    fun updateTutorProfile(bio: String, subjects: List<String>, availability: String, mode: String) {
        val cleanSubjects = subjects.map(String::trim).filter(String::isNotEmpty).distinct()
        updateTutorProfileUseCase(name, bio, cleanSubjects, availability, mode)
        tutorBio = bio.trim()
        tutorSubjects = cleanSubjects
        tutorAvailability = availability.trim().ifBlank { "Message me to find a time" }
        tutorMode = mode
        storage.put(KEY_BIO, tutorBio)
        storage.put(KEY_SUBJECTS, RecordCodec.encode(cleanSubjects))
        storage.put(KEY_AVAILABILITY, tutorAvailability)
        storage.put(KEY_MODE, mode)
        tutors = getTutors()
    }

    fun updateAcceptingRequests(accepting: Boolean) {
        acceptingRequests = accepting
        storage.put(KEY_ACCEPTING, accepting.toString())
    }

    fun updateTheme(dark: Boolean) {
        themeDark = dark
        storage.put(KEY_THEME, if (dark) "dark" else "light")
    }

    fun updateTutorSort(sort: TutorSort) {
        tutorSort = sort
        storage.put(KEY_SORT, sort.name)
    }

    fun submitRequest(
        tutor: Tutor,
        subject: String,
        topic: String,
        details: String,
        date: String,
        time: String
    ): String {
        val request = submitRequestUseCase(
            studentName = name,
            tutor = tutor,
            acceptingRequests = acceptingRequests,
            subject = subject,
            topic = topic,
            details = details,
            date = date,
            time = time
        )
        requests = requestRepository.getRequests()
        return request.id
    }

    fun updateRequestStatus(id: String, status: RequestStatus, declineReason: String = "") {
        if (status == RequestStatus.CANCELLED) {
            cancelRequest(id)
        } else {
            respondToRequest(id, status, declineReason)
        }
        requests = requestRepository.getRequests()
    }

    fun hasTimeConflict(request: TutorRequest): Boolean = respondToRequest.hasTimeConflict(request)

    fun myRequests(): List<TutorRequest> = getMyRequests(name)

    fun sessions(): List<TutorRequest> = getSessions(name, role)

    fun tutor(id: String): Tutor? = getTutor(id)

    fun reminderEnabled(requestId: String): Boolean =
        storage.get("$KEY_REMINDERS.$requestId") == "true"

    fun setReminderEnabled(requestId: String, enabled: Boolean) {
        storage.put("$KEY_REMINDERS.$requestId", enabled.toString())
    }

    fun saveSessionNotes(requestId: String, notes: String) {
        storage.put("$KEY_NOTES.$requestId", notes)
    }

    fun sessionNotes(requestId: String): String = storage.get("$KEY_NOTES.$requestId").orEmpty()

    private fun loadSubjects(): List<String> =
        storage.get(KEY_SUBJECTS)?.let(RecordCodec::decode).orEmpty()

    private companion object {
        const val SELF_TUTOR_ID = "self"
        const val KEY_ROLE = "user.role"
        const val KEY_NAME = "user.nickname"
        const val KEY_EMAIL = "user.email"
        const val KEY_UID = "user.uid"
        const val KEY_APPLICATION_STATUS = "user.tutorApplicationStatus"
        const val KEY_IS_ADMIN = "user.isAdmin"
        const val KEY_THEME = "settings.theme"
        const val KEY_SORT = "settings.sort"
        const val KEY_BIO = "profile.bio"
        const val KEY_SUBJECTS = "profile.subjects"
        const val KEY_AVAILABILITY = "profile.availability"
        const val KEY_MODE = "profile.mode"
        const val KEY_ACCEPTING = "profile.accepting"
        const val KEY_NOTES = "session.notes"
        const val KEY_REMINDERS = "session.reminders"
    }
}
