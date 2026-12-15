package de.kruemelopment.org.memo_sql

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import de.kruemelopment.org.memo_sql.data.model.Memo
import de.kruemelopment.org.memo_sql.domain.MemoSorter
import de.kruemelopment.org.memo_sql.ui.components.BiometricAuthHelper
import de.kruemelopment.org.memo_sql.ui.components.PasswordUnlockDialog
import de.kruemelopment.org.memo_sql.ui.theme.MemoSqlTheme
import de.kruemelopment.org.memo_sql.widget.WidgetUpdater
import kotlinx.coroutines.launch

class WidgeteinzelnesMemoConfigureActivity : FragmentActivity() {
    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)

        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val app = application as MemoApplication

        setContent {
            val settings by app.preferencesRepository.settings.collectAsState()
            var memos by remember { mutableStateOf<List<Memo>>(emptyList()) }
            var selectedMemoId by rememberSaveable {
                mutableStateOf(app.preferencesRepository.getSingleWidgetMemoId(appWidgetId))
            }
            var passwordMemo by remember { mutableStateOf<Memo?>(null) }

            LaunchedEffect(Unit) {
                val loaded = MemoSorter.sort(
                    app.memoRepository.getAllMemosDirect(),
                    settings.appSortOrder
                )
                if (loaded.isEmpty()) {
                    Toast.makeText(
                        this@WidgeteinzelnesMemoConfigureActivity,
                        getString(R.string.nomemossafed),
                        Toast.LENGTH_SHORT
                    ).show()
                    finish()
                } else {
                    memos = loaded
                    if (selectedMemoId == null) {
                        selectedMemoId = loaded.first().id
                    }
                }
            }

            MemoSqlTheme(
                themeMode = settings.themeMode,
                dynamicColor = settings.dynamicColor
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = stringResource(R.string.selectmemo),
                            style = MaterialTheme.typography.titleLarge
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                            items(memos, key = { it.id }) { memo ->
                                ListItem(
                                    headlineContent = {
                                        Text(memo.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    },
                                    supportingContent = {
                                        Text("${memo.category} · ${memo.dateOnly}", maxLines = 1)
                                    },
                                    leadingContent = {
                                        RadioButton(
                                            selected = selectedMemoId == memo.id,
                                            onClick = { selectedMemoId = memo.id }
                                        )
                                    },
                                    trailingContent = if (memo.isPasswordProtected) {
                                        { Icon(Icons.Outlined.Lock, contentDescription = null) }
                                    } else null,
                                    modifier = Modifier.clickable { selectedMemoId = memo.id }
                                )
                                HorizontalDivider()
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End)
                        ) {
                            OutlinedButton(onClick = { finish() }) {
                                Text(stringResource(R.string.cancel))
                            }
                            Button(
                                enabled = selectedMemoId != null,
                                onClick = {
                                    val chosen = memos.firstOrNull { it.id == selectedMemoId } ?: return@Button
                                    if (chosen.isPasswordProtected) {
                                        if (settings.useBiometrics && BiometricAuthHelper.isAvailable(this@WidgeteinzelnesMemoConfigureActivity)) {
                                            BiometricAuthHelper.authenticate(
                                                activity = this@WidgeteinzelnesMemoConfigureActivity,
                                                onSuccess = { finalizeSelection(chosen.id) },
                                                onFallbackToPassword = { passwordMemo = chosen }
                                            )
                                        } else {
                                            passwordMemo = chosen
                                        }
                                    } else {
                                        finalizeSelection(chosen.id)
                                    }
                                }
                            ) {
                                Text(stringResource(R.string.select))
                            }
                        }
                    }
                }

                passwordMemo?.let { memo ->
                    PasswordUnlockDialog(
                        expectedPassword = memo.password.orEmpty(),
                        onSuccess = {
                            passwordMemo = null
                            finalizeSelection(memo.id)
                        },
                        onDismiss = { passwordMemo = null }
                    )
                }
            }
        }
    }

    private fun finalizeSelection(memoId: Long) {
        val app = application as MemoApplication
        app.preferencesRepository.setSingleWidgetMemoId(appWidgetId, memoId)
        lifecycleScope.launch {
            WidgetUpdater.updateSingleWidgetNow(applicationContext, appWidgetId)
            val resultValue = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            setResult(RESULT_OK, resultValue)
            finish()
        }
    }
}
