package com.example.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object Formatters {
    private val localeMx = Locale("es", "MX")

    fun formatMxn(amount: Double): String {
        val nf = NumberFormat.getCurrencyInstance(localeMx)
        nf.minimumFractionDigits = 2
        nf.maximumFractionDigits = 2
        val formatted = nf.format(amount)
        // Ensure clean "$" prefix regardless of Android ICU variation (e.g. "MX$" vs "$")
        return formatted.replace("MX$", "$").replace("MXN", "").trim()
    }

    fun formatMxnCompact(amount: Double): String {
        val nf = NumberFormat.getCurrencyInstance(localeMx)
        val hasCents = kotlin.math.abs(amount - amount.toLong()) >= 0.005
        nf.minimumFractionDigits = if (hasCents) 2 else 0
        nf.maximumFractionDigits = 2
        return nf.format(amount).replace("MX$", "$").replace("MXN", "").trim()
    }

    fun formatDateShort(millis: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy", localeMx)
        return sdf.format(Date(millis))
    }

    fun formatDateMedium(millis: Long): String {
        val sdf = SimpleDateFormat("d 'de' MMM, yyyy", localeMx)
        return sdf.format(Date(millis))
    }

    fun formatDayMonth(millis: Long): String {
        val sdf = SimpleDateFormat("d 'de' MMM", localeMx)
        return sdf.format(Date(millis))
    }

    fun formatDateTimeShort(millis: Long): String {
        val sdf = SimpleDateFormat("d MMM, HH:mm", localeMx)
        return sdf.format(Date(millis))
    }

    fun formatBackupFilenameDate(millis: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US)
        return sdf.format(Date(millis))
    }

    fun startOfDayMillis(millis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    /**
     * Material 3 DatePicker returns UTC midnight millis. Convert safely to local midday
     * so timezone offsets never shift the chosen calendar date by a day.
     */
    fun utcDatePickerMillisToLocalMidday(utcMillis: Long): Long {
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        utcCal.timeInMillis = utcMillis
        val localCal = Calendar.getInstance()
        localCal.set(
            utcCal.get(Calendar.YEAR),
            utcCal.get(Calendar.MONTH),
            utcCal.get(Calendar.DAY_OF_MONTH),
            12,
            0,
            0,
        )
        localCal.set(Calendar.MILLISECOND, 0)
        return localCal.timeInMillis
    }

    fun localMillisToUtcDatePickerMillis(localMillis: Long): Long {
        val localCal = Calendar.getInstance()
        localCal.timeInMillis = localMillis
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        utcCal.clear()
        utcCal.set(
            localCal.get(Calendar.YEAR),
            localCal.get(Calendar.MONTH),
            localCal.get(Calendar.DAY_OF_MONTH),
        )
        return utcCal.timeInMillis
    }

    fun daysOffsetFromToday(daysDelta: Int): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 12)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        cal.add(Calendar.DAY_OF_YEAR, daysDelta)
        return cal.timeInMillis
    }
}
