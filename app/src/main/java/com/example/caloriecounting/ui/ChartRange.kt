package com.example.caloriecounting.ui

import androidx.compose.ui.graphics.Color
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

sealed interface ChartRange {
    data object Last7 : ChartRange
    data object Last30 : ChartRange
    data object LastQuarter : ChartRange
    data object LastHalfYear : ChartRange
    data object LastYear : ChartRange
    data object AllTime : ChartRange
    data class Months(val months: Set<YearMonth>) : ChartRange
}

fun ChartRange.label(): String = when (this) {
    ChartRange.Last7 -> "7 дней"
    ChartRange.Last30 -> "30 дней"
    ChartRange.LastQuarter -> "Квартал"
    ChartRange.LastHalfYear -> "Полгода"
    ChartRange.LastYear -> "Год"
    ChartRange.AllTime -> "Всё время"
    is ChartRange.Months -> when (months.size) {
        0 -> "Период"
        1 -> months.first().standaloneName()
        else -> months.sorted().joinToString(", ") { month ->
            month.standaloneName().replaceFirstChar { it.lowercase(locale) }
        }.replaceFirstChar { it.titlecase(locale) }
    }
}

fun rangeDates(range: ChartRange, today: LocalDate, earliest: LocalDate = today): List<LocalDate> {
    val end = today.minusDays(1)
    return when (range) {
        ChartRange.Last7 -> datesEnding(end, 7)
        ChartRange.Last30 -> datesEnding(end, 30)
        ChartRange.LastQuarter -> datesEnding(end, 90)
        ChartRange.LastHalfYear -> datesBetween(end.minusMonths(6), end)
        ChartRange.LastYear -> datesEnding(end, 365)
        ChartRange.AllTime -> if (earliest.isBefore(today)) datesBetween(earliest, end) else emptyList()
        is ChartRange.Months -> range.months.sorted()
            .flatMap { it.dates() }
            .filter { it.isBefore(today) }
    }
}

fun shownDates(range: ChartRange, today: LocalDate, earliest: LocalDate = today): List<LocalDate> {
    val counted = rangeDates(range, today, earliest)
    val showToday = when (range) {
        is ChartRange.Months -> YearMonth.from(today) in range.months
        else -> true
    }
    if (!showToday || counted.lastOrNull() == today) return counted
    return counted + today
}

fun chartDays(range: ChartRange, today: LocalDate, entries: List<FoodEntry>): List<DayTotal> {
    val totals = entries.groupBy { it.eatenOn() }.mapValues { (_, day) -> day.sumOf { it.kcal } }
    val earliest = entries.minOfOrNull { it.eatenOn() } ?: today
    return shownDates(range, today, earliest).map { date -> DayTotal(date, totals[date] ?: 0) }
}

fun filledDayAverage(days: List<DayTotal>): Int? {
    val filled = days.map { it.kcal }.filter { it > 0 }
    if (filled.isEmpty()) return null
    return filled.average().roundToInt()
}

fun sportAverageOnDates(dates: List<LocalDate>, sportByDate: Map<LocalDate, Int>): Int? {
    if (dates.isEmpty()) return null
    return dates.map { sportByDate[it] ?: 0 }.average().roundToInt()
}

data class SportSlice(
    val kind: WorkoutKind,
    val kcal: Int,
    val seconds: Int,
    val title: String = kind.title,
    val color: Color = kind.color,
    val amount: Int = 0,
    val sets: Int = 0,
    val custom: Boolean = false,
    val customDetail: String = ""
)

fun SportSlice.measure(): String {
    if (custom) return customDetail
    return when (kind) {
        WorkoutKind.Reading -> if (amount > 0) "$amount стр." else ""
        WorkoutKind.Pushups, WorkoutKind.Pullups -> if (amount > 0) "$amount раз" else ""
        WorkoutKind.Dumbbell -> when {
            sets > 0 && amount > 0 -> "$sets подх. · $amount повт."
            sets > 0 -> "$sets подх."
            amount > 0 -> "$amount повт."
            else -> ""
        }
        else -> ""
    }
}

fun sportSliceLine(slice: SportSlice): String {
    val measure = slice.measure()
    val tail = if (measure.isBlank()) {
        formatDuration(slice.seconds)
    } else {
        "$measure · ${formatDuration(slice.seconds)}"
    }
    return "${slice.title} ${formatKcal(slice.kcal)} ккал · $tail"
}

data class SportDay(val date: LocalDate, val slices: List<SportSlice>) {
    val kcal: Int get() = slices.sumOf { it.kcal }
    val seconds: Int get() = slices.sumOf { it.seconds }
}

fun sportDays(range: ChartRange, today: LocalDate, workouts: List<Workout>): List<SportDay> {
    val byDate = workouts.groupBy { it.doneOn() }
    val earliest = workouts.minOfOrNull { it.doneOn() } ?: today
    return shownDates(range, today, earliest).map { date ->
        val slices = byDate[date].orEmpty()
            .groupBy { if (it.isCustom()) it.displayTitle() else it.kind }
            .map { (_, items) ->
                val sample = items.first()
                val custom = sample.isCustom()
                val kind = if (custom) WorkoutKind.Elliptical else sample.kindOf()
                SportSlice(
                    kind = kind,
                    kcal = items.sumOf { it.kcal },
                    seconds = items.sumOf { it.spentSeconds() },
                    title = sample.displayTitle(),
                    color = sample.displayColor(),
                    amount = if (kind == WorkoutKind.Dumbbell && !custom) {
                        items.sumOf { it.sets.coerceAtLeast(0) * it.amount.coerceAtLeast(0) }
                    } else {
                        items.sumOf { it.amount.coerceAtLeast(0) }
                    },
                    sets = items.sumOf { it.sets.coerceAtLeast(0) },
                    custom = custom,
                    customDetail = if (custom) {
                        items.map { it.detail() }.filter { it.isNotBlank() }.distinct().joinToString(" · ")
                    } else {
                        ""
                    }
                )
            }
            .sortedBy { it.title }
        SportDay(date, slices)
    }
}

