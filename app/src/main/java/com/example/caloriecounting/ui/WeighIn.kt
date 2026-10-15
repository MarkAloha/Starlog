package com.example.caloriecounting.ui

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.roundToInt

@Entity(tableName = "weigh_ins")
data class WeighIn(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tenths: Int,
    val weighedAt: Long
)

fun WeighIn.weighedOn(): LocalDate =
    Instant.ofEpochMilli(weighedAt).atZone(ZoneId.systemDefault()).toLocalDate()

fun formatKg(tenths: Int): String {
    val whole = tenths / 10
    val frac = abs(tenths % 10)
    return if (frac == 0) "$whole" else "$whole,$frac"
}

fun parseKg(text: String): Int? {
    val value = text.trim().replace(',', '.').toDoubleOrNull() ?: return null
    if (value < 30.0 || value > 300.0) return null
    return (value * 10.0).roundToInt()
}
