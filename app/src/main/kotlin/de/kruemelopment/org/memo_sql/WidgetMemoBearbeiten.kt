package de.kruemelopment.org.memo_sql

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import de.kruemelopment.org.memo_sql.data.model.Memo
import de.kruemelopment.org.memo_sql.ui.components.MemoEditorForm
import de.kruemelopment.org.memo_sql.ui.theme.MemoSqlTheme
import kotlinx.coroutines.launch

class WidgetMemoBearbeiten : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as MemoApplication
        val memoId = intent.getStringExtra("id")?.toLongOrNull()
        if (memoId == null) {
            finishAndRemoveTask()
            return
        }

        setContent {
            val settings by app.preferencesRepository.settings.collectAsState()
            var loadedMemo by remember { mutableStateOf<Memo?>(null) }
            var categories by remember { mutableStateOf<List<String>>(emptyList()) }
            var isLoading by remember { mutableStateOf(true) }

            LaunchedEffect(memoId) {
                val allMemos = app.memoRepository.getAllMemosDirect()
                loadedMemo = allMemos.firstOrNull { it.id == memoId }
                categories = allMemos.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()
                isLoading = false
                if (loadedMemo == null) {
                    Toast.makeText(
                        this@WidgetMemoBearbeiten,
                        getString(R.string.deletedmemo),
                        Toast.LENGTH_SHORT
                    ).show()
                    finishAndRemoveTask()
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
                    val memo = loadedMemo
                    if (isLoading || memo == null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    } else {
                        MemoEditorForm(
                            existingMemo = memo,
                            existingCategories = categories,
                            onSave = { rawCategory, rawTitle, rawContent, isFavorite, password ->
                                val category = rawCategory.trim().ifEmpty { getString(R.string.nocategorie) }
                                val title = rawTitle.trim().ifEmpty { getString(R.string.notitle) }
                                val content = rawContent.ifEmpty { getString(R.string.nocontent) }
                                lifecycleScope.launch {
                                    val ok = app.memoRepository.updateMemo(
                                        id = memo.id,
                                        category = category,
                                        title = title,
                                        content = content,
                                        isFavorite = isFavorite,
                                        password = password
                                    )
                                    Toast.makeText(
                                        this@WidgetMemoBearbeiten,
                                        getString(if (ok) R.string.changed_succesful else R.string.change_couldnt),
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
}
