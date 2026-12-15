package de.kruemelopment.org.memo_sql.domain

import de.kruemelopment.org.memo_sql.data.model.Memo
import de.kruemelopment.org.memo_sql.data.model.SortOrder
import java.util.Locale

object MemoSorter {
    fun sort(memos: List<Memo>, order: SortOrder): List<Memo> {
        return when (order) {
            SortOrder.NEWEST_FIRST -> memos.sortedWith(
                compareByDescending<Memo> { MemoDateFormatter.parseToMillis(it.dateString) ?: Long.MIN_VALUE }
                    .thenByDescending { it.id }
            )
            SortOrder.OLDEST_FIRST -> memos.sortedWith(
                compareBy<Memo> { MemoDateFormatter.parseToMillis(it.dateString) ?: Long.MAX_VALUE }
                    .thenBy { it.id }
            )
            SortOrder.LONGEST_FIRST -> memos.sortedWith(
                compareByDescending<Memo> { it.content.length }
                    .thenByDescending { it.id }
            )
            SortOrder.SHORTEST_FIRST -> memos.sortedWith(
                compareBy<Memo> { it.content.length }
                    .thenBy { it.id }
            )
            SortOrder.ALPHA_ASC -> memos.sortedWith(
                compareBy<Memo> { it.title.lowercase(Locale.GERMANY) }
                    .thenBy { it.id }
            )
            SortOrder.ALPHA_DESC -> memos.sortedWith(
                compareByDescending<Memo> { it.title.lowercase(Locale.GERMANY) }
                    .thenByDescending { it.id }
            )
        }
    }
}
