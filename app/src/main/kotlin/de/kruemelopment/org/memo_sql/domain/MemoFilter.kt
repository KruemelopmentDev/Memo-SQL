package de.kruemelopment.org.memo_sql.domain

import de.kruemelopment.org.memo_sql.data.model.Memo
import java.util.Locale

data class MemoFilterCriteria(
    val categories: Set<String> = emptySet(),
    val dates: Set<String> = emptySet(),
    val favoritesOnly: Boolean = false,
    val passwordProtectedOnly: Boolean = false
) {
    val isActive: Boolean
        get() = categories.isNotEmpty() || dates.isNotEmpty() || favoritesOnly || passwordProtectedOnly
}

object MemoFilter {
    fun filter(
        memos: List<Memo>,
        criteria: MemoFilterCriteria,
        searchQuery: String = ""
    ): List<Memo> {
        var result = memos
        if (criteria.isActive) {
            result = result.filter { memo ->
                val matchesCategory = memo.category in criteria.categories
                val matchesDate = memo.dateOnly in criteria.dates
                val matchesFav = criteria.favoritesOnly && memo.isFavorite
                val matchesPassword = criteria.passwordProtectedOnly && memo.isPasswordProtected
                matchesCategory || matchesDate || matchesFav || matchesPassword
            }.distinctBy { it.id }
        }
        val query = searchQuery.trim()
        if (query.isNotEmpty()) {
            val lower = query.lowercase(Locale.GERMANY)
            result = result.filter { memo ->
                memo.title.lowercase(Locale.GERMANY).contains(lower) ||
                    memo.category.lowercase(Locale.GERMANY).contains(lower) ||
                    memo.dateString.lowercase(Locale.GERMANY).contains(lower) ||
                    (!memo.isPasswordProtected && memo.content.lowercase(Locale.GERMANY).contains(lower))
            }
        }
        return result
    }

    fun filterByWidgetTokens(memos: List<Memo>, rawTokens: String?): List<Memo> {
        if (rawTokens.isNullOrBlank() || rawTokens == "ALL§%21/") return memos
        val tokens = rawTokens.split("§%21/").filter { it.isNotBlank() }
        if (tokens.isEmpty() || "ALL" in tokens) return memos
        val tokenSet = tokens.toSet()
        val includeProtected = "passwordprotected/643%" in tokenSet
        val includeFavorites = "markedmemo/643%" in tokenSet
        val valueTokens = tokenSet - setOf("passwordprotected/643%", "markedmemo/643%")
        return memos.filter { memo ->
            (includeProtected && memo.isPasswordProtected) ||
                (includeFavorites && memo.isFavorite) ||
                memo.category in valueTokens ||
                memo.dateOnly in valueTokens
        }.distinctBy { it.id }
    }
}
