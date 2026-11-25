package compose.project.tutorapp.data.repository

import compose.project.tutorapp.data.local.AppStorage
import compose.project.tutorapp.data.local.RecordCodec
import compose.project.tutorapp.domain.model.Tutor
import compose.project.tutorapp.domain.repository.TutorRepository

class TutorRepositoryImpl(
    private val storage: AppStorage,
    private val defaultTutors: List<Tutor>
) : TutorRepository {
    override fun getTutors(): List<Tutor> {
        val savedTutors = RecordCodec.decodeRecords(storage.get(KEY_TUTORS), TUTOR_FIELD_COUNT)
            .map { fields ->
                Tutor(
                    id = fields[0],
                    name = fields[1],
                    school = fields[2],
                    subjects = RecordCodec.decode(fields[3]).orEmpty(),
                    rating = fields[4],
                    bio = fields[5],
                    availability = fields[6],
                    mode = fields[7],
                    acceptingRequests = fields.getOrNull(8) != "false"
                )
            }
        return defaultTutors + savedTutors.filterNot { saved ->
            defaultTutors.any { it.id == saved.id }
        }
    }

    override fun saveTutors(tutors: List<Tutor>) {
        storage.put(KEY_TUTORS, RecordCodec.encodeRecords(tutors.map { tutor ->
            listOf(
                tutor.id,
                tutor.name,
                tutor.school,
                RecordCodec.encode(tutor.subjects),
                tutor.rating,
                tutor.bio,
                tutor.availability,
                tutor.mode,
                tutor.acceptingRequests.toString()
            )
        }))
    }

    private companion object {
        const val KEY_TUTORS = "tutors"
        const val TUTOR_FIELD_COUNT = 9
    }
}
