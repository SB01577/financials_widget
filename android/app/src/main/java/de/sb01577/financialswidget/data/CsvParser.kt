package de.sb01577.financialswidget.data

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle

data class MarketPoint(
    val timestamp: LocalDateTime,
    val sp500: Double,
    val vix: Double,
)

object CsvParser {
    private val FORMAT = DateTimeFormatter.ofPattern("dd-MM-uuuu HH:mm").withResolverStyle(ResolverStyle.STRICT)

    /**
     * Parses `Datum,Uhrzeit,Kurs S&P500,VIX S&P500`. Row order in the file is irrelevant:
     * the result is sorted ascending by timestamp, duplicates keep the later row.
     * Malformed rows and the header are skipped.
     */
    fun parse(csv: String): List<MarketPoint> {
        val byTime = LinkedHashMap<LocalDateTime, MarketPoint>()
        for (line in csv.lineSequence()) {
            val point = parseLine(line) ?: continue
            byTime[point.timestamp] = point
        }
        return byTime.values.sortedBy { it.timestamp }
    }

    private fun parseLine(line: String): MarketPoint? {
        val parts = line.trim().split(',')
        if (parts.size < 4) return null
        return try {
            MarketPoint(
                timestamp = LocalDateTime.parse("${parts[0].trim()} ${parts[1].trim()}", FORMAT),
                sp500 = parts[2].trim().toDouble(),
                vix = parts[3].trim().toDouble(),
            )
        } catch (e: Exception) {
            null
        }
    }
}
