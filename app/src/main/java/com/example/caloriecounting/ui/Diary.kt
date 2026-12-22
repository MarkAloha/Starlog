package com.example.caloriecounting.ui

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

const val DefaultDailyGoal = 2000
const val ChartDays = 14

@Entity(tableName = "entries")
data class FoodEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val kcal: Int,
    val eatenAt: Long,
    @ColumnInfo(defaultValue = "0") val grams: Int = 0,
    @ColumnInfo(defaultValue = "0") val kcalPer100g: Int = 0
)

data class DayTotal(
    val date: LocalDate,
    val kcal: Int
)

fun FoodEntry.eatenOn(): LocalDate =
    Instant.ofEpochMilli(eatenAt).atZone(ZoneId.systemDefault()).toLocalDate()

fun FoodEntry.clock(): String =
    Instant.ofEpochMilli(eatenAt).atZone(ZoneId.systemDefault()).toLocalTime().format(clockFormat)

fun dayTotals(entries: List<FoodEntry>, end: LocalDate, days: Int = ChartDays): List<DayTotal> {
    val start = end.minusDays((days - 1).toLong())
    return (0 until days).map { offset ->
        val date = start.plusDays(offset.toLong())
        DayTotal(date, entries.filter { it.eatenOn() == date }.sumOf { it.kcal })
    }
}

fun formatKcal(value: Int): String =
    "%,d".format(Locale("ru"), value).replace('\u00A0', ' ')

fun LocalDate.weekdayLabel(today: LocalDate = LocalDate.now()): String {
    if (this == today) return "Сегодня"
    return format(weekdayFormat).replaceFirstChar { it.titlecase(Locale("ru")) }
}

fun LocalDate.monthDayLabel(): String = format(monthDayFormat)

fun LocalDate.fullDateLabel(): String = format(fullDateFormat)

private val weekdayFormat = DateTimeFormatter.ofPattern("EEEE", Locale("ru"))
private val monthDayFormat = DateTimeFormatter.ofPattern("d MMMM", Locale("ru"))
private val fullDateFormat = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale("ru"))
private val clockFormat = DateTimeFormatter.ofPattern("HH:mm")

private data class Meal(val hour: Int, val minute: Int, val name: String, val kcal: Int)

fun sampleEntries(today: LocalDate = LocalDate.now()): List<FoodEntry> {
    val history = listOf(
        listOf(Meal(8, 15, "Овсянка", 310), Meal(13, 10, "Борщ", 420), Meal(19, 0, "Рыба с рисом", 690)),
        listOf(Meal(8, 40, "Омлет", 280), Meal(13, 20, "Гречка с котлетой", 540), Meal(19, 30, "Паста", 980)),
        listOf(Meal(9, 0, "Творог", 350), Meal(14, 0, "Плов", 610), Meal(20, 10, "Пицца", 1140)),
        listOf(Meal(8, 5, "Йогурт", 260), Meal(12, 40, "Суп куриный", 480), Meal(18, 50, "Курица с овощами", 860)),
        listOf(Meal(8, 20, "Сырники", 400), Meal(13, 30, "Бургер", 720), Meal(20, 40, "Ужин в гостях", 1280)),
        listOf(Meal(8, 50, "Каша", 300), Meal(13, 0, "Рис с индейкой", 560), Meal(19, 15, "Запеканка", 1040)),
        listOf(Meal(9, 10, "Банан и кофе", 290), Meal(14, 20, "Салат с курицей", 510), Meal(19, 40, "Картошка с рыбой", 950)),
        listOf(Meal(8, 0, "Омлет с сыром", 340), Meal(13, 15, "Гречка", 600), Meal(19, 5, "Стейк", 1060)),
        listOf(Meal(8, 30, "Творог", 250), Meal(12, 50, "Суп", 430), Meal(18, 30, "Овощи с курицей", 820)),
        listOf(Meal(8, 45, "Блины", 380), Meal(14, 10, "Лагман", 670), Meal(20, 20, "Ролл с лососем", 1150)),
        listOf(Meal(9, 5, "Овсянка", 320), Meal(13, 40, "Макароны", 540), Meal(19, 25, "Курица", 990)),
        listOf(Meal(8, 25, "Яичница", 360), Meal(13, 5, "Плов", 620), Meal(19, 50, "Пирог и чай", 1070)),
        listOf(Meal(8, 35, "Йогурт", 270), Meal(12, 30, "Борщ", 490), Meal(18, 40, "Рыба", 890)),
        listOf(Meal(8, 30, "Овсянка на молоке", 320), Meal(13, 10, "Курица с гречкой", 640), Meal(16, 40, "Яблоко", 80))
    )

    var id = 1L
    return history.flatMapIndexed { index, meals ->
        val day = today.minusDays((history.lastIndex - index).toLong())
        meals.map { meal ->
            FoodEntry(
                id = id++,
                name = meal.name,
                kcal = meal.kcal,
                eatenAt = day.atTime(meal.hour, meal.minute)
                    .atZone(ZoneId.systemDefault())
                    .toInstant()
                    .toEpochMilli()
            )
        }
    }
}
