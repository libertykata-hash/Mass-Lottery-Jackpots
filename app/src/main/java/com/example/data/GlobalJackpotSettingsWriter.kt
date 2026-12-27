package com.example.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import android.util.Log
import androidx.core.content.ContextCompat

/**
 * Abstraction for persisting Powerball and Mega Millions jackpot amounts
 * to Android's Settings.Global table.
 */
interface GlobalSettingsSink {
    fun writeJackpots(snapshot: JackpotSnapshot): Boolean
}

object NoOpGlobalSettingsSink : GlobalSettingsSink {
    override fun writeJackpots(snapshot: JackpotSnapshot): Boolean = false
}

/**
 * Writes `powerball_jackpot` and `mega_millions_jackpot` to [Settings.Global]
 * as integer dollar strings (e.g., `113000000` and `100000000`).
 * Requires `android.permission.WRITE_SECURE_SETTINGS`.
 */
class AndroidGlobalJackpotSettingsWriter(
    context: Context,
) : GlobalSettingsSink {

    private val appContext = context.applicationContext

    override fun writeJackpots(snapshot: JackpotSnapshot): Boolean {
        if (!hasPermission(appContext)) {
            Log.w(TAG, "Missing WRITE_SECURE_SETTINGS; skipping Settings.Global update.")
            return false
        }

        val resolver = appContext.contentResolver
        var wroteAll = true

        snapshot.powerball?.estimatedJackpotUSD?.takeIf { it > 0L }?.let { amount ->
            val ok = runCatching {
                Settings.Global.putLong(resolver, KEY_POWERBALL_JACKPOT, amount)
            }.onFailure { error ->
                Log.w(TAG, "Failed to write $KEY_POWERBALL_JACKPOT to Settings.Global", error)
            }.getOrDefault(false)
            wroteAll = wroteAll && ok
        }

        snapshot.megaMillions?.estimatedJackpotUSD?.takeIf { it > 0L }?.let { amount ->
            val ok = runCatching {
                Settings.Global.putLong(resolver, KEY_MEGA_MILLIONS_JACKPOT, amount)
            }.onFailure { error ->
                Log.w(TAG, "Failed to write $KEY_MEGA_MILLIONS_JACKPOT to Settings.Global", error)
            }.getOrDefault(false)
            wroteAll = wroteAll && ok
        }

        return wroteAll
    }

    companion object {
        private const val TAG = "GlobalJackpotSettings"
        const val KEY_POWERBALL_JACKPOT = "powerball_jackpot"
        const val KEY_MEGA_MILLIONS_JACKPOT = "mega_millions_jackpot"

        fun hasPermission(context: Context): Boolean {
            return ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_SECURE_SETTINGS,
            ) == PackageManager.PERMISSION_GRANTED
        }

        fun grantCommand(context: Context): String {
            return "adb shell pm grant ${context.packageName} ${Manifest.permission.WRITE_SECURE_SETTINGS}"
        }
    }
}
