package com.example

import com.example.data.DemoConfig
import com.example.data.DrawResultsResponse
import com.example.data.EstimatedJackpotDto
import com.example.data.GlobalSettingsSink
import com.example.data.JackpotCache
import com.example.data.JackpotRepository
import com.example.data.JackpotSnapshot
import com.example.data.JackpotStore
import com.example.data.MassLotteryApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JackpotRepositoryTest {

    private class FakeJackpotStore : JackpotStore {
        var live: JackpotSnapshot? = null
        var demo: JackpotSnapshot? = null
        var demoFlag: Boolean = false
        var demoConfig: DemoConfig = DemoConfig()

        override fun readLive(): JackpotSnapshot? = live
        override fun writeLive(snapshot: JackpotSnapshot) {
            live = snapshot
        }

        override fun readDemo(): JackpotSnapshot? = if (demoFlag) demo else null
        override fun writeDemo(snapshot: JackpotSnapshot) {
            demoFlag = true
            demo = snapshot
            demoConfig = DemoConfig(
                powerballAmountText = snapshot.powerball?.estimatedJackpotUSD?.toString()
                    ?: demoConfig.powerballAmountText,
                powerballDateIso = snapshot.powerball?.drawDateFor ?: demoConfig.powerballDateIso,
                megaMillionsAmountText = snapshot.megaMillions?.estimatedJackpotUSD?.toString()
                    ?: demoConfig.megaMillionsAmountText,
                megaMillionsDateIso = snapshot.megaMillions?.drawDateFor ?: demoConfig.megaMillionsDateIso,
            )
        }

        override fun clearDemo() {
            demoFlag = false
        }

        override fun isDemoActive(): Boolean = demoFlag

        override fun readDemoConfig(): DemoConfig = demoConfig
        override fun writeDemoConfig(config: DemoConfig) {
            demoConfig = config
        }
    }

    @Test
    fun fetchLatest_whenPowerballMissing_keepsLastAvailablePowerballAndUpdatesMegaMillions() = runTest {
        val store = FakeJackpotStore()
        val firstApi = object : MassLotteryApi {
            override suspend fun getDrawResults() = DrawResultsResponse(
                estimatedJackpot = listOf(
                    EstimatedJackpotDto(JackpotCache.GAME_POWERBALL, "2026-12-21", estimatedJackpotUSD = 72_000_000L),
                    EstimatedJackpotDto(JackpotCache.GAME_MEGA_MILLIONS, "2026-12-22", estimatedJackpotUSD = 80_000_000L),
                ),
            )
        }
        val repo1 = JackpotRepository(store, firstApi)
        assertTrue(repo1.fetchLatest().isSuccess)

        val secondApi = object : MassLotteryApi {
            override suspend fun getDrawResults() = DrawResultsResponse(
                estimatedJackpot = listOf(
                    // powerball completely omitted on rollover!
                    EstimatedJackpotDto(JackpotCache.GAME_MEGA_MILLIONS, "2026-12-25", estimatedJackpotUSD = 110_000_000L),
                ),
            )
        }
        val repo2 = JackpotRepository(store, secondApi)
        val result = repo2.fetchLatest().getOrThrow()

        assertEquals(72_000_000L, result.powerball?.estimatedJackpotUSD)
        assertEquals("2026-12-21", result.powerball?.drawDateFor)
        assertEquals(110_000_000L, result.megaMillions?.estimatedJackpotUSD)
        assertEquals("2026-12-25", result.megaMillions?.drawDateFor)
    }

    @Test
    fun fetchLatest_whenMegaMillionsAmountNull_keepsLastAvailableMegaMillions() = runTest {
        val store = FakeJackpotStore()
        val firstApi = object : MassLotteryApi {
            override suspend fun getDrawResults() = DrawResultsResponse(
                estimatedJackpot = listOf(
                    EstimatedJackpotDto(JackpotCache.GAME_POWERBALL, "2026-12-21", estimatedJackpotUSD = 72_000_000L),
                    EstimatedJackpotDto(JackpotCache.GAME_MEGA_MILLIONS, "2026-12-22", estimatedJackpotUSD = 80_000_000L),
                ),
            )
        }
        JackpotRepository(store, firstApi).fetchLatest()

        val secondApi = object : MassLotteryApi {
            override suspend fun getDrawResults() = DrawResultsResponse(
                estimatedJackpot = listOf(
                    EstimatedJackpotDto(JackpotCache.GAME_POWERBALL, "2026-12-23", estimatedJackpotUSD = 95_000_000L),
                    EstimatedJackpotDto(JackpotCache.GAME_MEGA_MILLIONS, "2026-12-25", estimatedJackpotUSD = null),
                ),
            )
        }
        val result = JackpotRepository(store, secondApi).fetchLatest().getOrThrow()

        assertEquals(95_000_000L, result.powerball?.estimatedJackpotUSD)
        assertEquals("2026-12-23", result.powerball?.drawDateFor)
        assertEquals(80_000_000L, result.megaMillions?.estimatedJackpotUSD)
        assertEquals("2026-12-22", result.megaMillions?.drawDateFor)
    }

    @Test
    fun fetchLatest_writesBothGlobalJackpotSettingsOnEveryFetch() = runTest {
        val store = FakeJackpotStore()
        val recordedWrites = mutableListOf<Pair<Long?, Long?>>()
        val fakeSink = object : GlobalSettingsSink {
            override fun writeJackpots(snapshot: JackpotSnapshot): Boolean {
                recordedWrites.add(
                    snapshot.powerball?.estimatedJackpotUSD to snapshot.megaMillions?.estimatedJackpotUSD,
                )
                return true
            }
        }

        val firstApi = object : MassLotteryApi {
            override suspend fun getDrawResults() = DrawResultsResponse(
                estimatedJackpot = listOf(
                    EstimatedJackpotDto(JackpotCache.GAME_POWERBALL, "2026-12-28", estimatedJackpotUSD = 113_000_000L),
                    EstimatedJackpotDto(JackpotCache.GAME_MEGA_MILLIONS, "2026-12-29", estimatedJackpotUSD = 100_000_000L),
                ),
            )
        }
        JackpotRepository(store, firstApi, fakeSink).fetchLatest().getOrThrow()

        val secondApi = object : MassLotteryApi {
            override suspend fun getDrawResults() = DrawResultsResponse(
                estimatedJackpot = listOf(
                    // powerball missing -> retains 113M while mega updates to 120M
                    EstimatedJackpotDto(JackpotCache.GAME_MEGA_MILLIONS, "2027-01-01", estimatedJackpotUSD = 120_000_000L),
                ),
            )
        }
        JackpotRepository(store, secondApi, fakeSink).fetchLatest().getOrThrow()

        assertEquals(
            listOf(
                113_000_000L to 100_000_000L,
                113_000_000L to 120_000_000L,
            ),
            recordedWrites,
        )
    }

    @Test
    fun demoMode_persistsConfigEditsAcrossRevertBack() {
        val store = FakeJackpotStore()
        val repo = JackpotRepository(store, object : MassLotteryApi {
            override suspend fun getDrawResults() = DrawResultsResponse()
        })

        repo.saveDemo(1_175_000_000L, "2026-12-26", 20_000_000L, "2026-12-25")
        assertTrue(repo.isDemoActive())
        assertEquals(1_175_000_000L, repo.readDemo()?.powerball?.estimatedJackpotUSD)
        assertEquals(20_000_000L, repo.readDemo()?.megaMillions?.estimatedJackpotUSD)

        // User edits Powerball draft to 333000000 on WED
        val edited = DemoConfig(
            powerballAmountText = "333000000",
            powerballDateIso = "2026-12-23",
            megaMillionsAmountText = "20000000",
            megaMillionsDateIso = "2026-12-25",
        )
        repo.saveDemoConfig(edited)

        // Even after reverting back to live, saved DemoConfig remains intact for later editing
        repo.clearDemoMode()
        assertFalse(repo.isDemoActive())
        assertEquals(null, repo.readDemo())
        assertEquals(edited, repo.readDemoConfig())
    }
}
