package de.kruemelopment.org.memo_sql.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ColorLens
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.LockClock
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.kruemelopment.org.memo_sql.R
import de.kruemelopment.org.memo_sql.data.model.AppSettings
import de.kruemelopment.org.memo_sql.data.model.SortOrder
import de.kruemelopment.org.memo_sql.data.model.ThemeMode
import de.kruemelopment.org.memo_sql.domain.MemoDateFormatter
import de.kruemelopment.org.memo_sql.ui.components.BiometricAuthHelper
import de.kruemelopment.org.memo_sql.ui.components.ConfirmActionDialog
import androidx.core.net.toUri

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onAppSortOrderChange: (SortOrder) -> Unit,
    onWidgetSortOrderChange: (SortOrder) -> Unit,
    onShowFabChange: (Boolean) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onUseBiometricsChange: (Boolean) -> Unit,
    onUnlockAllChange: (Boolean) -> Unit,
    onRelockOnBackgroundChange: (Boolean) -> Unit,
    onExportBackup: (Uri) -> Unit,
    onImportBackup: (Uri) -> Unit,
    onDeleteAllForever: () -> Unit,
    onOpenLibraries: () -> Unit
) {
    val context = LocalContext.current
    val biometricAvailable = remember { BiometricAuthHelper.isAvailable(context) }
    val sortLabels = stringArrayResource(R.array.listentries)

    var showAppSortDialog by rememberSaveable { mutableStateOf(false) }
    var showWidgetSortDialog by rememberSaveable { mutableStateOf(false) }
    var showThemeDialog by rememberSaveable { mutableStateOf(false) }
    var showDeleteAllDialog by rememberSaveable { mutableStateOf(false) }

    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) onExportBackup(uri)
    }

    val openBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportBackup(uri)
    }

    val themeLabel = when (settings.themeMode) {
        ThemeMode.SYSTEM -> stringResource(R.string.theme_system)
        ThemeMode.LIGHT -> stringResource(R.string.theme_light)
        ThemeMode.DARK -> stringResource(R.string.theme_dark)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(title = { Text(stringResource(R.string.settings)) })

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp)
        ) {
            SettingsSectionHeader(stringResource(R.string.section_appearance))

            SettingsClickableRow(
                icon = Icons.Outlined.DarkMode,
                title = stringResource(R.string.theme_title),
                subtitle = themeLabel,
                onClick = { showThemeDialog = true }
            )

            val supportsDynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
            SettingsSwitchRow(
                icon = Icons.Outlined.ColorLens,
                title = stringResource(R.string.dynamic_color_title),
                subtitle = stringResource(
                    if (supportsDynamicColor) R.string.dynamic_color_desc else R.string.dynamic_color_unavailable
                ),
                checked = supportsDynamicColor && settings.dynamicColor,
                enabled = supportsDynamicColor,
                onCheckedChange = onDynamicColorChange
            )

            SettingsSwitchRow(
                icon = null,
                title = stringResource(R.string.newmemooverlay),
                subtitle = stringResource(R.string.newmemooverlay_des),
                checked = settings.showFab,
                onCheckedChange = onShowFabChange
            )

            SettingsClickableRow(
                icon = Icons.AutoMirrored.Outlined.Sort,
                title = stringResource(R.string.sorting),
                subtitle = sortLabels.getOrElse(settings.appSortOrder.ordinal) { "" },
                onClick = { showAppSortDialog = true }
            )

            SettingsClickableRow(
                icon = Icons.Outlined.Widgets,
                title = stringResource(R.string.widgetsorting),
                subtitle = sortLabels.getOrElse(settings.widgetSortOrder.ordinal) { "" },
                onClick = { showWidgetSortDialog = true }
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            SettingsSectionHeader(stringResource(R.string.section_data))

            SettingsClickableRow(
                icon = Icons.Outlined.Backup,
                title = stringResource(R.string.createbackup),
                subtitle = stringResource(R.string.createbackup_des),
                onClick = {
                    val fileName = "Memo_${MemoDateFormatter.backupTimestamp()}.membck"
                    createBackupLauncher.launch(fileName)
                }
            )

            SettingsClickableRow(
                icon = Icons.Outlined.FileOpen,
                title = stringResource(R.string.loadbackup),
                subtitle = stringResource(R.string.loadbackup_des),
                onClick = { openBackupLauncher.launch(arrayOf("*/*")) }
            )

            SettingsClickableRow(
                icon = Icons.Outlined.DeleteForever,
                title = stringResource(R.string.deleteallforever),
                subtitle = stringResource(R.string.deleteallforever_des),
                isDestructive = true,
                onClick = { showDeleteAllDialog = true }
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            SettingsSectionHeader(stringResource(R.string.safety))

            if (biometricAvailable) {
                SettingsSwitchRow(
                    icon = Icons.Outlined.Fingerprint,
                    title = stringResource(R.string.fingerprint),
                    subtitle = stringResource(R.string.fingerprint_des),
                    checked = settings.useBiometrics,
                    onCheckedChange = onUseBiometricsChange
                )

                if (settings.useBiometrics) {
                    SettingsSwitchRow(
                        icon = null,
                        title = stringResource(R.string.allunlock),
                        subtitle = stringResource(R.string.allunlock_des),
                        checked = settings.unlockAllWithBiometrics,
                        onCheckedChange = onUnlockAllChange
                    )
                }
            }

            SettingsSwitchRow(
                icon = Icons.Outlined.LockClock,
                title = stringResource(R.string.unlockmemo),
                subtitle = stringResource(R.string.unlockmemo_des),
                checked = settings.relockOnBackground,
                onCheckedChange = onRelockOnBackgroundChange
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            SettingsSectionHeader(stringResource(R.string.about))

            val termsUrl = stringResource(R.string.nutzungsbedingungen)
            val privacyUrl = stringResource(R.string.datens)
            val appName = stringResource(R.string.app_name)

            SettingsClickableRow(
                icon = Icons.Outlined.Description,
                title = stringResource(R.string.nutzungsbed),
                subtitle = null,
                onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, termsUrl.toUri())) }
            )

            SettingsClickableRow(
                icon = Icons.Outlined.PrivacyTip,
                title = stringResource(R.string.datenschutze),
                subtitle = null,
                onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, privacyUrl.toUri())) }
            )

            SettingsClickableRow(
                icon = Icons.Outlined.Email,
                title = stringResource(R.string.contact),
                subtitle = "kruemelopment.dev@gmail.com",
                onClick = {
                    val intent = Intent(Intent.ACTION_SENDTO).apply {
                        data = "mailto:kruemelopment.dev@gmail.com".toUri()
                        putExtra(Intent.EXTRA_SUBJECT, appName)
                    }
                    runCatching { context.startActivity(intent) }
                }
            )

            SettingsClickableRow(
                icon = Icons.Outlined.Code,
                title = stringResource(R.string.libraries),
                subtitle = null,
                onClick = onOpenLibraries
            )
        }
    }

    if (showAppSortDialog) {
        SingleChoiceDialog(
            title = stringResource(R.string.sorting),
            options = List(SortOrder.entries.size) { i -> sortLabels.getOrElse(i) { "" } },
            selectedIndex = settings.appSortOrder.ordinal,
            onSelect = { idx ->
                onAppSortOrderChange(SortOrder.entries[idx])
                showAppSortDialog = false
            },
            onDismiss = { showAppSortDialog = false }
        )
    }

    if (showWidgetSortDialog) {
        SingleChoiceDialog(
            title = stringResource(R.string.widgetsorting),
            options = List(SortOrder.entries.size) { i -> sortLabels.getOrElse(i) { "" } },
            selectedIndex = settings.widgetSortOrder.ordinal,
            onSelect = { idx ->
                onWidgetSortOrderChange(SortOrder.entries[idx])
                showWidgetSortDialog = false
            },
            onDismiss = { showWidgetSortDialog = false }
        )
    }

    if (showThemeDialog) {
        val options = listOf(
            stringResource(R.string.theme_system),
            stringResource(R.string.theme_light),
            stringResource(R.string.theme_dark)
        )
        SingleChoiceDialog(
            title = stringResource(R.string.theme_title),
            options = options,
            selectedIndex = settings.themeMode.ordinal,
            onSelect = { idx ->
                onThemeModeChange(ThemeMode.entries[idx])
                showThemeDialog = false
            },
            onDismiss = { showThemeDialog = false }
        )
    }

    if (showDeleteAllDialog) {
        ConfirmActionDialog(
            title = stringResource(R.string.confirmdeletion),
            message = stringResource(R.string.deleteall),
            onConfirm = onDeleteAllForever,
            onDismiss = { showDeleteAllDialog = false }
        )
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
    )
}

@Composable
private fun SettingsClickableRow(
    icon: ImageVector?,
    title: String,
    subtitle: String?,
    isDestructive: Boolean = false,
    onClick: () -> Unit
) {
    ListItem(
        supportingContent = subtitle?.let { { Text(it) } },
        leadingContent = icon?.let {
            {
                Icon(
                    imageVector = it,
                    contentDescription = null,
                    tint = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = title,
            color = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector?,
    title: String,
    subtitle: String?,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    ListItem(
        supportingContent = subtitle?.let { { Text(it) } },
        leadingContent = icon?.let {
            {
                Icon(
                    imageVector = it,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        trailingContent = {
            Switch(
                checked = checked,
                enabled = enabled,
                onCheckedChange = onCheckedChange
            )
        },
        modifier = if (enabled) Modifier.clickable { onCheckedChange(!checked) } else Modifier
    ) {
        Text(title)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SingleChoiceDialog(
    title: String,
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            options.forEachIndexed { index, label ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(index) }
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = index == selectedIndex, onClick = { onSelect(index) })
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
        }
    }
}
