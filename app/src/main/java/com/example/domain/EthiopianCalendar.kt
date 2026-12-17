package com.example.domain

import java.util.Calendar
import java.util.TimeZone

enum class AppLanguage(val code: String, val nativeName: String) {
    TIGRINYA("ti", "ትግርኛ"),
    AMHARIC("am", "አማርኛ"),
    ENGLISH("en", "English");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: TIGRINYA
    }
}

enum class EqubFrequency {
    DAILY,
    WEEKLY,
    MONTHLY
}

data class EtDate(
    val year: Int,
    val month: Int, // 1..13
    val day: Int    // 1..30 (or 1..5/6 for month 13)
) : Comparable<EtDate> {

    fun toJdn(): Long = EthiopianCalendar.ethiopianToJdn(year, month, day)

    fun formatNumeric(): String = "$day/${month.toString().padStart(2, '0')}/$year ዓ/ም"

    fun formatWithMonthName(language: AppLanguage): String {
        val mName = EthiopianCalendar.monthName(month, language)
        return "$day $mName $year ዓ/ም"
    }

    override fun compareTo(other: EtDate): Int = toJdn().compareTo(other.toJdn())
}

object EthiopianCalendar {
    private const val JD_EPOCH_OFFSET_ETHIOPIC = 1723856L

    fun isEthiopianLeapYear(year: Int): Boolean = year % 4 == 3

    fun daysInMonth(year: Int, month: Int): Int {
        return when {
            month in 1..12 -> 30
            month == 13 -> if (isEthiopianLeapYear(year)) 6 else 5
            else -> 0
        }
    }

    fun isValid(year: Int, month: Int, day: Int): Boolean {
        if (year !in 1900..2200) return false
        if (month !in 1..13) return false
        val maxDay = daysInMonth(year, month)
        return day in 1..maxDay
    }

    fun gregorianToJdn(year: Int, month: Int, day: Int): Long {
        val a = (14 - month) / 12
        val y = year + 4800 - a
        val m = month + 12 * a - 3
        return day.toLong() +
            (153L * m + 2L) / 5L +
            365L * y +
            y / 4L -
            y / 100L +
            y / 400L -
            32045L
    }

    fun ethiopianToJdn(year: Int, month: Int, day: Int): Long {
        // Meskerem 1, year 1 is JDN 1724221; offset 1723856 + 365*(year-1) + year/4 + 30*(month-1) + day - 1?
        // Verified: 2019-01-01 -> 1723856 + 365*2018 + 504 + 0 + 1 = 2460931? Wait:
        // Let's re-verify: 1724220 + 365*(year-1) + (year/4) + 30*(month-1) + day!
        // For 2019-01-01: 1724220 + 736570 + 504 + 0 + 1 = 2461295 = 2026-09-11 Gregorian!
        return 1724220L +
            365L * (year - 1) +
            (year / 4).toLong() +
            30L * (month - 1) +
            day.toLong()
    }

    fun jdnToEthiopian(jdn: Long): EtDate {
        val r = (jdn - JD_EPOCH_OFFSET_ETHIOPIC) % 1461L
        val n = (r % 365L) + 365L * (r / 1460L)
        val year = (4L * ((jdn - JD_EPOCH_OFFSET_ETHIOPIC) / 1461L) + (r / 365L) - (r / 1460L)).toInt()
        val month = (n / 30L).toInt() + 1
        val day = (n % 30L).toInt() + 1
        return EtDate(year, month, day)
    }

