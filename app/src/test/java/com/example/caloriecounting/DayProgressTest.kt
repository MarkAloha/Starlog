package com.example.caloriecounting

import com.example.caloriecounting.data.CalendarEntry
import com.example.caloriecounting.data.StageClose
import com.example.caloriecounting.data.TaskBacklog
import com.example.caloriecounting.data.TaskDay
import com.example.caloriecounting.data.TaskDeleted
import com.example.caloriecounting.data.TaskKept
import com.example.caloriecounting.data.TaskShift
import com.example.caloriecounting.data.TaskSleep
import com.example.caloriecounting.data.completedTasksOn
import com.example.caloriecounting.data.dayChartValue
import com.example.caloriecounting.data.dayClosed
import com.example.caloriecounting.data.daysLabel
import com.example.caloriecounting.data.formatRemaining
import com.example.caloriecounting.data.RitualItem
import com.example.caloriecounting.data.routineComplete
import com.example.caloriecounting.data.stageDay
import com.example.caloriecounting.ui.WorkoutKind
import com.example.caloriecounting.ui.routinePlans
import com.example.caloriecounting.data.streakCount
import com.example.caloriecounting.data.taskShift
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

    @Test
    fun checkedTaskStaysUntilTheStageEnds() {
        val task = task(today.toEpochDay(), TaskDay, done = true)
        assertEquals(TaskShift.Stay, taskShift(task, today.atTime(10, 0)))
        assertEquals(TaskShift.Archive, taskShift(task, today.atTime(18, 0)))
    }

    @Test
    fun openTaskMovesToSleepThenBacklogAtSeven() {
        val task = task(today.toEpochDay(), TaskDay, done = false)
        assertEquals(TaskShift.Stay, taskShift(task, today.atTime(17, 59)))
        assertEquals(TaskShift.Move(TaskSleep), taskShift(task, today.atTime(18, 0)))
        val sleep = task.copy(block = TaskSleep)
        assertEquals(TaskShift.Stay, taskShift(sleep, today.plusDays(1).atTime(6, 30)))
        assertEquals(TaskShift.Move(TaskBacklog), taskShift(sleep, today.plusDays(1).atTime(7, 0)))
    }

    @Test
    fun missedEveningStillLeavesTheFirstStageBeforeSeven() {
        val task = task(today.toEpochDay(), TaskDay, done = false)
        assertEquals(TaskShift.Move(TaskSleep), taskShift(task, today.plusDays(1).atTime(6, 0)))
    }

    @Test
    fun doneSleepTaskIsKeptAtSeven() {
        val task = task(today.toEpochDay(), TaskSleep, done = true)
        assertEquals(TaskShift.Archive, taskShift(task, today.plusDays(1).atTime(7, 0)))
    }

    @Test
    fun finishingStageMovesOpenTasksAndKeepsDoneOnes() {
        val close = StageClose(today.toEpochDay(), TaskDay, TaskSleep)
        val morning = today.atTime(10, 0)
        assertEquals(TaskShift.Move(TaskSleep), taskShift(task(today.toEpochDay(), TaskDay, false), morning, close))
        assertEquals(TaskShift.Archive, taskShift(task(today.toEpochDay(), TaskDay, true), morning, close))
        val end = StageClose(today.toEpochDay(), TaskSleep, TaskBacklog)
        assertEquals(TaskShift.Move(TaskBacklog), taskShift(task(today.toEpochDay(), TaskSleep, false), today.atTime(22, 0), end))
    }

    @Test
    fun backlogTomorrowAndDeletedStayPut() {
        val later = today.plusDays(2).atTime(12, 0)
        assertEquals(TaskShift.Stay, taskShift(task(today.toEpochDay(), TaskBacklog, false), later))
        assertEquals(TaskShift.Stay, taskShift(task(today.plusDays(1).toEpochDay(), TaskDay, false), today.atTime(19, 0)))
        assertEquals(TaskShift.Stay, taskShift(task(today.toEpochDay(), TaskDay, false).copy(state = TaskDeleted), later))
        assertEquals(TaskShift.Stay, taskShift(task(today.toEpochDay(), TaskDay, true).copy(state = TaskKept), later))
    }

    @Test
    fun routineCompletesOnlyWhenEveryPartIsChecked() {
        val items = listOf(RitualItem(1, "книга"), RitualItem(2, "прогулка"))
        val day = today.toEpochDay()
        assertFalse(routineComplete(items, day, setOf(1), day))
        assertTrue(routineComplete(items, day, setOf(1, 2), day))
        assertFalse(routineComplete(items, day - 1, setOf(1, 2), day))
        assertFalse(routineComplete(emptyList(), day, emptySet(), day))
    }

    @Test
    fun uncheckedRoutineLogsNothing() {
        val reading = RitualItem(1, "книга", workout = WorkoutKind.Reading.key, amount = 12)
        assertTrue(routinePlans(listOf(reading), checked = false, bodyKg = 80.0).isEmpty())
        val logged = routinePlans(listOf(reading), checked = true, bodyKg = 80.0)
        assertEquals(1, logged.size)
        assertTrue(logged.first().second.kcal > 0)
        assertEquals(12, logged.first().second.amount)
    }

    @Test
    fun stageDayLastsUntilSeven() {
        assertEquals(today, stageDay(today.atTime(18, 0)))
        assertEquals(today, stageDay(today.plusDays(1).atTime(0, 30)))
        assertEquals(today, stageDay(today.plusDays(1).atTime(6, 59)))
        assertEquals(today.plusDays(1), stageDay(today.plusDays(1).atTime(7, 0)))
        val booked = task(today.plusDays(1).toEpochDay(), TaskSleep, done = false)
        assertEquals(TaskShift.Stay, taskShift(booked, today.plusDays(1).atTime(0, 30)))
    }

    @Test
    fun carriedOpenTaskKeepsTheDayOpen() {
        val entries = listOf(
            task(today.toEpochDay(), TaskDay, true).copy(state = TaskKept),
            task(today.toEpochDay(), TaskSleep, false).copy(origin = TaskDay)
        )
        assertFalse(dayClosed(entries, today.toEpochDay()))
    }

    @Test
    fun completedTasksCountDoneAndKeptOnThatDay() {
        val day = today.toEpochDay()
        val entries = listOf(
            task(day, TaskDay, true),
            task(day, TaskSleep, true).copy(state = TaskKept),
            task(day, TaskDay, false),
            task(day, TaskDay, true).copy(state = TaskDeleted),
            task(today.minusDays(1).toEpochDay(), TaskDay, true)
        )
        assertEquals(2, completedTasksOn(entries, day))
    }

    @Test
    fun dayChartCountsRoutineAsOneTask() {
        assertEquals(0, dayChartValue(0, false))
        assertEquals(1, dayChartValue(0, true))
        assertEquals(3, dayChartValue(2, true))
        assertEquals(2, dayChartValue(2, false))
    }

    @Test
    fun deletedTaskDoesNotKeepTheDayOpen() {
        val entries = listOf(
            task(today.toEpochDay(), TaskDay, true),
            task(today.toEpochDay(), TaskDay, false).copy(state = TaskDeleted)
        )
        assertTrue(dayClosed(entries, today.toEpochDay()))
    }

    private fun task(day: Long, block: Int, done: Boolean) = CalendarEntry(
        day = day,
        text = "дело",
        color = 0,
        notify = false,
        block = block,
        origin = block,
        done = done
    )
}
