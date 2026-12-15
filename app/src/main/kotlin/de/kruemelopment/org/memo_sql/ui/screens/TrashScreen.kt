package de.kruemelopment.org.memo_sql.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.FilterListOff
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.kruemelopment.org.memo_sql.R
import de.kruemelopment.org.memo_sql.data.model.AppSettings
import de.kruemelopment.org.memo_sql.data.model.Memo
import de.kruemelopment.org.memo_sql.domain.MemoFilterCriteria
import de.kruemelopment.org.memo_sql.ui.components.ConfirmActionDialog
import de.kruemelopment.org.memo_sql.ui.components.FilterBottomSheet
import de.kruemelopment.org.memo_sql.ui.components.MemoCard
import de.kruemelopment.org.memo_sql.ui.components.PasswordUnlockDialog
import de.kruemelopment.org.memo_sql.ui.components.ShareHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrashScreen(
    allTrashMemos: List<Memo>,
    displayedTrashMemos: List<Memo>,
    settings: AppSettings,
    searchQuery: String,
    filterCriteria: MemoFilterCriteria,
    unlockedIds: Set<Long>,
    gridColumns: Int,
    onSearchQueryChange: (String) -> Unit,
    onApplyFilter: (MemoFilterCriteria) -> Unit,
    onResetFilter: () -> Unit,
    onRestoreMemo: (Memo) -> Unit,
    onDeleteForever: (Memo) -> Unit,
    onEmptyTrash: () -> Unit,
    onUnlockMemo: (Long, Boolean) -> Unit,
    onLockMemo: (Long) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var searchActive by rememberSaveable { mutableStateOf(searchQuery.isNotEmpty()) }
    var showFilterSheet by rememberSaveable { mutableStateOf(false) }
    var showEmptyTrashDialog by rememberSaveable { mutableStateOf(false) }
    var memoToDeleteForever by remember { mutableStateOf<Memo?>(null) }
    var passwordPromptMemo by remember { mutableStateOf<Memo?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                if (searchActive) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = { Text(stringResource(R.string.search)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Text(stringResource(R.string.papierkorb))
                }
            },
            actions = {
                if (allTrashMemos.isNotEmpty()) {
                    IconButton(onClick = {
                        if (searchActive) {
                            searchActive = false
                            onSearchQueryChange("")
                        } else {
                            searchActive = true
                        }
                    }) {
                        Icon(
                            imageVector = if (searchActive) Icons.Outlined.Close else Icons.Outlined.Search,
                            contentDescription = stringResource(R.string.search)
                        )
                    }

                    if (!searchActive) {
                        IconButton(onClick = {
                            if (filterCriteria.isActive) onResetFilter() else showFilterSheet = true
                        }) {
                            BadgedBox(badge = { if (filterCriteria.isActive) Badge() }) {
                                Icon(
                                    imageVector = if (filterCriteria.isActive) Icons.Outlined.FilterListOff else Icons.Outlined.FilterList,
                                    contentDescription = stringResource(R.string.filter)
                                )
                            }
                        }

                        IconButton(onClick = { showEmptyTrashDialog = true }) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteForever,
                                contentDescription = stringResource(R.string.empty_trash_action)
                            )
                        }
                    }
                }
            }
        )

        if (displayedTrashMemos.isEmpty()) {
            val emptyMessage = when {
                allTrashMemos.isEmpty() -> stringResource(R.string.nodeletedmemos)
                searchQuery.isNotBlank() -> stringResource(R.string.nomemochars)
                else -> stringResource(R.string.nomemoselected)
            }
            EmptyStateView(message = emptyMessage)
        } else if (gridColumns <= 1) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(displayedTrashMemos, key = { it.id }) { memo ->
                    val isLocked = memo.isPasswordProtected && memo.id !in unlockedIds
                    MemoCard(
                        memo = memo,
                        isLocked = isLocked,
                        isTrashMode = true,
                        onToggleLock = {
                            if (isLocked) {
                                requestUnlock(
                                    context = context,
                                    memo = memo,
                                    settings = settings,
                                    onUnlocked = { unlockAll ->
                                        onUnlockMemo(memo.id, unlockAll)
                                        onShowMessage(
                                            context.getString(
                                                if (unlockAll) R.string.memos_unlocked else R.string.memo_unlocked
                                            )
                                        )
                                    },
                                    onFallbackToPassword = { passwordPromptMemo = memo }
                                )
                            } else {
                                onLockMemo(memo.id)
                            }
                        },
                        onCopy = {
                            ShareHelper.copyToClipboard(context, memo.content)
                            onShowMessage(context.getString(R.string.copyclipboard))
                        },
                        onRestore = { onRestoreMemo(memo) },
                        onDelete = { memoToDeleteForever = memo },
                        onLockedWarning = { onShowMessage(context.getString(R.string.firstunlock)) }
                    )
                }
            }
        } else {
            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Fixed(gridColumns),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalItemSpacing = 12.dp
            ) {
                items(displayedTrashMemos, key = { it.id }) { memo ->
                    val isLocked = memo.isPasswordProtected && memo.id !in unlockedIds
                    MemoCard(
                        memo = memo,
                        isLocked = isLocked,
                        isTrashMode = true,
                        onToggleLock = {
                            if (isLocked) {
                                requestUnlock(
                                    context = context,
                                    memo = memo,
                                    settings = settings,
                                    onUnlocked = { unlockAll ->
                                        onUnlockMemo(memo.id, unlockAll)
                                        onShowMessage(
                                            context.getString(
                                                if (unlockAll) R.string.memos_unlocked else R.string.memo_unlocked
                                            )
                                        )
                                    },
                                    onFallbackToPassword = { passwordPromptMemo = memo }
                                )
                            } else {
                                onLockMemo(memo.id)
                            }
                        },
                        onCopy = {
                            ShareHelper.copyToClipboard(context, memo.content)
                            onShowMessage(context.getString(R.string.copyclipboard))
                        },
                        onRestore = { onRestoreMemo(memo) },
                        onDelete = { memoToDeleteForever = memo },
                        onLockedWarning = { onShowMessage(context.getString(R.string.firstunlock)) }
                    )
                }
            }
        }
    }

    if (showFilterSheet) {
        FilterBottomSheet(
            memos = allTrashMemos,
            currentCriteria = filterCriteria,
            showFavoritesOption = false,
            onApply = onApplyFilter,
            onReset = onResetFilter,
            onDismiss = { showFilterSheet = false }
        )
    }

    if (showEmptyTrashDialog) {
        ConfirmActionDialog(
            title = stringResource(R.string.confirmdeletion),
            message = stringResource(R.string.emptytrash),
            onConfirm = onEmptyTrash,
            onDismiss = { showEmptyTrashDialog = false }
        )
    }

    memoToDeleteForever?.let { memo ->
        ConfirmActionDialog(
            title = stringResource(R.string.confirmdeletion),
            message = stringResource(R.string.deleteforever),
            onConfirm = { onDeleteForever(memo) },
            onDismiss = { memoToDeleteForever = null }
        )
    }

    passwordPromptMemo?.let { memo ->
        PasswordUnlockDialog(
            expectedPassword = memo.password.orEmpty(),
            onSuccess = {
                onUnlockMemo(memo.id, false)
                passwordPromptMemo = null
            },
            onDismiss = { passwordPromptMemo = null }
        )
    }
}
