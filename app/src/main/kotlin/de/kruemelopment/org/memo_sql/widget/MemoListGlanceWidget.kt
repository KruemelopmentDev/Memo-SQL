package de.kruemelopment.org.memo_sql.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import de.kruemelopment.org.memo_sql.MainActivity
import de.kruemelopment.org.memo_sql.MemoApplication
import de.kruemelopment.org.memo_sql.R
import de.kruemelopment.org.memo_sql.WidgetListConfigure
import de.kruemelopment.org.memo_sql.data.model.Memo
import de.kruemelopment.org.memo_sql.domain.MemoFilter
import de.kruemelopment.org.memo_sql.domain.MemoSorter
import de.kruemelopment.org.memo_sql.domain.PasswordMasker
import androidx.core.net.toUri

class MemoListGlanceWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as MemoApplication
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        app.memoRepository.refreshAll()

        provideContent {
            val settings by app.preferencesRepository.settings.collectAsState()
            val allMemos by app.memoRepository.memos.collectAsState()
            val configVersion by app.preferencesRepository.widgetConfigVersion.collectAsState()
            val filterRaw = remember(configVersion, appWidgetId) {
                app.preferencesRepository.getListWidgetFilterRaw(appWidgetId)
            }
            val sorted = remember(allMemos, filterRaw, settings.widgetSortOrder) {
                val filtered = MemoFilter.filterByWidgetTokens(allMemos, filterRaw)
                MemoSorter.sort(filtered, settings.widgetSortOrder)
            }

            MemoWidgetTheme(dynamicColor = settings.dynamicColor) {
                MemoListWidgetContent(
                    context = context,
                    appWidgetId = appWidgetId,
                    memos = sorted
                )
            }
        }
    }
}

@Composable
private fun MemoListWidgetContent(
    context: Context,
    appWidgetId: Int,
    memos: List<Memo>
) {
    val openAppIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val configIntent = Intent(context, WidgetListConfigure::class.java).apply {
        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        data = "memo://list-config/$appWidgetId".toUri()
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.widgetBackground)
            .cornerRadius(16.dp)
            .padding(12.dp)
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = context.getString(R.string.memoliste),
                style = TextStyle(
                    color = GlanceTheme.colors.primary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                ),
                modifier = GlanceModifier
                    .defaultWeight()
                    .clickable(actionStartActivity(openAppIntent))
            )
            Text(
                text = context.getString(R.string.filter),
                style = TextStyle(
                    color = GlanceTheme.colors.onSurfaceVariant,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                ),
                modifier = GlanceModifier
                    .padding(horizontal = 6.dp, vertical = 2.dp)
                    .clickable(actionStartActivity(configIntent))
            )
        }

        Spacer(modifier = GlanceModifier.height(8.dp))

        if (memos.isEmpty()) {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .clickable(actionStartActivity(openAppIntent)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = context.getString(R.string.nomemossafed),
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 13.sp
                    )
                )
            }
        } else {
            LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
                items(memos, itemId = { it.id }) { memo ->
                    val itemIntent = Intent(context, MainActivity::class.java).apply {
                        putExtra("Hallo", memo.id.toString())
                        data = "memo://open/${memo.id}".toUri()
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    }
                    val displayContent = if (memo.isPasswordProtected) {
                        PasswordMasker.mask(memo.content)
                    } else {
                        memo.content
                    }
                    Column(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    ) {
                        Column(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .background(GlanceTheme.colors.surfaceVariant)
                                .cornerRadius(12.dp)
                                .padding(10.dp)
                                .clickable(actionStartActivity(itemIntent))
                        ) {
                            Row(modifier = GlanceModifier.fillMaxWidth()) {
                                Text(
                                    text = memo.title,
                                    maxLines = 1,
                                    style = TextStyle(
                                        color = GlanceTheme.colors.onSurface,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    modifier = GlanceModifier.defaultWeight()
                                )
                                Text(
                                    text = memo.dateOnly,
                                    maxLines = 1,
                                    style = TextStyle(
                                        color = GlanceTheme.colors.onSurfaceVariant,
                                        fontSize = 11.sp
                                    )
                                )
                            }
                            if (memo.category.isNotBlank()) {
                                Text(
                                    text = memo.category,
                                    maxLines = 1,
                                    style = TextStyle(
                                        color = GlanceTheme.colors.primary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                )
                            }
                            Spacer(modifier = GlanceModifier.height(4.dp))
                            Text(
                                text = displayContent,
                                maxLines = 4,
                                style = TextStyle(
                                    color = GlanceTheme.colors.onSurface,
                                    fontSize = 12.sp
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}
