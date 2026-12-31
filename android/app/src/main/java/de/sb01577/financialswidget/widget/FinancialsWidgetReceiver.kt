package de.sb01577.financialswidget.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import de.sb01577.financialswidget.data.SyncWorker

class FinancialsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = FinancialsWidget()

    // The first widget on the home screen should show data without opening the app first.
    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        SyncWorker.schedule(context)
        SyncWorker.syncNow(context)
    }
}
