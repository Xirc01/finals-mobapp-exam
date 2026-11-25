package compose.project.tutorapp.data.repository

import compose.project.tutorapp.data.local.AppStorage
import compose.project.tutorapp.data.local.RecordCodec
import compose.project.tutorapp.domain.model.RequestStatus
import compose.project.tutorapp.domain.model.TutorRequest
import compose.project.tutorapp.domain.repository.RequestRepository
import kotlin.random.Random

class RequestRepositoryImpl(private val storage: AppStorage) : RequestRepository {
    override fun getRequests(): List<TutorRequest> =
        RecordCodec.decode(storage.get(KEY_REQUEST_IDS).orEmpty()).orEmpty().mapNotNull { id ->
            val fields = storage.get("$KEY_REQUESTS.$id")?.let(RecordCodec::decode)
                ?.takeIf { it.size >= 10 } ?: return@mapNotNull null
            val status = runCatching { RequestStatus.valueOf(fields[8]) }.getOrNull()
                ?: return@mapNotNull null
            TutorRequest(
                id = fields[0],
                studentName = fields[1],
                tutorId = fields[2],
                tutorName = fields[3],
                subject = fields[4],
                topic = fields[5],
                details = fields[6],
                preferredTime = fields[7],
                status = status,
                declineReason = fields[9],
                transactionId = fields.getOrNull(10).orEmpty(),
                createdAt = fields.getOrNull(11)?.toLongOrNull() ?: 0L,
                studentId = fields.getOrNull(12).orEmpty()
            )
        }

    override fun saveRequests(requests: List<TutorRequest>) {
        val previousIds = RecordCodec.decode(storage.get(KEY_REQUEST_IDS).orEmpty()).orEmpty()
        val currentIds = requests.map { it.id }
        requests.forEach { request ->
            storage.put(
                "$KEY_REQUESTS.${request.id}",
                RecordCodec.encode(
                    listOf(
                        request.id,
                        request.studentName,
                        request.tutorId,
                        request.tutorName,
                        request.subject,
                        request.topic,
                        request.details,
                        request.preferredTime,
                        request.status.name,
                        request.declineReason,
                        request.transactionId,
                        request.createdAt.toString(),
                        request.studentId
                    )
                )
            )
        }
        storage.put(KEY_REQUEST_IDS, RecordCodec.encode(currentIds))
        (previousIds - currentIds.toSet()).forEach { id ->
            storage.remove("$KEY_REQUESTS.$id")
        }
    }

    override fun clearAllRequests() {
        val previousIds = RecordCodec.decode(storage.get(KEY_REQUEST_IDS).orEmpty()).orEmpty()
        previousIds.forEach { id ->
            storage.remove("$KEY_REQUESTS.$id")
        }
        storage.remove(KEY_REQUEST_IDS)
    }

    override fun nextRequestId(): String {
        val uniquePart = Random.nextBytes(16).joinToString("") { byte ->
            (byte.toInt() and 0xff).toString(16).padStart(2, '0')
        }
        return "request-$uniquePart"
    }

    private companion object {
        const val KEY_REQUESTS = "requests"
        const val KEY_REQUEST_IDS = "request.ids"
    }
}
