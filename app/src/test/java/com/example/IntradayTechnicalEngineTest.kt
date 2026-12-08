package com.example

import com.example.data.IntradayMarketDataSource
import com.example.domain.IntradayTechnicalEngine
import com.example.model.IntradayCandle
import com.example.model.NewsSentiment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IntradayTechnicalEngineTest {

    @Test
    fun strongUptrendCandlesProduceBullishBuyCallWithValidTargetsAndStopLoss() {
        val candles = (0 until 26).map { i ->
            val base = 24500.0 + i * 14.0
            IntradayCandle(
                timestampEpochSec = 1_700_000_000L + i * 300L,
                open = base - 4.0,
                high = base + 12.0,
                low = base - 8.0,
                close = base + 6.0,
                volume = if (i >= 23) 450_000L else 180_000L
            )
        }

        val analysis = IntradayTechnicalEngine.analyzeAsset(
            symbol = "NIFTY 50",
            displayName = "NIFTY 50",
            sectorOrTag = "NSE Benchmark",
            isIndex = true,
            lastPrice = candles.last().close,
            previousClose = 24450.0,
            candles = candles,
            marketStateLabel = "LIVE"
        )

        assertTrue("Expected bullish signal, got ${analysis.signal}", analysis.signal.isBullish)
        assertTrue("Target 1 should be above entry", analysis.target1 > analysis.entryPrice)
        assertTrue("Target 2 should be above Target 1", analysis.target2 > analysis.target1)
        assertTrue("Stop loss should be below entry", analysis.stopLoss < analysis.entryPrice)
        assertTrue("Hot score should be high for strong volume breakout", analysis.hotScore >= 50)
        assertTrue("Pivots should be ordered S2 < S1 < PP < R1 < R2",
            analysis.pivots.s2 <= analysis.pivots.s1 &&
                analysis.pivots.s1 <= analysis.pivots.pivot &&
                analysis.pivots.pivot <= analysis.pivots.r1 &&
                analysis.pivots.r1 <= analysis.pivots.r2
        )
    }

    @Test
    fun strongDowntrendCandlesProduceBearishSellCallWithValidDownsideTargets() {
        val candles = (0 until 26).map { i ->
            val base = 1600.0 - i * 3.5
            IntradayCandle(
                timestampEpochSec = 1_700_000_000L + i * 300L,
                open = base + 2.0,
                high = base + 4.0,
                low = base - 5.0,
                close = base - 3.0,
                volume = if (i >= 23) 900_000L else 300_000L
            )
        }

        val analysis = IntradayTechnicalEngine.analyzeAsset(
            symbol = "HDFCBANK",
            displayName = "HDFC Bank",
            sectorOrTag = "Private Bank",
            isIndex = false,
            lastPrice = candles.last().close,
            previousClose = 1605.0,
            candles = candles,
            marketStateLabel = "LIVE"
        )

        assertTrue("Expected bearish signal, got ${analysis.signal}", analysis.signal.isBearish)
        assertTrue("Short Target 1 should be below entry", analysis.target1 < analysis.entryPrice)
        assertTrue("Short Target 2 should be below Target 1", analysis.target2 < analysis.target1)
        assertTrue("Short Stop loss should be above entry", analysis.stopLoss > analysis.entryPrice)
    }

    @Test
    fun newsSentimentAndTagExtractionIdentifiesBullishBearishAndNiftyHeadlines() {
        val bullSentiment = IntradayTechnicalEngine.classifyNewsSentiment(
            title = "Nifty 50 surges to record high as banking & IT stocks rally",
            summary = "Strong F&O buying triggers breakout above key resistance."
        )
        assertEquals(NewsSentiment.BULLISH, bullSentiment)

        val tags = IntradayTechnicalEngine.extractNewsTags(
            title = "Nifty 50 surges to record high as Bank Nifty rallies",
            summary = "Options expiry triggers heavy F&O buying."
        )
        assertTrue(tags.contains("NIFTY"))
        assertTrue(tags.contains("BANKNIFTY"))

        val bearSentiment = IntradayTechnicalEngine.classifyNewsSentiment(
            title = "Sensex tumbles 600 points amid broad selloff in auto shares",
            summary = "Weak global cues put pressure on indices."
        )
        assertEquals(NewsSentiment.BEARISH, bearSentiment)
    }

    @Test
    fun rssXmlParserExtractsCleanedHeadlinesLinksAndSentiment() {
        val sampleRss = """
            <?xml version="1.0" encoding="UTF-8"?>
            <rss version="2.0">
              <channel>
                <item>
                  <title><![CDATA[Nifty 50 rallies 180 points on strong TCS &amp; HDFC Bank gains]]></title>
                  <link>https://example.com/news/nifty-rally</link>
                  <description><![CDATA[<p>Nifty 50 surges past resistance with strong F&amp;O momentum.</p>]]></description>
                  <pubDate>Tue, 08 Dec 2026 09:30:00 +0530</pubDate>
                </item>
                <item>
                  <title>Auto stocks slump as weak monthly sales trigger sell-off</title>
                  <link>https://example.com/news/auto-slump</link>
                  <description>Tata Motors drops 3 percent in intraday trade.</description>
                  <pubDate>Tue, 08 Dec 2026 09:10:00 +0530</pubDate>
                </item>
              </channel>
            </rss>
        """.trimIndent()

        val ds = IntradayMarketDataSource()
        val parsed = ds.parseRssXml(sampleRss, "Economic Times", nowMillis = 1_796_703_000_000L)

        assertEquals(2, parsed.size)
        assertEquals("Nifty 50 rallies 180 points on strong TCS & HDFC Bank gains", parsed[0].title)
        assertEquals(NewsSentiment.BULLISH, parsed[0].sentiment)
        assertEquals("https://example.com/news/nifty-rally", parsed[0].link)
        assertEquals(NewsSentiment.BEARISH, parsed[1].sentiment)
    }

    @Test
    fun rangeBoundCandlesProduceNeutralSignalAndSafeFallbackLevels() {
        val flatCandles = (0 until 12).map { i ->
            val offset = if (i % 2 == 0) 2.0 else -2.0
            IntradayCandle(
                timestampEpochSec = 1_700_000_000L + i * 300L,
                open = 24500.0,
                high = 24510.0,
                low = 24490.0,
                close = 24500.0 + offset,
                volume = 120_000L
            )
        }

        val analysis = IntradayTechnicalEngine.analyzeAsset(
            symbol = "NIFTY 50",
            displayName = "NIFTY 50",
            sectorOrTag = "NSE Benchmark",
            isIndex = true,
            lastPrice = 24501.0,
            previousClose = 24500.0,
            candles = flatCandles,
            marketStateLabel = "LIVE"
        )

        assertNotNull(analysis)
        assertEquals(24501.0, analysis.lastPrice, 0.1)
        assertEquals("LIVE", analysis.marketStateLabel)
        assertTrue(analysis.sparklinePrices.size == 12)
        assertTrue(analysis.target1 > analysis.entryPrice)
        assertTrue(analysis.stopLoss < analysis.entryPrice)
    }
}
