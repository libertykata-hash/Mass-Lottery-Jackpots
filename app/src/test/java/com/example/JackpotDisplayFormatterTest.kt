package com.example

import com.example.data.JackpotDisplayFormatter
import com.example.data.LedSlot
import org.junit.Assert.assertEquals
import org.junit.Test

class JackpotDisplayFormatterTest {

    @Test
    fun formatAmount_333Million_fillsAllThreeSlots() {
        val (slots, unit) = JackpotDisplayFormatter.formatAmount(333_000_000L)
        assertEquals("MILLION", unit)
        assertEquals(
            listOf(LedSlot('3'), LedSlot('3'), LedSlot('3')),
            slots,
        )
    }

    @Test
    fun formatAmount_20Million_rightAlignsTwoDigits() {
        val (slots, unit) = JackpotDisplayFormatter.formatAmount(20_000_000L)
        assertEquals("MILLION", unit)
        assertEquals(
            listOf(LedSlot(null), LedSlot('2'), LedSlot('0')),
            slots,
        )
    }

    @Test
    fun formatAmount_snippetValues_formatCorrectly() {
        val (pbSlots, pbUnit) = JackpotDisplayFormatter.formatAmount(72_000_000L)
        assertEquals("MILLION", pbUnit)
        assertEquals(listOf(LedSlot(null), LedSlot('7'), LedSlot('2')), pbSlots)

        val (mmSlots, mmUnit) = JackpotDisplayFormatter.formatAmount(80_000_000L)
        assertEquals("MILLION", mmUnit)
        assertEquals(listOf(LedSlot(null), LedSlot('8'), LedSlot('0')), mmSlots)
    }

    @Test
    fun formatAmount_1Billion_showsSingleDigitBillion() {
        val (slots, unit) = JackpotDisplayFormatter.formatAmount(1_000_000_000L)
        assertEquals("BILLION", unit)
        assertEquals(
            listOf(LedSlot(null), LedSlot(null), LedSlot('1')),
            slots,
        )
    }

    @Test
    fun formatAmount_1_1Billion_showsDecimalOne() {
        val (slots, unit) = JackpotDisplayFormatter.formatAmount(1_100_000_000L)
        assertEquals("BILLION", unit)
        assertEquals(
            listOf(LedSlot(null), LedSlot('1', hasDecimalAfter = true), LedSlot('1')),
            slots,
        )
    }

    @Test
    fun formatAmount_1_15Billion_showsOnePointFifteen() {
        val (slots, unit) = JackpotDisplayFormatter.formatAmount(1_150_000_000L)
        assertEquals("BILLION", unit)
        assertEquals(
            listOf(LedSlot('1', hasDecimalAfter = true), LedSlot('1'), LedSlot('5')),
            slots,
        )
    }

    @Test
    fun formatAmount_1_175Billion_roundsUpTo1_18() {
        val (slots, unit) = JackpotDisplayFormatter.formatAmount(1_175_000_000L)
        assertEquals("BILLION", unit)
        assertEquals(
            listOf(LedSlot('1', hasDecimalAfter = true), LedSlot('1'), LedSlot('8')),
            slots,
        )
    }

    @Test
    fun formatDayOfWeek_convertsIsoDatesToThreeLetterWeekday() {
        assertEquals("MON", JackpotDisplayFormatter.formatDayOfWeek("2026-12-21"))
        assertEquals("TUE", JackpotDisplayFormatter.formatDayOfWeek("2026-12-22"))
        assertEquals("FRI", JackpotDisplayFormatter.formatDayOfWeek("2026-12-18"))
        assertEquals("SAT", JackpotDisplayFormatter.formatDayOfWeek("2026-12-19"))
        assertEquals("---", JackpotDisplayFormatter.formatDayOfWeek(null))
        assertEquals("---", JackpotDisplayFormatter.formatDayOfWeek("bad-date"))
    }
}
