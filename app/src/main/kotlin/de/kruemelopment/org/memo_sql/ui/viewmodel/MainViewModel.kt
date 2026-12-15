package de.kruemelopment.org.memo_sql.ui.viewmodel

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.kruemelopment.org.memo_sql.MemoApplication
import de.kruemelopment.org.memo_sql.R
import de.kruemelopment.org.memo_sql.data.model.AppSettings
import de.kruemelopment.org.memo_sql.data.model.Memo
import de.kruemelopment.org.memo_sql.data.model.SortOrder
import de.kruemelopment.org.memo_sql.data.model.ThemeMode
import de.kruemelopment.org.memo_sql.domain.BackupCodec
import de.kruemelopment.org.memo_sql.domain.MemoFilter
import de.kruemelopment.org.memo_sql.domain.MemoFilterCriteria
import de.kruemelopment.org.memo_sql.domain.MemoSorter
import de.kruemelopment.org.memo_sql.domain.ParsedMemoEntry
import de.kruemelopment.org.memo_sql.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SnackbarEvent(
    val message: String,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as MemoApplication
    private val memoRepo = app.memoRepository
    private val prefsRepo = app.preferencesRepository

    val settings: StateFlow<AppSettings> = prefsRepo.settings

    // Search & Filter state for active memos
    private val _memoSearchQuery = MutableStateFlow("")
    val memoSearchQuery: StateFlow<String> = _memoSearchQuery.asStateFlow()

    private val _memoFilter = MutableStateFlow(MemoFilterCriteria())
    val memoFilter: StateFlow<MemoFilterCriteria> = _memoFilter.asStateFlow()

    // Search & Filter state for trash
    private val _trashSearchQuery = MutableStateFlow("")
    val trashSearchQuery: StateFlow<String> = _trashSearchQuery.asStateFlow()

    private val _trashFilter = MutableStateFlow(MemoFilterCriteria())
    val trashFilter: StateFlow<MemoFilterCriteria> = _trashFilter.asStateFlow()

    // Unlocked memo IDs (stored separately for memos and trash; survives rotation)
    private val _unlockedMemoIds = MutableStateFlow<Set<Long>>(emptySet())
    val unlockedMemoIds: StateFlow<Set<Long>> = _unlockedMemoIds.asStateFlow()

    private val _unlockedTrashIds = MutableStateFlow<Set<Long>>(emptySet())
    val unlockedTrashIds: StateFlow<Set<Long>> = _unlockedTrashIds.asStateFlow()

    // Pending received .mem file preview
    private val _pendingReceivedMemo = MutableStateFlow<ParsedMemoEntry?>(null)
    val pendingReceivedMemo: StateFlow<ParsedMemoEntry?> = _pendingReceivedMemo.asStateFlow()

    // Pending shared plain text -> opens editor
    private val _pendingSharedText = MutableStateFlow<String?>(null)
    val pendingSharedText: StateFlow<String?> = _pendingSharedText.asStateFlow()

    // Focused memo ID from widget click
    private val _focusedMemoId = MutableStateFlow<Long?>(null)
    val focusedMemoId: StateFlow<Long?> = _focusedMemoId.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<SnackbarEvent>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<SnackbarEvent> = _snackbarEvents.asSharedFlow()

    val allMemos: StateFlow<List<Memo>> = memoRepo.memos
    val allTrashMemos: StateFlow<List<Memo>> = memoRepo.trashMemos

    val displayedMemos: StateFlow<List<Memo>> = combine(
        memoRepo.memos,
        settings,
        _memoFilter,
        _memoSearchQuery
    ) { memos, appSettings, criteria, query ->
        val filtered = MemoFilter.filter(memos, criteria, query)
        MemoSorter.sort(filtered, appSettings.appSortOrder)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val displayedTrashMemos: StateFlow<List<Memo>> = combine(
        memoRepo.trashMemos,
        settings,
        _trashFilter,
        _trashSearchQuery
    ) { memos, appSettings, criteria, query ->
        val filtered = MemoFilter.filter(memos, criteria, query)
        MemoSorter.sort(filtered, appSettings.appSortOrder)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val availableCategories: StateFlow<List<String>> = combine(memoRepo.memos, settings) { memos, _ ->
        memos.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            memoRepo.refreshAll()
        }
    }

    fun refreshData() {
        viewModelScope.launch { memoRepo.refreshAll() }
    }

    fun setMemoSearchQuery(query: String) {
        _memoSearchQuery.value = query
    }

    fun setMemoFilter(criteria: MemoFilterCriteria) {
        _memoFilter.value = criteria
    }

    fun clearMemoFilter() {
        _memoFilter.value = MemoFilterCriteria()
    }

    fun setTrashSearchQuery(query: String) {
        _trashSearchQuery.value = query
    }

    fun setTrashFilter(criteria: MemoFilterCriteria) {
        _trashFilter.value = criteria
    }

    fun clearTrashFilter() {
        _trashFilter.value = MemoFilterCriteria()
    }

    fun unlockMemo(id: Long, unlockAll: Boolean = false) {
        if (unlockAll) {
            _unlockedMemoIds.value = allMemos.value.map { it.id }.toSet()
        } else {
            _unlockedMemoIds.value = _unlockedMemoIds.value + id
        }
    }

    fun lockMemo(id: Long) {
        _unlockedMemoIds.value = _unlockedMemoIds.value - id
    }

    fun unlockTrashMemo(id: Long, unlockAll: Boolean = false) {
        if (unlockAll) {
            _unlockedTrashIds.value = allTrashMemos.value.map { it.id }.toSet()
        } else {
            _unlockedTrashIds.value = _unlockedTrashIds.value + id
        }
    }

    fun lockTrashMemo(id: Long) {
        _unlockedTrashIds.value = _unlockedTrashIds.value - id
    }

    fun onAppBackgrounded() {
        if (settings.value.relockOnBackground) {
            _unlockedMemoIds.value = emptySet()
            _unlockedTrashIds.value = emptySet()
        }
    }

    fun saveMemo(
        existingId: Long?,
        rawCategory: String,
        rawTitle: String,
        rawContent: String,
        isFavorite: Boolean,
        password: String?
    ) {
        val category = rawCategory.trim().ifEmpty { app.getString(R.string.nocategorie) }
        val title = rawTitle.trim().ifEmpty { app.getString(R.string.notitle) }
        val content = rawContent.ifEmpty { app.getString(R.string.nocontent) }
        val cleanPassword = password?.takeIf { it.isNotEmpty() }

        viewModelScope.launch {
            if (existingId == null) {
                val id = memoRepo.insertMemo(category, title, content, isFavorite, cleanPassword)
                if (id != -1L) {
                    emitSnackbar(app.getString(R.string.safed_succesful))
                } else {
                    emitSnackbar(app.getString(R.string.safed_couldnt))
                }
            } else {
                val ok = memoRepo.updateMemo(existingId, category, title, content, isFavorite, cleanPassword)
                if (ok) {
                    if (cleanPassword != null) {
                        _unlockedMemoIds.value = _unlockedMemoIds.value - existingId
                    }
                    emitSnackbar(app.getString(R.string.changed_succesful))
                } else {
                    emitSnackbar(app.getString(R.string.change_couldnt))
                }
            }
        }
    }

    fun toggleFavorite(memo: Memo) {
        viewModelScope.launch {
            memoRepo.toggleFavorite(memo)
        }
    }

    fun deleteMemo(memo: Memo) {
        viewModelScope.launch {
            val trashId = memoRepo.moveToTrash(memo)
            _unlockedMemoIds.value = _unlockedMemoIds.value - memo.id
            _snackbarEvents.tryEmit(
                SnackbarEvent(
                    message = app.getString(R.string.delete_succesful),
                    actionLabel = app.getString(R.string.undo),
                    onAction = {
                        viewModelScope.launch {
                            memoRepo.undoDeleteByTrashId(trashId)
                        }
                    }
                )
            )
        }
    }

    fun deleteAllMemos() {
        viewModelScope.launch {
            memoRepo.moveAllToTrash()
            _unlockedMemoIds.value = emptySet()
            clearMemoFilter()
            emitSnackbar(app.getString(R.string.delete_succesful))
        }
    }

    fun restoreFromTrash(memo: Memo) {
        viewModelScope.launch {
            val ok = memoRepo.restoreFromTrash(memo)
            _unlockedTrashIds.value = _unlockedTrashIds.value - memo.id
            emitSnackbar(
                app.getString(if (ok) R.string.restored_sucessful else R.string.restored_failed)
            )
        }
    }

    fun deleteTrashForever(memo: Memo) {
        viewModelScope.launch {
            memoRepo.deleteFromTrashForever(memo.id)
            _unlockedTrashIds.value = _unlockedTrashIds.value - memo.id
            emitSnackbar(app.getString(R.string.delete_succesful))
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            memoRepo.emptyTrash()
            _unlockedTrashIds.value = emptySet()
            clearTrashFilter()
            emitSnackbar(app.getString(R.string.delete_succesful))
        }
    }

    fun deleteAllDataForever() {
        viewModelScope.launch {
            memoRepo.deleteAllDataForever()
            _unlockedMemoIds.value = emptySet()
            _unlockedTrashIds.value = emptySet()
            clearMemoFilter()
            clearTrashFilter()
            emitSnackbar(app.getString(R.string.delete_succesful))
        }
    }

    // Settings updates
    fun setAppSortOrder(order: SortOrder) = prefsRepo.setAppSortOrder(order)
    fun setWidgetSortOrder(order: SortOrder) {
        prefsRepo.setWidgetSortOrder(order)
        WidgetUpdater.updateAllWidgets(app)
    }
    fun setShowFab(show: Boolean) = prefsRepo.setShowFab(show)
    fun setThemeMode(mode: ThemeMode) {
        prefsRepo.setThemeMode(mode)
        WidgetUpdater.updateAllWidgets(app)
    }
    fun setDynamicColor(enabled: Boolean) {
        prefsRepo.setDynamicColor(enabled)
        WidgetUpdater.updateAllWidgets(app)
    }
    fun setUseBiometrics(enabled: Boolean) = prefsRepo.setUseBiometrics(enabled)
    fun setUnlockAllWithBiometrics(enabled: Boolean) = prefsRepo.setUnlockAllWithBiometrics(enabled)
    fun setRelockOnBackground(enabled: Boolean) = prefsRepo.setRelockOnBackground(enabled)
    fun acceptAgbs() = prefsRepo.setAgbsAccepted(true)

    // Backup & File import
    fun exportBackupToUri(uri: Uri) {
        viewModelScope.launch {
            val memos = memoRepo.getAllMemosDirect()
            if (memos.isEmpty()) {
                emitSnackbar(app.getString(R.string.nomemoscreated))
                return@launch
            }
            val encoded = BackupCodec.encodeBackup(memos)
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    app.contentResolver.openOutputStream(uri)?.use { os ->
                        os.write(encoded.toByteArray(Charsets.UTF_8))
                    } != null
                }.getOrDefault(false)
            }
            emitSnackbar(
                app.getString(if (ok) R.string.allsafedsucessful else R.string.smtwentwrong)
            )
        }
    }

    fun importBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            val fileName = getDisplayName(uri)
            if (fileName != null && !fileName.contains("membck", ignoreCase = true)) {
                emitSnackbar(app.getString(R.string.nobackup))
                return@launch
            }
            val raw = readTextFromUri(uri)
            if (raw == null) {
                emitSnackbar(app.getString(R.string.restored_failed))
                return@launch
            }
            val entries = BackupCodec.parseBackup(raw)
            if (entries.isEmpty()) {
                emitSnackbar(app.getString(R.string.restored_failed))
                return@launch
            }
            val imported = memoRepo.importParsedMemos(entries)
            emitSnackbar(
                when {
                    imported == entries.size -> app.getString(R.string.restored_sucessful)
                    imported > 0 -> app.getString(R.string.restored_partially_sucessful)
                    else -> app.getString(R.string.restored_failed)
                }
            )
        }
    }

    fun handleIncomingFileUri(uri: Uri) {
        viewModelScope.launch {
            val fileName = getDisplayName(uri).orEmpty()
            when {
                fileName.contains("membck", ignoreCase = true) -> importBackupFromUri(uri)
                fileName.contains("mem", ignoreCase = true) -> {
                    val raw = readTextFromUri(uri)
                    val parsed = raw?.let { BackupCodec.parseSingleMemo(it) }
                    if (parsed != null) {
                        _pendingReceivedMemo.value = parsed
                    } else {
                        emitSnackbar(app.getString(R.string.notloaded))
                    }
                }
                else -> emitSnackbar(app.getString(R.string.nofile))
            }
        }
    }

    fun acceptReceivedMemo() {
        val entry = _pendingReceivedMemo.value ?: return
        _pendingReceivedMemo.value = null
        viewModelScope.launch {
            val id = memoRepo.insertMemo(
                category = entry.category,
                title = entry.title,
                content = entry.content,
                isFavorite = entry.isFavorite,
                password = entry.password,
                dateString = entry.dateString
            )
            emitSnackbar(
                app.getString(if (id != -1L) R.string.safed_succesful else R.string.safe_failed)
            )
        }
    }

    fun dismissReceivedMemo() {
        _pendingReceivedMemo.value = null
    }

    fun setPendingSharedText(text: String?) {
        _pendingSharedText.value = text
    }

    fun consumePendingSharedText() {
        _pendingSharedText.value = null
    }

    fun setFocusedMemoId(id: Long?) {
        _focusedMemoId.value = id
    }

    fun emitSnackbar(message: String) {
        _snackbarEvents.tryEmit(SnackbarEvent(message))
    }

    private suspend fun readTextFromUri(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            app.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
        }.getOrNull()
    }

    private fun getDisplayName(uri: Uri): String? {
        if (uri.scheme == "content") {
            runCatching {
                app.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) return cursor.getString(idx)
                    }
                }
            }
        }
        return uri.path?.substringAfterLast('/')
    }
}