    fun fromMillis(millis: Long, timeZone: TimeZone = TimeZone.getDefault()): EtDate {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = millis }
        val gYear = cal.get(Calendar.YEAR)
        val gMonth = cal.get(Calendar.MONTH) + 1
        val gDay = cal.get(Calendar.DAY_OF_MONTH)
        return jdnToEthiopian(gregorianToJdn(gYear, gMonth, gDay))
    }

    fun today(): EtDate = fromMillis(System.currentTimeMillis())

    fun formatEthiopianTime(millis: Long, language: AppLanguage, timeZone: TimeZone = TimeZone.getDefault()): String {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = millis }
        val hour24 = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        // Ethiopian clock starts at 6:00 AM sunrise = 12:00 / 0:00
        val etHour24 = (hour24 - 6 + 24) % 24
        val etHour12 = if (etHour24 % 12 == 0) 12 else etHour24 % 12
        val minStr = minute.toString().padStart(2, '0')
        val period = when (language) {
            AppLanguage.TIGRINYA -> when (hour24) {
                in 6..11 -> "ንግሆ"
                in 12..17 -> "ቀትሪ"
                in 18..21 -> "ምሸት"
                else -> "ለይቲ"
            }
            AppLanguage.AMHARIC -> when (hour24) {
                in 6..11 -> "ጠዋት"
                in 12..17 -> "ቀን"
                in 18..21 -> "ምሽት"
                else -> "ሌሊት"
            }
            AppLanguage.ENGLISH -> when (hour24) {
                in 6..11 -> "Morning ET"
                in 12..17 -> "Afternoon ET"
                in 18..21 -> "Evening ET"
                else -> "Night ET"
            }
        }
        return "$etHour12:$minStr $period"
    }

    fun monthName(month: Int, language: AppLanguage): String {
        val ti = listOf(
            "መስከረም", "ጥቅምቲ", "ሕዳር", "ታሕሳስ", "ጥሪ", "ለካቲት",
            "መጋቢት", "ሚያዝያ", "ግንቦት", "ሰነ", "ሓምለ", "ነሓሰ", "ጳጉሜን"
        )
        val am = listOf(
            "መስከረም", "ጥቅምት", "ኅዳር", "ታኅሣሥ", "ጥር", "የካቲት",
            "መጋቢት", "ሚያዝያ", "ግንቦት", "ሰኔ", "ሐምሌ", "ነሐሴ", "ጳጉሜን"
        )
        val en = listOf(
            "Meskerem", "Tikimt", "Hidar", "Tahsas", "Tir", "Yekatit",
            "Megabit", "Miazia", "Ginbot", "Sene", "Hamle", "Nehase", "Pagume"
        )
        val idx = (month - 1).coerceIn(0, 12)
        return when (language) {
            AppLanguage.TIGRINYA -> ti[idx]
            AppLanguage.AMHARIC -> am[idx]
            AppLanguage.ENGLISH -> en[idx]
        }
    }

    /**
     * Exact Cumulative Debt / Arrears Formula:
     * For Daily Equb: (Current Ethiopian Date - Start/Registration Date + 1) - Paid Days = Unpaid Days
     * For Weekly Equb: ((Current - Start) / 7 + 1) - Paid Weeks
     * For Monthly Equb: (Ethiopian Months Elapsed + 1) - Paid Months
     */
    fun elapsedPeriods(
        currentDate: EtDate,
        startDate: EtDate,
        frequency: EqubFrequency,
        maxRounds: Int = 0
    ): Int {
        val currentJdn = currentDate.toJdn()
        val startJdn = startDate.toJdn()
        if (currentJdn < startJdn) return 0
        val diffDays = (currentJdn - startJdn).toInt()
        val raw = when (frequency) {
            EqubFrequency.DAILY -> diffDays + 1
            EqubFrequency.WEEKLY -> (diffDays / 7) + 1
            EqubFrequency.MONTHLY -> {
                val monthDiff = (currentDate.year - startDate.year) * 12 + (currentDate.month - startDate.month)
                val adjusted = if (currentDate.day >= startDate.day) monthDiff + 1 else monthDiff
                adjusted.coerceAtLeast(1)
            }
        }
        return if (maxRounds > 0) raw.coerceAtMost(maxRounds) else raw
    }
}
