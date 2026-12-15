package de.kruemelopment.org.memo_sql

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import de.kruemelopment.org.memo_sql.ui.components.SelectableFilterChip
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import de.kruemelopment.org.memo_sql.data.model.Memo
import de.kruemelopment.org.memo_sql.ui.theme.MemoSqlTheme
import de.kruemelopment.org.memo_sql.widget.WidgetUpdater
import kotlinx.coroutines.launch

class WidgetListConfigure : ComponentActivity() {
    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    @OptIn(ExperimentalLayoutApi::class)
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
            var selectedCategories by rememberSaveable { mutableStateOf<Set<String>>(emptySet()) }
            var selectedDates by rememberSaveable { mutableStateOf<Set<String>>(emptySet()) }
            var selectFavorites by rememberSaveable { mutableStateOf(false) }
            var selectProtected by rememberSaveable { mutableStateOf(false) }

            LaunchedEffect(Unit) {
                val loaded = app.memoRepository.getAllMemosDirect()
                if (loaded.isEmpty()) {
                    Toast.makeText(
                        this@WidgetListConfigure,
                        getString(R.string.nomemossafed),
                        Toast.LENGTH_SHORT
                    ).show()
                    finish()
                } else {
                    memos = loaded
                }
            }

            val categories = remember(memos) { memos.map { it.category }.filter { it.isNotBlank() }.distinct().sorted() }
            val dates = remember(memos) { memos.map { it.dateOnly }.filter { it.isNotBlank() }.distinct() }
            val hasFavorites = remember(memos) { memos.any { it.isFavorite } }
            val hasProtected = remember(memos) { memos.any { it.isPasswordProtected } }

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
                    Column(
                        modifier = Modifier
                            .padding(20.dp)
                            .heightIn(max = 500.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.selectwhatshown),
                            style = MaterialTheme.typography.titleMedium
                        )

                        if (hasFavorites || hasProtected) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (hasFavorites) {
                                    SelectableFilterChip(
                                        selected = selectFavorites,
                                        label = stringResource(R.string.filter_favorites),
                                        onClick = { selectFavorites = !selectFavorites }
                                    )
                                }
                                if (hasProtected) {
                                    SelectableFilterChip(
                                        selected = selectProtected,
                                        label = stringResource(R.string.filter_protected),
                                        onClick = { selectProtected = !selectProtected }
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
                            OutlinedButton(onClick = { finish() }) {
                                Text(stringResource(R.string.cancel))
                            }
                            Button(onClick = {
                                val tokens = buildList {
                                    addAll(selectedCategories)
                                    addAll(selectedDates)
                                    if (selectFavorites) add("markedmemo/643%")
                                    if (selectProtected) add("passwordprotected/643%")
                                }
                                val raw = if (tokens.isEmpty()) {
                                    "ALL§%21/"
                                } else {
                                    tokens.joinToString("§%21/") + "§%21/"
                                }
                                app.preferencesRepository.setListWidgetFilterRaw(appWidgetId, raw)
                                lifecycleScope.launch {
                                    WidgetUpdater.updateListWidgetNow(applicationContext, appWidgetId)
                                    val resultValue = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                                    setResult(RESULT_OK, resultValue)
                                    finish()
                                }
                            }) {
                                Text(stringResource(R.string.select))
                            }
                        }
                    }
                }
            }
        }
    }
}
