package de.kruemelopment.org.memo_sql.domain

object PasswordMasker {
    fun mask(content: String): String {
        if (content.isEmpty()) return ""
        val sb = StringBuilder(content.length)
        for (ch in content) {
            if (ch == '\n' || ch == '\r') {
                sb.append(ch)
            } else {
                sb.append('•')
            }
        }
        return sb.toString()
    }
}
