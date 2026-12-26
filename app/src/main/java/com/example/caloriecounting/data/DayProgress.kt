package com.example.caloriecounting.data

import java.time.LocalDate
import java.time.LocalDateTime

const val EveningHour = 18
const val DefaultMorningMinute = 8 * 60
const val DefaultTimerMinutes = 30

data class DayMark(val label: String, val done: Boolean, val today: Boolean)

private val shortWeekdays = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")

fun LocalDate.shortWeekday(): String = shortWeekdays[dayOfWeek.value - 1]

fun dayTasks(entries: List<CalendarEntry>, day: Long): List<CalendarEntry> =
    entries.filter { it.day == day && it.origin == TaskDay && it.state != TaskDeleted }

fun taskFinished(task: CalendarEntry): Boolean =
    task.state != TaskDeleted && (task.done || task.state == TaskKept)

fun taskDoneDay(task: CalendarEntry): Long {
    if (task.doneAt > 0L) {
        return java.time.Instant.ofEpochMilli(task.doneAt)
            .atZone(java.time.ZoneId.systemDefault())
            .toLocalDate()
            .toEpochDay()
    }
    return task.day
}

fun completedTasksOn(entries: List<CalendarEntry>, day: Long): Int =
    entries.count { taskFinished(it) && taskDoneDay(it) == day }

fun completedTasksList(entries: List<CalendarEntry>, day: Long): List<CalendarEntry> =
    entries.filter { taskFinished(it) && taskDoneDay(it) == day }

fun dayChartValue(taskCount: Int, routineDone: Boolean): Int =
    taskCount + if (routineDone) 1 else 0

fun stageWasGreen(tasks: List<CalendarEntry>): Boolean =
    tasks.isNotEmpty() && tasks.all { it.done }

fun routineChecks(checkDay: Long, checkedIds: Set<Long>, day: Long): Set<Long> =
    if (checkDay == day) checkedIds else emptySet()

fun routineComplete(
    items: List<RitualItem>,
    checkDay: Long,
    checkedIds: Set<Long>,
    day: Long
): Boolean {
    val live = items.filter { it.text.isNotBlank() }
    if (live.isEmpty()) return false
    val checked = routineChecks(checkDay, checkedIds, day)
    return live.all { it.id in checked }
}

fun earnsRedStar(
    firstHad: Boolean,
    firstGreen: Boolean,
    secondHad: Boolean,
    secondGreen: Boolean,
    routine: Boolean,
    anyDone: Boolean
): Boolean {
    if (firstHad && !firstGreen) return false
    if (secondHad && !secondGreen) return false
    if (firstGreen && secondGreen) return true
    return routine && anyDone
}

fun dayClosed(entries: List<CalendarEntry>, day: Long): Boolean {
    val tasks = dayTasks(entries, day)
    return tasks.isNotEmpty() && tasks.all { it.done }
}

fun streakCount(entries: List<CalendarEntry>, today: LocalDate): Int {
    var cursor = if (dayClosed(entries, today.toEpochDay())) today else today.minusDays(1)
    if (!dayClosed(entries, cursor.toEpochDay())) return 0
    var count = 0
    while (dayClosed(entries, cursor.toEpochDay()) && count < 5000) {
        count++
        cursor = cursor.minusDays(1)
    }
    return count
}

fun recentMarks(entries: List<CalendarEntry>, today: LocalDate, count: Int = 5): List<DayMark> =
    (count - 1 downTo 0).map { ago ->
        val date = today.minusDays(ago.toLong())
        DayMark(date.shortWeekday(), dayClosed(entries, date.toEpochDay()), date == today)
    }

fun daysLabel(count: Int): String {
    val tail = count % 100
    val last = count % 10
    val word = when {
        tail in 11..14 -> "дней"
        last == 1 -> "день"
        last in 2..4 -> "дня"
        else -> "дней"
    }
    return "$count $word"
}

fun widgetPrompt(
    evening: Boolean,
    started: Boolean,
    ritualDone: Boolean,
    todayClosed: Boolean,
    tomorrowReady: Boolean
): String = when {
    evening && !tomorrowReady -> "Настроить завтра?"
    evening -> "Дела перед сном"
    !started || !ritualDone -> "Начать день?"
    todayClosed -> "День закрыт"
    else -> "Задания на день"
}

data class StageClose(val day: Long, val block: Int, val next: Int)

sealed class TaskShift {
    data object Stay : TaskShift()
    data object Archive : TaskShift()
    data class Move(val block: Int) : TaskShift()
}

fun stageDay(now: LocalDateTime): LocalDate =
    if (now.hour >= 7) now.toLocalDate() else now.toLocalDate().minusDays(1)

fun taskShift(task: CalendarEntry, now: LocalDateTime, close: StageClose? = null): TaskShift {
    if (task.state != TaskLive) return TaskShift.Stay
    if (close != null && task.day == close.day && task.block == close.block) {
        return if (task.done) TaskShift.Archive else TaskShift.Move(close.next)
    }
    if (task.block == TaskBacklog) return TaskShift.Stay
    val cycle = stageDay(now)
    val cycleEpoch = cycle.toEpochDay()
    if (task.day < cycleEpoch) {
        return if (task.done) TaskShift.Archive else TaskShift.Move(TaskBacklog)
    }
    val evening = cycle.atTime(EveningHour, 0)
    if (task.day == cycleEpoch && task.block == TaskDay && !now.isBefore(evening)) {
        return if (task.done) TaskShift.Archive else TaskShift.Move(TaskSleep)
    }
    return TaskShift.Stay
}

fun formatMinute(minute: Int): String {
    val value = minute.coerceIn(0, 1439)
    return "%02d:%02d".format(value / 60, value % 60)
}

fun formatRemaining(millis: Long): String {
    val total = millis.coerceAtLeast(0L) / 1000L
    val hours = total / 3600
    val minutes = (total % 3600) / 60
    val seconds = total % 60
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, seconds)
    else "%02d:%02d".format(minutes, seconds)
}
