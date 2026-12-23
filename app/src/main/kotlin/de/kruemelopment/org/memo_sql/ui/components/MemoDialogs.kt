package de.kruemelopment.org.memo_sql.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import de.kruemelopment.org.memo_sql.R
import de.kruemelopment.org.memo_sql.data.model.Memo
import de.kruemelopment.org.memo_sql.domain.MemoFilterCriteria
import de.kruemelopment.org.memo_sql.domain.ParsedMemoEntry

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PasswordUnlockDialog(
    expectedPassword: String,
    onSuccess: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    val passwordState = rememberTextFieldState()
    var showError by rememberSaveable { mutableStateOf(false) }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(passwordState.text) {
        val current = passwordState.text.toString()
        if (current.isNotEmpty()) {
            showError = false
            if (current == expectedPassword) {
                onSuccess()
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.insertpassword),
                style = MaterialTheme.typography.titleLarge
            )

            OutlinedSecureTextField(
                state = passwordState,
                label = { Text(stringResource(R.string.password)) },
                isError = showError,
                supportingText = if (showError) {
                    { Text(stringResource(R.string.wrongpassword)) }
                } else null,
                textObfuscationMode = if (passwordVisible) {
                    TextObfuscationMode.Visible
                } else {
                    TextObfuscationMode.Hidden
                },
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = null
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                onKeyboardAction = {
                    if (passwordState.text.toString() == expectedPassword) {
                        onSuccess()
                    } else {
                        showError = true
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End)
            ) {
                OutlinedButton(onClick = onDismiss) {
                    Text(stringResource(R.string.cancel))
                }
                Button(onClick = {
                    if (passwordState.text.toString() == expectedPassword) {
                        onSuccess()
                    } else {
                        showError = true
                    }
                }) {
                    Text(stringResource(R.string.unlock))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemoEditorSheet(
    existingMemo: Memo?,
    existingCategories: List<String>,
    onSave: (category: String, title: String, content: String, isFavorite: Boolean, password: String?) -> Unit,
    onDismiss: () -> Unit,
    initialContent: String? = null
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        MemoEditorForm(
            existingMemo = existingMemo,
            existingCategories = existingCategories,
            onSave = onSave,
            onCancel = onDismiss,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .imePadding(),
            initialContent = initialContent
        )
    }
}

@Composable
fun MemoEditorForm(
    existingMemo: Memo?,
    existingCategories: List<String>,
    onSave: (category: String, title: String, content: String, isFavorite: Boolean, password: String?) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    initialContent: String? = null
) {
    var category by rememberSaveable(existingMemo?.id) {
        mutableStateOf(existingMemo?.category.orEmpty())
    }
    var title by rememberSaveable(existingMemo?.id) {
        mutableStateOf(existingMemo?.title.orEmpty())
    }
    var content by rememberSaveable(existingMemo?.id, initialContent) {
        mutableStateOf(existingMemo?.content ?: initialContent.orEmpty())
    }
    var isFavorite by rememberSaveable(existingMemo?.id) {
        mutableStateOf(existingMemo?.isFavorite ?: false)
    }
    var passwordEnabled by rememberSaveable(existingMemo?.id) {
        mutableStateOf(!existingMemo?.password.isNullOrEmpty())
    }
    val passwordState = rememberTextFieldState(initialText = existingMemo?.password.orEmpty())
    var passwordVisible by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(if (existingMemo == null) R.string.newmemo else R.string.edit_memo),
                style = MaterialTheme.typography.titleLarge
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                PinButton(
                    isPinned = isFavorite,
                    onToggle = { isFavorite = !isFavorite }
                )
                IconButton(onClick = {
                    passwordEnabled = !passwordEnabled
                    if (!passwordEnabled) passwordState.clearText()
                }) {
                    Icon(
                        imageVector = if (passwordEnabled) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                        contentDescription = stringResource(R.string.password),
                        tint = if (passwordEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        OutlinedTextField(
            value = title,
            onValueChange = { if (it.length <= 60) title = it },
            label = { Text(stringResource(R.string.title)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = category,
            onValueChange = { if (it.length <= 40) category = it },
            label = { Text(stringResource(R.string.categorie)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        val suggestedCategories = existingCategories.filter {
            it.isNotBlank() && (category.isBlank() || it.contains(category, ignoreCase = true)) && it != category
        }.take(6)
        if (suggestedCategories.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                suggestedCategories.forEach { suggestion ->
                    SuggestionChip(
                        onClick = { category = suggestion },
                        label = { Text(suggestion) }
                    )
                }
            }
        }

        if (passwordEnabled) {
            OutlinedSecureTextField(
                state = passwordState,
                label = { Text(stringResource(R.string.password)) },
                textObfuscationMode = if (passwordVisible) {
                    TextObfuscationMode.Visible
                } else {
                    TextObfuscationMode.Hidden
                },
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = null
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        OutlinedTextField(
            value = content,
            onValueChange = { content = it },
            label = { Text(stringResource(R.string.content)) },
            minLines = 4,
            maxLines = 12,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End)
        ) {
            OutlinedButton(onClick = onCancel) {
                Text(stringResource(R.string.cancel))
            }
            Button(
                onClick = {
                    val passwordText = passwordState.text.toString()
                    onSave(
                        category,
                        title,
                        content,
                        isFavorite,
                        if (passwordEnabled) passwordText.takeIf { it.isNotEmpty() } else null
                    )
                }
            ) {
                Text(stringResource(R.string.save))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterBottomSheet(
    memos: List<Memo>,
    currentCriteria: MemoFilterCriteria,
    showFavoritesOption: Boolean,
    onApply: (MemoFilterCriteria) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    val categories = memos.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()
    val dates = memos.map { it.dateOnly }.filter { it.isNotBlank() }.distinct()
    val hasFavorites = showFavoritesOption && memos.any { it.isFavorite }
    val hasProtected = memos.any { it.isPasswordProtected }

    var selectedCategories by rememberSaveable { mutableStateOf(currentCriteria.categories) }
    var selectedDates by rememberSaveable { mutableStateOf(currentCriteria.dates) }
    var favoritesOnly by rememberSaveable { mutableStateOf(currentCriteria.favoritesOnly) }
    var protectedOnly by rememberSaveable { mutableStateOf(currentCriteria.passwordProtectedOnly) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.selectwhatshown),
                style = MaterialTheme.typography.titleMedium
            )

            if (hasFavorites || hasProtected) {
                Text(
                    text = stringResource(R.string.special_filters),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (hasFavorites) {
                        SelectableFilterChip(
                            selected = favoritesOnly,
                            label = stringResource(R.string.filter_favorites),
                            onClick = { favoritesOnly = !favoritesOnly }
                        )
                    }
                    if (hasProtected) {
                        SelectableFilterChip(
                            selected = protectedOnly,
                            label = stringResource(R.string.filter_protected),
                            onClick = { protectedOnly = !protectedOnly }
                        )
                    }
                }
            }

            if (categories.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.categorie),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    categories.forEach { cat ->
                        val selected = cat in selectedCategories
                        SelectableFilterChip(
                            selected = selected,
                            label = cat,
                            onClick = {
                                selectedCategories = if (selected) selectedCategories - cat else selectedCategories + cat
                            }
                        )
                    }
                }
            }

            if (dates.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.date),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    dates.forEach { date ->
                        val selected = date in selectedDates
                        SelectableFilterChip(
                            selected = selected,
                            label = date,
                            onClick = {
                                selectedDates = if (selected) selectedDates - date else selectedDates + date
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End)
            ) {
                OutlinedButton(onClick = {
                    onReset()
                    onDismiss()
                }) {
                    Text(stringResource(R.string.reset_filter))
                }
                Button(onClick = {
                    onApply(
                        MemoFilterCriteria(
                            categories = selectedCategories,
                            dates = selectedDates,
                            favoritesOnly = favoritesOnly,
                            passwordProtectedOnly = protectedOnly
                        )
                    )
                    onDismiss()
                }) {
                    Text(stringResource(R.string.select))
                }
            }
        }
    }
}

@Composable
fun SelectableFilterChip(
    selected: Boolean,
    label: String,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        leadingIcon = if (selected) {
            {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(FilterChipDefaults.IconSize)
                )
            }
        } else null,
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareMemoDialog(
    onShareAsText: () -> Unit,
    onShareAsFile: () -> Unit,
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
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = stringResource(R.string.share),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )
            Text(
                text = stringResource(R.string.share_how),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            ListItem(
                leadingContent = {
                    Icon(Icons.Outlined.Description, contentDescription = null)
                },
                modifier = Modifier.clickable {
                    onDismiss()
                    onShareAsText()
                }
            ) {
                Text(stringResource(R.string.astext))
            }
            ListItem(
                leadingContent = {
                    Icon(Icons.AutoMirrored.Outlined.InsertDriveFile, contentDescription = null)
                },
                modifier = Modifier.clickable {
                    onDismiss()
                    onShareAsFile()
                }
            ) {
                Text(stringResource(R.string.asfile))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfirmActionDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmText: String = stringResource(R.string.yes),
    dismissText: String = stringResource(R.string.no),
    isDestructive: Boolean = true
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
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End)
            ) {
                OutlinedButton(onClick = onDismiss) {
                    Text(dismissText)
                }
                Button(
                    colors = if (isDestructive) {
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        )
                    } else {
                        ButtonDefaults.buttonColors()
                    },
                    onClick = {
                        onDismiss()
                        onConfirm()
                    }
                ) {
                    Text(confirmText)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceivedMemoDialog(
    entry: ParsedMemoEntry,
    onSave: () -> Unit,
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
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = entry.title.ifBlank { stringResource(R.string.notitle) },
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = stringResource(R.string.memosended),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${stringResource(R.string.categorie)}: ${entry.category}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 280.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = entry.content,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End)
            ) {
                OutlinedButton(onClick = onDismiss) {
                    Text(stringResource(R.string.cancel))
                }
                Button(onClick = onSave) {
                    Text(stringResource(R.string.save))
                }
            }
        }
    }
}
