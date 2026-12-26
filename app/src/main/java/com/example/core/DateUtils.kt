package com.example.core

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class CountdownParts(
    val days: Long,
    val hours: Long,
    val minutes: Long,
    val seconds: Long,
    val percentRemaining: Float,
    val isEnded: Boolean,
    val label: String
)

object DateUtils {
    private val isoFormat: ThreadLocal<SimpleDateFormat> = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat =
            SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = TimeZone.getDefault()
            }
    }

    private val shortDayFormat: ThreadLocal<SimpleDateFormat> = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat =
            SimpleDateFormat("EEE", Locale.US)
    }

    fun todayIso(): String = isoFormat.get()!!.format(Date())

    fun dateIsoDaysAgo(daysAgo: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
        return isoFormat.get()!!.format(cal.time)
    }

    fun shortDayLabel(daysAgo: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
        return shortDayFormat.get()!!.format(cal.time).take(2).uppercase(Locale.US)
    }

    fun lastNDates(count: Int): List<String> =
        (count - 1 downTo 0).map { dateIsoDaysAgo(it) }

    fun calculateStreak(completedDates: List<String>, today: String = todayIso()): Int {
        if (completedDates.isEmpty()) return 0
        val set = completedDates.toSet()
        var streak = 0
        val startOffset = if (set.contains(today)) 0 else 1
        for (i in startOffset until 400) {
            if (set.contains(dateIsoDaysAgo(i))) {
                streak++
            } else {
                break
            }
        }
        return streak
    }

    fun countdownToEndOf2027(nowMillis: Long = System.currentTimeMillis()): CountdownParts {
        val tz = TimeZone.getDefault()
        val end2027 = Calendar.getInstance(tz).apply {
            set(2027, Calendar.DECEMBER, 31, 23, 59, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis

        val start2027 = Calendar.getInstance(tz).apply {
            set(2027, Calendar.JANUARY, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val diff = end2027 - nowMillis
        if (diff <= 0L) {
            return CountdownParts(
                days = 0,
                hours = 0,
                minutes = 0,
                seconds = 0,
                percentRemaining = 0f,
                isEnded = true,
                label = "2027 Era Complete"
            )
        }

        val totalSeconds = diff / 1000L
        val days = totalSeconds / 86_400L
        val hours = (totalSeconds % 86_400L) / 3_600L
        val minutes = (totalSeconds % 3_600L) / 60L
        val seconds = totalSeconds % 60L

        val yearSpan = (end2027 - start2027).coerceAtLeast(1L).toFloat()
        val pct = (diff.toFloat() / yearSpan).coerceIn(0f, 1f)
        val label = if (nowMillis < start2027) {
            "2027 launches soon — total time left till Dec 31, 2027"
        } else {
            "${(pct * 100).toInt()}% of 2027 left — lock in"
        }

        return CountdownParts(
            days = days,
            hours = hours,
            minutes = minutes,
            seconds = seconds,
            percentRemaining = pct,
            isEnded = false,
            label = label
        )
    }

    fun formatCompactNumber(value: Double): String {
        return when {
            value >= 1_000_000 -> String.format(Locale.US, "%.1fM", value / 1_000_000)
            value >= 10_000 -> String.format(Locale.US, "%.1fK", value / 1_000)
            value % 1.0 == 0.0 -> value.toLong().toString()
            else -> String.format(Locale.US, "%.1f", value)
        }
    }
}
