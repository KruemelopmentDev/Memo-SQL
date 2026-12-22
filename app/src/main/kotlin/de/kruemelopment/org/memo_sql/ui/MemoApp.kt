package de.kruemelopment.org.memo_sql.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.NoteAlt
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import de.kruemelopment.org.memo_sql.R
import de.kruemelopment.org.memo_sql.data.model.Memo
import de.kruemelopment.org.memo_sql.ui.components.MemoEditorSheet
import de.kruemelopment.org.memo_sql.ui.components.ReceivedMemoDialog
import de.kruemelopment.org.memo_sql.ui.screens.LibrariesScreen
import de.kruemelopment.org.memo_sql.ui.screens.MemosScreen
import de.kruemelopment.org.memo_sql.ui.screens.SettingsScreen
import de.kruemelopment.org.memo_sql.ui.screens.TrashScreen
import de.kruemelopment.org.memo_sql.ui.theme.MemoSqlTheme
import de.kruemelopment.org.memo_sql.ui.viewmodel.MainViewModel

private enum class TopDestination(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector
) {
    MEMOS("memos", R.string.memos, Icons.Outlined.NoteAlt),
    TRASH("trash", R.string.papierkorb, Icons.Outlined.DeleteOutline),
    SETTINGS("settings", R.string.settings, Icons.Outlined.Settings)
}

private const val ROUTE_LIBRARIES = "libraries"

