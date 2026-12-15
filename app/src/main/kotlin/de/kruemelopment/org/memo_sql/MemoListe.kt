package de.kruemelopment.org.memo_sql

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import de.kruemelopment.org.memo_sql.widget.MemoListGlanceWidget

class MemoListe : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MemoListGlanceWidget()

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        val app = context.applicationContext as? MemoApplication ?: return
        for (id in appWidgetIds) {
            app.preferencesRepository.clearListWidget(id)
        }
    }
}