data class GoalMark(val day: Long, val kcal: Int)

data class StarRules(
    val ellipticalMinutes: Int = 30,
    val pages: Int = 30,
    val pushups: Int = 30
)

fun limitOn(day: LocalDate, marks: List<GoalMark>, fallback: Int): Int {
    val epoch = day.toEpochDay()
    return marks.filter { it.day <= epoch }.maxByOrNull { it.day }?.kcal ?: fallback
}

fun earnedStar(
    date: LocalDate,
    entries: List<FoodEntry>,
    workouts: List<Workout>,
    limit: Int,
    rules: StarRules = StarRules()
): Boolean {
    val food = entries.sumOf { entry -> if (entry.eatenOn() == date) entry.kcal else 0 }
    if (food > limit) return false
    var minutes = 0
    var pages = 0
    var pushups = 0
    workouts.forEach { workout ->
        if (workout.doneOn() != date || workout.isCustom()) return@forEach
        when (workout.kindOf()) {
            WorkoutKind.Elliptical, WorkoutKind.Walk -> minutes += workout.minutes.coerceAtLeast(0)
            WorkoutKind.Reading -> pages += workout.amount.coerceAtLeast(0)
            WorkoutKind.Pushups -> pushups += workout.amount.coerceAtLeast(0)
            else -> Unit
        }
    }
    return minutes >= rules.ellipticalMinutes && pages >= rules.pages && pushups >= rules.pushups
}

private class DayScore(
    var minutes: Int = 0,
    var pages: Int = 0,
    var pushups: Int = 0
)

fun starDates(
    entries: List<FoodEntry>,
    workouts: List<Workout>,
    history: List<GoalMark>,
    rules: StarRules,
    goal: Int
): Set<LocalDate> {
    val food = HashMap<LocalDate, Int>(entries.size)
    for (entry in entries) {
        val day = entry.eatenOn()
        food[day] = (food[day] ?: 0) + entry.kcal
    }
    val score = HashMap<LocalDate, DayScore>()
    for (workout in workouts) {
        if (workout.isCustom()) continue
        val bucket = score.getOrPut(workout.doneOn()) { DayScore() }
        when (workout.kindOf()) {
            WorkoutKind.Elliptical, WorkoutKind.Walk -> bucket.minutes += workout.minutes.coerceAtLeast(0)
            WorkoutKind.Reading -> bucket.pages += workout.amount.coerceAtLeast(0)
            WorkoutKind.Pushups -> bucket.pushups += workout.amount.coerceAtLeast(0)
            else -> Unit
        }
    }
    if (score.isEmpty()) return emptySet()
    val marks = history.withIndex().sortedWith(compareBy({ it.value.day }, { it.index }))
    var cursor = 0
    var limit = goal
    val stars = HashSet<LocalDate>()
    for (date in score.keys.sorted()) {
        val epoch = date.toEpochDay()
        while (cursor < marks.size && marks[cursor].value.day <= epoch) {
            if (cursor == 0 || marks[cursor - 1].value.day != marks[cursor].value.day) {
                limit = marks[cursor].value.kcal
            }
            cursor++
        }
        val bucket = score.getValue(date)
        if ((food[date] ?: 0) <= limit &&
            bucket.minutes >= rules.ellipticalMinutes &&
            bucket.pages >= rules.pages &&
            bucket.pushups >= rules.pushups
        ) {
            stars.add(date)
        }
    }
    return stars
}

fun chartSpan(days: List<DayTotal>): String {
    val start = days.firstOrNull()?.date ?: return ""
    val end = days.last().date
    if (start == end) return start.monthDayLabel()
    if (start.month == end.month && start.year == end.year) {
        val month = end.monthDayLabel().substringAfter(' ')
        return "${start.dayOfMonth}–${end.dayOfMonth} $month"
    }
    return "${start.monthDayLabel()} — ${end.monthDayLabel()}"
}

fun availableMonths(
    entries: List<FoodEntry>,
    today: LocalDate,
    extraDates: List<LocalDate> = emptyList()
): List<YearMonth> {
    val latest = YearMonth.from(today)
    val dates = entries.map { it.eatenOn() } + extraDates
    val earliest = dates.minOfOrNull { YearMonth.from(it) } ?: latest
    return generateSequence(earliest) { it.plusMonths(1) }
        .takeWhile { !it.isAfter(latest) }
        .toList()
}

fun YearMonth.standaloneName(): String =
    atDay(1).format(monthName).replaceFirstChar { it.titlecase(locale) }

private fun datesBetween(start: LocalDate, end: LocalDate): List<LocalDate> =
    generateSequence(start) { it.plusDays(1) }.takeWhile { !it.isAfter(end) }.toList()

private fun datesEnding(end: LocalDate, count: Int): List<LocalDate> =
    (count - 1 downTo 0).map { end.minusDays(it.toLong()) }

private fun YearMonth.dates(): List<LocalDate> {
    val start = atDay(1)
    return (0 until lengthOfMonth()).map { start.plusDays(it.toLong()) }
}

private val locale: Locale = Locale.forLanguageTag("ru")
private val monthName: DateTimeFormatter = DateTimeFormatter.ofPattern("LLLL", locale)
