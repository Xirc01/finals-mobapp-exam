package compose.project.tutorapp.presentation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import compose.project.tutorapp.data.local.AppStorage
import compose.project.tutorapp.data.local.RecordCodec
import compose.project.tutorapp.data.remote.firebase.FirestoreSync
import compose.project.tutorapp.domain.model.RequestStatus
import compose.project.tutorapp.domain.model.Tutor
import compose.project.tutorapp.domain.model.TutorRequest
import compose.project.tutorapp.domain.model.UserRole
import compose.project.tutorapp.domain.repository.RequestRepository
import compose.project.tutorapp.domain.repository.TutorRepository
import compose.project.tutorapp.domain.usecase.CancelRequestUseCase
import compose.project.tutorapp.domain.usecase.GetSessionsUseCase
import compose.project.tutorapp.domain.usecase.GetTutorUseCase
import compose.project.tutorapp.domain.usecase.GetTutorsUseCase
import compose.project.tutorapp.domain.usecase.RespondToRequestUseCase
import compose.project.tutorapp.domain.usecase.SubmitRequestUseCase
import compose.project.tutorapp.domain.usecase.UpdateTutorProfileUseCase
import compose.project.tutorapp.domain.validation.AuthValidator
import kotlin.math.abs

enum class TutorSort {
    NAME,
    AVAILABILITY
}

