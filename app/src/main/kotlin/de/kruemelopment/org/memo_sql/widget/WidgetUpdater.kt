package de.kruemelopment.org.memo_sql.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

object WidgetUpdater {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun updateAllWidgets(context: Context) {
        val appContext = context.applicationContext
        scope.launch {
            runCatching { MemoListGlanceWidget().updateAll(appContext) }
            runCatching { SingleMemoGlanceWidget().updateAll(appContext) }
        }
    }

    suspend fun updateSingleWidgetNow(context: Context, appWidgetId: Int) {
        val appContext = context.applicationContext
        runCatching {
            val glanceId = GlanceAppWidgetManager(appContext).getGlanceIdBy(appWidgetId)
            SingleMemoGlanceWidget().update(appContext, glanceId)
        }
        runCatching { SingleMemoGlanceWidget().updateAll(appContext) }
    }

    suspend fun updateListWidgetNow(context: Context, appWidgetId: Int) {
        val appContext = context.applicationContext
        runCatching {
            val glanceId = GlanceAppWidgetManager(appContext).getGlanceIdBy(appWidgetId)
            MemoListGlanceWidget().update(appContext, glanceId)
        }
        runCatching { MemoListGlanceWidget().updateAll(appContext) }
    }
}
