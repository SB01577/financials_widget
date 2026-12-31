package de.sb01577.financialswidget.widget

import android.content.Context
import de.sb01577.financialswidget.chart.TimeWindow

/** Widget zoom state, shared by all widget instances. */
object WidgetPrefs {
    private const val FILE = "widget_state"
    private const val KEY_WINDOW = "window"
    private const val KEY_Y_ZOOM = "yZoom"
    val DEFAULT_WINDOW = TimeWindow.M3

    private fun prefs(context: Context) = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun window(context: Context): TimeWindow =
        TimeWindow.entries.firstOrNull { it.name == prefs(context).getString(KEY_WINDOW, null) } ?: DEFAULT_WINDOW

    fun yZoom(context: Context): Double = prefs(context).getFloat(KEY_Y_ZOOM, 1f).toDouble()

    fun setWindow(context: Context, window: TimeWindow) {
        prefs(context).edit().putString(KEY_WINDOW, window.name).apply()
    }

    fun setYZoom(context: Context, zoom: Double) {
        prefs(context).edit().putFloat(KEY_Y_ZOOM, zoom.toFloat()).apply()
    }

    fun reset(context: Context) {
        prefs(context).edit().clear().apply()
    }
}
