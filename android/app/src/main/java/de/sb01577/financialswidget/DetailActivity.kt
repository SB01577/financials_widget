package de.sb01577.financialswidget

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.unit.dp
import de.sb01577.financialswidget.chart.ChartColors
import de.sb01577.financialswidget.chart.ChartMath
import de.sb01577.financialswidget.chart.ChartRenderer
import de.sb01577.financialswidget.chart.ChartViewport
import de.sb01577.financialswidget.chart.TimeWindow
import de.sb01577.financialswidget.data.MarketPoint
import de.sb01577.financialswidget.data.marketRepository
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

class DetailActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val points = marketRepository().loadCached()
        setContent {
            MaterialTheme { DetailScreen(points) }
        }
    }
}

private val INFO_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm", Locale.GERMAN)
private const val MIN_SPAN_PX = 60f

@Composable
private fun DetailScreen(points: List<MarketPoint>) {
    val colors = ChartColors.DARK
    var viewport by remember { mutableStateOf(ChartMath.viewportFor(points, TimeWindow.Y1)) }
    var selected by remember { mutableStateOf<MarketPoint?>(null) }
    val dataStart = points.firstOrNull()?.let(ChartMath::epochSec) ?: 0L
    val dataEnd = points.lastOrNull()?.let(ChartMath::epochSec) ?: 1L

    Column(Modifier.fillMaxSize().background(Color(colors.background)).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
            for (w in TimeWindow.entries) {
                TextButton(onClick = { viewport = ChartMath.viewportFor(points, w, viewport.yZoom) }) { Text(w.label) }
            }
            TextButton(onClick = { viewport = ChartMath.zoomY(viewport, 1.5) }) { Text("Y+") }
            TextButton(onClick = { viewport = ChartMath.zoomY(viewport, 1 / 1.5) }) { Text("Y-") }
            TextButton(onClick = {
                viewport = ChartMath.viewportFor(points, TimeWindow.Y1)
                selected = null
            }) { Text("Reset") }
        }
        Text(
            text = selected?.let {
                "${INFO_FORMAT.format(it.timestamp)}   S&P ${"%.2f".format(Locale.US, it.sp500)}   VIX ${"%.2f".format(Locale.US, it.vix)}"
            } ?: "Tippen: Werte anzeigen · 2 Finger: Zoom · Ziehen: Verschieben",
            color = Color(colors.text),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
        )
        val density = LocalDensity.current.density
        val slop = LocalViewConfiguration.current.touchSlop
        Box(Modifier.fillMaxSize()) {
            Canvas(
                Modifier.fillMaxSize().pointerInput(points) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val bounds = ChartRenderer.plotBounds(size.width, size.height, density)
                        val pxPerSec = { (bounds.right - bounds.left) / (viewport.endSec - viewport.startSec).toFloat() }
                        var prevSpanX = 0f
                        var prevSpanY = 0f
                        var multiTouch = false
                        var maxDist = 0f
                        do {
                            val event = awaitPointerEvent()
                            val pressed = event.changes.filter { it.pressed }
                            if (pressed.size >= 2) {
                                multiTouch = true
                                val a = pressed[0].position
                                val b = pressed[1].position
                                val sx = abs(a.x - b.x)
                                val sy = abs(a.y - b.y)
                                if (prevSpanX > MIN_SPAN_PX && sx > MIN_SPAN_PX) {
                                    val focus = ChartMath.secAtPixel(viewport, (a.x + b.x) / 2, bounds.left, bounds.right)
                                    viewport = ChartMath.zoomX(viewport, (sx / prevSpanX).toDouble(), focus, dataStart, dataEnd)
                                }
                                if (prevSpanY > MIN_SPAN_PX && sy > MIN_SPAN_PX) {
                                    viewport = ChartMath.zoomY(viewport, (sy / prevSpanY).toDouble())
                                }
                                prevSpanX = sx
                                prevSpanY = sy
                                event.changes.forEach { it.consume() }
                            } else if (pressed.size == 1) {
                                prevSpanX = 0f
                                prevSpanY = 0f
                                val c = pressed[0]
                                maxDist = maxOf(maxDist, (c.position - down.position).getDistance())
                                val dx = c.position.x - c.previousPosition.x
                                if (!multiTouch && maxDist > slop && dx != 0f) {
                                    viewport = ChartMath.panX(viewport, (-dx / pxPerSec()).toLong(), dataStart, dataEnd)
                                    c.consume()
                                }
                            }
                        } while (event.changes.any { it.pressed })

                        if (!multiTouch && maxDist <= slop) {
                            val sec = ChartMath.secAtPixel(viewport, down.position.x, bounds.left, bounds.right)
                            selected = ChartMath.nearest(ChartMath.visible(points, viewport), sec)
                        }
                    }
                },
            ) {
                drawIntoCanvas {
                    ChartRenderer.draw(it.nativeCanvas, points, viewport, size.width.toInt(), size.height.toInt(), colors, density)
                }
                selected?.let { p ->
                    val b = ChartRenderer.plotBounds(size.width.toInt(), size.height.toInt(), density)
                    val x = b.left + (ChartMath.epochSec(p) - viewport.startSec).toFloat() /
                        (viewport.endSec - viewport.startSec) * (b.right - b.left)
                    if (x in b.left..b.right) {
                        drawLine(Color(colors.text), Offset(x, b.top), Offset(x, b.bottom), strokeWidth = density)
                    }
                }
            }
        }
    }
}
