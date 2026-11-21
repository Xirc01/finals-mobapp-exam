package compose.project.tutorapp.data.remote.firebase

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
import java.net.URL

actual object FirestoreSync {
    private const val PROJECT_ID = "project-peer-tutor"
    private const val API_KEY = "AIzaSyBriQ0lTfYNncJtKoFeElBaelzhXiM9ubk"
    private const val BASE_URL = "https://firestore.googleapis.com/v1/projects/$PROJECT_ID/databases/(default)/documents"

    actual suspend fun checkUserExists(email: String): Boolean = withContext(Dispatchers.IO) {
        if (email.isBlank()) return@withContext false
        try {
            val docId = email.trim().lowercase().replace(".", "_")
            val url = URL("$BASE_URL/users/$docId?key=$API_KEY")
            val conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = "GET"
            val responseCode = conn.responseCode
            conn.disconnect()
            responseCode == 200
        } catch (_: Exception) {
            false
        }
    }

    actual fun syncUser(email: String, name: String, role: String?) {
        if (email.isBlank()) return
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val docId = email.trim().lowercase().replace(".", "_")
                val url = URL("$BASE_URL/users?documentId=$docId&key=$API_KEY")
                val jsonBody = """
                    {
                      "fields": {
                        "email": { "stringValue": "$email" },
                        "displayName": { "stringValue": "$name" },
                        "role": { "stringValue": "${role ?: "STUDENT"}" }
                      }
                    }
                """.trimIndent()
                sendHttpRequest(url, jsonBody)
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
        mode: String
    ) {
        if (email.isBlank()) return
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val docId = email.trim().lowercase().replace(".", "_")
                val url = URL("$BASE_URL/tutors?documentId=$docId&key=$API_KEY")
                val jsonBody = """
                    {
                      "fields": {
                        "id": { "stringValue": "$docId" },
                        "email": { "stringValue": "$email" },
                        "name": { "stringValue": "$name" },
                        "bio": { "stringValue": "$bio" },
                        "availability": { "stringValue": "$availability" },
                        "mode": { "stringValue": "$mode" },
                        "subjects": { "stringValue": "${subjects.joinToString(", ")}" }
                      }
                    }
                """.trimIndent()
                sendHttpRequest(url, jsonBody)
            } catch (e: Exception) {
                println("FIRESTORE_TUTOR_SYNC_ERROR: ${e.message}")
            }
        }
    }

    actual suspend fun fetchRegisteredTutors(): List<Tutor> = withContext(Dispatchers.IO) {
        try {
            val url = URL("$BASE_URL/tutors?key=$API_KEY")
            val conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = "GET"
            if (conn.responseCode == 200) {
                val responseText = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()
                parseTutorsFromResponse(responseText)
            } else {
                conn.disconnect()
                emptyList()
            }
        } catch (e: Exception) {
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
                    "declineReason" to request.declineReason
                )
                val encodedFields = fields.entries.joinToString(",") { (key, value) ->
                    "\"${key.jsonEscaped()}\":{\"stringValue\":\"${value.jsonEscaped()}\"}"
                }
                val documentName =
                    "projects/$PROJECT_ID/databases/(default)/documents/requests/${request.id.jsonEscaped()}"
                val jsonBody = """{"writes":[{"update":{"name":"$documentName","fields":{$encodedFields}}}]}"""
                sendHttpRequest(URL("$BASE_URL:commit?key=$API_KEY"), jsonBody)
            } catch (e: Exception) {
                println("FIRESTORE_REQUEST_SYNC_ERROR: ${e.message}")
            }
        }
    }

    actual fun observeStudentRequests(studentName: String): Flow<List<TutorRequest>> =
        Firebase.firestore.collection("requests")
            .where { "studentName" equalTo studentName }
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
                            mode = mode.ifBlank { "Both" }
                        )
                    )
                }
            }
        } catch (_: Exception) {}
        return tutors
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
