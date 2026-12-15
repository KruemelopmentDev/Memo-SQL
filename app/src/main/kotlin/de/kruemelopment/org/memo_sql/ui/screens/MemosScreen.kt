package de.kruemelopment.org.memo_sql.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.FilterListOff
import androidx.compose.material.icons.outlined.NoteAlt
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import de.kruemelopment.org.memo_sql.R
import de.kruemelopment.org.memo_sql.data.model.AppSettings
import de.kruemelopment.org.memo_sql.data.model.Memo
import de.kruemelopment.org.memo_sql.data.model.SortOrder
import de.kruemelopment.org.memo_sql.domain.MemoFilterCriteria
import de.kruemelopment.org.memo_sql.ui.components.BiometricAuthHelper
import de.kruemelopment.org.memo_sql.ui.components.ConfirmActionDialog
import de.kruemelopment.org.memo_sql.ui.components.FilterBottomSheet
import de.kruemelopment.org.memo_sql.ui.components.MemoCard
import de.kruemelopment.org.memo_sql.ui.components.PasswordUnlockDialog
import de.kruemelopment.org.memo_sql.ui.components.ShareHelper
import de.kruemelopment.org.memo_sql.ui.components.ShareMemoDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemosScreen(
    allMemos: List<Memo>,
    displayedMemos: List<Memo>,
    settings: AppSettings,
    searchQuery: String,
    filterCriteria: MemoFilterCriteria,
    unlockedIds: Set<Long>,
    focusedMemoId: Long?,
    gridColumns: Int,
    onSearchQueryChange: (String) -> Unit,
    onApplyFilter: (MemoFilterCriteria) -> Unit,
    onResetFilter: () -> Unit,
    onSortOrderChange: (SortOrder) -> Unit,
    onToggleFavorite: (Memo) -> Unit,
    onEditMemo: (Memo) -> Unit,
    onDeleteMemo: (Memo) -> Unit,
    onDeleteAllMemos: () -> Unit,
    onUnlockMemo: (Long, Boolean) -> Unit,
    onLockMemo: (Long) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var searchActive by rememberSaveable { mutableStateOf(searchQuery.isNotEmpty()) }
    var showFilterSheet by rememberSaveable { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showDeleteAllDialog by rememberSaveable { mutableStateOf(false) }
    var memoToDelete by remember { mutableStateOf<Memo?>(null) }
    var memoToShare by remember { mutableStateOf<Memo?>(null) }
    var passwordPromptMemo by remember { mutableStateOf<Memo?>(null) }

    val sortLabels = stringArrayResource(R.array.listentries)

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
                    Text(stringResource(R.string.memos))
                }
            },
            actions = {
                if (allMemos.isNotEmpty()) {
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
                            BadgedBox(
                                badge = {
                                    if (filterCriteria.isActive) Badge()
                                }
                            ) {
                                Icon(
                                    imageVector = if (filterCriteria.isActive) Icons.Outlined.FilterListOff else Icons.Outlined.FilterList,
                                    contentDescription = stringResource(R.string.filter)
                                )
                            }
                        }

                        Box {
                            IconButton(onClick = { showSortMenu = true }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.Sort,
                                    contentDescription = stringResource(R.string.sorting)
                                )
                            }
                            DropdownMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false }
                            ) {
                                SortOrder.entries.forEachIndexed { idx, order ->
                                    DropdownMenuItem(
                                        text = { Text(sortLabels.getOrElse(idx) { order.name }) },
                                        leadingIcon = {
                                            RadioButton(
                                                selected = settings.appSortOrder == order,
                                                onClick = null
                                            )
                                        },
                                        onClick = {
                                            showSortMenu = false
                                            onSortOrderChange(order)
                                        }
                                    )
                                }
                            }
                        }

                        IconButton(onClick = { showDeleteAllDialog = true }) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteSweep,
                                contentDescription = stringResource(R.string.delete)
                            )
                        }
                    }
                }
            }
        )

        if (displayedMemos.isEmpty()) {
            val emptyMessage = when {
                allMemos.isEmpty() -> stringResource(R.string.nomemossafed)
                searchQuery.isNotBlank() -> stringResource(R.string.nomemochars)
                else -> stringResource(R.string.nomemoselected)
            }
            EmptyStateView(message = emptyMessage)
        } else {
            val (pinnedMemos, otherMemos) = remember(displayedMemos) {
                displayedMemos.partition { it.isFavorite }
            }
            val showSections = pinnedMemos.isNotEmpty()

            @Composable
            fun RenderMemoCard(memo: Memo) {
                val isLocked = memo.isPasswordProtected && memo.id !in unlockedIds
                MemoCard(
                    memo = memo,
                    isLocked = isLocked,
                    isTrashMode = false,
                    isHighlighted = focusedMemoId == memo.id,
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
                    onToggleFavorite = { onToggleFavorite(memo) },
                    onEdit = { onEditMemo(memo) },
                    onShare = { memoToShare = memo },
                    onCopy = {
                        ShareHelper.copyToClipboard(context, memo.content)
                        onShowMessage(context.getString(R.string.copyclipboard))
                    },
                    onDelete = { memoToDelete = memo },
                    onLockedWarning = { onShowMessage(context.getString(R.string.firstunlock)) }
                )
            }

            if (gridColumns <= 1) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (showSections) {
                        item(key = "header_pinned") {
                            MemoSectionHeader(
                                title = stringResource(R.string.pinned_section),
                                showPinIcon = true
                            )
                        }
                        items(pinnedMemos, key = { it.id }) { memo ->
                            RenderMemoCard(memo)
                        }
                        if (otherMemos.isNotEmpty()) {
                            item(key = "header_other") {
                                MemoSectionHeader(
                                    title = stringResource(R.string.other_section),
                                    showPinIcon = false,
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                            }
                        }
                    }
                    items(otherMemos, key = { it.id }) { memo ->
                        RenderMemoCard(memo)
                    }
                }
            } else {
                LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Fixed(gridColumns),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalItemSpacing = 12.dp
                ) {
                    if (showSections) {
                        item(key = "header_pinned", span = StaggeredGridItemSpan.FullLine) {
                            MemoSectionHeader(
                                title = stringResource(R.string.pinned_section),
                                showPinIcon = true
                            )
                        }
                        items(pinnedMemos, key = { it.id }) { memo ->
                            RenderMemoCard(memo)
                        }
                        if (otherMemos.isNotEmpty()) {
                            item(key = "header_other", span = StaggeredGridItemSpan.FullLine) {
                                MemoSectionHeader(
                                    title = stringResource(R.string.other_section),
                                    showPinIcon = false,
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                            }
                        }
                    }
                    items(otherMemos, key = { it.id }) { memo ->
                        RenderMemoCard(memo)
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        FilterBottomSheet(
            memos = allMemos,
            currentCriteria = filterCriteria,
            showFavoritesOption = true,
            onApply = onApplyFilter,
            onReset = onResetFilter,
            onDismiss = { showFilterSheet = false }
        )
    }

    if (showDeleteAllDialog) {
        ConfirmActionDialog(
            title = stringResource(R.string.confirmdeletion),
            message = stringResource(R.string.suredeletmemo),
            onConfirm = onDeleteAllMemos,
            onDismiss = { showDeleteAllDialog = false }
        )
    }

    memoToDelete?.let { memo ->
        ConfirmActionDialog(
            title = stringResource(R.string.confirmdeletion),
            message = stringResource(R.string.deletethismemo),
            onConfirm = { onDeleteMemo(memo) },
            onDismiss = { memoToDelete = null }
        )
    }

    memoToShare?.let { memo ->
        ShareMemoDialog(
            onShareAsText = { ShareHelper.shareAsText(context, memo) },
            onShareAsFile = {
                val ok = ShareHelper.shareAsFile(context, memo)
                if (!ok) onShowMessage(context.getString(R.string.smtwentwrong))
            },
            onDismiss = { memoToShare = null }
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

@Composable
private fun MemoSectionHeader(
    title: String,
    showPinIcon: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showPinIcon) {
            Icon(
                imageVector = Icons.Outlined.PushPin,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
fun EmptyStateView(message: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Outlined.NoteAlt,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

internal fun requestUnlock(
    context: android.content.Context,
    memo: Memo,
    settings: AppSettings,
    onUnlocked: (unlockAll: Boolean) -> Unit,
    onFallbackToPassword: () -> Unit
) {
    val activity = context as? FragmentActivity
    if (settings.useBiometrics && activity != null && BiometricAuthHelper.isAvailable(context)) {
        BiometricAuthHelper.authenticate(
            activity = activity,
            onSuccess = { onUnlocked(settings.unlockAllWithBiometrics) },
            onFallbackToPassword = onFallbackToPassword
        )
    } else {
        onFallbackToPassword()
    }
}
