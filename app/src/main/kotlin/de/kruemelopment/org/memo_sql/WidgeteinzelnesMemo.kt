package de.kruemelopment.org.memo_sql

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import de.kruemelopment.org.memo_sql.widget.SingleMemoGlanceWidget

class WidgeteinzelnesMemo : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SingleMemoGlanceWidget()

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        val app = context.applicationContext as? MemoApplication ?: return
        for (id in appWidgetIds) {
            app.preferencesRepository.clearSingleWidget(id)
        }
    }
}
