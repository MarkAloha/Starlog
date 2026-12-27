package com.example.caloriecounting

import com.example.caloriecounting.ui.ChartTopic
import com.example.caloriecounting.ui.chartTopicAfterSwipe
import org.junit.Assert.assertEquals
import org.junit.Test

class ChartTopicSwipeTest {
    @Test
    fun swipeLeftOpensCategoryOnTheRight() {
        assertEquals(ChartTopic.Sport, chartTopicAfterSwipe(ChartTopic.Food, -80f, 56f))
        assertEquals(ChartTopic.Weight, chartTopicAfterSwipe(ChartTopic.Sport, -80f, 56f))
        assertEquals(ChartTopic.Day, chartTopicAfterSwipe(ChartTopic.Weight, -80f, 56f))
        assertEquals(ChartTopic.Day, chartTopicAfterSwipe(ChartTopic.Day, -80f, 56f))
    }

    @Test
    fun swipeRightOpensCategoryOnTheLeft() {
        assertEquals(ChartTopic.Weight, chartTopicAfterSwipe(ChartTopic.Day, 80f, 56f))
        assertEquals(ChartTopic.Sport, chartTopicAfterSwipe(ChartTopic.Weight, 80f, 56f))
        assertEquals(ChartTopic.Food, chartTopicAfterSwipe(ChartTopic.Sport, 80f, 56f))
        assertEquals(ChartTopic.Food, chartTopicAfterSwipe(ChartTopic.Food, 80f, 56f))
    }

    @Test
    fun shortSwipeKeepsCategory() {
        assertEquals(ChartTopic.Food, chartTopicAfterSwipe(ChartTopic.Food, -20f, 56f))
        assertEquals(ChartTopic.Sport, chartTopicAfterSwipe(ChartTopic.Sport, 20f, 56f))
    }
}
