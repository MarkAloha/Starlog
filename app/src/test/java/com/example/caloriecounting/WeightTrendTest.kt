package com.example.caloriecounting

import com.example.caloriecounting.ui.WeighIn
import com.example.caloriecounting.ui.averageMonthlyLossTenths
import com.example.caloriecounting.ui.monthWeightChanges
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

class WeightTrendTest {
    @Test
    fun monthsUseTheLastWeighingAgainstThePreviousMonth() {
        val changes = monthWeightChanges(
            listOf(
                weigh(LocalDate.of(2026, 9, 3), 840),
                weigh(LocalDate.of(2026, 11, 2), 820),
                weigh(LocalDate.of(2026, 11, 20), 812),
                weigh(LocalDate.of(2026, 12, 10), 796)
            )
        )
        assertEquals(
            listOf(
                YearMonth.of(2026, 11) to -28,
                YearMonth.of(2026, 12) to -16
            ),
            changes.map { it.month to it.deltaTenths }
        )
    }

    @Test
    fun averageLossUsesTheWholeSpan() {
        val points = listOf(
            weigh(LocalDate.of(2026, 9, 1), 840),
            weigh(LocalDate.of(2026, 12, 1), 796)
        )
        assertEquals(15, averageMonthlyLossTenths(points))
        assertNull(averageMonthlyLossTenths(listOf(weigh(LocalDate.of(2026, 12, 1), 796))))
    }

    private fun weigh(day: LocalDate, tenths: Int) = WeighIn(
        tenths = tenths,
        weighedAt = day.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    )
}
