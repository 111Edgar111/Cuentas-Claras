package com.example.data.remote

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * API 24+ compatible UTC ISO-8601 formatter & parser for PostgreSQL timestamptz columns.
 */
object IsoTimestampUtils {
    private val utcZone: TimeZone = TimeZone.getTimeZone("UTC")

    fun formatUtcIso(millis: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
            timeZone = utcZone
        }
        return sdf.format(Date(millis))
    }

    /**
     * Parses PostgreSQL timestamptz formats like:
     * - 2026-12-14T21:15:30.123456+00:00
     * - 2026-12-14T21:15:30.123Z
     * - 2026-12-14T21:15:30+00:00
     * - 2026-12-14T21:15:30Z
     */
    fun parseUtcIsoToMillis(iso: String?): Long? {
        if (iso.isNullOrBlank()) return null
        val normalized = normalizePostgresTimestamp(iso.trim())
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSSZ",
            "yyyy-MM-dd'T'HH:mm:ssZ",
        )
        for (pattern in patterns) {
            val parsed = runCatching {
                SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = utcZone
                    isLenient = false
                }.parse(normalized)?.time
            }.getOrNull()
            if (parsed != null) return parsed
        }
        return null
    }

    fun maxIso(first: String?, second: String?): String? {
        if (first.isNullOrBlank()) return second
        if (second.isNullOrBlank()) return first
        val a = parseUtcIsoToMillis(first) ?: return second
        val b = parseUtcIsoToMillis(second) ?: return first
        return if (b >= a) second else first
    }

    private fun normalizePostgresTimestamp(input: String): String {
        var s = input.replace(" ", "T")
        // Convert trailing 'Z' to +0000 for Java 7/API 24 SimpleDateFormat
        if (s.endsWith("Z")) {
            s = s.dropLast(1) + "+0000"
        } else {
            // Convert +00:00 or -06:00 to +0000 / -0600
            val tzRegex = Regex("([+-]\\d{2}):(\\d{2})$")
            s = tzRegex.replace(s, "$1$2")
            // Also handle +00 (2-digit offset)
            val shortTzRegex = Regex("([+-]\\d{2})$")
            if (shortTzRegex.containsMatchIn(s) && !Regex("[+-]\\d{4}$").containsMatchIn(s)) {
                s = shortTzRegex.replace(s, "$100")
            }
        }
        // Normalize fractional seconds to exactly 3 digits (millis)
        val fracRegex = Regex("\\.(\\d+)([+-]\\d{4})$")
        s = fracRegex.replace(s) { match ->
            val digits = match.groupValues[1]
            val tz = match.groupValues[2]
            val millis = digits.padEnd(3, '0').take(3)
            ".$millis$tz"
        }
        return s
    }
}
