package com.example.util

import com.example.data.model.DateFilter
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object Formatters {
    private val dateDisplay = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    private val shortDateDisplay = SimpleDateFormat("dd MMM", Locale.getDefault())
    private val dayKeyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val monthKeyFmt = SimpleDateFormat("yyyy-MM", Locale.US)
    private val monthLabelFmt = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
    private val timeDisplay = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())

    fun formatCurrency(paise: Long, symbol: String = "₹", showDecimals: Boolean = false): String {
        val isNegative = paise < 0
        val absPaise = abs(paise)
        val rupees = absPaise / 100
        val remPaise = absPaise % 100
        val formattedInt = if (symbol == "₹") formatIndianGrouping(rupees) else DecimalFormat("#,##0").format(rupees)
        val prefix = if (isNegative) "-$symbol" else symbol
        return if (showDecimals || remPaise != 0L) {
            "$prefix$formattedInt.${remPaise.toString().padStart(2, '0')}"
        } else {
            "$prefix$formattedInt"
        }
    }

    fun formatCompactCurrency(paise: Long, symbol: String = "₹"): String {
        val isNegative = paise < 0
        val valRupees = abs(paise) / 100.0
        val prefix = if (isNegative) "-$symbol" else symbol
        return if (symbol == "₹") {
            when {
                valRupees >= 10_000_000 -> "$prefix${String.format(Locale.US, "%.2f", valRupees / 10_000_000)}Cr"
                valRupees >= 100_000 -> "$prefix${String.format(Locale.US, "%.1f", valRupees / 100_000)}L"
                valRupees >= 1_000 -> "$prefix${String.format(Locale.US, "%.1f", valRupees / 1_000)}K"
                else -> "$prefix${valRupees.toLong()}"
            }
        } else {
            when {
                valRupees >= 1_000_000 -> "$prefix${String.format(Locale.US, "%.1f", valRupees / 1_000_000)}M"
                valRupees >= 1_000 -> "$prefix${String.format(Locale.US, "%.1f", valRupees / 1_000)}K"
                else -> "$prefix${valRupees.toLong()}"
            }
        }
    }

    private fun formatIndianGrouping(value: Long): String {
        val s = value.toString()
        if (s.length <= 3) return s
        val lastThree = s.takeLast(3)
        val rest = s.dropLast(3)
        val sb = StringBuilder()
        var i = rest.length
        var count = 0
        while (i > 0) {
            sb.append(rest[i - 1])
            count++
            if (count == 2 && i - 1 > 0) {
                sb.append(',')
                count = 0
            }
            i--
        }
        return "${sb.reverse()},$lastThree"
    }

    fun rupeesInputToPaise(input: String): Long? {
        val clean = input.trim().replace(",", "")
        if (clean.isEmpty()) return null
        val dbl = clean.toDoubleOrNull() ?: return null
        if (dbl < 0) return null
        return Math.round(dbl * 100.0)
    }

    fun paiseToInput(paise: Long): String {
        if (paise == 0L) return ""
        return if (paise % 100L == 0L) (paise / 100L).toString()
        else String.format(Locale.US, "%.2f", paise / 100.0)
    }

    fun formatDate(millis: Long): String = dateDisplay.format(Date(millis))
    fun formatShortDate(millis: Long): String = shortDateDisplay.format(Date(millis))
    fun formatDateKey(millis: Long): String = dayKeyFmt.format(Date(millis))
    fun formatMonthKey(millis: Long): String = monthKeyFmt.format(Date(millis))
    fun formatMonthLabel(millis: Long): String = monthLabelFmt.format(Date(millis))
    fun formatDateTime(millis: Long): String = timeDisplay.format(Date(millis))

    fun todayKey(): String = dayKeyFmt.format(Date())

    fun parseDateKey(key: String): Long {
        return try {
            dayKeyFmt.parse(key)?.time ?: System.currentTimeMillis()
        } catch (_: Exception) {
            System.currentTimeMillis()
        }
    }

    fun dateRangeForFilter(filter: DateFilter, fyStartMonth: Int = 4): Pair<Long, Long> {
        val now = Calendar.getInstance()
        val end = (now.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis

        val startCal = (now.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        return when (filter) {
            DateFilter.TODAY -> startCal.timeInMillis to end
            DateFilter.WEEK -> {
                startCal.add(Calendar.DAY_OF_YEAR, -6)
                startCal.timeInMillis to end
            }
            DateFilter.MONTH -> {
                startCal.set(Calendar.DAY_OF_MONTH, 1)
                startCal.timeInMillis to end
            }
            DateFilter.YEAR -> {
                startCal.set(Calendar.DAY_OF_YEAR, 1)
                startCal.timeInMillis to end
            }
            DateFilter.FY -> {
                val monthIdx = fyStartMonth - 1 // 0-indexed
                val currentMonth = startCal.get(Calendar.MONTH)
                val fyYear = if (currentMonth >= monthIdx) startCal.get(Calendar.YEAR) else startCal.get(Calendar.YEAR) - 1
                startCal.set(fyYear, monthIdx, 1)
                startCal.timeInMillis to end
            }
            DateFilter.ALL -> 0L to Long.MAX_VALUE
        }
    }

    fun daysBetween(startMillis: Long, endMillis: Long): Int {
        val diff = maxOf(0L, endMillis - startMillis)
        return (diff / (24L * 60L * 60L * 1000L)).toInt() + 1
    }
}
