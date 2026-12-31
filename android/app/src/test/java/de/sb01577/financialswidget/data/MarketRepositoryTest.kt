package de.sb01577.financialswidget.data

import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MarketRepositoryTest {
    private val csv = "Datum,Uhrzeit,Kurs S&P500,VIX S&P500\n30-12-2026,02:55,7393.4,15.55\n29-12-2026,04:30,7418.97,15.43"

    private fun cacheFile(): File = File(Files.createTempDirectory("repo").toFile(), "market.csv")

    @Test
    fun refreshWritesCacheAndLoadCachedReadsIt() {
        val file = cacheFile()
        val repo = MarketRepository(file, "x") { csv }

        assertTrue(repo.loadCached().isEmpty())
        assertEquals(2, repo.refresh().getOrThrow().size)
        assertEquals(2, repo.loadCached().size)
    }

    @Test
    fun failedOrEmptyDownloadKeepsOldCache() {
        val file = cacheFile()
        MarketRepository(file, "x") { csv }.refresh().getOrThrow()

        assertTrue(MarketRepository(file, "x") { throw java.io.IOException("offline") }.refresh().isFailure)
        assertTrue(MarketRepository(file, "x") { "<html>404</html>" }.refresh().isFailure)
        assertEquals(2, MarketRepository(file, "x") { csv }.loadCached().size)
    }

    @Test
    fun secondRefreshReplacesExistingCache() {
        val file = cacheFile()
        MarketRepository(file, "x") { csv }.refresh().getOrThrow()
        val one = "Datum,Uhrzeit,Kurs S&P500,VIX S&P500\n03-01-2017,22:00,1.0,2.0"

        MarketRepository(file, "x") { one }.refresh().getOrThrow()

        assertEquals(1, MarketRepository(file, "x") { csv }.loadCached().size)
    }
}
