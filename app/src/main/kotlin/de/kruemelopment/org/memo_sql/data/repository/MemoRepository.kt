package de.kruemelopment.org.memo_sql.data.repository

import android.content.Context
import de.kruemelopment.org.memo_sql.data.db.MemoDatabaseHelper
import de.kruemelopment.org.memo_sql.data.db.TrashDatabaseHelper
import de.kruemelopment.org.memo_sql.data.model.Memo
import de.kruemelopment.org.memo_sql.domain.MemoDateFormatter
import de.kruemelopment.org.memo_sql.domain.ParsedMemoEntry
import de.kruemelopment.org.memo_sql.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

class MemoRepository(context: Context) {
    private val appContext = context.applicationContext
    private val memoDb = MemoDatabaseHelper(appContext)
    private val trashDb = TrashDatabaseHelper(appContext)

    private val _memos = MutableStateFlow<List<Memo>>(emptyList())
    val memos: StateFlow<List<Memo>> = _memos.asStateFlow()

    private val _trashMemos = MutableStateFlow<List<Memo>>(emptyList())
    val trashMemos: StateFlow<List<Memo>> = _trashMemos.asStateFlow()

    suspend fun refreshAll() {
        withContext(Dispatchers.IO) {
            _memos.value = memoDb.getAllMemos()
            _trashMemos.value = trashDb.getAllTrashMemos()
        }
    }

    suspend fun getAllMemosDirect(): List<Memo> = withContext(Dispatchers.IO) {
        memoDb.getAllMemos().also { _memos.value = it }
    }

    suspend fun getMemoById(id: Long): Memo? = withContext(Dispatchers.IO) {
        memoDb.getMemoById(id)
    }

    suspend fun insertMemo(
        category: String,
        title: String,
        content: String,
        isFavorite: Boolean,
        password: String?,
        dateString: String = MemoDateFormatter.nowString()
    ): Long {
        val insertedId = withContext(Dispatchers.IO) {
            memoDb.insertMemo(category, title, content, dateString, isFavorite, password)
        }
        refreshAll()
        WidgetUpdater.updateAllWidgets(appContext)
        return insertedId
    }

    suspend fun updateMemo(
        id: Long,
        category: String,
        title: String,
        content: String,
        isFavorite: Boolean,
        password: String?,
        dateString: String = MemoDateFormatter.nowString()
    ): Boolean {
        val updated = withContext(Dispatchers.IO) {
            memoDb.updateMemo(id, category, title, content, dateString, isFavorite, password)
        }
        if (updated) {
            refreshAll()
            WidgetUpdater.updateAllWidgets(appContext)
        }
        return updated
    }

    suspend fun toggleFavorite(memo: Memo): Boolean {
        val updated = withContext(Dispatchers.IO) {
            memoDb.updateFavorite(memo.id, !memo.isFavorite)
        }
        if (updated) {
            refreshAll()
            WidgetUpdater.updateAllWidgets(appContext)
        }
        return updated
    }

    /** Moves memo to trash and returns the newly inserted trash ID so Undo can restore it. */
    suspend fun moveToTrash(memo: Memo): Long {
        val trashId = withContext(Dispatchers.IO) {
            val newTrashId = trashDb.insertTrashMemo(
                category = memo.category,
                title = memo.title,
                content = memo.content,
                dateString = memo.dateString,
                isFavorite = memo.isFavorite,
                password = memo.password
            )
            memoDb.deleteMemo(memo.id)
            newTrashId
        }
        refreshAll()
        WidgetUpdater.updateAllWidgets(appContext)
        return trashId
    }

    suspend fun moveAllToTrash() {
        withContext(Dispatchers.IO) {
            val current = memoDb.getAllMemos()
            for (memo in current) {
                trashDb.insertTrashMemo(
                    category = memo.category,
                    title = memo.title,
                    content = memo.content,
                    dateString = memo.dateString,
                    isFavorite = memo.isFavorite,
                    password = memo.password
                )
            }
            memoDb.deleteAll()
        }
        refreshAll()
        WidgetUpdater.updateAllWidgets(appContext)
    }

    suspend fun restoreFromTrash(memo: Memo): Boolean {
        val restored = withContext(Dispatchers.IO) {
            val inserted = memoDb.insertMemo(
                category = memo.category,
                title = memo.title,
                content = memo.content,
                dateString = memo.dateString,
                isFavorite = memo.isFavorite,
                password = memo.password
            )
            if (inserted != -1L) {
                trashDb.deleteTrashMemo(memo.id)
                true
            } else {
                false
            }
        }
        if (restored) {
            refreshAll()
            WidgetUpdater.updateAllWidgets(appContext)
        }
        return restored
    }

    suspend fun undoDeleteByTrashId(trashId: Long): Boolean {
        val restored = withContext(Dispatchers.IO) {
            val trashMemo = trashDb.getAllTrashMemos().firstOrNull { it.id == trashId }
                ?: return@withContext false
            val inserted = memoDb.insertMemo(
                category = trashMemo.category,
                title = trashMemo.title,
                content = trashMemo.content,
                dateString = trashMemo.dateString,
                isFavorite = trashMemo.isFavorite,
                password = trashMemo.password
            )
            if (inserted != -1L) {
                trashDb.deleteTrashMemo(trashId)
                true
            } else {
                false
            }
        }
        if (restored) {
            refreshAll()
            WidgetUpdater.updateAllWidgets(appContext)
        }
        return restored
    }

    suspend fun deleteFromTrashForever(id: Long): Boolean {
        val deleted = withContext(Dispatchers.IO) {
            trashDb.deleteTrashMemo(id)
        }
        if (deleted) {
            refreshAll()
        }
        return deleted
    }

    suspend fun emptyTrash() {
        withContext(Dispatchers.IO) {
            trashDb.deleteAll()
        }
        refreshAll()
    }

    suspend fun deleteAllDataForever() {
        withContext(Dispatchers.IO) {
            memoDb.deleteAll()
            trashDb.deleteAll()
        }
        refreshAll()
        WidgetUpdater.updateAllWidgets(appContext)
    }

    suspend fun importParsedMemos(entries: List<ParsedMemoEntry>): Int {
        if (entries.isEmpty()) return 0
        val count = withContext(Dispatchers.IO) {
            var imported = 0
            for (entry in entries) {
                val id = memoDb.insertMemo(
                    category = entry.category,
                    title = entry.title,
                    content = entry.content,
                    dateString = entry.dateString,
                    isFavorite = entry.isFavorite,
                    password = entry.password
                )
                if (id != -1L) imported++
            }
            imported
        }
        if (count > 0) {
            refreshAll()
            WidgetUpdater.updateAllWidgets(appContext)
        }
        return count
    }
}
