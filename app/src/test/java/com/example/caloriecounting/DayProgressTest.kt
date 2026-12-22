package com.example.caloriecounting

import com.example.caloriecounting.data.CalendarEntry
import com.example.caloriecounting.data.TaskDay
import com.example.caloriecounting.data.TaskSleep
import com.example.caloriecounting.data.dayClosed
import com.example.caloriecounting.data.daysLabel
import com.example.caloriecounting.data.formatRemaining
import com.example.caloriecounting.data.streakCount
import com.example.caloriecounting.data.widgetPrompt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DayProgressTest {
    private val today = LocalDate.of(2026, 11, 23)

    @Test
    fun streakCountsClosedDayTasksAndSkipsSleep() {
        val entries = listOf(
            task(today.toEpochDay(), TaskDay, done = true),
            task(today.toEpochDay(), TaskSleep, done = false),
            task(today.minusDays(1).toEpochDay(), TaskDay, done = true),
            task(today.minusDays(2).toEpochDay(), TaskDay, done = false)
        )
        assertEquals(2, streakCount(entries, today))
    }

    @Test
    fun emptyDayDoesNotCount() {
        assertFalse(dayClosed(emptyList(), today.toEpochDay()))
        assertEquals(0, streakCount(emptyList(), today))
    }

    @Test
    fun openTodayStillKeepsYesterdaysStreak() {
        val entries = listOf(
            task(today.toEpochDay(), TaskDay, done = false),
            task(today.minusDays(1).toEpochDay(), TaskDay, done = true)
        )
        assertEquals(1, streakCount(entries, today))
    }

    @Test
    fun labelsAndTimer() {
        assertEquals("1 день", daysLabel(1))
        assertEquals("2 дня", daysLabel(2))
        assertEquals("5 дней", daysLabel(5))
        assertEquals("11 дней", daysLabel(11))
        assertEquals("21 день", daysLabel(21))
        assertEquals("01:30", formatRemaining(90_000))
        assertEquals("00:00", formatRemaining(0))
        assertEquals("1:00:00", formatRemaining(3_600_000))
    }

    @Test
    fun promptFollowsTheClock() {
        assertEquals("Начать день?", widgetPrompt(false, false, false, false, false))
        assertEquals("Задания на день", widgetPrompt(false, true, true, false, false))
        assertEquals("День закрыт", widgetPrompt(false, true, true, true, false))
        assertEquals("Настроить завтра?", widgetPrompt(true, true, true, true, false))
        assertEquals("Дела перед сном", widgetPrompt(true, true, true, false, true))
        assertTrue(dayClosed(listOf(task(3, TaskDay, true)), 3))
    }

    private fun task(day: Long, block: Int, done: Boolean) = CalendarEntry(
        day = day,
        text = "дело",
        color = 0,
        notify = false,
        block = block,
        done = done
    )
}
