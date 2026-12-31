package de.sb01577.financialswidget.chart

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import de.sb01577.financialswidget.data.MarketPoint
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

data class ChartColors(
    val background: Int,
    val grid: Int,
    val text: Int,
    val sp500: Int,
    val vix: Int,
) {
    companion object {
        val DARK = ChartColors(Color.parseColor("#1E1E24"), Color.parseColor("#3A3A44"), Color.parseColor("#C8C8D0"), Color.parseColor("#4FC3F7"), Color.parseColor("#FFB74D"))
        val LIGHT = ChartColors(Color.WHITE, Color.parseColor("#E0E0E0"), Color.parseColor("#444444"), Color.parseColor("#0277BD"), Color.parseColor("#EF6C00"))
    }
}

/** Draws S&P 500 (left axis) and VIX (right axis) over time for a viewport. Pure drawing, no state. */
object ChartRenderer {
    data class PlotBounds(val left: Float, val top: Float, val right: Float, val bottom: Float)

    /** Plot area inside the axis labels; also used by the detail view to map touches to time. */
    fun plotBounds(width: Int, height: Int, density: Float) = PlotBounds(
        left = 44f * density,
        top = 10f * density,
        right = width - 40f * density,
        bottom = height - 22f * density,
    )

    fun render(
        points: List<MarketPoint>,
        viewport: ChartViewport,
        width: Int,
        height: Int,
        colors: ChartColors = ChartColors.DARK,
        density: Float = 1f,
    ): Bitmap {
        val bmp = Bitmap.createBitmap(width.coerceAtLeast(1), height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        draw(Canvas(bmp), points, viewport, bmp.width, bmp.height, colors, density)
        return bmp
    }

    fun draw(
        canvas: Canvas,
        points: List<MarketPoint>,
        viewport: ChartViewport,
        width: Int,
        height: Int,
        colors: ChartColors,
        density: Float,
    ) {
        canvas.drawColor(colors.background)
        val visible = ChartMath.visible(points, viewport)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 11f * density
            color = colors.text
        }
        val (left, top, right, bottom) = plotBounds(width, height, density)
        if (visible.isEmpty() || right <= left || bottom <= top) {
            textPaint.textAlign = Paint.Align.CENTER
            canvas.drawText("Keine Daten", width / 2f, height / 2f, textPaint)
            return
        }

        val spRange = ChartMath.axisRange(visible.map { it.sp500 }, viewport.yZoom)
        val vixRange = ChartMath.axisRange(visible.map { it.vix }, viewport.yZoom)
        val xRange = Range(viewport.startSec.toDouble(), viewport.endSec.toDouble())
        fun px(p: MarketPoint) = ChartMath.mapToPixel(ChartMath.epochSec(p).toDouble(), xRange, left, right)

        val gridPaint = Paint().apply {
            color = colors.grid
            strokeWidth = density
        }

        // Horizontal grid and left axis come from S&P ticks; right axis labels use VIX ticks.
        textPaint.textAlign = Paint.Align.RIGHT
        textPaint.color = colors.sp500
        for (t in ChartMath.niceTicks(spRange, 5)) {
            val y = ChartMath.mapToPixel(t, spRange, bottom, top)
            canvas.drawLine(left, y, right, y, gridPaint)
            canvas.drawText(formatValue(t), left - 4f * density, y + 4f * density, textPaint)
        }
        textPaint.textAlign = Paint.Align.LEFT
        textPaint.color = colors.vix
        for (t in ChartMath.niceTicks(vixRange, 5)) {
            val y = ChartMath.mapToPixel(t, vixRange, bottom, top)
            canvas.drawText(formatValue(t), right + 4f * density, y + 4f * density, textPaint)
        }

        drawXLabels(canvas, viewport, left, right, bottom, height, textPaint, gridPaint, colors, density)

        canvas.save()
        canvas.clipRect(left, top, right, bottom)
        drawLine(canvas, visible, colors.sp500, density) { p ->
            px(p) to ChartMath.mapToPixel(p.sp500, spRange, bottom, top)
        }
        drawLine(canvas, visible, colors.vix, density) { p ->
            px(p) to ChartMath.mapToPixel(p.vix, vixRange, bottom, top)
        }
        canvas.restore()
    }

    private fun drawLine(
        canvas: Canvas,
        pts: List<MarketPoint>,
        color: Int,
        density: Float,
        pos: (MarketPoint) -> Pair<Float, Float>,
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.STROKE
            strokeWidth = 1.6f * density
            strokeJoin = Paint.Join.ROUND
        }
        val path = Path()
        pts.forEachIndexed { i, p ->
            val (x, y) = pos(p)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        canvas.drawPath(path, paint)
    }

    private fun drawXLabels(
        canvas: Canvas,
        vp: ChartViewport,
        left: Float,
        right: Float,
        bottom: Float,
        height: Int,
        textPaint: Paint,
        gridPaint: Paint,
        colors: ChartColors,
        density: Float,
    ) {
        val spanDays = (vp.endSec - vp.startSec) / 86400.0
        val fmt = DateTimeFormatter.ofPattern(if (spanDays <= 150) "dd.MM." else "MMM yy", Locale.GERMAN)
        textPaint.color = colors.text
        textPaint.textAlign = Paint.Align.CENTER
        val labels = 4
        for (i in 0..labels) {
            val sec = vp.startSec + (vp.endSec - vp.startSec) * i / labels
            val x = left + (right - left) * i / labels
            canvas.drawLine(x, bottom, x, bottom + 3f * density, gridPaint)
            val align = when (i) {
                0 -> Paint.Align.LEFT
                labels -> Paint.Align.RIGHT
                else -> Paint.Align.CENTER
            }
            textPaint.textAlign = align
            canvas.drawText(
                fmt.format(Instant.ofEpochSecond(sec).atOffset(ZoneOffset.UTC)),
                x,
                height - 6f * density,
                textPaint,
            )
        }
    }

    private fun formatValue(v: Double): String =
        if (v >= 1000 || v == v.roundToInt().toDouble()) v.roundToInt().toString() else String.format(Locale.US, "%.1f", v)
}
