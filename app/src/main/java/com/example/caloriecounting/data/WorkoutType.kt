package com.example.caloriecounting.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray

@Entity(tableName = "workout_types")
data class WorkoutType(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val fields: String
)

fun WorkoutType.inputLabels(): List<String> {
    val array = try {
        JSONArray(fields)
    } catch (_: Exception) {
        return emptyList()
    }
    return List(array.length()) { index -> array.optString(index).trim() }.filter { it.isNotBlank() }
}

fun labelsJson(labels: List<String>): String =
    JSONArray().apply { labels.forEach { put(it) } }.toString()

@Dao
interface WorkoutTypeDao {
    @Query("SELECT * FROM workout_types ORDER BY id")
    fun observeAll(): Flow<List<WorkoutType>>

    @Query("SELECT * FROM workout_types ORDER BY id")
    suspend fun all(): List<WorkoutType>

    @Insert
    suspend fun insert(type: WorkoutType): Long

    @Insert
    suspend fun insertAll(items: List<WorkoutType>)

    @Query("UPDATE workout_types SET name = :name, fields = :fields WHERE id = :id")
    suspend fun update(id: Long, name: String, fields: String)

    @Query("DELETE FROM workout_types WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM workout_types")
    suspend fun deleteAll()
}
