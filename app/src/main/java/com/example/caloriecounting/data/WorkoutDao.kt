package com.example.caloriecounting.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.caloriecounting.ui.Workout
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {
    @Query("SELECT * FROM workouts ORDER BY doneAt ASC")
    fun observeAll(): Flow<List<Workout>>

    @Query("SELECT * FROM workouts ORDER BY doneAt ASC")
    suspend fun all(): List<Workout>

    @Insert
    suspend fun insert(workout: Workout): Long

    @Insert
    suspend fun insertAll(workouts: List<Workout>)

    @Query("DELETE FROM workouts WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE workouts SET minutes = :minutes, kcal = :kcal, amount = :amount, sets = :sets, details = :details WHERE id = :id")
    suspend fun update(id: Long, minutes: Int, kcal: Int, amount: Int, sets: Int, details: String)

    @Query("DELETE FROM workouts")
    suspend fun deleteAll()
}