@Composable
fun MemoApp(
    viewModel: MainViewModel,
    windowSizeClass: WindowSizeClass
) {
    val settings by viewModel.settings.collectAsState()
    val allMemos by viewModel.allMemos.collectAsState()
    val displayedMemos by viewModel.displayedMemos.collectAsState()
    val allTrashMemos by viewModel.allTrashMemos.collectAsState()
    val displayedTrashMemos by viewModel.displayedTrashMemos.collectAsState()
    val categories by viewModel.availableCategories.collectAsState()
    val memoSearch by viewModel.memoSearchQuery.collectAsState()
    val memoFilter by viewModel.memoFilter.collectAsState()
    val trashSearch by viewModel.trashSearchQuery.collectAsState()
    val trashFilter by viewModel.trashFilter.collectAsState()
    val unlockedMemoIds by viewModel.unlockedMemoIds.collectAsState()
    val unlockedTrashIds by viewModel.unlockedTrashIds.collectAsState()
    val focusedMemoId by viewModel.focusedMemoId.collectAsState()
    val pendingReceivedMemo by viewModel.pendingReceivedMemo.collectAsState()
    val pendingSharedText by viewModel.pendingSharedText.collectAsState()

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: TopDestination.MEMOS.route

    val snackbarHostState = remember { SnackbarHostState() }

    // Editor sheet state (survives rotation via rememberSaveable ID)
    var showEditorSheet by rememberSaveable { mutableStateOf(false) }
    var editingMemoId by rememberSaveable { mutableStateOf<Long?>(null) }
    var editorInitialContent by rememberSaveable { mutableStateOf<String?>(null) }

    val editingMemo: Memo? = remember(editingMemoId, allMemos) {
        editingMemoId?.let { id -> allMemos.firstOrNull { it.id == id } }
    }

    LaunchedEffect(pendingSharedText) {
        if (pendingSharedText != null) {
            editingMemoId = null
            editorInitialContent = pendingSharedText
            showEditorSheet = true
            viewModel.consumePendingSharedText()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { event ->
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = event.message,
                actionLabel = event.actionLabel,
                duration = if (event.actionLabel != null) SnackbarDuration.Long else SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                event.onAction?.invoke()
            }
        }
    }

    val useNavigationRail = windowSizeClass.widthSizeClass != WindowWidthSizeClass.Compact
    val gridColumns = when (windowSizeClass.widthSizeClass) {
        WindowWidthSizeClass.Compact -> 1
        WindowWidthSizeClass.Medium -> 2
        WindowWidthSizeClass.Expanded -> 3
        else -> 1
    }

    val navigateToTopLevel: (TopDestination) -> Unit = { dest ->
        navController.navigate(dest.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val openNewMemoEditor: () -> Unit = {
        editingMemoId = null
        editorInitialContent = null
        showEditorSheet = true
    }

    MemoSqlTheme(
        themeMode = settings.themeMode,
        dynamicColor = settings.dynamicColor
    ) {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        shape = RoundedCornerShape(14.dp),
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        actionColor = MaterialTheme.colorScheme.primary
                    )
                }
            },
            bottomBar = {
                if (!useNavigationRail && currentRoute != ROUTE_LIBRARIES) {
                    NavigationBar {
                        TopDestination.entries.forEach { dest ->
                            NavigationBarItem(
                                selected = currentRoute == dest.route,
                                onClick = { navigateToTopLevel(dest) },
                                icon = { Icon(dest.icon, contentDescription = stringResource(dest.labelRes)) },
                                label = { Text(stringResource(dest.labelRes)) }
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (!useNavigationRail && currentRoute == TopDestination.MEMOS.route && settings.showFab) {
                    FloatingActionButton(onClick = openNewMemoEditor) {
                        Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.newmemo))
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail && currentRoute != ROUTE_LIBRARIES) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        header = {
                            if (settings.showFab) {
                                Spacer(modifier = Modifier.height(8.dp))
                                FloatingActionButton(onClick = openNewMemoEditor) {
                                    Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.newmemo))
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                            }
                        }
                    ) {
                        TopDestination.entries.forEach { dest ->
                            NavigationRailItem(
                                selected = currentRoute == dest.route,
                                onClick = { navigateToTopLevel(dest) },
                                icon = { Icon(dest.icon, contentDescription = stringResource(dest.labelRes)) },
                                label = { Text(stringResource(dest.labelRes)) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = navController,
                        startDestination = TopDestination.MEMOS.route
                    ) {
                        composable(TopDestination.MEMOS.route) {
                            MemosScreen(
                                allMemos = allMemos,
                                displayedMemos = displayedMemos,
                                settings = settings,
                                searchQuery = memoSearch,
                                filterCriteria = memoFilter,
                                unlockedIds = unlockedMemoIds,
                                focusedMemoId = focusedMemoId,
                                gridColumns = gridColumns,
                                onSearchQueryChange = viewModel::setMemoSearchQuery,
                                onApplyFilter = viewModel::setMemoFilter,
                                onResetFilter = viewModel::clearMemoFilter,
                                onSortOrderChange = viewModel::setAppSortOrder,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onEditMemo = { memo ->
                                    editingMemoId = memo.id
                                    editorInitialContent = null
                                    showEditorSheet = true
                                },
                                onDeleteMemo = viewModel::deleteMemo,
                                onDeleteAllMemos = viewModel::deleteAllMemos,
                                onUnlockMemo = viewModel::unlockMemo,
                                onLockMemo = viewModel::lockMemo,
                                onShowMessage = viewModel::emitSnackbar
                            )
                        }

                        composable(TopDestination.TRASH.route) {
                            TrashScreen(
                                allTrashMemos = allTrashMemos,
                                displayedTrashMemos = displayedTrashMemos,
                                settings = settings,
                                searchQuery = trashSearch,
                                filterCriteria = trashFilter,
                                unlockedIds = unlockedTrashIds,
                                gridColumns = gridColumns,
                                onSearchQueryChange = viewModel::setTrashSearchQuery,
                                onApplyFilter = viewModel::setTrashFilter,
                                onResetFilter = viewModel::clearTrashFilter,
                                onRestoreMemo = viewModel::restoreFromTrash,
                                onDeleteForever = viewModel::deleteTrashForever,
                                onEmptyTrash = viewModel::emptyTrash,
                                onUnlockMemo = viewModel::unlockTrashMemo,
                                onLockMemo = viewModel::lockTrashMemo,
                                onShowMessage = viewModel::emitSnackbar
                            )
                        }

                        composable(TopDestination.SETTINGS.route) {
                            SettingsScreen(
                                settings = settings,
                                onAppSortOrderChange = viewModel::setAppSortOrder,
                                onWidgetSortOrderChange = viewModel::setWidgetSortOrder,
                                onShowFabChange = viewModel::setShowFab,
                                onThemeModeChange = viewModel::setThemeMode,
                                onDynamicColorChange = viewModel::setDynamicColor,
                                onUseBiometricsChange = viewModel::setUseBiometrics,
                                onUnlockAllChange = viewModel::setUnlockAllWithBiometrics,
                                onRelockOnBackgroundChange = viewModel::setRelockOnBackground,
                                onExportBackup = viewModel::exportBackupToUri,
                                onImportBackup = viewModel::importBackupFromUri,
                                onDeleteAllForever = viewModel::deleteAllDataForever,
                                onOpenLibraries = { navController.navigate(ROUTE_LIBRARIES) }
                            )
                        }

                        composable(ROUTE_LIBRARIES) {
                            LibrariesScreen(onBack = { navController.popBackStack() })
                        }
                    }
                }
            }
        }

        if (showEditorSheet) {
            MemoEditorSheet(
                existingMemo = editingMemo,
                initialContent = editorInitialContent,
                existingCategories = categories,
                onSave = { category, title, content, isFavorite, password ->
                    viewModel.saveMemo(
                        existingId = editingMemo?.id,
                        rawCategory = category,
                        rawTitle = title,
                        rawContent = content,
                        isFavorite = isFavorite,
                        password = password
                    )
                    showEditorSheet = false
                    editingMemoId = null
                    editorInitialContent = null
                },
                onDismiss = {
                    showEditorSheet = false
                    editingMemoId = null
                    editorInitialContent = null
                }
            )
        }

        pendingReceivedMemo?.let { entry ->
            ReceivedMemoDialog(
                entry = entry,
                onSave = viewModel::acceptReceivedMemo,
                onDismiss = viewModel::dismissReceivedMemo
            )
        }
    }
}
