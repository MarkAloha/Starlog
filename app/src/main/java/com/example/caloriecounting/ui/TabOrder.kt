package com.example.caloriecounting.ui

internal object TabOrder {
    val Default = listOf("Day", "Food", "Diary", "Workout", "Chart")

    fun decode(saved: String?): List<String> {
        val names = saved.orEmpty().split(',').map { it.trim() }.filter { it in Default }
        if (names.size != Default.size || names.toSet() != Default.toSet()) return Default
        return names
    }

    fun encode(order: List<String>): String = order.joinToString(",")

    fun move(order: List<String>, from: Int, to: Int): List<String> {
        if (from == to || from !in order.indices || to !in order.indices) return order
        val next = order.toMutableList()
        val item = next.removeAt(from)
        next.add(to, item)
        return next
    }
}
