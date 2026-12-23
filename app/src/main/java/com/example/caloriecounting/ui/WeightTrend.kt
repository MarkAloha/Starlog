package com.example.caloriecounting.ui

import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

internal data class MonthWeightChange(
    val month: YearMonth,
    val deltaTenths: Int
)

internal fun monthWeightChanges(points: List<WeighIn>): List<MonthWeightChange> {
    val sorted = points.sortedBy { it.weighedAt }
    if (sorted.size < 2) return emptyList()
    return sorted
        .map { YearMonth.from(it.weighedOn()) }
        .distinct()
        .mapNotNull { month ->
            val inMonth = sorted.filter { YearMonth.from(it.weighedOn()) == month }
            val before = sorted.lastOrNull { YearMonth.from(it.weighedOn()).isBefore(month) }
            if (before == null && inMonth.size < 2) return@mapNotNull null
            val start = before?.tenths ?: inMonth.first().tenths
            MonthWeightChange(month, inMonth.last().tenths - start)
        }
}

internal fun averageMonthlyLossTenths(points: List<WeighIn>): Int? {
    val sorted = points.sortedBy { it.weighedAt }
    if (sorted.size < 2) return null
    val days = ChronoUnit.DAYS.between(sorted.first().weighedOn(), sorted.last().weighedOn())
    if (days <= 0) return null
    val lost = sorted.first().tenths - sorted.last().tenths
    return (lost / (days / 30.4375)).roundToInt()
}
