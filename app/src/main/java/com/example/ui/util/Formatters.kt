package com.example.ui.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object Formatters {

    fun formatInr(amount: Double, showSign: Boolean = false): String {
        val negative = amount < 0
        val absVal = abs(amount).roundToLong()
        val formattedDigits = formatIndianInteger(absVal)
        val prefix = when {
            negative -> "-₹"
            showSign && absVal > 0 -> "+₹"
            else -> "₹"
        }
        return "$prefix$formattedDigits"
    }

    fun formatInrDecimal(amount: Double, showSign: Boolean = false): String {
        val negative = amount < 0
        val absVal = abs(amount)
        val whole = absVal.toLong()
        val frac = ((absVal - whole) * 100).roundToLong()
        val digits = formatIndianInteger(whole)
        val suffix = if (frac == 0L) "" else String.format(Locale.US, ".%02d", frac.coerceAtMost(99))
        val prefix = when {
            negative -> "-₹"
            showSign && absVal > 0.0 -> "+₹"
            else -> "₹"
        }
        return "$prefix$digits$suffix"
    }

    fun formatInrCompact(amount: Double, showSign: Boolean = false): String {
        val negative = amount < 0
        val absVal = abs(amount)
        val prefix = when {
            negative -> "-₹"
            showSign && absVal > 0.0 -> "+₹"
            else -> "₹"
        }
        return when {
            absVal >= 10_000_000.0 -> String.format(Locale.US, "%s%.2f Cr", prefix, absVal / 10_000_000.0)
            absVal >= 100_000.0 -> String.format(Locale.US, "%s%.2fL", prefix, absVal / 100_000.0)
            else -> formatInr(amount, showSign)
        }
    }

    fun formatPercent(value: Double, showSign: Boolean = true): String {
        val prefix = if (showSign && value > 0.0) "+" else ""
        return String.format(Locale.US, "%s%.1f%%", prefix, value)
    }

    fun formatSubscription(value: Double?): String {
        if (value == null || value <= 0.0) return "—"
        return if (value >= 100.0) {
            String.format(Locale.US, "%.0fx", value)
        } else {
            String.format(Locale.US, "%.2fx", value)
        }
    }

    fun formatClockTime(millis: Long): String {
        if (millis <= 0L) return "—"
        val sdf = SimpleDateFormat("hh:mm:ss a", Locale.getDefault())
        return sdf.format(Date(millis))
    }

    private fun formatIndianInteger(value: Long): String {
        val str = value.toString()
        if (str.length <= 3) return str
        val lastThree = str.takeLast(3)
        val remaining = str.dropLast(3)
        val sb = StringBuilder()
        var count = 0
        for (i in remaining.length - 1 downTo 0) {
            sb.append(remaining[i])
            count++
            if (count == 2 && i > 0) {
                sb.append(',')
                count = 0
            }
        }
        return "${sb.reverse()},$lastThree"
    }
}
