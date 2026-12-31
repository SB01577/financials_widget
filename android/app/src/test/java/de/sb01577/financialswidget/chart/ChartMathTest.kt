package de.sb01577.financialswidget.chart

import de.sb01577.financialswidget.data.MarketPoint
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChartMathTest {
    private fun pt(y: Int, m: Int, d: Int, sp: Double = 100.0, vix: Double = 10.0) =
        MarketPoint(LocalDateTime.of(y, m, d, 22, 0), sp, vix)

    private val points = listOf(pt(2025, 1, 1), pt(2025, 6, 1), pt(2026, 11, 1), pt(2026, 12, 1), pt(2026, 12, 30))

    @Test
    fun windowEndsAtLastPointAndStartsMonthsBefore() {
        val vp = ChartMath.viewportFor(points, TimeWindow.M1)
        assertEquals(ChartMath.epochSec(points.last()), vp.endSec)
        val visible = ChartMath.visible(points, vp)
        assertEquals(listOf(points[3], points[4]), visible)
    }

    @Test
    fun maxWindowCoversAllData() {
        val vp = ChartMath.viewportFor(points, TimeWindow.MAX)
        assertEquals(points.size, ChartMath.visible(points, vp).size)
    }

    @Test
    fun singlePointGivesNonDegenerateViewport() {
        val vp = ChartMath.viewportFor(listOf(points.first()), TimeWindow.MAX)
        assertTrue(vp.endSec > vp.startSec)
    }

    @Test
    fun axisRangeContainsValuesAndZoomShrinksAroundCenter() {
        val base = ChartMath.axisRange(listOf(100.0, 200.0), 1.0)
        assertTrue(base.min < 100.0 && base.max > 200.0)
        val zoomed = ChartMath.axisRange(listOf(100.0, 200.0), 2.0)
        assertEquals(base.span / 2, zoomed.span, 1e-9)
        assertEquals((base.min + base.max) / 2, (zoomed.min + zoomed.max) / 2, 1e-9)
    }

    @Test
    fun axisRangeOfConstantValueIsNotEmpty() {
        assertTrue(ChartMath.axisRange(listOf(5.0, 5.0), 1.0).span > 0)
    }

    @Test
    fun niceTicksAreRoundAndInsideRange() {
        val ticks = ChartMath.niceTicks(Range(13.0, 87.0), 5)
        assertEquals(listOf(20.0, 40.0, 60.0, 80.0), ticks)
    }

    @Test
    fun zoomXKeepsFocusAndClampsToData() {
        val ds = ChartMath.epochSec(points.first())
        val de = ChartMath.epochSec(points.last())
        val full = ChartViewport(ds, de)
        val focus = (ds + de) / 2
        val zoomed = ChartMath.zoomX(full, 2.0, focus, ds, de)
        assertEquals((de - ds) / 2, zoomed.endSec - zoomed.startSec)
        assertTrue(focus in zoomed.startSec..zoomed.endSec)
        val out = ChartMath.zoomX(zoomed, 0.01, focus, ds, de)
        assertEquals(ChartViewport(ds, de), out)
    }

    @Test
    fun panIsClampedAtDataEdges() {
        val ds = ChartMath.epochSec(points.first())
        val de = ChartMath.epochSec(points.last())
        val vp = ChartViewport(ds, ds + 1000)
        assertEquals(ds, ChartMath.panX(vp, -5000, ds, de).startSec)
        val end = ChartMath.panX(vp, Long.MAX_VALUE / 4, ds, de)
        assertEquals(de, end.endSec)
    }

    @Test
    fun nearestPicksClosestPointByTime() {
        val a = ChartMath.epochSec(points[0])
        val b = ChartMath.epochSec(points[1])
        assertEquals(points[0], ChartMath.nearest(points, a - 100))
        assertEquals(points[0], ChartMath.nearest(points, a + (b - a) / 3))
        assertEquals(points[1], ChartMath.nearest(points, a + (b - a) * 2 / 3))
        assertEquals(points.last(), ChartMath.nearest(points, Long.MAX_VALUE / 4))
        assertEquals(null, ChartMath.nearest(emptyList(), 0))
    }

    @Test
    fun secAtPixelMapsPlotEdgesToViewportEdges() {
        val vp = ChartViewport(1000, 2000)
        assertEquals(1000, ChartMath.secAtPixel(vp, 50f, 50f, 150f))
        assertEquals(1500, ChartMath.secAtPixel(vp, 100f, 50f, 150f))
        assertEquals(2000, ChartMath.secAtPixel(vp, 150f, 50f, 150f))
    }

    @Test
    fun yZoomIsLimited() {
        var vp = ChartViewport(0, 10)
        repeat(20) { vp = ChartMath.zoomY(vp, 2.0) }
        assertEquals(ChartMath.MAX_Y_ZOOM, vp.yZoom, 0.0)
        repeat(20) { vp = ChartMath.zoomY(vp, 0.5) }
        assertEquals(1.0, vp.yZoom, 0.0)
    }
}
