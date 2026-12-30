package de.sb01577.financialswidget.data

import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CsvParserTest {
    private val header = "Datum,Uhrzeit,Kurs S&P500,VIX S&P500"

    @Test
    fun sortsAscendingWhenNewestFirst() {
        val csv = """
            $header
            30-12-2026,02:55,7393.4,15.55
            29-12-2026,04:30,7418.97,15.43
            30-12-2016,22:00,2238.83,14.04
        """.trimIndent()

        val points = CsvParser.parse(csv)

        assertEquals(3, points.size)
        assertEquals(LocalDateTime.of(2016, 12, 30, 22, 0), points.first().timestamp)
        assertEquals(LocalDateTime.of(2026, 12, 30, 2, 55), points.last().timestamp)
        assertEquals(7393.4, points.last().sp500, 0.0)
        assertEquals(15.55, points.last().vix, 0.0)
    }

    @Test
    fun sameResultForOldestFirst() {
        val a = "$header\n30-12-2016,22:00,1.0,2.0\n03-01-2017,22:00,3.0,4.0"
        val b = "$header\n03-01-2017,22:00,3.0,4.0\n30-12-2016,22:00,1.0,2.0"
        assertEquals(CsvParser.parse(a), CsvParser.parse(b))
    }

    @Test
    fun skipsMalformedRowsAndHandlesCrlf() {
        val csv = "$header\r\nfoo,bar\r\n31-02-2020,22:00,1,2\r\n03-01-2017,22:00,abc,2\r\n\r\n03-01-2017,22:00,3.5,4.5\r\n"
        val points = CsvParser.parse(csv)
        assertEquals(1, points.size)
        assertEquals(3.5, points[0].sp500, 0.0)
    }

    @Test
    fun duplicateTimestampKeepsLaterRow() {
        val csv = "$header\n03-01-2017,22:00,1.0,2.0\n03-01-2017,22:00,5.0,6.0"
        assertEquals(5.0, CsvParser.parse(csv).single().sp500, 0.0)
    }

    @Test
    fun emptyInputGivesEmptyList() {
        assertTrue(CsvParser.parse("").isEmpty())
    }
}
