package com.example.caloriecounting

import com.example.caloriecounting.ui.TaskSport
import com.example.caloriecounting.ui.taskSportReady
import com.example.caloriecounting.ui.taskWorkout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskSportTest {
    @Test
    fun blankActivityNeedsNoNumbers() {
        assertTrue(taskSportReady(TaskSport(), emptyList(), 80.0))
        assertNull(taskWorkout(TaskSport(), emptyList(), 80.0))
    }

    @Test
    fun ellipticalNeedsMinutesAndCalories() {
        assertFalse(taskSportReady(TaskSport(activity = "elliptical", minutes = 30), emptyList(), 80.0))
        val built = taskWorkout(TaskSport(activity = "elliptical", minutes = 30, kcal = 240), emptyList(), 80.0)
        assertEquals(30, built?.minutes)
        assertEquals(240, built?.kcal)
        assertEquals("elliptical", built?.kind)
    }

    @Test
    fun walkUsesMinutes() {
        val built = taskWorkout(TaskSport(activity = "walk", minutes = 40), emptyList(), 80.0)
        assertEquals(40, built?.minutes)
        assertTrue((built?.kcal ?: 0) > 0)
    }
}
