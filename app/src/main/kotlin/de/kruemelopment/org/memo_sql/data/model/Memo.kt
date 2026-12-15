package de.kruemelopment.org.memo_sql.data.model

data class Memo(
    val id: Long,
    val title: String,
    val category: String,
    val content: String,
    val dateString: String,
    val isFavorite: Boolean = false,
    val password: String? = null
) {
    val isPasswordProtected: Boolean
        get() = !password.isNullOrEmpty()

    val dateOnly: String
        get() = dateString.substringBefore(",").trim()
}
