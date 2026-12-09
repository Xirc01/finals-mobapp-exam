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
                404 -> false
                200 -> true
                else -> true
            }
        } catch (_: Exception) {
            true
        }
    }

    actual suspend fun fetchUserDisplayName(email: String): String = withContext(Dispatchers.IO) {
        if (email.isBlank()) return@withContext ""
        try {
            val docId = email.trim().lowercase().replace(".", "_")
            val url = URI.create("$BASE_URL/users/$docId?key=$API_KEY").toURL()
            val conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = "GET"
            if (conn.responseCode == 200) {
                val json = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()
                extractField(json, "displayName")
            } else {
                conn.disconnect()
                ""
            }
        } catch (_: Exception) {
            ""
        }
    }

    actual fun syncUser(email: String, name: String, role: String?) {
        if (email.isBlank()) return
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val docId = email.trim().lowercase().replace(".", "_")
                val url = URI.create("$BASE_URL/users/$docId?key=$API_KEY").toURL()
                val jsonBody = """
                    {
                      "fields": {
                        "email": { "stringValue": "$email" },
                        "displayName": { "stringValue": "$name" },
                        "role": { "stringValue": "${(role ?: "STUDENT").jsonEscaped()}" }
                      }
                    }
                """.trimIndent()
                sendHttpRequest(url, jsonBody, "PATCH")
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
        val cleanKey = email.ifBlank { name }.trim()
        if (cleanKey.isBlank()) return
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val docId = cleanKey.lowercase().replace(".", "_").replace(" ", "_")
                val url = URI.create("$BASE_URL/tutors/$docId?key=$API_KEY").toURL()
                val jsonBody = """
                    {
                      "fields": {
                        "id": { "stringValue": "$docId" },
                        "email": { "stringValue": "$email" },
                        "name": { "stringValue": "$name" },
                        "bio": { "stringValue": "$bio" },
                        "availability": { "stringValue": "$availability" },
                        "mode": { "stringValue": "$mode" },
                        "subjects": { "stringValue": "${subjects.joinToString(", ")}" },
                        "acceptingRequests": { "booleanValue": $acceptingRequests }
                      }
                    }
                """.trimIndent()
                sendHttpRequest(url, jsonBody, "PATCH")
            } catch (e: Exception) {
                println("FIRESTORE_TUTOR_SYNC_ERROR: ${e.message}")
            }
        }
    }

    actual suspend fun fetchRegisteredTutors(): List<Tutor> = withContext(Dispatchers.IO) {
        val userTutorsMap = mutableMapOf<String, Tutor>()

        try {
            // 1. Fetch active users with role == TUTOR from users collection
            val usersUrl = URI.create("$BASE_URL/users?key=$API_KEY").toURL()
            val connUsers = usersUrl.openConnection() as HttpURLConnection
            connUsers.requestMethod = "GET"
            if (connUsers.responseCode == 200) {
                val json = connUsers.inputStream.bufferedReader().use { it.readText() }
                connUsers.disconnect()
                parseUsersWithDetails(json).first.forEach { tutor ->
                    if (tutor.id.isNotBlank()) userTutorsMap[tutor.id.lowercase()] = tutor
                    if (tutor.name.isNotBlank()) userTutorsMap[tutor.name.lowercase()] = tutor
                }
            } else {
                connUsers.disconnect()
            }

            // 2. Enrich with saved tutor profiles from tutors collection
            val tutorsUrl = URI.create("$BASE_URL/tutors?key=$API_KEY").toURL()
            val connTutors = tutorsUrl.openConnection() as HttpURLConnection
            connTutors.requestMethod = "GET"
            if (connTutors.responseCode == 200) {
                val json = connTutors.inputStream.bufferedReader().use { it.readText() }
                connTutors.disconnect()
                val tutorsFromCollection = parseTutorsFromResponse(json)
                for (detailedTutor in tutorsFromCollection) {
                    val keyById = detailedTutor.id.trim().lowercase()
                    val keyByName = detailedTutor.name.trim().lowercase()
                    
                    val existing = userTutorsMap[keyById] ?: userTutorsMap[keyByName]

                    if (existing != null) {
                        val enriched = existing.copy(
                            subjects = if (detailedTutor.subjects.isNotEmpty()) detailedTutor.subjects else existing.subjects,
                            bio = detailedTutor.bio.ifBlank { existing.bio },
                            availability = detailedTutor.availability.ifBlank { existing.availability },
                            mode = detailedTutor.mode.ifBlank { existing.mode },
                            acceptingRequests = detailedTutor.acceptingRequests
                        )
                        userTutorsMap[existing.id.lowercase()] = enriched
                        userTutorsMap[existing.name.lowercase()] = enriched
                    } else if (detailedTutor.name.isNotBlank()) {
                        userTutorsMap[keyById.ifBlank { keyByName }] = detailedTutor
                    }
                }
            } else {
                connTutors.disconnect()
            }
        } catch (_: Exception) {}
        userTutorsMap.values.distinctBy { it.name.lowercase() }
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
                val docId = request.id.trim().replace(".", "_")
                val url = URI.create("$BASE_URL/requests/$docId?key=$API_KEY").toURL()
                val jsonBody = """
                    {
                      "fields": {
                        "id": { "stringValue": "${request.id.jsonEscaped()}" },
                        "studentName": { "stringValue": "${request.studentName.jsonEscaped()}" },
                        "tutorId": { "stringValue": "${request.tutorId.jsonEscaped()}" },
                        "tutorName": { "stringValue": "${request.tutorName.jsonEscaped()}" },
                        "subject": { "stringValue": "${request.subject.jsonEscaped()}" },
                        "topic": { "stringValue": "${request.topic.jsonEscaped()}" },
                        "details": { "stringValue": "${request.details.jsonEscaped()}" },
                        "preferredTime": { "stringValue": "${request.preferredTime.jsonEscaped()}" },
                        "status": { "stringValue": "${request.status.name.jsonEscaped()}" },
                        "declineReason": { "stringValue": "${request.declineReason.jsonEscaped()}" },
                        "transactionId": { "stringValue": "${request.transactionId.jsonEscaped()}" }
                      }
                    }
                """.trimIndent()
                sendHttpRequest(url, jsonBody, "PATCH")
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
                        declineReason = document.get("declineReason")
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

    private fun sendHttpRequest(url: URL, jsonBody: String, method: String = "POST") {
        val conn = url.openConnection() as HttpURLConnection
        try {
            conn.requestMethod = method
        } catch (_: Exception) {
            conn.requestMethod = "POST"
            conn.setRequestProperty("X-HTTP-Method-Override", method)
        }
        conn.setRequestProperty("Content-Type", "application/json")
        conn.doOutput = true
        conn.outputStream.use { os ->
            os.write(jsonBody.toByteArray(Charsets.UTF_8))
        }
        val responseCode = conn.responseCode
        println("FIRESTORE_SYNC_HTTP: $method ${url.path} -> Response $responseCode")
        conn.disconnect()
    }

    private fun parseUsersWithDetails(json: String): Triple<List<Tutor>, Set<String>, Set<String>> {
        val tutors = mutableListOf<Tutor>()
        val activeIds = mutableSetOf<String>()
        val activeNames = mutableSetOf<String>()
        try {
            val docs = json.split("projects/$PROJECT_ID/databases/(default)/documents/users/")
            for (doc in docs.drop(1)) {
                val email = extractField(doc, "email")
                val name = extractField(doc, "displayName")
                val role = extractField(doc, "role")
                val docId = email.trim().lowercase().replace(".", "_")

                if (docId.isNotBlank()) activeIds.add(docId)
                if (name.isNotBlank()) activeNames.add(name)

                if (role.equals("TUTOR", ignoreCase = true) && name.isNotBlank()) {
                    tutors.add(
                        Tutor(
                            id = docId,
                            name = name,
                            school = "UB - Peer Tutor",
                            subjects = emptyList(),
                            rating = "5.0",
                            bio = "Registered Peer Tutor at UB.",
                            availability = "Mon, Wed, Fri · 9:00 AM - 5:00 PM",
                            mode = "Both"
                        )
                    )
                }
            }
        } catch (_: Exception) {}
        return Triple(tutors, activeIds, activeNames)
    }

    private fun parseTutorsFromResponse(json: String): List<Tutor> {
        val tutors = mutableListOf<Tutor>()
        try {
            val docs = json.split("projects/$PROJECT_ID/databases/(default)/documents/tutors/")
            for (doc in docs.drop(1)) {
                val id = extractField(doc, "id").ifBlank { doc.substringBefore("\"") }
                val name = extractField(doc, "name")
                val bio = extractField(doc, "bio")
                val availability = extractField(doc, "availability")
                val mode = extractField(doc, "mode")
                val subStr = extractField(doc, "subjects")
                val acceptingRequests = extractFieldBoolean(doc, "acceptingRequests")
                val subjects = subStr.split(",").map { it.trim() }.filter { it.isNotBlank() }

                if (name.isNotBlank() && id.isNotBlank()) {
                    tutors.add(
                        Tutor(
                            id = id,
                            name = name,
                            school = "UB - Peer Tutor",
                            subjects = subjects,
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
            val docs = json.split("projects/$PROJECT_ID/databases/(default)/documents/requests/")
            for (doc in docs.drop(1)) {
                val id = extractField(doc, "id").ifBlank { doc.substringBefore("\"") }
                val studentName = extractField(doc, "studentName")
                val tutorId = extractField(doc, "tutorId")
                val tutorName = extractField(doc, "tutorName")
                val subject = extractField(doc, "subject")
                val topic = extractField(doc, "topic")
                val details = extractField(doc, "details")
                val preferredTime = extractField(doc, "preferredTime")
                val statusStr = extractField(doc, "status")
                val declineReason = extractField(doc, "declineReason")
                val transactionId = extractField(doc, "transactionId")

                val status = runCatching { RequestStatus.valueOf(statusStr.trim().uppercase()) }
                    .getOrDefault(RequestStatus.OPEN)

                if (id.isNotBlank() && studentName.isNotBlank()) {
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
                            transactionId = transactionId
                        )
                    )
                }
            }
        } catch (_: Exception) {}
        return requests
    }

    private fun extractField(jsonBlock: String, fieldName: String): String {
        val pattern = "\"$fieldName\"\\s*:\\s*\\{\\s*\"stringValue\"\\s*:\\s*\"([^\"]*)\""
        val match = Regex(pattern).find(jsonBlock)
        return match?.groupValues?.get(1)?.trim() ?: ""
    }

    private fun extractFieldBoolean(jsonBlock: String, fieldName: String): Boolean {
        val pattern = "\"$fieldName\"\\s*:\\s*\\{\\s*\"booleanValue\"\\s*:\\s*(true|false)"
        val match = Regex(pattern, RegexOption.IGNORE_CASE).find(jsonBlock)
        return match?.groupValues?.get(1)?.lowercase() != "false"
    }

    private fun String.jsonEscaped(): String = buildString {
        for (character in this@jsonEscaped) {
            when (character) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                '\n' -> append("\\r")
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
