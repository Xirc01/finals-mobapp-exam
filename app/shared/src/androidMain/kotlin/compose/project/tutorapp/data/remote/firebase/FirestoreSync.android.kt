package compose.project.tutorapp.data.remote.firebase

import compose.project.tutorapp.domain.model.RequestStatus
import compose.project.tutorapp.domain.model.TutorRequest
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.firestore.firestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.net.HttpURLConnection
import java.net.URL

actual object FirestoreSync {
    private const val PROJECT_ID = "project-peer-tutor"
    private const val API_KEY = "AIzaSyBriQ0lTfYNncJtKoFeElBaelzhXiM9ubk"
    private const val BASE_URL = "https://firestore.googleapis.com/v1/projects/$PROJECT_ID/databases/(default)/documents"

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