class AppState(
    private val storage: AppStorage,
    private val tutorRepository: TutorRepository,
    private val requestRepository: RequestRepository
) {
    private val getTutors = GetTutorsUseCase(tutorRepository)
    private val getTutor = GetTutorUseCase(tutorRepository)
    private val getSessions = GetSessionsUseCase()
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
    var userId by mutableStateOf("")
        private set
    var isOffline by mutableStateOf(false)

    suspend fun signInWithGoogleEmail(email: String, displayName: String? = null, uid: String = "") {
        AuthValidator.validateStudentEmail(email)
        val cleanedEmail = email.trim().lowercase()
        this.userEmail = cleanedEmail
        this.userId = uid.trim()
        storage.put(KEY_EMAIL, cleanedEmail)
        
        val handle = cleanedEmail.substringBefore("@").replace(".", " ").trim()
        val formattedHandle = if (handle.all { it.isDigit() }) {
            "Student $handle"
        } else {
            handle.split(" ").joinToString(" ") { part ->
                part.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
            }
        }

        val googleName = displayName?.trim()?.ifBlank { null } ?: formattedHandle
        val accountNicknameKey = "$KEY_NICKNAME_PREFIX.$cleanedEmail"
        val localNickname = storage.get(accountNicknameKey)?.trim().orEmpty()
        val remoteNickname = FirestoreSync.fetchUserDisplayName(cleanedEmail).trim()
        val resolvedName = localNickname.ifBlank { remoteNickname.ifBlank { googleName } }
        this.name = resolvedName
        storage.put(KEY_NAME, resolvedName)
        storage.put(accountNicknameKey, resolvedName)

        val savedRole = storage.get("user.role.$cleanedEmail")
            ?.let { runCatching { UserRole.valueOf(it) }.getOrNull() }
        if (savedRole != null) {
            this.role = savedRole
            storage.put(KEY_ROLE, savedRole.name)
        }

        FirestoreSync.syncUser(cleanedEmail, resolvedName, this.role?.name)
    }

    fun selectRole(role: UserRole) {
        this.role = role
        storage.put(KEY_ROLE, role.name)
        if (this.userEmail.isNotBlank()) {
            storage.put("user.role.${this.userEmail}", role.name)
            FirestoreSync.syncUser(this.userEmail, this.name, role.name)
        }
    }

    suspend fun verifyUserRegistrationInFirestore(): Boolean {
        if (userEmail.isBlank()) return false
        val exists = FirestoreSync.checkUserExists(userEmail)
        if (!exists) {
            signOut()
        }
        return exists
    }

    fun start(role: UserRole, name: String) {
        val cleanedName = name.trim().ifBlank { this.name }
        require(cleanedName.isNotEmpty()) { "A valid user name is required to continue." }
        this.role = role
        this.name = cleanedName
        storage.put(KEY_ROLE, role.name)
        storage.put(KEY_NAME, cleanedName)
    }

    fun signOut() {
        role = null
        userEmail = ""
        userId = ""
        requests = emptyList()
        requestRepository.clearAllRequests()
        storage.remove(KEY_ROLE)
        storage.remove(KEY_EMAIL)
        storage.remove(KEY_BIO)
        storage.remove(KEY_SUBJECTS)
        storage.remove(KEY_AVAILABILITY)
    }

    fun updateNickname(nickname: String) {
        val cleanedName = nickname.trim()
        require(cleanedName.isNotEmpty()) { "Enter a nickname." }
        val previousName = name
        name = cleanedName
        storage.put(KEY_NAME, cleanedName)
        if (userEmail.isNotBlank()) {
            storage.put("$KEY_NICKNAME_PREFIX.$userEmail", cleanedName)
            FirestoreSync.syncUser(userEmail, cleanedName, role?.name)
        }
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
            updatedRequests.filter { it.studentName == cleanedName || it.tutorName == cleanedName }
                .forEach(FirestoreSync::syncRequest)
        }
        if (role == UserRole.TUTOR) {
            tutors = tutors.map { if (it.id == SELF_TUTOR_ID) it.copy(name = cleanedName) else it }
            tutorRepository.saveTutors(tutors)
        }
    }

    fun updateTutorProfile(bio: String, subjects: List<String>, availability: String, mode: String) {
        val cleanSubjects = subjects.map(String::trim).filter(String::isNotEmpty).distinct()
        updateTutorProfileUseCase(
            name,
            bio,
            cleanSubjects,
            availability,
            mode,
            acceptingRequests
        )
        tutorBio = bio.trim()
        tutorSubjects = cleanSubjects
        tutorAvailability = availability.trim().ifBlank { "Message me to find a time" }
        tutorMode = mode
        storage.put(KEY_BIO, tutorBio)
        storage.put(KEY_SUBJECTS, RecordCodec.encode(cleanSubjects))
        storage.put(KEY_AVAILABILITY, tutorAvailability)
        storage.put(KEY_MODE, mode)
        tutors = getTutors()
        val syncKey = userEmail.ifBlank { name }
        if (syncKey.isNotBlank()) {
            FirestoreSync.syncTutorProfile(
                syncKey,
                name,
                tutorBio,
                cleanSubjects,
                tutorAvailability,
                tutorMode,
                acceptingRequests
            )
        }
    }

    suspend fun refreshRemoteTutors(): Boolean = try {
        val remoteTutors = FirestoreSync.fetchRegisteredTutors()
        if (remoteTutors.isNotEmpty()) {
            tutors = remoteTutors
            tutorRepository.saveTutors(remoteTutors)
        }
        isOffline = false
        true
    } catch (_: Exception) {
        isOffline = true
        false
    }

    suspend fun refreshRemoteRequests() {
        try {
            val remoteRequests = FirestoreSync.fetchRequestsFromFirestore()
            if (remoteRequests.isNotEmpty()) {
                updateRequestsFromRemote(remoteRequests)
            }
            isOffline = false
        } catch (_: Exception) {
            isOffline = true
        }
    }

    fun updateAcceptingRequests(accepting: Boolean) {
        acceptingRequests = accepting
        storage.put(KEY_ACCEPTING, accepting.toString())
        val currentTutor = tutors.firstOrNull { it.id == SELF_TUTOR_ID }
        val updatedTutor = (currentTutor ?: Tutor(
            id = SELF_TUTOR_ID,
            name = name,
            school = "University of Baguio",
            subjects = tutorSubjects,
            rating = "Peer Tutor",
            bio = tutorBio,
            availability = tutorAvailability.ifBlank { "Message me to find a time" },
            mode = tutorMode
        )).copy(acceptingRequests = accepting)
        tutors = tutors.map { tutor ->
            if (tutor.id == SELF_TUTOR_ID) updatedTutor else tutor
        }
        tutorRepository.saveTutors(tutors)

        val syncKey = userEmail.ifBlank { name }
        if (syncKey.isNotBlank()) {
            FirestoreSync.syncTutorProfile(
                email = syncKey,
                name = updatedTutor.name,
                bio = updatedTutor.bio,
                subjects = updatedTutor.subjects,
                availability = updatedTutor.availability,
                mode = updatedTutor.mode,
                acceptingRequests = accepting
            )
        }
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
            subject = subject,
            topic = topic,
            details = details,
            date = date,
            time = time,
            studentId = userId
        )
        requests = listOf(request) + requests.filterNot { it.id == request.id }
        requestRepository.saveRequests(requests)
        FirestoreSync.syncRequest(request)
        return request.id
    }

    fun updateRequestStatus(id: String, status: RequestStatus, declineReason: String = "") {
        val target = requests.firstOrNull { it.id == id } ?: return
        val generatedTxnId = if (status == RequestStatus.COMPLETED && target.transactionId.isBlank()) {
            val hash = abs((target.id + target.studentName + target.tutorName + target.preferredTime).hashCode())
            "TXN-${hash.toString(16).uppercase().padStart(8, '0').take(8)}"
        } else {
            target.transactionId
        }
        val updatedTarget = target.copy(
            status = status, 
            declineReason = declineReason.trim(),
            transactionId = generatedTxnId
        )
        val updatedRequests = requests.map { if (it.id == id) updatedTarget else it }
        requests = updatedRequests
        requestRepository.saveRequests(updatedRequests)
        FirestoreSync.syncRequest(updatedTarget)
    }

    fun updateRequestsFromRemote(remoteRequests: List<TutorRequest>) {
        val relevantRequests = remoteRequests.filter { request ->
            when (role) {
                UserRole.STUDENT ->
                    if (userId.isNotBlank()) {
                        request.studentId == userId
                    } else {
                        request.studentId.isBlank() && request.studentName.equals(name, ignoreCase = true)
                    }
                UserRole.TUTOR ->
                    if (userEmail.isNotBlank()) {
                        request.tutorId.equals(userEmail.trim().lowercase().replace(".", "_"), ignoreCase = true)
                    } else {
                        request.tutorId.equals(name, ignoreCase = true)
                    }
                null -> false
            }
        }
        val localById = requests.associateBy { it.id }
        val mergedRemoteRequests = relevantRequests.map { remote ->
            val local = localById[remote.id] ?: return@map remote
            remote.copy(status = mergeRequestStatus(local.status, remote.status))
        }
        val newRequests = mergedRemoteRequests + requests.filterNot { local -> mergedRemoteRequests.any { it.id == local.id } }
        requests = newRequests
        requestRepository.saveRequests(newRequests)
    }

    private fun mergeRequestStatus(local: RequestStatus, remote: RequestStatus): RequestStatus =
        when (local) {
            RequestStatus.OPEN -> remote
            RequestStatus.ACCEPTED -> when (remote) {
                RequestStatus.OPEN, RequestStatus.DECLINED -> local
                else -> remote
            }
            RequestStatus.DECLINED,
            RequestStatus.COMPLETED,
            RequestStatus.CANCELLED -> local
        }

    fun hasTimeConflict(request: TutorRequest): Boolean = respondToRequest.hasTimeConflict(request)

    fun hasPendingRequestWithTutor(tutor: Tutor): Boolean =
        requests.any { request ->
            val belongsToTutor =
                request.tutorName.equals(tutor.name, ignoreCase = true) ||
                    request.tutorId.equals(tutor.id, ignoreCase = true)
            val belongsToStudent = if (userId.isNotBlank()) {
                request.studentId == userId
            } else {
                request.studentName.equals(name, ignoreCase = true) ||
                    request.studentName.equals(userEmail, ignoreCase = true)
            }
            belongsToTutor && belongsToStudent && request.status == RequestStatus.OPEN
        }

    fun myRequests(): List<TutorRequest> = requests.filter {
        if (userId.isNotBlank()) it.studentId == userId
        else it.studentId.isBlank() && it.studentName.equals(name, ignoreCase = true)
    }

    fun sessions(): List<TutorRequest> = getSessions(
        requests,
        name,
        role,
        if (role == UserRole.TUTOR) userEmail.trim().lowercase().replace(".", "_") else userId
    )

    fun tutor(id: String): Tutor? = tutors.firstOrNull { 
        it.id.equals(id, ignoreCase = true) || it.name.equals(id, ignoreCase = true) 
    } ?: getTutor(id)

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
        const val KEY_NICKNAME_PREFIX = "user.nickname.account"
        const val KEY_EMAIL = "user.email"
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
