package com.pete.dinnerdecider.grocery

import java.util.Calendar
import java.util.Locale

/**
 * Local calendar date (YYYY-MM-DD) with zero java.time desugaring requirements (API 24+ safe).
 */
data class ShopDate(
    val year: Int,
    val month: Int, // 1..12
    val day: Int    // 1..31
) : Comparable<ShopDate> {

    override fun compareTo(other: ShopDate): Int {
        if (year != other.year) return year.compareTo(other.year)
        if (month != other.month) return month.compareTo(other.month)
        return day.compareTo(other.day)
    }

    fun toIso(): String = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)

    fun formatShort(): String {
        val monthName = MONTH_NAMES.getOrElse(month - 1) { "M$month" }
        return "$monthName $day, $year"
    }

    fun plusDays(days: Int): ShopDate {
        val cal = Calendar.getInstance()
        cal.set(Calendar.YEAR, year)
        cal.set(Calendar.MONTH, month - 1)
        cal.set(Calendar.DAY_OF_MONTH, day)
        cal.add(Calendar.DAY_OF_MONTH, days)
        return ShopDate(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun isWithin(start: ShopDate?, end: ShopDate?): Boolean {
        if (start == null || end == null) return false
        return this >= start && this <= end
    }

    companion object {
        private val MONTH_NAMES = listOf(
            "Jan", "Feb", "Mar", "Apr", "May", "Jun",
            "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
        )
        private val ISO_PREFIX_REGEX = Regex("""^(\d{4})-(\d{2})-(\d{2})""")

        fun today(): ShopDate {
            val cal = Calendar.getInstance()
            return ShopDate(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1,
                day = cal.get(Calendar.DAY_OF_MONTH)
            )
        }

        fun parseIso(raw: String?): ShopDate? {
            if (raw.isNullOrBlank()) return null
            val m = ISO_PREFIX_REGEX.find(raw.trim()) ?: return null
            val y = m.groupValues[1].toIntOrNull() ?: return null
            val mo = m.groupValues[2].toIntOrNull() ?: return null
            val d = m.groupValues[3].toIntOrNull() ?: return null
            // Reject sentinel placeholder dates like 0001-01-01
            if (y < 2000 || mo !in 1..12 || d !in 1..31) return null
            return ShopDate(y, mo, d)
        }
    }
}
