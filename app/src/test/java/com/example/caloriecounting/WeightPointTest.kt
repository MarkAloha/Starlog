package com.example.caloriecounting

import com.example.caloriecounting.ui.chartX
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
    fun edgePointsSitInsideTheChart() {
        val first = chartX(day = 10, startDay = 10, endDay = 40, width = 200f, inset = 8f)
        val last = chartX(day = 40, startDay = 10, endDay = 40, width = 200f, inset = 8f)
        assertEquals(8f, first)
        assertEquals(192f, last)
        val index = nearestChartPoint(
            xs = floatArrayOf(first, last),
            ys = floatArrayOf(20f, 40f),
            tapX = first,
            tapY = 20f,
            maxDistance = 16f
        )
        assertEquals(0, index)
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
