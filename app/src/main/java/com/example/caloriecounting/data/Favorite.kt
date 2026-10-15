package com.example.caloriecounting.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "favorites")
data class Favorite(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val grams: Int,
    val kcal: Int
)

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorites ORDER BY name ASC")
    fun observeAll(): Flow<List<Favorite>>

    @Query("SELECT * FROM favorites")
    suspend fun all(): List<Favorite>

    @Insert
    suspend fun insert(favorite: Favorite)

    @Insert
    suspend fun insertAll(items: List<Favorite>)

    @Query("DELETE FROM favorites WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM favorites")
    suspend fun deleteAll()
}
