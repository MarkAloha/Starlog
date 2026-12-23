package com.example.caloriecounting

import com.example.caloriecounting.ui.DayTotal
import com.example.caloriecounting.ui.filledDayAverage
import com.example.caloriecounting.ui.sportAverageOnDates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class ChartAverageTest {
    private val start = LocalDate.of(2026, 12, 16)

    @Test
    fun averageIgnoresEmptyDays() {
        val days = listOf(
            DayTotal(start, 1800),
            DayTotal(start.plusDays(1), 0),
            DayTotal(start.plusDays(2), 2200),
            DayTotal(start.plusDays(3), 0)
        )
        assertEquals(2000, filledDayAverage(days))
    }

    @Test
    fun averageIsMissingWhenEveryDayIsEmpty() {
        val days = listOf(
            DayTotal(start, 0),
            DayTotal(start.plusDays(1), 0)
        )
        assertNull(filledDayAverage(days))
    }

    @Test
    fun sportAverageCountsMissingDaysAsZero() {
        val dates = listOf(start, start.plusDays(1), start.plusDays(2))
        val sport = mapOf(start to 300, start.plusDays(2) to 100)
        assertEquals(133, sportAverageOnDates(dates, sport))
    }
}
