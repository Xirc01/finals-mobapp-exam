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
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

actual object FirestoreSync {
    private const val PROJECT_ID = "project-peer-tutor"
    private const val API_KEY = "AIzaSyBriQ0lTfYNncJtKoFeElBaelzhXiM9ubk"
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
            responseCode == 200
        } catch (_: Exception) {
            false
        }
    }

    actual fun syncUser(email: String, name: String, role: String) {
        if (email.isBlank()) return
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val docId = email.trim().lowercase().replace(".", "_")
                val url = URI.create("$BASE_URL:commit?key=$API_KEY").toURL()
                val jsonBody = """
                    {
                      "writes": [{
                        "update": {
                          "name": "projects/$PROJECT_ID/databases/(default)/documents/users/$docId",
                          "fields": {
                            "email": { "stringValue": "${email.jsonEscaped()}" },
                            "displayName": { "stringValue": "${name.jsonEscaped()}" },
                            "role": { "stringValue": "${role.jsonEscaped()}" }
                          }
                        },
                        "updateMask": {
                          "fieldPaths": ["email", "displayName", "role"]
                        }
                      }]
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
                val url = URI.create("$BASE_URL/tutors?documentId=$docId&key=$API_KEY").toURL()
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
        val registeredTutors = mutableListOf<Tutor>()
        val tutorProfiles = mutableListOf<Tutor>()
        try {
            val usersUrl = URI.create("$BASE_URL/users?key=$API_KEY").toURL()
            val connUsers = usersUrl.openConnection() as HttpURLConnection
            connUsers.requestMethod = "GET"
            if (connUsers.responseCode == 200) {
                val json = connUsers.inputStream.bufferedReader().use { it.readText() }
                connUsers.disconnect()
                registeredTutors.addAll(parseUsersFromResponse(json))
            } else {
                connUsers.disconnect()
            }

            val tutorsUrl = URI.create("$BASE_URL/tutors?key=$API_KEY").toURL()
            val connTutors = tutorsUrl.openConnection() as HttpURLConnection
            connTutors.requestMethod = "GET"
            if (connTutors.responseCode == 200) {
                val json = connTutors.inputStream.bufferedReader().use { it.readText() }
                connTutors.disconnect()
                tutorProfiles.addAll(parseTutorsFromResponse(json))
            } else {
                connTutors.disconnect()
            }
        } catch (_: Exception) {}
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
                repeat(5) { attempt ->
                    val current = fetchRequestVersion(request.id)
                    val status = mergeRequestStatusForSync(current?.status, request.status)
                    val isCreate = current == null
                    val fields = if (isCreate) {
                        request.toFirestoreFields()
                    } else {
                        val statusFields = mutableListOf(
                            "\"status\":{\"stringValue\":\"${status.name}\"}"
                        )
                        if (status == RequestStatus.DECLINED && status == request.status) {
                            statusFields += "\"declineReason\":{\"stringValue\":\"${request.declineReason.jsonEscaped()}\"}"
                        }
                        statusFields.joinToString(",")
                    }
                    val documentName =
                        "projects/$PROJECT_ID/databases/(default)/documents/requests/${request.id.jsonEscaped()}"
                    val precondition = when {
                        isCreate -> ""","currentDocument":{"exists":false}"""
                        else -> ""","currentDocument":{"updateTime":"${current.updateTime}"}"""
                    }
                    val updateMask = if (isCreate) {
                        ""
                    } else if (status == RequestStatus.DECLINED && status == request.status) {
                        ""","updateMask":{"fieldPaths":["status","declineReason"]}"""
                    } else {
                        ""","updateMask":{"fieldPaths":["status"]}"""
                    }
                    val jsonBody =
                        """{"writes":[{"update":{"name":"$documentName","fields":{$fields}}$updateMask$precondition}]}"""
                    val result = sendCommitRequest(jsonBody)
                    if (result.code in 200..299) return@launch
                    if (attempt < 4 && (
                            result.code == 409 ||
                                result.code == 400 && result.body.contains("FAILED_PRECONDITION")
                            )
                    ) {
                        return@repeat
                    }
                    throw IOException("Firestore request sync failed (${result.code}): ${result.body}")
                }
                throw IOException("Firestore request sync could not apply the latest request status.")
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

    private data class RemoteRequestVersion(
        val updateTime: String,
        val status: RequestStatus
    )

    private data class CommitResult(val code: Int, val body: String)

    private fun fetchRequestVersion(requestId: String): RemoteRequestVersion? {
        val url = URI.create("$BASE_URL/requests/${requestId.jsonEscaped()}?key=$API_KEY").toURL()
        val conn = url.openConnection() as HttpURLConnection
        conn.requestMethod = "GET"
        val code = conn.responseCode
        if (code == HttpURLConnection.HTTP_NOT_FOUND) {
            conn.disconnect()
            return null
        }
        val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
            ?.bufferedReader()
            ?.use { it.readText() }
            .orEmpty()
        conn.disconnect()
        if (code !in 200..299) {
            throw IOException("Firestore request read failed ($code): $body")
        }
        val updateTime = Regex(""""updateTime"\s*:\s*"([^"]+)"""")
            .find(body)?.groupValues?.get(1)
            ?: throw IOException("Firestore request response did not contain updateTime.")
        val statusName = Regex(""""status"\s*:\s*\{\s*"stringValue"\s*:\s*"([^"]+)"""")
            .find(body)?.groupValues?.get(1)
            ?: throw IOException("Firestore request response did not contain status.")
        val status = runCatching { RequestStatus.valueOf(statusName) }.getOrElse {
            throw IOException("Firestore request has an unknown status: $statusName")
        }
        return RemoteRequestVersion(updateTime, status)
    }

    private fun sendCommitRequest(jsonBody: String): CommitResult {
        val url = URI.create("$BASE_URL:commit?key=$API_KEY").toURL()
        val conn = url.openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.setRequestProperty("Content-Type", "application/json")
        conn.doOutput = true
        conn.outputStream.use { it.write(jsonBody.toByteArray(Charsets.UTF_8)) }
        val code = conn.responseCode
        val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
            ?.bufferedReader()
            ?.use { it.readText() }
            .orEmpty()
        conn.disconnect()
        return CommitResult(code, body)
    }

    private fun TutorRequest.toFirestoreFields(): String =
        listOf(
            "id" to id,
            "studentName" to studentName,
            "tutorId" to tutorId,
            "tutorName" to tutorName,
            "subject" to subject,
            "topic" to topic,
            "details" to details,
            "preferredTime" to preferredTime,
            "status" to status.name,
            "declineReason" to declineReason
        ).joinToString(",") { (key, value) ->
            "\"${key.jsonEscaped()}\":{\"stringValue\":\"${value.jsonEscaped()}\"}"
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
                                school = "UB - Honor Society",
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
                val statusStr = Regex(""""status"\s*:\s*\{\s*"stringValue"\s*:\s*"([^"]+)"""")
                    .find(doc)?.groupValues?.get(1)
                val declineReason = doc.substringAfter("\"declineReason\": {\n          \"stringValue\": \"").substringBefore("\"")

                val status = statusStr?.let {
                    runCatching { RequestStatus.valueOf(it) }.getOrNull()
                } ?: continue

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
                            declineReason = declineReason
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
