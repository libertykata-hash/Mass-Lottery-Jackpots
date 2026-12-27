package com.example.data

import android.content.Context
import android.content.SharedPreferences

/**
 * Storage contract for persisting real per-game jackpots and optional Demo Mode spoof values.
 */
interface JackpotStore {
    fun readLive(): JackpotSnapshot?
    fun writeLive(snapshot: JackpotSnapshot)
    fun readDemo(): JackpotSnapshot?
    fun writeDemo(snapshot: JackpotSnapshot)
    fun clearDemo()
    fun isDemoActive(): Boolean
    fun readDemoConfig(): DemoConfig
    fun writeDemoConfig(config: DemoConfig)
}

/**
 * Lightweight thread-safe SharedPreferences cache shared between the app ViewModel
 * and the 4x2 home screen widget. Stores live per-game values separately from Demo Mode
 * spoof values and retains Demo Mode editor settings across app restarts and reverts.
 */
class JackpotCache(context: Context) : JackpotStore {

    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE,
    )

    override fun readLive(): JackpotSnapshot? {
        val lastUpdated = prefs.getLong(KEY_LAST_UPDATED, 0L)
        val pbAmount = prefs.getLong(KEY_PB_AMOUNT, -1L)
        val pbDate = prefs.getString(KEY_PB_DATE, null)
        val mmAmount = prefs.getLong(KEY_MM_AMOUNT, -1L)
        val mmDate = prefs.getString(KEY_MM_DATE, null)

        val powerball = if (pbAmount > 0L) {
            GameJackpot(GAME_POWERBALL, pbAmount, pbDate)
        } else {
            null
        }
        val megaMillions = if (mmAmount > 0L) {
            GameJackpot(GAME_MEGA_MILLIONS, mmAmount, mmDate)
        } else {
            null
        }

        if (powerball == null && megaMillions == null) {
            return null
        }

        return JackpotSnapshot(
            powerball = powerball,
            megaMillions = megaMillions,
            lastUpdatedMillis = lastUpdated,
        )
    }

    override fun writeLive(snapshot: JackpotSnapshot) {
        prefs.edit().apply {
            putLong(KEY_LAST_UPDATED, snapshot.lastUpdatedMillis)
            snapshot.powerball?.let {
                putLong(KEY_PB_AMOUNT, it.estimatedJackpotUSD)
                putString(KEY_PB_DATE, it.drawDateFor)
            }
            snapshot.megaMillions?.let {
                putLong(KEY_MM_AMOUNT, it.estimatedJackpotUSD)
                putString(KEY_MM_DATE, it.drawDateFor)
            }
            apply()
        }
    }

    override fun isDemoActive(): Boolean = prefs.getBoolean(KEY_DEMO_ACTIVE, false)

    override fun readDemo(): JackpotSnapshot? {
        if (!isDemoActive()) return null
        val lastUpdated = prefs.getLong(KEY_DEMO_UPDATED, 0L)
        val pbAmount = prefs.getLong(KEY_DEMO_PB_AMOUNT, -1L)
        val pbDate = prefs.getString(KEY_DEMO_PB_DATE, null)
        val mmAmount = prefs.getLong(KEY_DEMO_MM_AMOUNT, -1L)
        val mmDate = prefs.getString(KEY_DEMO_MM_DATE, null)

        val powerball = if (pbAmount > 0L) {
            GameJackpot(GAME_POWERBALL, pbAmount, pbDate)
        } else {
            null
        }
        val megaMillions = if (mmAmount > 0L) {
            GameJackpot(GAME_MEGA_MILLIONS, mmAmount, mmDate)
        } else {
            null
        }

        if (powerball == null && megaMillions == null) return null

        return JackpotSnapshot(
            powerball = powerball,
            megaMillions = megaMillions,
            lastUpdatedMillis = lastUpdated,
        )
    }

    override fun writeDemo(snapshot: JackpotSnapshot) {
        prefs.edit().apply {
            putBoolean(KEY_DEMO_ACTIVE, true)
            putLong(KEY_DEMO_UPDATED, snapshot.lastUpdatedMillis)
            snapshot.powerball?.let {
                putLong(KEY_DEMO_PB_AMOUNT, it.estimatedJackpotUSD)
                putString(KEY_DEMO_PB_DATE, it.drawDateFor)
                putString(KEY_DEMO_PB_DRAFT_TEXT, it.estimatedJackpotUSD.toString())
            }
            snapshot.megaMillions?.let {
                putLong(KEY_DEMO_MM_AMOUNT, it.estimatedJackpotUSD)
                putString(KEY_DEMO_MM_DATE, it.drawDateFor)
                putString(KEY_DEMO_MM_DRAFT_TEXT, it.estimatedJackpotUSD.toString())
            }
            apply()
        }
    }

    override fun clearDemo() {
        prefs.edit().putBoolean(KEY_DEMO_ACTIVE, false).apply()
    }

    override fun readDemoConfig(): DemoConfig {
        val defaults = DemoConfig()
        val pbDraft = prefs.getString(KEY_DEMO_PB_DRAFT_TEXT, null)
            ?: prefs.getLong(KEY_DEMO_PB_AMOUNT, -1L).takeIf { it > 0L }?.toString()
            ?: defaults.powerballAmountText
        val pbDate = prefs.getString(KEY_DEMO_PB_DATE, null) ?: defaults.powerballDateIso
        val mmDraft = prefs.getString(KEY_DEMO_MM_DRAFT_TEXT, null)
            ?: prefs.getLong(KEY_DEMO_MM_AMOUNT, -1L).takeIf { it > 0L }?.toString()
            ?: defaults.megaMillionsAmountText
        val mmDate = prefs.getString(KEY_DEMO_MM_DATE, null) ?: defaults.megaMillionsDateIso

        return DemoConfig(
            powerballAmountText = pbDraft,
            powerballDateIso = pbDate,
            megaMillionsAmountText = mmDraft,
            megaMillionsDateIso = mmDate,
        )
    }

    override fun writeDemoConfig(config: DemoConfig) {
        prefs.edit().apply {
            putString(KEY_DEMO_PB_DRAFT_TEXT, config.powerballAmountText)
            putString(KEY_DEMO_PB_DATE, config.powerballDateIso)
            putString(KEY_DEMO_MM_DRAFT_TEXT, config.megaMillionsAmountText)
            putString(KEY_DEMO_MM_DATE, config.megaMillionsDateIso)
            config.powerballAmountText.toLongOrNull()?.takeIf { it > 0L }?.let {
                putLong(KEY_DEMO_PB_AMOUNT, it)
            }
            config.megaMillionsAmountText.toLongOrNull()?.takeIf { it > 0L }?.let {
                putLong(KEY_DEMO_MM_AMOUNT, it)
            }
            apply()
        }
    }

    companion object {
        private const val PREFS_NAME = "mass_lottery_jackpot_cache"
        private const val KEY_LAST_UPDATED = "last_updated_ms"
        private const val KEY_PB_AMOUNT = "pb_amount"
        private const val KEY_PB_DATE = "pb_date"
        private const val KEY_MM_AMOUNT = "mm_amount"
        private const val KEY_MM_DATE = "mm_date"

        private const val KEY_DEMO_ACTIVE = "demo_active"
        private const val KEY_DEMO_UPDATED = "demo_updated_ms"
        private const val KEY_DEMO_PB_AMOUNT = "demo_pb_amount"
        private const val KEY_DEMO_PB_DATE = "demo_pb_date"
        private const val KEY_DEMO_PB_DRAFT_TEXT = "demo_pb_draft_text"
        private const val KEY_DEMO_MM_AMOUNT = "demo_mm_amount"
        private const val KEY_DEMO_MM_DATE = "demo_mm_date"
        private const val KEY_DEMO_MM_DRAFT_TEXT = "demo_mm_draft_text"

        const val GAME_POWERBALL = "powerball"
        const val GAME_MEGA_MILLIONS = "mega_millions"
    }
}
