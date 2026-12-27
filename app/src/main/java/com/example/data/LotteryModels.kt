package com.example.data

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class DrawResultsResponse(
    @param:Json(name = "estimatedJackpot")
    val estimatedJackpot: List<EstimatedJackpotDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class EstimatedJackpotDto(
    @param:Json(name = "gameIdentifier")
    val gameIdentifier: String,
    @param:Json(name = "drawDateFor")
    val drawDateFor: String? = null,
    @param:Json(name = "drawNumberFor")
    val drawNumberFor: Long? = null,
    @param:Json(name = "estimatedJackpotUSD")
    val estimatedJackpotUSD: Long? = null,
    @param:Json(name = "estimatedCashOptionUSD")
    val estimatedCashOptionUSD: Long? = null,
    @param:Json(name = "status")
    val status: String? = null,
)

data class GameJackpot(
    val gameIdentifier: String,
    val estimatedJackpotUSD: Long,
    val drawDateFor: String?,
)

data class JackpotSnapshot(
    val powerball: GameJackpot?,
    val megaMillions: GameJackpot?,
    val lastUpdatedMillis: Long,
)

/**
 * One digit slot of the 3-digit 7-segment LED jackpot panel.
 * [digit] is null when the slot is intentionally blank (right-alignment padding),
 * or '0'..'9', or '-' when no data is available yet.
 */
data class LedSlot(
    val digit: Char?,
    val hasDecimalAfter: Boolean = false,
)

/**
 * Fully formatted display payload for a single lottery game panel.
 */
data class FormattedJackpot(
    val slots: List<LedSlot>,
    val unitText: String,
    val dayOfWeek: String,
) {
    companion object {
        val Loading = FormattedJackpot(
            slots = listOf(LedSlot(null), LedSlot(null), LedSlot(null)),
            unitText = "LOADING",
            dayOfWeek = "---",
        )

        val Offline = FormattedJackpot(
            slots = listOf(LedSlot('-'), LedSlot('-'), LedSlot('-')),
            unitText = "OFFLINE",
            dayOfWeek = "---",
        )
    }
}

sealed interface BillboardStatus {
    data object Loading : BillboardStatus
    data object Live : BillboardStatus
    data object Refreshing : BillboardStatus
    data object Stale : BillboardStatus
    data object Offline : BillboardStatus
    data object Demo : BillboardStatus
}

data class BillboardRenderModel(
    val powerball: FormattedJackpot,
    val megaMillions: FormattedJackpot,
    val status: BillboardStatus,
    val lastUpdatedMillis: Long = 0L,
)

data class DemoConfig(
    val powerballAmountText: String = "1175000000",
    val powerballDateIso: String = "2026-12-26",
    val megaMillionsAmountText: String = "20000000",
    val megaMillionsDateIso: String = "2026-12-25",
)
