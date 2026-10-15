package com.example.caloriecounting.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query

@Entity(
    tableName = "barcode_foods",
    indices = [Index(value = ["code"], unique = true)]
)
data class BarcodeFood(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val code: String,
    val name: String,
    val kcalPer100g: Int
)

@Dao
interface BarcodeFoodDao {
    @Query("SELECT * FROM barcode_foods WHERE code = :code LIMIT 1")
    suspend fun byCode(code: String): BarcodeFood?

    @Query("SELECT * FROM barcode_foods ORDER BY name ASC")
    fun observeAll(): kotlinx.coroutines.flow.Flow<List<BarcodeFood>>

    @Insert
    suspend fun insert(food: BarcodeFood)

    @Insert
    suspend fun insertAll(items: List<BarcodeFood>)

    @Query("DELETE FROM barcode_foods")
    suspend fun deleteAll()

    @Query("UPDATE barcode_foods SET name = :name, kcalPer100g = :kcalPer100g WHERE code = :code")
    suspend fun update(code: String, name: String, kcalPer100g: Int)
}
