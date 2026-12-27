package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BillboardRenderModel
import com.example.data.BillboardStatus
import com.example.data.DemoConfig
import com.example.data.FormattedJackpot
import com.example.data.JackpotDisplayFormatter
import com.example.data.JackpotRepository
import com.example.data.JackpotSnapshot
import com.example.widget.LotteryWidgetProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Manages live billboard state, persistent Demo Mode spoofing, per-game fallback
 * preservation, and instant synchronization with all placed 4x2 home screen widgets.
 */
class JackpotViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = JackpotRepository(application)

    private val _state = MutableStateFlow(buildInitialState())
    val state: StateFlow<BillboardRenderModel> = _state.asStateFlow()

    private val _demoConfig = MutableStateFlow(repository.readDemoConfig())
    val demoConfig: StateFlow<DemoConfig> = _demoConfig.asStateFlow()

    @Volatile
    private var fetchInFlight = false

    private fun buildInitialState(): BillboardRenderModel {
        val demo = repository.readDemo()
        if (demo != null) {
            return toRenderModel(demo, BillboardStatus.Demo)
        }
        val cached = repository.readCachedLive()
        return if (cached != null) {
            toRenderModel(cached, BillboardStatus.Refreshing)
        } else {
            BillboardRenderModel(
                powerball = FormattedJackpot.Loading,
                megaMillions = FormattedJackpot.Loading,
                status = BillboardStatus.Loading,
                lastUpdatedMillis = 0L,
            )
        }
    }

    /**
     * Fetches fresh live values from the API unless Demo Mode is active.
     */
    fun refresh(forceSkipDemoCheck: Boolean = false) {
        if (!forceSkipDemoCheck && repository.isDemoActive()) {
            val demo = repository.readDemo()
            if (demo != null) {
                val model = toRenderModel(demo, BillboardStatus.Demo)
                _state.value = model
                LotteryWidgetProvider.pushModelToWidgets(getApplication(), model)
            }
            return
        }

        if (fetchInFlight) return
        fetchInFlight = true

        val current = _state.value
        _state.value = current.copy(
            status = if (current.lastUpdatedMillis > 0L && current.status != BillboardStatus.Demo) {
                BillboardStatus.Refreshing
            } else {
                BillboardStatus.Loading
            },
        )

        viewModelScope.launch {
            try {
                val result = repository.fetchLatest()
                result.fold(
                    onSuccess = { snapshot ->
                        val model = toRenderModel(snapshot, BillboardStatus.Live)
                        _state.value = model
                        LotteryWidgetProvider.pushModelToWidgets(getApplication(), model)
                    },
                    onFailure = {
                        val cached = repository.readCachedLive()
                        val model = if (cached != null) {
                            toRenderModel(cached, BillboardStatus.Stale)
                        } else {
                            BillboardRenderModel(
                                powerball = FormattedJackpot.Offline,
                                megaMillions = FormattedJackpot.Offline,
                                status = BillboardStatus.Offline,
                                lastUpdatedMillis = 0L,
                            )
                        }
                        _state.value = model
                        LotteryWidgetProvider.pushModelToWidgets(getApplication(), model)
                    },
                )
            } finally {
                fetchInFlight = false
            }
        }
    }

    /**
     * Persists Demo Mode editor edits immediately so they are preserved whenever reopened.
     */
    fun updateDemoConfig(config: DemoConfig) {
        _demoConfig.value = config
        repository.saveDemoConfig(config)
    }

    /**
     * Spoofs both Powerball and Mega Millions values immediately in both the app
     * and the 4x2 home screen widget, persisting Demo Mode across 5-minute auto-refreshes.
     */
    fun applyDemoMode(
        powerballAmountUsd: Long,
        powerballDateIso: String,
        megaMillionsAmountUsd: Long,
        megaMillionsDateIso: String,
    ) {
        val updatedConfig = DemoConfig(
            powerballAmountText = powerballAmountUsd.toString(),
            powerballDateIso = powerballDateIso,
            megaMillionsAmountText = megaMillionsAmountUsd.toString(),
            megaMillionsDateIso = megaMillionsDateIso,
        )
        _demoConfig.value = updatedConfig
        repository.saveDemoConfig(updatedConfig)

        val demoSnapshot = repository.saveDemo(
            powerballAmountUsd = powerballAmountUsd,
            powerballDateIso = powerballDateIso,
            megaMillionsAmountUsd = megaMillionsAmountUsd,
            megaMillionsDateIso = megaMillionsDateIso,
        )
        val model = toRenderModel(demoSnapshot, BillboardStatus.Demo)
        _state.value = model
        LotteryWidgetProvider.pushModelToWidgets(getApplication(), model)
    }

    /**
     * Exits Demo Mode and immediately fetches live values for the app and widget,
     * while keeping your saved Demo Mode values intact for future editing.
     */
    fun revertToLive() {
        repository.clearDemoMode()
        refresh(forceSkipDemoCheck = true)
    }

    private fun toRenderModel(
        snapshot: JackpotSnapshot,
        status: BillboardStatus,
    ): BillboardRenderModel {
        val fallback = if (status == BillboardStatus.Offline) {
            FormattedJackpot.Offline
        } else {
            FormattedJackpot.Loading
        }
        return BillboardRenderModel(
            powerball = JackpotDisplayFormatter.format(snapshot.powerball, fallback),
            megaMillions = JackpotDisplayFormatter.format(snapshot.megaMillions, fallback),
            status = status,
            lastUpdatedMillis = snapshot.lastUpdatedMillis,
        )
    }

    companion object {
        const val REFRESH_INTERVAL_MS = 5L * 60L * 1000L // 5 minutes
    }
}
