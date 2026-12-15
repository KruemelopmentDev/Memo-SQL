package de.kruemelopment.org.memo_sql

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import de.kruemelopment.org.memo_sql.ui.components.MemoEditorForm
import de.kruemelopment.org.memo_sql.ui.theme.MemoSqlTheme
import kotlinx.coroutines.launch

class Shortcut_newmemo : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as MemoApplication
        val initialText = intent.getStringExtra("copytext").orEmpty()

        setContent {
            val settings by app.preferencesRepository.settings.collectAsState()
            var categories by remember { mutableStateOf<List<String>>(emptyList()) }

            LaunchedEffect(Unit) {
                categories = app.memoRepository.getAllMemosDirect()
                    .map { it.category }
                    .filter { it.isNotBlank() }
                    .distinct()
                    .sorted()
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
                    MemoEditorForm(
                        existingMemo = null,
                        initialContent = initialText,
                        existingCategories = categories,
                        onSave = { rawCategory, rawTitle, rawContent, isFavorite, password ->
                            val category = rawCategory.trim().ifEmpty { getString(R.string.nocategorie) }
                            val title = rawTitle.trim().ifEmpty { getString(R.string.notitle) }
                            val content = rawContent.ifEmpty { getString(R.string.nocontent) }
                            lifecycleScope.launch {
                                val id = app.memoRepository.insertMemo(
                                    category = category,
                                    title = title,
                                    content = content,
                                    isFavorite = isFavorite,
                                    password = password
                                )
                                Toast.makeText(
                                    this@Shortcut_newmemo,
                                    getString(if (id != -1L) R.string.safe_sucessful else R.string.safe_failed),
                                    Toast.LENGTH_SHORT
                                ).show()
                                finishAndRemoveTask()
                            }
                        },
                        onCancel = { finishAndRemoveTask() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    )
                }
            }
        }
    }
}
