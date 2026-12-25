package com.example.expensetracker.ui.util

import com.example.expensetracker.data.local.RecurringFrequency
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class DateFilter {
    ALL, THIS_WEEK, THIS_MONTH, THIS_YEAR, CUSTOM
}

object DateUtils {

    fun getDateRange(
        filter: DateFilter,
        customStart: Long,
        customEnd: Long,
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): Pair<Long, Long> {
        return when (filter) {
            DateFilter.ALL -> 0L to Long.MAX_VALUE
            DateFilter.THIS_WEEK -> {
                val cal = Calendar.getInstance(timeZone).apply {
                    timeInMillis = nowMillis
                    set(Calendar.DAY_OF_WEEK, firstDayOfWeek)
                    setStartOfDay()
                }
                val start = cal.timeInMillis
                cal.add(Calendar.DAY_OF_YEAR, 6)
                cal.setEndOfDay()
                start to cal.timeInMillis
            }
            DateFilter.THIS_MONTH -> {
                val cal = Calendar.getInstance(timeZone).apply {
                    timeInMillis = nowMillis
                    set(Calendar.DAY_OF_MONTH, 1)
                    setStartOfDay()
                }
                val start = cal.timeInMillis
                cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
                cal.setEndOfDay()
                start to cal.timeInMillis
            }
            DateFilter.THIS_YEAR -> {
                val cal = Calendar.getInstance(timeZone).apply {
                    timeInMillis = nowMillis
                    set(Calendar.MONTH, Calendar.JANUARY)
                    set(Calendar.DAY_OF_MONTH, 1)
                    setStartOfDay()
                }
                val start = cal.timeInMillis
                cal.set(Calendar.MONTH, Calendar.DECEMBER)
                cal.set(Calendar.DAY_OF_MONTH, 31)
                cal.setEndOfDay()
                start to cal.timeInMillis
            }
            DateFilter.CUSTOM -> {
                val rawStart = minOf(customStart, customEnd)
                val rawEnd = maxOf(customStart, customEnd)
                if (rawStart <= 0L && rawEnd == Long.MAX_VALUE) {
                    0L to Long.MAX_VALUE
                } else {
                    startOfDay(rawStart, timeZone) to endOfDay(rawEnd, timeZone)
                }
            }
        }
    }

    fun startOfDay(millis: Long, timeZone: TimeZone = TimeZone.getDefault()): Long {
        return Calendar.getInstance(timeZone).apply {
            timeInMillis = millis
            setStartOfDay()
        }.timeInMillis
    }

    fun endOfDay(millis: Long, timeZone: TimeZone = TimeZone.getDefault()): Long {
        return Calendar.getInstance(timeZone).apply {
            timeInMillis = millis
            setEndOfDay()
        }.timeInMillis
    }

    /**
     * Converts a local timestamp to UTC midnight millis for initializing Material 3 DatePicker.
     */
    fun localMillisToUtcDatePickerMillis(
        localMillis: Long,
        localZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val localCal = Calendar.getInstance(localZone).apply { timeInMillis = localMillis }
        return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(
                localCal.get(Calendar.YEAR),
                localCal.get(Calendar.MONTH),
                localCal.get(Calendar.DAY_OF_MONTH)
            )
        }.timeInMillis
    }

    /**
     * Applies the selected UTC midnight date from Material 3 DatePicker onto a local timestamp,
     * preserving the existing local hour and minute without timezone day-shifts.
     */
    fun applyUtcDatePickerMillisToLocal(
        utcDateMillis: Long,
        existingLocalMillis: Long,
        localZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcDateMillis
        }
        return Calendar.getInstance(localZone).apply {
            timeInMillis = existingLocalMillis
            set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
            set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
            set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun formatDateHeader(
        millis: Long,
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
        locale: Locale = Locale.getDefault()
    ): String {
        val targetStart = startOfDay(millis, timeZone)
        val todayStart = startOfDay(nowMillis, timeZone)
        val yesterdayStart = Calendar.getInstance(timeZone).apply {
            timeInMillis = todayStart
            add(Calendar.DAY_OF_YEAR, -1)
        }.timeInMillis

        return when (targetStart) {
            todayStart -> "Today"
            yesterdayStart -> "Yesterday"
            else -> SimpleDateFormat("dd MMM yyyy", locale).apply {
                this.timeZone = timeZone
            }.format(Date(millis))
        }
    }

    fun formatDateShort(millis: Long, locale: Locale = Locale.getDefault()): String =
        SimpleDateFormat("dd MMM", locale).format(Date(millis))

    fun formatDateMedium(millis: Long, locale: Locale = Locale.getDefault()): String =
        SimpleDateFormat("dd MMM yyyy", locale).format(Date(millis))

    fun formatDateTime(millis: Long, locale: Locale = Locale.getDefault()): String =
        SimpleDateFormat("dd MMM, hh:mm a", locale).format(Date(millis))

    fun formatTime(millis: Long, locale: Locale = Locale.getDefault()): String =
        SimpleDateFormat("hh:mm a", locale).format(Date(millis))

    fun daysRemainingInMonth(
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): Int {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val today = cal.get(Calendar.DAY_OF_MONTH)
        return (maxDay - today + 1).coerceAtLeast(1)
    }

    fun computeNextDueDate(
        currentDueMillis: Long,
        frequency: String,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = currentDueMillis }
        when (frequency) {
            RecurringFrequency.DAILY -> cal.add(Calendar.DAY_OF_YEAR, 1)
            RecurringFrequency.WEEKLY -> cal.add(Calendar.DAY_OF_YEAR, 7)
            RecurringFrequency.YEARLY -> cal.add(Calendar.YEAR, 1)
            else -> cal.add(Calendar.MONTH, 1)
        }
        return cal.timeInMillis
    }

    fun monthKey(millis: Long, timeZone: TimeZone = TimeZone.getDefault()): String {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = millis }
        return String.format(Locale.US, "%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
    }

    fun monthLabelShort(yearMonth: String, locale: Locale = Locale.getDefault()): String {
        val parts = yearMonth.split("-")
        if (parts.size != 2) return yearMonth
        val year = parts[0].toIntOrNull() ?: return yearMonth
        val month = (parts[1].toIntOrNull() ?: return yearMonth) - 1
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, month, 1)
        }
        return SimpleDateFormat("MMM", locale).format(cal.time)
    }

    private fun Calendar.setStartOfDay() {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

    private fun Calendar.setEndOfDay() {
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
    }
}
