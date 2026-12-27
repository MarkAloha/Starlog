package com.example.caloriecounting

import com.example.caloriecounting.ui.ChartTopic
import com.example.caloriecounting.ui.chartTopicAt
import org.junit.Assert.assertEquals
import org.junit.Test

class ChartTopicSwipeTest {
    @Test
    fun pagesFollowTopicOrder() {
        assertEquals(ChartTopic.Food, chartTopicAt(0))
        assertEquals(ChartTopic.Sport, chartTopicAt(1))
        assertEquals(ChartTopic.Weight, chartTopicAt(2))
        assertEquals(ChartTopic.Day, chartTopicAt(3))
    }

    @Test
    fun pageOutsideRangeStaysOnEdge() {
        assertEquals(ChartTopic.Food, chartTopicAt(-1))
        assertEquals(ChartTopic.Day, chartTopicAt(4))
    }
}
