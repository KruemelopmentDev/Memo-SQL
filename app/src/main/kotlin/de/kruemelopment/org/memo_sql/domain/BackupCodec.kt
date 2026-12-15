package de.kruemelopment.org.memo_sql.domain

import de.kruemelopment.org.memo_sql.data.model.Memo

data class ParsedMemoEntry(
    val category: String,
    val title: String,
    val content: String,
    val dateString: String,
    val isFavorite: Boolean = false,
    val password: String? = null
)

object BackupCodec {
    private const val DELIMITER = "§%21/"
    private const val NEWLINE_TOKEN = "%20leerzeichen"

    fun encodeSingleMemo(memo: Memo): String {
        val encodedContent = memo.content.replace("\n", NEWLINE_TOKEN)
        return listOf(memo.category, memo.title, encodedContent, memo.dateString)
            .joinToString(DELIMITER)
    }

    fun encodeBackup(memos: List<Memo>): String {
        return memos.joinToString("\n") { memo ->
            val encodedContent = memo.content.replace("\n", NEWLINE_TOKEN)
            val fields = mutableListOf(
                memo.category,
                memo.title,
                encodedContent,
                memo.dateString
            )
            // Keep backwards compatibility: 5th field is password (empty if none), 6th field is favorite flag
            fields.add(memo.password.orEmpty())
            fields.add(if (memo.isFavorite) "true" else "false")
            fields.joinToString(DELIMITER)
        }
    }

    fun parseSingleMemo(raw: String): ParsedMemoEntry? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val parts = trimmed.split(DELIMITER)
        if (parts.size < 4) return null
        return ParsedMemoEntry(
            category = parts[0],
            title = parts[1],
            content = parts[2].replace(NEWLINE_TOKEN, "\n"),
            dateString = parts[3],
            password = parts.getOrNull(4)?.takeIf { it.isNotEmpty() && it != "null" },
            isFavorite = parts.getOrNull(5) == "true"
        )
    }

    fun parseBackup(raw: String): List<ParsedMemoEntry> {
        if (raw.isBlank()) return emptyList()
        return raw.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapNotNull { line -> parseSingleMemo(line) }
            .toList()
    }
}
