package com.example.caloriecounting

import com.example.caloriecounting.ui.TabOrder
import org.junit.Assert.assertEquals
import org.junit.Test

class TabOrderTest {
    @Test
    fun brokenSaveFallsBackToDefaultOrder() {
        assertEquals(TabOrder.Default, TabOrder.decode(null))
        assertEquals(TabOrder.Default, TabOrder.decode("Day,Food"))
        assertEquals(TabOrder.Default, TabOrder.decode("Day,Food,Diary,Workout,Chart,Day"))
    }

    @Test
    fun savedOrderRoundTripsAndMovesOneTab() {
        val saved = TabOrder.encode(listOf("Chart", "Day", "Food", "Diary", "Workout"))
        assertEquals(listOf("Chart", "Day", "Food", "Diary", "Workout"), TabOrder.decode(saved))
        assertEquals(
            listOf("Day", "Chart", "Food", "Diary", "Workout"),
            TabOrder.move(TabOrder.decode(saved), 0, 1)
        )
    }
}
