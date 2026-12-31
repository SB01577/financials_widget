package de.sb01577.financialswidget.chart

import de.sb01577.financialswidget.data.MarketPoint
import java.time.ZoneOffset
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

enum class TimeWindow(val label: String, val months: Long?) {
    M1("1M", 1),
    M3("3M", 3),
    M6("6M", 6),
    Y1("1J", 12),
    MAX("Max", null),
}

data class Range(val min: Double, val max: Double) {
    val span: Double get() = max - min
}

/** Visible x-range (epoch seconds, timestamps interpreted as UTC) plus a shared y-zoom factor >= 1. */
data class ChartViewport(val startSec: Long, val endSec: Long, val yZoom: Double = 1.0)

object ChartMath {
    const val MAX_Y_ZOOM = 8.0

    fun epochSec(p: MarketPoint): Long = p.timestamp.toEpochSecond(ZoneOffset.UTC)

    fun viewportFor(points: List<MarketPoint>, window: TimeWindow, yZoom: Double = 1.0): ChartViewport {
        if (points.isEmpty()) return ChartViewport(0, 1, yZoom)
        val end = epochSec(points.last())
        val start = window.months
            ?.let { points.last().timestamp.minusMonths(it).toEpochSecond(ZoneOffset.UTC) }
            ?: epochSec(points.first())
        // A single point or zero-width range would make the x mapping degenerate.
        return ChartViewport(start, if (end > start) end else start + 1, yZoom)
    }

    fun visible(points: List<MarketPoint>, vp: ChartViewport): List<MarketPoint> =
        points.filter { epochSec(it) in vp.startSec..vp.endSec }

    /**
     * Auto-scaled value range with 5% padding. A zoom > 1 shrinks the range around its center,
     * so details become more visible.
     */
    fun axisRange(values: List<Double>, zoom: Double): Range {
        if (values.isEmpty()) return Range(0.0, 1.0)
        val lo = values.min()
        val hi = values.max()
        val pad = if (hi > lo) (hi - lo) * 0.05 else maxOf(abs(hi) * 0.05, 1.0)
        val center = (lo + hi) / 2
        val half = (hi - lo) / 2 + pad
        val z = zoom.coerceIn(1.0, MAX_Y_ZOOM)
        return Range(center - half / z, center + half / z)
    }

    /** "Nice" tick positions (1/2/5 * 10^n) inside the range. */
    fun niceTicks(range: Range, approxCount: Int): List<Double> {
        if (range.span <= 0.0 || approxCount < 2) return listOf(range.min)
        val step = niceStep(range.span / (approxCount - 1))
        val ticks = mutableListOf<Double>()
        var v = ceil(range.min / step) * step
        while (v <= range.max + step * 1e-9) {
            ticks += v
            v += step
        }
        return ticks
    }

    private fun niceStep(raw: Double): Double {
        val exp = floor(log10(raw))
        val base = 10.0.pow(exp)
        val frac = raw / base
        val nice = when {
            frac <= 1.0 -> 1.0
            frac <= 2.0 -> 2.0
            frac <= 5.0 -> 5.0
            else -> 10.0
        }
        return nice * base
    }

    fun mapToPixel(value: Double, range: Range, pixelStart: Float, pixelEnd: Float): Float =
        (pixelStart + (value - range.min) / range.span * (pixelEnd - pixelStart)).toFloat()

    /** Zoom the x-range around [focusSec]; factor > 1 zooms in. Result is clamped to the data bounds. */
    fun zoomX(vp: ChartViewport, factor: Double, focusSec: Long, dataStart: Long, dataEnd: Long): ChartViewport {
        val minSpan = 3L * 24 * 3600
        val maxSpan = maxOf(dataEnd - dataStart, 1L)
        val newSpan = ((vp.endSec - vp.startSec) / factor).toLong().coerceIn(minOf(minSpan, maxSpan), maxSpan)
        val ratio = (focusSec - vp.startSec).toDouble() / (vp.endSec - vp.startSec)
        return clampX(vp, focusSec - (newSpan * ratio).toLong(), newSpan, dataStart, dataEnd)
    }

    fun panX(vp: ChartViewport, deltaSec: Long, dataStart: Long, dataEnd: Long): ChartViewport =
        clampX(vp, vp.startSec + deltaSec, vp.endSec - vp.startSec, dataStart, dataEnd)

    fun zoomY(vp: ChartViewport, factor: Double): ChartViewport =
        vp.copy(yZoom = (vp.yZoom * factor).coerceIn(1.0, MAX_Y_ZOOM))

    /** Time at a pixel x inside the plot area. */
    fun secAtPixel(vp: ChartViewport, x: Float, left: Float, right: Float): Long =
        vp.startSec + ((x - left) / (right - left) * (vp.endSec - vp.startSec)).toLong()

    /** Nearest point by time in an ascending list, or null if empty. */
    fun nearest(points: List<MarketPoint>, sec: Long): MarketPoint? {
        if (points.isEmpty()) return null
        var lo = 0
        var hi = points.size - 1
        while (lo < hi) {
            val mid = (lo + hi) / 2
            if (epochSec(points[mid]) < sec) lo = mid + 1 else hi = mid
        }
        val after = points[lo]
        val before = points.getOrNull(lo - 1) ?: return after
        return if (abs(epochSec(after) - sec) < abs(sec - epochSec(before))) after else before
    }

    private fun clampX(vp: ChartViewport, start: Long, span: Long, dataStart: Long, dataEnd: Long): ChartViewport {
        val s = start.coerceIn(dataStart, maxOf(dataStart, dataEnd - span))
        return vp.copy(startSec = s, endSec = s + span)
    }
}
