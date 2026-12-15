package de.kruemelopment.org.memo_sql.domain

import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object MemoDateFormatter {
    private const val PATTERN_24H = "dd.MM.yyyy,HH:mm:ss"
    private const val PATTERN_BACKUP_FILE = "yyyy-MM-dd_HH-mm-ss"

    fun nowString(date: Date = Date()): String {
        return SimpleDateFormat(PATTERN_24H, Locale.GERMANY).format(date)
    }

    fun backupTimestamp(date: Date = Date()): String {
        return SimpleDateFormat(PATTERN_BACKUP_FILE, Locale.GERMANY).format(date)
    }

    fun parseToMillis(dateString: String): Long? {
        if (dateString.isBlank()) return null
        val format = SimpleDateFormat(PATTERN_24H, Locale.GERMANY).apply {
            isLenient = false
        }
        return try {
            format.parse(dateString.trim())?.time
        } catch (_: ParseException) {
            try {
                SimpleDateFormat("dd.MM.yyyy", Locale.GERMANY).parse(dateString.trim())?.time
            } catch (_: ParseException) {
                null
            }
        }
    }
}
