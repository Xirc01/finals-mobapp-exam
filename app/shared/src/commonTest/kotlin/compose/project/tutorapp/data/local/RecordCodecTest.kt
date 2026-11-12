package compose.project.tutorapp.data.local

import kotlin.test.Test
import kotlin.test.assertEquals

class RecordCodecTest {
    @Test
    fun encodesAndDecodesValuesContainingSeparatorsAndNewlines() {
        val values = listOf("", "math: calculus", "first line\nsecond line", "🌱")

        assertEquals(values, RecordCodec.decode(RecordCodec.encode(values)))
    }

    @Test
    fun roundTripsNestedRecords() {
        val records = listOf(
            listOf("request-1", "Maya", "Mathematics", "Sat 3:00 PM"),
            listOf("request-2", "Jordan", "English", "Flexible")
        )

        assertEquals(records, RecordCodec.decodeRecords(RecordCodec.encodeRecords(records), 4))
    }
}
