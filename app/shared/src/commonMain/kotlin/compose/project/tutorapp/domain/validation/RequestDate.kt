package compose.project.tutorapp.domain.validation

import kotlin.time.Clock

object RequestDate {
    private const val MILLIS_PER_DAY = 86_400_000L

    fun todayEpochDay(): Long = Clock.System.now().toEpochMilliseconds() / MILLIS_PER_DAY

    fun todayIsoDate(): String = formatEpochDay(Clock.System.now().toEpochMilliseconds() / MILLIS_PER_DAY)

    fun formatDateMillis(dateMillis: Long): String = formatEpochDay(dateMillis / MILLIS_PER_DAY)

    fun isValidAndNotPast(date: String): Boolean {
        if (!date.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) return false
        val year = date.substring(0, 4).toInt()
        val month = date.substring(5, 7).toInt()
        val day = date.substring(8, 10).toInt()
        if (month !in 1..12) return false
        val daysInMonth = when (month) {
            2 -> if (isLeapYear(year)) 29 else 28
            4, 6, 9, 11 -> 30
            else -> 31
        }
        return day in 1..daysInMonth && date >= todayIsoDate()
    }

    private fun formatEpochDay(epochDay: Long): String {
        val shiftedDays = epochDay + DAYS_TO_UNIX_EPOCH
        val era = shiftedDays / DAYS_PER_ERA
        val dayOfEra = (shiftedDays - era * DAYS_PER_ERA).toInt()
        val yearOfEra = (dayOfEra - dayOfEra / 1460 + dayOfEra / 36524 - dayOfEra / 146096) / 365
        var year = yearOfEra + era.toInt() * 400
        val dayOfYear = dayOfEra - (365 * yearOfEra + yearOfEra / 4 - yearOfEra / 100)
        val monthPrime = (5 * dayOfYear + 2) / 153
        val day = dayOfYear - (153 * monthPrime + 2) / 5 + 1
        val month = monthPrime + if (monthPrime < 10) 3 else -9
        if (month <= 2) year += 1
        return "${year.toString().padStart(4, '0')}-${month.toString().padStart(2, '0')}-${day.toString().padStart(2, '0')}"
    }

    private fun isLeapYear(year: Int): Boolean = year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)

    private const val DAYS_TO_UNIX_EPOCH = 719_468L
    private const val DAYS_PER_ERA = 146_097L
}
