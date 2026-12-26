package com.example.caloriecounting

import com.example.caloriecounting.ui.chartSlotIndex
import org.junit.Assert.assertEquals
import org.junit.Test

class ChartSlotIndexTest {
    @Test
    fun tapMapsToBarAndLeftGap() {
        val width = 100f
        val count = 4
        val gap = 4f
        val bar = (width - gap * (count - 1)) / count
        val stride = bar + gap

        assertEquals(0, chartSlotIndex(0f, width, count, gap))
        assertEquals(0, chartSlotIndex(bar - 0.1f, width, count, gap))
        assertEquals(0, chartSlotIndex(bar + gap / 2f, width, count, gap))
        assertEquals(1, chartSlotIndex(stride, width, count, gap))
        assertEquals(3, chartSlotIndex(width, width, count, gap))
        assertEquals(0, chartSlotIndex(-8f, width, count, gap))
        assertEquals(0, chartSlotIndex(10f, width, 1, gap))
    }
}
