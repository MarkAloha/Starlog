package com.example.caloriecounting

import com.example.caloriecounting.data.WorkoutType
import com.example.caloriecounting.ui.taskActivities
import com.example.caloriecounting.ui.taskActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TaskActivityTest {
    @Test
    fun blankKeyHasNoActivity() {
        assertNull(taskActivity("", emptyList()))
    }

    @Test
    fun builtInAndCustomActivitiesKeepTheirTitles() {
        val types = listOf(WorkoutType(id = 4, name = "Йога", fields = "[]"))
        val choices = taskActivities(types)
        assertEquals("Прогулка", taskActivity("walk", types)?.title)
        assertEquals("Йога", taskActivity("custom:4", types)?.title)
        assertEquals(choices.size, 7)
        assertNull(taskActivity("custom:9", types))
    }
}
