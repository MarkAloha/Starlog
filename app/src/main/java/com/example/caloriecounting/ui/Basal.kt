package com.example.caloriecounting.ui

import kotlin.math.roundToInt

fun basalKcal(weightKg: Double, male: Boolean, heightCm: Int, ageYears: Int): Int? {
    if (weightKg < 30.0 || heightCm !in 120..230 || ageYears !in 10..100) return null
    val base = 10.0 * weightKg + 6.25 * heightCm - 5.0 * ageYears
    val value = if (male) base + 5.0 else base - 161.0
    return value.roundToInt().coerceIn(800, 4_000)
}
