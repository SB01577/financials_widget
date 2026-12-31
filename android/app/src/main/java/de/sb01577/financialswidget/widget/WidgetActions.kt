package de.sb01577.financialswidget.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.updateAll
import de.sb01577.financialswidget.chart.ChartMath
import de.sb01577.financialswidget.chart.TimeWindow

val WINDOW_KEY = ActionParameters.Key<String>("window")
val Y_FACTOR_KEY = ActionParameters.Key<Float>("yFactor")

class SetWindowAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val window = TimeWindow.entries.firstOrNull { it.name == parameters[WINDOW_KEY] } ?: return
        WidgetPrefs.setWindow(context, window)
        FinancialsWidget().updateAll(context)
    }
}

class ZoomYAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val factor = parameters[Y_FACTOR_KEY]?.toDouble() ?: return
        val zoomed = ChartMath.zoomY(
            de.sb01577.financialswidget.chart.ChartViewport(0, 1, WidgetPrefs.yZoom(context)),
            factor,
        )
        WidgetPrefs.setYZoom(context, zoomed.yZoom)
        FinancialsWidget().updateAll(context)
    }
}

class ResetAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        WidgetPrefs.reset(context)
        FinancialsWidget().updateAll(context)
    }
}
