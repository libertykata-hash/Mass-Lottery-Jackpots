package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Fetches Powerball and Mega Millions estimated annuity jackpots from the
 * Massachusetts Lottery API, keeping the last available jackpot independently
 * for each game when missing from a response, and supporting persistent Demo Mode.
 */
class JackpotRepository(
    private val store: JackpotStore,
    private val api: MassLotteryApi = MassLotteryNetworkClient.api,
    private val globalSettingsSink: GlobalSettingsSink = NoOpGlobalSettingsSink,
) {
    constructor(context: Context) : this(
        store = JackpotCache(context.applicationContext),
        api = MassLotteryNetworkClient.api,
        globalSettingsSink = AndroidGlobalJackpotSettingsWriter(context.applicationContext),
    )

    fun isDemoActive(): Boolean = store.isDemoActive()

    fun readDemo(): JackpotSnapshot? = store.readDemo()

    fun readDemoConfig(): DemoConfig = store.readDemoConfig()

    fun saveDemoConfig(config: DemoConfig) = store.writeDemoConfig(config)

    fun readCachedLive(): JackpotSnapshot? = store.readLive()

    /**
     * Activates Demo Mode with spoofed Powerball & Mega Millions jackpot snapshots.
     */
    fun saveDemo(
        powerballAmountUsd: Long,
        powerballDateIso: String,
        megaMillionsAmountUsd: Long,
        megaMillionsDateIso: String,
    ): JackpotSnapshot {
        val snapshot = JackpotSnapshot(
            powerball = GameJackpot(
                gameIdentifier = JackpotCache.GAME_POWERBALL,
                estimatedJackpotUSD = powerballAmountUsd.coerceAtLeast(1_000_000L),
                drawDateFor = powerballDateIso,
            ),
            megaMillions = GameJackpot(
                gameIdentifier = JackpotCache.GAME_MEGA_MILLIONS,
                estimatedJackpotUSD = megaMillionsAmountUsd.coerceAtLeast(1_000_000L),
                drawDateFor = megaMillionsDateIso,
            ),
            lastUpdatedMillis = System.currentTimeMillis(),
        )
        store.writeDemo(snapshot)
        return snapshot
    }

    /**
     * Clears Demo Mode so the next fetch pulls live data from the API.
     */
    fun clearDemoMode() {
        store.clearDemo()
    }

    /**
     * Fetches live data from the API. If a game is not listed or has no positive jackpot
     * in the response, that game falls back cleanly to its last available cached jackpot.
     */
    suspend fun fetchLatest(): Result<JackpotSnapshot> = withContext(Dispatchers.IO) {
        runCatching {
            val response = api.getDrawResults()
            val previous = store.readLive()

            val powerballDto = response.estimatedJackpot.firstOrNull {
                it.gameIdentifier.equals(JackpotCache.GAME_POWERBALL, ignoreCase = true)
            }
            val megaMillionsDto = response.estimatedJackpot.firstOrNull {
                it.gameIdentifier.equals(JackpotCache.GAME_MEGA_MILLIONS, ignoreCase = true)
            }

            // Per-game fallback: if omitted or empty/null, keep the last available jackpot for that game
            val powerball = powerballDto?.estimatedJackpotUSD?.takeIf { it > 0L }?.let { amount ->
                GameJackpot(
                    gameIdentifier = JackpotCache.GAME_POWERBALL,
                    estimatedJackpotUSD = amount,
                    drawDateFor = powerballDto.drawDateFor ?: previous?.powerball?.drawDateFor,
                )
            } ?: previous?.powerball

            val megaMillions = megaMillionsDto?.estimatedJackpotUSD?.takeIf { it > 0L }?.let { amount ->
                GameJackpot(
                    gameIdentifier = JackpotCache.GAME_MEGA_MILLIONS,
                    estimatedJackpotUSD = amount,
                    drawDateFor = megaMillionsDto.drawDateFor ?: previous?.megaMillions?.drawDateFor,
                )
            } ?: previous?.megaMillions

            check(powerball != null || megaMillions != null) {
                "No estimated jackpot entries returned for Powerball or Mega Millions."
            }

            val snapshot = JackpotSnapshot(
                powerball = powerball,
                megaMillions = megaMillions,
                lastUpdatedMillis = System.currentTimeMillis(),
            )
            store.writeLive(snapshot)
            globalSettingsSink.writeJackpots(snapshot)
            snapshot
        }
    }
}
