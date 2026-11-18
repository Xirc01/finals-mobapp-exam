package compose.project.tutorapp.data.remote.firebase

import compose.project.tutorapp.domain.model.TutorRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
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
                val docId = request.id
                val url = URL("$BASE_URL/requests?documentId=$docId&key=$API_KEY")
                val jsonBody = """
                    {
                      "fields": {
                        "id": { "stringValue": "${request.id}" },
                        "studentName": { "stringValue": "${request.studentName}" },
                        "tutorId": { "stringValue": "${request.tutorId}" },
                        "tutorName": { "stringValue": "${request.tutorName}" },
                        "subject": { "stringValue": "${request.subject}" },
                        "topic": { "stringValue": "${request.topic}" },
                        "details": { "stringValue": "${request.details}" },
                        "preferredTime": { "stringValue": "${request.preferredTime}" },
                        "status": { "stringValue": "${request.status.name}" },
                        "declineReason": { "stringValue": "${request.declineReason}" }
                      }
                    }
                """.trimIndent()
                sendHttpRequest(url, jsonBody)
            } catch (e: Exception) {
                println("FIRESTORE_REQUEST_SYNC_ERROR: ${e.message}")
            }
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
}
