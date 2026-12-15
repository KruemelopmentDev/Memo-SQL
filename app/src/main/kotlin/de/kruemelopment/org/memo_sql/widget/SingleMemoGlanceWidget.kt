package de.kruemelopment.org.memo_sql.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.net.Uri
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
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import de.kruemelopment.org.memo_sql.MainActivity
import de.kruemelopment.org.memo_sql.MemoApplication
import de.kruemelopment.org.memo_sql.R
import de.kruemelopment.org.memo_sql.WidgetMemoBearbeiten
import de.kruemelopment.org.memo_sql.WidgeteinzelnesMemoConfigureActivity
import de.kruemelopment.org.memo_sql.data.model.Memo
import de.kruemelopment.org.memo_sql.domain.PasswordMasker

class SingleMemoGlanceWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as MemoApplication
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        app.memoRepository.refreshAll()

        provideContent {
            val settings by app.preferencesRepository.settings.collectAsState()
            val memos by app.memoRepository.memos.collectAsState()
            val configVersion by app.preferencesRepository.widgetConfigVersion.collectAsState()
            val memoId = remember(configVersion, appWidgetId) {
                app.preferencesRepository.getSingleWidgetMemoId(appWidgetId)
            }
            val memo = remember(memos, memoId) {
                memoId?.let { targetId -> memos.firstOrNull { it.id == targetId } }
            }

            MemoWidgetTheme(dynamicColor = settings.dynamicColor) {
                SingleMemoWidgetContent(
                    context = context,
                    appWidgetId = appWidgetId,
                    memo = memo
                )
            }
        }
    }
}

@Composable
private fun SingleMemoWidgetContent(
    context: Context,
    appWidgetId: Int,
    memo: Memo?
) {
    val configIntent = Intent(context, WidgeteinzelnesMemoConfigureActivity::class.java).apply {
        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        data = Uri.parse("memo://single-config/$appWidgetId")
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
    val openAppIntent = Intent(context, MainActivity::class.java).apply {
        if (memo != null) {
            putExtra("Hallo", memo.id.toString())
            data = Uri.parse("memo://open/${memo.id}")
        }
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.widgetBackground)
            .cornerRadius(16.dp)
            .padding(12.dp)
            .clickable(actionStartActivity(openAppIntent))
    ) {
        if (memo == null) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = context.getString(R.string.deletedmemo),
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    modifier = GlanceModifier.defaultWeight()
                )
                Text(
                    text = context.getString(R.string.config),
                    style = TextStyle(
                        color = GlanceTheme.colors.primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = GlanceModifier.clickable(actionStartActivity(configIntent))
                )
            }
        } else {
            val editIntent = Intent(context, WidgetMemoBearbeiten::class.java).apply {
                putExtra("id", memo.id.toString())
                data = Uri.parse("memo://edit/${memo.id}")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            val displayContent = if (memo.isPasswordProtected) {
                PasswordMasker.mask(memo.content)
            } else {
                memo.content
            }

            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = memo.title,
                    maxLines = 1,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = GlanceModifier.defaultWeight()
                )
                Spacer(modifier = GlanceModifier.width(6.dp))
                Text(
                    text = context.getString(R.string.edit),
                    style = TextStyle(
                        color = GlanceTheme.colors.primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    modifier = GlanceModifier
                        .padding(horizontal = 4.dp)
                        .clickable(actionStartActivity(editIntent))
                )
                Text(
                    text = "·",
                    style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 12.sp)
                )
                Text(
                    text = context.getString(R.string.config),
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 12.sp
                    ),
                    modifier = GlanceModifier
                        .padding(horizontal = 4.dp)
                        .clickable(actionStartActivity(configIntent))
                )
            }

            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = memo.category,
                    maxLines = 1,
                    style = TextStyle(
                        color = GlanceTheme.colors.primary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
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

            Spacer(modifier = GlanceModifier.height(6.dp))

            Text(
                text = displayContent,
                maxLines = 8,
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = 13.sp
                ),
                modifier = GlanceModifier.defaultWeight()
            )
        }
    }
}
