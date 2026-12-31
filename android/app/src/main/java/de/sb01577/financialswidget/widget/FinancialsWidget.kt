package de.sb01577.financialswidget.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import de.sb01577.financialswidget.DetailActivity
import de.sb01577.financialswidget.chart.ChartColors
import de.sb01577.financialswidget.chart.ChartMath
import de.sb01577.financialswidget.chart.ChartRenderer
import de.sb01577.financialswidget.chart.TimeWindow
import de.sb01577.financialswidget.data.MarketPoint
import de.sb01577.financialswidget.data.marketRepository
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class FinancialsWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val points = withContext(Dispatchers.IO) { context.marketRepository().loadCached() }
        val window = WidgetPrefs.window(context)
        val yZoom = WidgetPrefs.yZoom(context)
        provideContent { Content(points, window, yZoom) }
    }

    @Composable
    private fun Content(points: List<MarketPoint>, window: TimeWindow, yZoom: Double) {
        val size = LocalSize.current
        val context = LocalContext.current
        val density = context.resources.displayMetrics.density
        val chartSize = DpSize(size.width, (size.height - BUTTON_ROW_HEIGHT).coerceAtLeast(40.dp))

        Column(GlanceModifier.fillMaxSize().background(ColorProvider(BACKGROUND))) {
            val bitmap = renderBitmap(points, window, yZoom, chartSize, density)
            Image(
                provider = ImageProvider(bitmap),
                contentDescription = "S&P 500 und VIX",
                contentScale = ContentScale.FillBounds,
                modifier = GlanceModifier.fillMaxWidth().height(chartSize.height)
                    .clickable(actionStartActivity(Intent(context, DetailActivity::class.java))),
            )
            ControlRow(window)
        }
    }

    @Composable
    private fun ControlRow(selected: TimeWindow) {
        Row(
            modifier = GlanceModifier.fillMaxWidth().height(BUTTON_ROW_HEIGHT),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            for (w in TimeWindow.entries) {
                Cell(
                    w.label,
                    highlighted = w == selected,
                    modifier = GlanceModifier.clickable(
                        actionRunCallback<SetWindowAction>(actionParametersOf(WINDOW_KEY to w.name)),
                    ),
                )
            }
            Cell("Y+", false, GlanceModifier.clickable(
                actionRunCallback<ZoomYAction>(actionParametersOf(Y_FACTOR_KEY to 1.5f)),
            ))
            Cell("Y-", false, GlanceModifier.clickable(
                actionRunCallback<ZoomYAction>(actionParametersOf(Y_FACTOR_KEY to 1f / 1.5f)),
            ))
            Cell("Reset", false, GlanceModifier.clickable(actionRunCallback<ResetAction>()))
        }
    }

    @Composable
    private fun Cell(label: String, highlighted: Boolean, modifier: GlanceModifier) {
        Text(
            text = label,
            modifier = modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            style = TextStyle(
                color = ColorProvider(if (highlighted) ACCENT else Color(0xFFC8C8D0)),
                fontSize = 12.sp,
                fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Normal,
                textAlign = TextAlign.Center,
            ),
        )
    }

    private fun renderBitmap(
        points: List<MarketPoint>,
        window: TimeWindow,
        yZoom: Double,
        size: DpSize,
        density: Float,
    ) = run {
        // RemoteViews bitmaps are size-limited, so cap the pixel count while keeping the aspect ratio.
        val wPx = size.width.value * density
        val hPx = size.height.value * density
        val scale = min(1f, MAX_PIXELS_PER_SIDE / maxOf(wPx, hPx))
        ChartRenderer.render(
            points,
            ChartMath.viewportFor(points, window, yZoom),
            (wPx * scale).roundToInt(),
            (hPx * scale).roundToInt(),
            ChartColors.DARK,
            density * scale,
        )
    }

    private companion object {
        val BUTTON_ROW_HEIGHT = 36.dp
        val BACKGROUND = Color(0xFF1E1E24)
        val ACCENT = Color(0xFF4FC3F7)
        const val MAX_PIXELS_PER_SIDE = 1000f
    }
}
