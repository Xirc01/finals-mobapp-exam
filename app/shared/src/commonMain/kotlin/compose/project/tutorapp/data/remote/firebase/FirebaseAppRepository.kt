package compose.project.tutorapp.data.remote.firebase

import compose.project.tutorapp.domain.model.RequestStatus
import compose.project.tutorapp.domain.model.Tutor
import compose.project.tutorapp.domain.model.TutorRequest
import compose.project.tutorapp.domain.model.UserRole
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import dev.gitlive.firebase.firestore.firestore
import dev.gitlive.firebase.storage.FirebaseStorageMetadata
import dev.gitlive.firebase.storage.storage
import dev.gitlive.firebase.storage.Data

expect fun ByteArray.toFirebaseStorageData(): Data

data class CloudUserProfile(
    val uid: String,
    val email: String,
    val role: UserRole,
    val nickname: String,
    val program: String,
    val yearLevel: String,
    val tutorBio: String = "",
    val tutorSubjects: List<String> = emptyList(),
    val tutorAvailability: String = "",
    val tutorMode: String = "Online",
    val applicationStatus: String = ""
)

data class TutorApplication(
    val uid: String,
    val nickname: String,
    val email: String,
    val program: String,
    val yearLevel: String,
    val bio: String,
    val subjects: List<String>,
    val availability: String,
    val mode: String,
    val enrollmentFilePath: String,
    val academicRecordFilePath: String,
    val status: String,
    val reviewNote: String
)

class FirebaseAppRepository {
    private val firestore get() = Firebase.firestore

    suspend fun signOut() {
        Firebase.auth.signOut()
    }

    suspend fun isAdmin(uid: String): Boolean {
        val currentUser = Firebase.auth.currentUser
        return currentUser?.uid == uid && currentUser.getIdTokenResult(true).claims["admin"] == true
    }

    suspend fun loadProfile(uid: String): CloudUserProfile? {
        val snapshot = firestore.collection(USERS).document(uid).get()
        if (!snapshot.exists) return null
        val role = runCatching { UserRole.valueOf(snapshot.get<String>("role")) }.getOrNull()
            ?: return null
        return CloudUserProfile(
            uid = uid,
            email = snapshot.get<String>("email"),
            role = role,
            nickname = snapshot.get<String>("nickname"),
            program = snapshot.get<String>("program"),
            yearLevel = snapshot.get<String>("yearLevel"),
            tutorBio = snapshot.get<String>("tutorBio"),
            tutorSubjects = snapshot.get<List<String>>("tutorSubjects"),
            tutorAvailability = snapshot.get<String>("tutorAvailability"),
            tutorMode = snapshot.get<String>("tutorMode"),
            applicationStatus = snapshot.get<String>("applicationStatus")
        )
    }

    suspend fun saveProfile(profile: CloudUserProfile) {
        firestore.collection(USERS).document(profile.uid).set(
            mapOf(
                "uid" to profile.uid,
                "email" to profile.email,
                "role" to profile.role.name,
                "nickname" to profile.nickname,
                "program" to profile.program,
                "yearLevel" to profile.yearLevel,
                "tutorBio" to profile.tutorBio,
                "tutorSubjects" to profile.tutorSubjects,
                "tutorAvailability" to profile.tutorAvailability,
                "tutorMode" to profile.tutorMode,
                "applicationStatus" to profile.applicationStatus
            )
        )
    }

    suspend fun updateNickname(uid: String, nickname: String, role: UserRole, tutorApproved: Boolean) {
        firestore.collection(USERS).document(uid).set(
            mapOf("nickname" to nickname),
            merge = true
        )
        if (role == UserRole.TUTOR && tutorApproved) {
            firestore.collection(TUTORS).document(uid).set(
                mapOf("name" to nickname),
                merge = true
            )
        }
    }

    suspend fun updateApprovedTutor(
        uid: String,
        nickname: String,
        bio: String,
        subjects: List<String>,
        availability: String,
        mode: String
    ) {
        firestore.collection(USERS).document(uid).set(
            mapOf(
                "tutorBio" to bio,
                "tutorSubjects" to subjects,
                "tutorAvailability" to availability,
                "tutorMode" to mode
            ),
            merge = true
        )
        firestore.collection(TUTORS).document(uid).set(
            mapOf(
                "name" to nickname,
                "bio" to bio,
                "subjects" to subjects,
                "availability" to availability,
                "mode" to mode
            ),
            merge = true
        )
    }

    suspend fun loadApprovedTutors(): List<Tutor> =
        firestore.collection(TUTORS).where { "approved" equalTo true }.get().documents.map { document ->
            Tutor(
                id = document.id,
                name = document.get<String>("name"),
                school = document.get<String>("school"),
                subjects = document.get<List<String>>("subjects"),
                rating = document.get<String>("rating"),
                bio = document.get<String>("bio"),
                availability = document.get<String>("availability"),
                mode = document.get<String>("mode")
            )
        }

    suspend fun loadRequests(uid: String, role: UserRole): List<TutorRequest> {
        val query = firestore.collection(REQUESTS).where {
            (if (role == UserRole.TUTOR) "tutorUid" else "studentUid") equalTo uid
        }
        return query.get().documents.map { document ->
            TutorRequest(
                id = document.id,
                studentName = document.get<String>("studentName"),
                tutorId = document.get<String>("tutorId"),
                tutorName = document.get<String>("tutorName"),
                subject = document.get<String>("subject"),
                topic = document.get<String>("topic"),
                details = document.get<String>("details"),
                preferredTime = document.get<String>("preferredTime"),
                status = RequestStatus.valueOf(document.get<String>("status")),
                declineReason = document.get<String>("declineReason")
            )
        }
    }

