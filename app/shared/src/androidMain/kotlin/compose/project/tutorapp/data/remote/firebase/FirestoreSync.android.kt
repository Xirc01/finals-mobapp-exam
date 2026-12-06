package compose.project.tutorapp.data.remote.firebase

import compose.project.tutorapp.data.local.getCurrentActivity
import compose.project.tutorapp.domain.model.RequestStatus
import compose.project.tutorapp.domain.model.Tutor
import compose.project.tutorapp.domain.model.TutorRequest
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.firestore.firestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import kotlin.system.exitProcess

actual object FirestoreSync {
    private const val PROJECT_ID = "project-peer-tutor-37d06"
    private const val API_KEY = "AIzaSyCquOLfDu5OlYyglKUbKuph8Qn0mBhmmGw"
    private const val BASE_URL = "https://firestore.googleapis.com/v1/projects/$PROJECT_ID/databases/(default)/documents"

    actual suspend fun checkUserExists(email: String): Boolean = withContext(Dispatchers.IO) {
        if (email.isBlank()) return@withContext false
        try {
            val docId = email.trim().lowercase().replace(".", "_")
            val url = URI.create("$BASE_URL/users/$docId?key=$API_KEY").toURL()
            val conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = "GET"
            val responseCode = conn.responseCode
            conn.disconnect()
            when (responseCode) {
                404 -> false // Account deleted from Firebase Console
                200 -> true  // Active account in database
                else -> true
            }
        } catch (_: Exception) {
            true // Network/Wi-Fi off, keep logged in for offline mode!
        }
    }

    actual fun syncUser(email: String, name: String, role: String?) {
        if (email.isBlank()) return
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val docId = email.trim().lowercase().replace(".", "_")
                val jsonBody = """
                    {
                      "writes": [{
                        "update": {
                          "name": "projects/$PROJECT_ID/databases/(default)/documents/users/$docId",
                          "fields": {
                            "email": { "stringValue": "${email.jsonEscaped()}" },
                            "displayName": { "stringValue": "${name.jsonEscaped()}" },
                            "role": { "stringValue": "${(role ?: "STUDENT").jsonEscaped()}" }
                          }
                        },
                        "updateMask": {
                          "fieldPaths": ["email", "displayName", "role"]
                        }
                      }]
                    }
                """.trimIndent()
                sendHttpRequest(URI.create("$BASE_URL:commit?key=$API_KEY").toURL(), jsonBody)
            } catch (e: Exception) {
                println("FIRESTORE_USER_SYNC_ERROR: ${e.message}")
            }
        }
    }

    actual fun syncTutorProfile(
        email: String,
        name: String,
        bio: String,
        subjects: List<String>,
        availability: String,
        mode: String,
        acceptingRequests: Boolean
    ) {
        if (email.isBlank()) return
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val docId = email.trim().lowercase().replace(".", "_")
                val documentName =
                    "projects/$PROJECT_ID/databases/(default)/documents/tutors/${docId.jsonEscaped()}"
                val jsonBody = """
                    {
                      "writes": [{
                        "update": {
                          "name": "$documentName",
                          "fields": {
                            "id": { "stringValue": "${docId.jsonEscaped()}" },
                            "email": { "stringValue": "${email.jsonEscaped()}" },
                            "name": { "stringValue": "${name.jsonEscaped()}" },
                            "bio": { "stringValue": "${bio.jsonEscaped()}" },
                            "availability": { "stringValue": "${availability.jsonEscaped()}" },
                            "mode": { "stringValue": "${mode.jsonEscaped()}" },
                            "subjects": { "stringValue": "${subjects.joinToString(", ").jsonEscaped()}" },
                            "acceptingRequests": { "booleanValue": $acceptingRequests }
                          }
                        }
                      }]
                    }
                """.trimIndent()
                sendHttpRequest(URI.create("$BASE_URL:commit?key=$API_KEY").toURL(), jsonBody)
            } catch (e: Exception) {
                println("FIRESTORE_TUTOR_SYNC_ERROR: ${e.message}")
            }
        }
    }

    actual suspend fun fetchRegisteredTutors(): List<Tutor> = withContext(Dispatchers.IO) {
        val registeredTutors = mutableListOf<Tutor>()
        val tutorProfiles = mutableListOf<Tutor>()
        val usersUrl = URI.create("$BASE_URL/users?key=$API_KEY").toURL()
        val connUsers = usersUrl.openConnection() as HttpURLConnection
        connUsers.requestMethod = "GET"
        try {
            check(connUsers.responseCode == 200) { "Couldn't load registered users." }
            val json = connUsers.inputStream.bufferedReader().use { it.readText() }
            registeredTutors.addAll(parseUsersFromResponse(json))
        } finally {
            connUsers.disconnect()
        }

        val tutorsUrl = URI.create("$BASE_URL/tutors?key=$API_KEY").toURL()
        val connTutors = tutorsUrl.openConnection() as HttpURLConnection
        connTutors.requestMethod = "GET"
        try {
            check(connTutors.responseCode == 200) { "Couldn't load tutor profiles." }
            val json = connTutors.inputStream.bufferedReader().use { it.readText() }
            tutorProfiles.addAll(parseTutorsFromResponse(json))
        } finally {
            connTutors.disconnect()
        }
        val profilesById = tutorProfiles.associateBy { it.id.lowercase() }
        registeredTutors
            .map { tutor -> profilesById[tutor.id.lowercase()] ?: tutor }
            .distinctBy { it.id.lowercase() }
    }

    actual suspend fun fetchRequestsFromFirestore(): List<TutorRequest> = withContext(Dispatchers.IO) {
        try {
            val url = URI.create("$BASE_URL/requests?key=$API_KEY").toURL()
            val conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = "GET"
            if (conn.responseCode == 200) {
                val json = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()
                parseRequestsFromResponse(json)
            } else {
                conn.disconnect()
                emptyList()
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    actual fun syncRequest(request: TutorRequest) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val fields = mapOf(
                    "id" to request.id,
                    "studentName" to request.studentName,
                    "tutorId" to request.tutorId,
                    "tutorName" to request.tutorName,
                    "subject" to request.subject,
                    "topic" to request.topic,
                    "details" to request.details,
                    "preferredTime" to request.preferredTime,
                    "status" to request.status.name,
                    "declineReason" to request.declineReason,
                    "transactionId" to request.transactionId,
                    "studentId" to request.studentId
                )
                val encodedFields = fields.entries.joinToString(",") { (key, value) ->
                    "\"${key.jsonEscaped()}\":{\"stringValue\":\"${value.jsonEscaped()}\"}"
                }
                val createdAtField = "\"createdAt\":{\"integerValue\":\"${request.createdAt}\"}"
                val documentName =
                    "projects/$PROJECT_ID/databases/(default)/documents/requests/${request.id.jsonEscaped()}"
                val jsonBody = """{"writes":[{"update":{"name":"$documentName","fields":{$encodedFields,$createdAtField}}}]}"""
                sendHttpRequest(URI.create("$BASE_URL:commit?key=$API_KEY").toURL(), jsonBody)
            } catch (e: Exception) {
                println("FIRESTORE_REQUEST_SYNC_ERROR: ${e.message}")
            }
        }
    }

    actual fun observeStudentRequests(studentId: String): Flow<List<TutorRequest>> =
        Firebase.firestore.collection("requests")
            .where { "studentId" equalTo studentId }
            .snapshots
            .map { snapshot ->
                snapshot.documents.map { document ->
                    TutorRequest(
                        id = document.get("id"),
                        studentName = document.get("studentName"),
                        tutorId = document.get("tutorId"),
                        tutorName = document.get("tutorName"),
                        subject = document.get("subject"),
                        topic = document.get("topic"),
                        details = document.get("details"),
                        preferredTime = document.get("preferredTime"),
                        status = RequestStatus.valueOf(document.get("status")),
                        declineReason = document.get("declineReason"),
                        createdAt = runCatching { document.get<Long>("createdAt") }.getOrDefault(0L),
                        studentId = runCatching { document.get<String>("studentId") }.getOrDefault("")
                    )
                }
            }

    actual fun exitApp() {
        try {
            getCurrentActivity().finishAffinity()
        } catch (_: Exception) {
            exitProcess(0)
        }
    }

    private fun sendHttpRequest(url: URL, jsonBody: String) {
        val conn = url.openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.setRequestProperty("Content-Type", "application/json")
        conn.doOutput = true
        conn.outputStream.use { os ->
            os.write(jsonBody.toByteArray(Charsets.UTF_8))
        }
        val responseCode = conn.responseCode
        println("FIRESTORE_SYNC_HTTP: POST ${url.path} -> Response $responseCode")
        conn.disconnect()
    }

    private fun parseUsersFromResponse(json: String): List<Tutor> {
        val tutors = mutableListOf<Tutor>()
        try {
            val docs = json.split("{\n      \"name\": \"")
            for (doc in docs.drop(1)) {
                val role = doc.substringAfter("\"role\": {\n          \"stringValue\": \"").substringBefore("\"")
                if (role.equals("TUTOR", ignoreCase = true)) {
                    val email = doc.substringAfter("\"email\": {\n          \"stringValue\": \"").substringBefore("\"")
                    val name = doc.substringAfter("\"displayName\": {\n          \"stringValue\": \"").substringBefore("\"")
                    val docId = email.trim().lowercase().replace(".", "_")
                    
                    if (name.isNotBlank() && !name.startsWith("{")) {
                        tutors.add(
                            Tutor(
                                id = docId,
                                name = name,
                                school = "University of Baguio",
                                subjects = listOf("Mathematics", "Physics", "Computer Science"),
                                rating = "5.0",
                                bio = "Registered Peer Tutor at UB.",
                                availability = "Mon, Wed, Fri · 9:00 AM - 5:00 PM",
                                mode = "Both"
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {}
        return tutors
    }

    private fun parseTutorsFromResponse(json: String): List<Tutor> {
        val tutors = mutableListOf<Tutor>()
        try {
            val docs = json.split("{\n      \"name\": \"")
            for (doc in docs.drop(1)) {
                val id = doc.substringAfter("\"id\": {\n          \"stringValue\": \"").substringBefore("\"")
                val name = doc.substringAfter("\"name\": {\n          \"stringValue\": \"").substringBefore("\"")
                val bio = doc.substringAfter("\"bio\": {\n          \"stringValue\": \"").substringBefore("\"")
                val availability = doc.substringAfter("\"availability\": {\n          \"stringValue\": \"").substringBefore("\"")
                val mode = doc.substringAfter("\"mode\": {\n          \"stringValue\": \"").substringBefore("\"")
                val subStr = doc.substringAfter("\"subjects\": {\n          \"stringValue\": \"").substringBefore("\"")
                val acceptingStr = doc.substringAfter("\"acceptingRequests\": {\n          \"booleanValue\": ", "")
                    .substringBefore("\n")
                    .substringBefore(",")
                    .substringBefore("}")
                    .trim()
                val acceptingRequests = acceptingStr != "false"
                val subjects = subStr.split(",").map { it.trim() }.filter { it.isNotBlank() }

                if (name.isNotBlank() && id.isNotBlank()) {
                    tutors.add(
                        Tutor(
                            id = id,
                            name = name,
                            school = "UB - Peer Tutor",
                            subjects = if (subjects.isEmpty()) listOf("Peer Tutoring") else subjects,
                            rating = "5.0",
                            bio = bio.ifBlank { "Registered Peer Tutor at UB." },
                            availability = availability.ifBlank { "Mon, Wed, Fri · 9:00 AM - 5:00 PM" },
                            mode = mode.ifBlank { "Both" },
                            acceptingRequests = acceptingRequests
                        )
                    )
                }
            }
        } catch (_: Exception) {}
        return tutors
    }

    private fun parseRequestsFromResponse(json: String): List<TutorRequest> {
        val requests = mutableListOf<TutorRequest>()
        try {
            val docs = json.split("{\n      \"name\": \"")
            for (doc in docs.drop(1)) {
                val id = doc.substringAfter("\"id\": {\n          \"stringValue\": \"").substringBefore("\"")
                val studentName = doc.substringAfter("\"studentName\": {\n          \"stringValue\": \"").substringBefore("\"")
                val tutorId = doc.substringAfter("\"tutorId\": {\n          \"stringValue\": \"").substringBefore("\"")
                val tutorName = doc.substringAfter("\"tutorName\": {\n          \"stringValue\": \"").substringBefore("\"")
                val subject = doc.substringAfter("\"subject\": {\n          \"stringValue\": \"").substringBefore("\"")
                val topic = doc.substringAfter("\"topic\": {\n          \"stringValue\": \"").substringBefore("\"")
                val details = doc.substringAfter("\"details\": {\n          \"stringValue\": \"").substringBefore("\"")
                val preferredTime = doc.substringAfter("\"preferredTime\": {\n          \"stringValue\": \"").substringBefore("\"")
                val statusStr = doc.substringAfter("\"status\": {\n          \"stringValue\": \"").substringBefore("\"")
                val declineReason = doc.substringAfter("\"declineReason\": {\n          \"stringValue\": \"").substringBefore("\"")
                val createdAtStr = doc.substringAfter("\"createdAt\": {\n          \"integerValue\": \"").substringBefore("\"")
                val studentId = doc.substringAfter("\"studentId\": {\n          \"stringValue\": \"", "").substringBefore("\"")

                val status = runCatching { RequestStatus.valueOf(statusStr) }
                    .getOrDefault(RequestStatus.OPEN)

                val createdAt = createdAtStr.toLongOrNull() ?: 0L

                if (id.isNotBlank() && studentName.isNotBlank() && !id.startsWith("{")) {
                    requests.add(
                        TutorRequest(
                            id = id,
                            studentName = studentName,
                            tutorId = tutorId,
                            tutorName = tutorName,
                            subject = subject,
                            topic = topic,
                            details = details,
                            preferredTime = preferredTime,
                            status = status,
                            declineReason = declineReason,
                            createdAt = createdAt,
                            studentId = studentId
                        )
                    )
                }
            }
        } catch (_: Exception) {}
        return requests
    }

    private fun String.jsonEscaped(): String = buildString {
        for (character in this@jsonEscaped) {
            when (character) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (character < ' ') {
                    append("\\u")
                    append(character.code.toString(16).padStart(4, '0'))
                } else {
                    append(character)
                }
            }
        }
    }
}
