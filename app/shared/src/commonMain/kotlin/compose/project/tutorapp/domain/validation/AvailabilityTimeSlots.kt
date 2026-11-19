package compose.project.tutorapp.domain.validation

object AvailabilityTimeSlots {
    private val rangePattern = Regex(
        """(\d{1,2})(?::(\d{2}))?\s*(AM|PM)?\s*[-–—]\s*(\d{1,2})(?::(\d{2}))?\s*(AM|PM)?""",
        RegexOption.IGNORE_CASE
    )

    fun fromAvailability(availability: String): List<String> = rangePattern.findAll(availability)
        .mapNotNull { match ->
            val start = parseTime(
                match.groupValues[1], match.groupValues[2],
                match.groupValues[3].ifBlank { match.groupValues[6] }
            )
            val end = parseTime(
                match.groupValues[4], match.groupValues[5],
                match.groupValues[6].ifBlank { match.groupValues[3] }
            )
            if (start == null || end == null || end <= start) return@mapNotNull null

            generateSequence(start) { it + SLOT_MINUTES }
                .takeWhile { it < end }
                .map(::formatTime)
                .toList()
        }
        .flatten()
        .distinct()
        .toList()

    private fun parseTime(hourText: String, minuteText: String, period: String): Int? {
        val hour = hourText.toIntOrNull() ?: return null
        val minute = minuteText.ifBlank { "0" }.toIntOrNull() ?: return null
        if (minute !in 0..59) return null
        val normalizedPeriod = period.uppercase()
        if (normalizedPeriod.isNotEmpty()) {
            if (hour !in 1..12 || normalizedPeriod !in setOf("AM", "PM")) return null
            return (hour % 12 + if (normalizedPeriod == "PM") 12 else 0) * 60 + minute
        }
        if (hour !in 0..23) return null
        return hour * 60 + minute
    }

    private fun formatTime(minutes: Int): String {
        val hour = minutes / 60
        val minute = minutes % 60
        val period = if (hour < 12) "AM" else "PM"
        val displayHour = when (val hour12 = hour % 12) {
            0 -> 12
            else -> hour12
        }
        return "$displayHour:${minute.toString().padStart(2, '0')} $period"
    }

    private const val SLOT_MINUTES = 30
}
