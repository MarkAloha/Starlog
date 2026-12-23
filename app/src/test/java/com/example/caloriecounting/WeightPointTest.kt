package com.example.caloriecounting

import com.example.caloriecounting.ui.nearestChartPoint
import org.junit.Assert.assertEquals
import org.junit.Test

class WeightPointTest {
    @Test
    fun tapChoosesTheClosestWeighingPoint() {
        val index = nearestChartPoint(
            xs = floatArrayOf(10f, 40f, 80f),
            ys = floatArrayOf(10f, 12f, 50f),
            tapX = 38f,
            tapY = 14f,
            maxDistance = 16f
        )
        assertEquals(1, index)
    }

    @Test
    fun tapAwayFromPointsSelectsNothing() {
        val index = nearestChartPoint(
            xs = floatArrayOf(10f, 40f),
            ys = floatArrayOf(10f, 12f),
            tapX = 90f,
            tapY = 90f,
            maxDistance = 16f
        )
        assertEquals(-1, index)
    }
}