    suspend fun saveRequest(request: TutorRequest, studentUid: String, tutorUid: String): TutorRequest {
        val reference = firestore.collection(REQUESTS).document(kotlin.uuid.Uuid.random().toString())
        val cloudRequest = request.copy(id = reference.id)
        reference.set(
            requestData(cloudRequest, studentUid, tutorUid)
        )
        return cloudRequest
    }

    suspend fun updateRequest(request: TutorRequest) {
        firestore.collection(REQUESTS).document(request.id).set(
            mapOf(
                "status" to request.status.name,
                "declineReason" to request.declineReason
            ),
            merge = true
        )
    }

    suspend fun submitTutorApplication(application: TutorApplication) {
        firestore.collection(APPLICATIONS).document(application.uid).set(application.toMap())
        firestore.collection(USERS).document(application.uid).set(
            mapOf("applicationStatus" to application.status),
            merge = true
        )
    }

    suspend fun loadOwnApplication(uid: String): TutorApplication? =
        applicationFrom(firestore.collection(APPLICATIONS).document(uid).get())

    suspend fun loadPendingApplications(): List<TutorApplication> =
        firestore.collection(APPLICATIONS).where { "status" equalTo APPLICATION_PENDING }.get()
            .documents.mapNotNull(::applicationFrom)

    suspend fun reviewApplication(uid: String, approved: Boolean, reviewNote: String) {
        val application = loadOwnApplication(uid)
            ?: throw IllegalArgumentException("Tutor application not found.")
        val status = if (approved) APPLICATION_APPROVED else APPLICATION_REJECTED
        firestore.collection(APPLICATIONS).document(uid).set(
            mapOf("status" to status, "reviewNote" to reviewNote.trim()),
            merge = true
        )
        firestore.collection(USERS).document(uid).set(
            mapOf("applicationStatus" to status),
            merge = true
        )
        if (approved) {
            firestore.collection(TUTORS).document(uid).set(
                mapOf(
                    "uid" to uid,
                    "name" to application.nickname,
                    "school" to application.program,
                    "subjects" to application.subjects,
                    "rating" to "New tutor",
                    "bio" to application.bio,
                    "availability" to application.availability,
                    "mode" to application.mode,
                    "approved" to true
                )
            )
        }
    }

    suspend fun uploadApplicationFile(uid: String, documentType: String, fileName: String, bytes: ByteArray): String {
        require(bytes.isNotEmpty()) { "Choose a non-empty file." }
        require(bytes.size <= MAX_UPLOAD_BYTES) { "Each file must be 10 MB or smaller." }
        val safeName = fileName.substringAfterLast('\\').substringAfterLast('/').replace(Regex("[^A-Za-z0-9._-]"), "_")
        val path = "applications/$uid/$documentType-$safeName"
        val contentType = when {
            safeName.endsWith(".pdf", ignoreCase = true) -> "application/pdf"
            safeName.endsWith(".png", ignoreCase = true) -> "image/png"
            safeName.endsWith(".jpg", ignoreCase = true) ||
                safeName.endsWith(".jpeg", ignoreCase = true) -> "image/jpeg"
            else -> throw IllegalArgumentException("Only PDF, PNG, and JPEG files are accepted.")
        }
        Firebase.storage.reference(path).putData(bytes.toFirebaseStorageData(), FirebaseStorageMetadata(contentType = contentType))
        return path
    }

    suspend fun getApplicationFileUrl(path: String): String =
        Firebase.storage.reference(path).getDownloadUrl()

    private fun requestData(request: TutorRequest, studentUid: String, tutorUid: String) = mapOf(
        "studentUid" to studentUid,
        "tutorUid" to tutorUid,
        "studentName" to request.studentName,
        "tutorId" to request.tutorId,
        "tutorName" to request.tutorName,
        "subject" to request.subject,
        "topic" to request.topic,
        "details" to request.details,
        "preferredTime" to request.preferredTime,
        "status" to request.status.name,
        "declineReason" to request.declineReason
    )

    private fun TutorApplication.toMap() = mapOf(
        "uid" to uid,
        "nickname" to nickname,
        "email" to email,
        "program" to program,
        "yearLevel" to yearLevel,
        "bio" to bio,
        "subjects" to subjects,
        "availability" to availability,
        "mode" to mode,
        "enrollmentFilePath" to enrollmentFilePath,
        "academicRecordFilePath" to academicRecordFilePath,
        "status" to status,
        "reviewNote" to reviewNote
    )

    private fun applicationFrom(snapshot: dev.gitlive.firebase.firestore.DocumentSnapshot): TutorApplication? {
        if (!snapshot.exists) return null
        return TutorApplication(
            uid = snapshot.get<String>("uid"),
            nickname = snapshot.get<String>("nickname"),
            email = snapshot.get<String>("email"),
            program = snapshot.get<String>("program"),
            yearLevel = snapshot.get<String>("yearLevel"),
            bio = snapshot.get<String>("bio"),
            subjects = snapshot.get<List<String>>("subjects"),
            availability = snapshot.get<String>("availability"),
            mode = snapshot.get<String>("mode"),
            enrollmentFilePath = snapshot.get<String>("enrollmentFilePath"),
            academicRecordFilePath = snapshot.get<String>("academicRecordFilePath"),
            status = snapshot.get<String>("status"),
            reviewNote = snapshot.get<String>("reviewNote")
        )
    }

    private companion object {
        const val USERS = "users"
        const val TUTORS = "tutors"
        const val REQUESTS = "requests"
        const val APPLICATIONS = "tutorApplications"
        const val APPLICATION_PENDING = "PENDING"
        const val APPLICATION_APPROVED = "APPROVED"
        const val APPLICATION_REJECTED = "REJECTED"
        const val MAX_UPLOAD_BYTES = 10 * 1024 * 1024
    }
}
