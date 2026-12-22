package com.example.caloriecounting.data

import java.time.LocalDate

const val EveningHour = 18
const val DefaultMorningMinute = 8 * 60
const val DefaultTimerMinutes = 30

data class DayMark(val label: String, val done: Boolean, val today: Boolean)

private val shortWeekdays = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")

fun LocalDate.shortWeekday(): String = shortWeekdays[dayOfWeek.value - 1]

fun dayTasks(entries: List<CalendarEntry>, day: Long): List<CalendarEntry> =
    entries.filter { it.day == day && it.block == TaskDay }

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
