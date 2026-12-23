package com.example.caloriecounting

import com.example.caloriecounting.ui.ChartRange
import com.example.caloriecounting.ui.Workout
import com.example.caloriecounting.ui.sportDays
import com.example.caloriecounting.ui.sportSliceLine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class SportChartCountTest {
    @Test
    fun sportChartKeepsPagesAndReps() {
        val day = LocalDate.of(2026, 12, 22)
        val slices = sportDays(
            ChartRange.AllTime,
            day.plusDays(1),
            listOf(
                workout("reading", day, amount = 30),
                workout("reading", day, amount = 12),
                workout("pushups", day, amount = 40),
                workout("dumbbell", day, amount = 10, sets = 3)
            )
        ).first { it.date == day }.slices

        val reading = slices.first { it.title == "Чтение" }
        val pushups = slices.first { it.title == "Отжимания" }
        val dumbbell = slices.first { it.title == "Гантеля" }
        assertEquals(42, reading.amount)
        assertEquals(40, pushups.amount)
        assertEquals(3, dumbbell.sets)
        assertEquals(30, dumbbell.amount)
        assertTrue(sportSliceLine(reading).contains("42 стр."))
        assertTrue(sportSliceLine(pushups).contains("40 раз"))
        assertTrue(sportSliceLine(dumbbell).contains("3 подх. · 30 повт."))
    }

    private fun workout(kind: String, day: LocalDate, amount: Int, sets: Int = 0): Workout {
        val at = day.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        return Workout(kind = kind, minutes = 0, kcal = 10, amount = amount, sets = sets, doneAt = at)
    }
}
