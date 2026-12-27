package com.example.data

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/**
 * Formats raw annuity jackpot amounts and ISO draw dates into exact 3-slot 7-segment
 * and 16-segment LED display tokens using [BigDecimal] arithmetic (HALF_UP rounding).
 */
object JackpotDisplayFormatter {

    private val ONE_MILLION = BigDecimal(1_000_000L)
    private val ONE_BILLION = BigDecimal(1_000_000_000L)
    private val ONE_THOUSAND = BigDecimal(1_000L)

    fun format(
        jackpot: GameJackpot?,
        fallback: FormattedJackpot = FormattedJackpot.Offline,
    ): FormattedJackpot {
        if (jackpot == null || jackpot.estimatedJackpotUSD <= 0L) {
            return fallback
        }
        val (slots, unit) = formatAmount(jackpot.estimatedJackpotUSD)
        val day = formatDayOfWeek(jackpot.drawDateFor)
        return FormattedJackpot(
            slots = slots,
            unitText = unit,
            dayOfWeek = day,
        )
    }

    fun formatAmount(amountUsd: Long): Pair<List<LedSlot>, String> {
        if (amountUsd <= 0L) {
            return FormattedJackpot.Offline.slots to "OFFLINE"
        }

        val amount = BigDecimal.valueOf(amountUsd)
        val millionsRounded = amount.divide(ONE_MILLION, 0, RoundingMode.HALF_UP)

        return if (amount >= ONE_BILLION || millionsRounded >= ONE_THOUSAND) {
            val billions = amount.divide(ONE_BILLION, 2, RoundingMode.HALF_UP)
                .stripTrailingZeros()
            val formattedString = formatBillionsToThreeDigits(billions)
            parseToRightAlignedSlots(formattedString) to "BILLION"
        } else {
            val intMillions = millionsRounded.toInt().coerceAtMost(999)
            parseToRightAlignedSlots(intMillions.toString()) to "MILLION"
        }
    }

    private fun formatBillionsToThreeDigits(billions: BigDecimal): String {
        val plain = billions.toPlainString()
        val digitCount = plain.count { it.isDigit() }
        if (digitCount <= 3) {
            return plain
        }
        // Handle hypothetical >= 10B (e.g., 10.5) or >= 100B (e.g., 123) gracefully in 3 slots
        return when {
            billions >= BigDecimal(100) -> billions.setScale(0, RoundingMode.HALF_UP).toPlainString().take(3)
            billions >= BigDecimal.TEN -> billions.setScale(1, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
            else -> billions.setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
        }
    }

    /**
     * Converts a numeric string like "20", "333", "1", "1.1", "1.15", or "1.18"
     * into exactly 3 right-aligned [LedSlot]s with optional decimal dots attached
     * to the preceding digit.
     */
    internal fun parseToRightAlignedSlots(value: String): List<LedSlot> {
        val parsed = mutableListOf<LedSlot>()
        for (ch in value) {
            if (ch == '.') {
                if (parsed.isNotEmpty()) {
                    val last = parsed.last()
                    parsed[parsed.lastIndex] = last.copy(hasDecimalAfter = true)
                }
            } else {
                parsed.add(LedSlot(digit = ch, hasDecimalAfter = false))
            }
        }
        val trimmed = if (parsed.size > 3) parsed.takeLast(3) else parsed
        val paddingCount = (3 - trimmed.size).coerceAtLeast(0)
        return List(paddingCount) { LedSlot(digit = null, hasDecimalAfter = false) } + trimmed
    }

    /**
     * Converts an ISO `yyyy-MM-dd` date string into a 3-letter uppercase weekday (`SUN`..`SAT`).
     * Uses [SimpleDateFormat] so it works cleanly on API 24+.
     */
    fun formatDayOfWeek(isoDate: String?): String {
        if (isoDate.isNullOrBlank()) return "---"
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                isLenient = false
                timeZone = TimeZone.getTimeZone("America/New_York")
            }
            val date = parser.parse(isoDate.trim()) ?: return "---"
            val dayFormatter = SimpleDateFormat("EEE", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("America/New_York")
            }
            dayFormatter.format(date).uppercase(Locale.US).take(3)
        } catch (_: Exception) {
            "---"
        }
    }
}
