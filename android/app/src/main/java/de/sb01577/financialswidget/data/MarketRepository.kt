package de.sb01577.financialswidget.data

import java.io.File
import java.net.HttpURLConnection
import java.net.URL

class MarketRepository(
    private val cacheFile: File,
    private val url: String = CSV_URL,
    private val fetcher: (String) -> String = ::httpGet,
) {
    /** Reads the locally cached data; empty if nothing was synced yet. */
    fun loadCached(): List<MarketPoint> =
        if (cacheFile.exists()) CsvParser.parse(cacheFile.readText()) else emptyList()

    /**
     * Downloads the CSV and replaces the cache. An unusable download (no valid rows)
     * never overwrites existing cached data.
     */
    fun refresh(): Result<List<MarketPoint>> = runCatching {
        val body = fetcher(url)
        val points = CsvParser.parse(body)
        check(points.isNotEmpty()) { "CSV enthält keine gültigen Zeilen" }
        val tmp = File(cacheFile.parentFile, cacheFile.name + ".tmp")
        tmp.writeText(body)
        check(tmp.renameTo(cacheFile) || (cacheFile.delete() && tmp.renameTo(cacheFile))) {
            "Cache konnte nicht geschrieben werden"
        }
        points
    }

    companion object {
        const val CSV_URL =
            "https://raw.githubusercontent.com/SB01577/SP500-VIX-delta-dailyjob/main/sp500_vix_tagesdaten.csv"

        private fun httpGet(url: String): String {
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.connectTimeout = 15_000
            conn.readTimeout = 30_000
            try {
                check(conn.responseCode == 200) { "HTTP ${conn.responseCode}" }
                return conn.inputStream.bufferedReader().use { it.readText() }
            } finally {
                conn.disconnect()
            }
        }
    }
}
