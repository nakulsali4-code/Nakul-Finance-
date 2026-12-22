package com.example.util

import com.example.model.TransactionType
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.random.Random

object IndianCurrencyFormatter {
    fun formatPaise(paise: Long, showPlusSign: Boolean = false): String {
        val isNegative = paise < 0
        val absPaise = abs(paise)
        val rupees = absPaise / 100
        val remPaise = absPaise % 100

        val formattedRupees = formatIndianInteger(rupees)
        val amountText = if (remPaise == 0L) {
            "₹$formattedRupees"
        } else {
            "₹$formattedRupees.${remPaise.toString().padStart(2, '0')}"
        }
        return when {
            isNegative -> "-$amountText"
            showPlusSign && paise > 0 -> "+$amountText"
            else -> amountText
        }
    }

    fun formatCompact(paise: Long): String {
        val isNegative = paise < 0
        val absRupees = abs(paise) / 100.0
        val prefix = if (isNegative) "-₹" else "₹"
        return when {
            absRupees >= 1_00_00_000 -> String.format(Locale.US, "%s%.1fCr", prefix, absRupees / 1_00_00_000)
            absRupees >= 1_00_000 -> String.format(Locale.US, "%s%.1fL", prefix, absRupees / 1_00_000)
            absRupees >= 1_000 -> String.format(Locale.US, "%s%.1fK", prefix, absRupees / 1_000)
            else -> "$prefix${absRupees.toLong()}"
        }
    }

    fun formatIndianInteger(value: Long): String {
        val digits = value.toString()
        if (digits.length <= 3) return digits
        val lastThree = digits.takeLast(3)
        val remaining = digits.dropLast(3)
        val grouped = StringBuilder()
        var count = 0
        for (i in remaining.length - 1 downTo 0) {
            grouped.append(remaining[i])
            count++
            if (count == 2 && i != 0) {
                grouped.append(',')
                count = 0
            }
        }
        return "${grouped.reverse()},$lastThree"
    }

    fun parseRupeesInputToPaise(raw: String): Long? {
        val cleaned = raw.trim().replace(",", "").replace("₹", "")
        if (cleaned.isEmpty()) return null
        val parsed = cleaned.toDoubleOrNull() ?: return null
        if (parsed <= 0.0 || parsed > 10_000_000_000.0) return null
        return Math.round(parsed * 100.0)
    }

    fun paiseToEditableString(paise: Long): String {
        if (paise <= 0L) return ""
        val rupees = paise / 100
        val rem = paise % 100
        return if (rem == 0L) rupees.toString() else "$rupees.${rem.toString().padStart(2, '0')}"
    }
}

object FinanceDateUtils {
    private val gujaratiMonths = listOf(
        "જાન્યુઆરી",
        "ફેબ્રુઆરી",
        "માર્ચ",
        "એપ્રિલ",
        "મે",
        "જૂન",
        "જુલાઈ",
        "ઓગસ્ટ",
        "સપ્ટેમ્બર",
        "ઓક્ટોબર",
        "નવેમ્બર",
        "ડિસેમ્બર"
    )

    private val shortMonths = listOf(
        "જાન્યુ", "ફેબ્રુ", "માર્ચ", "એપ્રિલ", "મે", "જૂન",
        "જુલાઈ", "ઓગ", "સપ્ટે", "ઓક્ટો", "નવે", "ડિસે"
    )

    fun gujaratiMonthName(month1Based: Int): String =
        gujaratiMonths.getOrElse((month1Based - 1).coerceIn(0, 11)) { "" }

    fun shortGujaratiMonthName(month1Based: Int): String =
        shortMonths.getOrElse((month1Based - 1).coerceIn(0, 11)) { "" }

    fun formatMonthYearGujarati(year: Int, month1Based: Int): String =
        "${gujaratiMonthName(month1Based)} $year"

    fun toYearMonthKey(year: Int, month1Based: Int): String =
        String.format(Locale.US, "%04d-%02d", year, month1Based)

    fun toDateKey(year: Int, month1Based: Int, dayOfMonth: Int): String =
        String.format(Locale.US, "%04d-%02d-%02d", year, month1Based, dayOfMonth)

    fun toDateKey(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return toDateKey(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun todayDateKey(): String = toDateKey(System.currentTimeMillis())

    fun currentYearMonth(): Pair<Int, Int> {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.YEAR) to (cal.get(Calendar.MONTH) + 1)
    }

    fun currentTimeText(): String {
        val cal = Calendar.getInstance()
        return String.format(
            Locale.US,
            "%02d:%02d",
            cal.get(Calendar.HOUR_OF_DAY),
            cal.get(Calendar.MINUTE)
        )
    }

    fun combineDateAndTimeMillis(dateKey: String, timeText: String): Long {
        val parts = dateKey.split("-")
        val timeParts = timeText.split(":")
        val cal = Calendar.getInstance()
        if (parts.size == 3) {
            cal.set(Calendar.YEAR, parts[0].toIntOrNull() ?: cal.get(Calendar.YEAR))
            cal.set(Calendar.MONTH, ((parts[1].toIntOrNull() ?: 1) - 1).coerceIn(0, 11))
            cal.set(Calendar.DAY_OF_MONTH, (parts[2].toIntOrNull() ?: 1).coerceIn(1, 31))
        }
        if (timeParts.size == 2) {
            cal.set(Calendar.HOUR_OF_DAY, (timeParts[0].toIntOrNull() ?: 0).coerceIn(0, 23))
            cal.set(Calendar.MINUTE, (timeParts[1].toIntOrNull() ?: 0).coerceIn(0, 59))
        }
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun formatDisplayDate(dateKey: String): String {
        val parts = dateKey.split("-")
        if (parts.size != 3) return dateKey
        val year = parts[0].toIntOrNull() ?: return dateKey
        val month = parts[1].toIntOrNull() ?: return dateKey
        val day = parts[2].toIntOrNull() ?: return dateKey
        return "$day ${shortGujaratiMonthName(month)} $year"
    }

    fun formatDisplayTime12h(timeText: String): String {
        val parts = timeText.split(":")
        if (parts.size != 2) return timeText
        val hour = parts[0].toIntOrNull() ?: return timeText
        val minute = parts[1].toIntOrNull() ?: return timeText
        val amPm = if (hour < 12) "AM" else "PM"
        val hour12 = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        return String.format(Locale.US, "%02d:%02d %s", hour12, minute, amPm)
    }

    fun previousMonth(year: Int, month1Based: Int): Pair<Int, Int> {
        return if (month1Based <= 1) (year - 1) to 12 else year to (month1Based - 1)
    }

    fun recentMonthsList(count: Int = 6): List<Pair<Int, Int>> {
        val cal = Calendar.getInstance()
        val result = mutableListOf<Pair<Int, Int>>()
        for (i in (count - 1) downTo 0) {
            val c = (cal.clone() as Calendar).apply { add(Calendar.MONTH, -i) }
            result.add(c.get(Calendar.YEAR) to (c.get(Calendar.MONTH) + 1))
        }
        return result
    }

    fun generateTransactionCode(type: TransactionType): String {
        val prefix = when (type) {
            TransactionType.INCOME -> "INC"
            TransactionType.EXPENSE -> "EXP"
            TransactionType.TRANSFER -> "TRF"
        }
        val dateStamp = SimpleDateFormat("yyMMdd", Locale.US).format(Date())
        val suffix = Random.nextInt(1000, 9999)
        return "$prefix-$dateStamp-$suffix"
    }
}
