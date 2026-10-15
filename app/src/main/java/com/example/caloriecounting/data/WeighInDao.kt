package com.example.caloriecounting.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.caloriecounting.ui.WeighIn
import kotlinx.coroutines.flow.Flow

@Dao
interface WeighInDao {
    @Query("SELECT * FROM weigh_ins ORDER BY weighedAt ASC")
    fun observeAll(): Flow<List<WeighIn>>

    @Query("SELECT * FROM weigh_ins WHERE weighedAt >= :from AND weighedAt < :to LIMIT 1")
    suspend fun onDay(from: Long, to: Long): WeighIn?

    @Insert
    suspend fun insert(weighIn: WeighIn)

    @Insert
    suspend fun insertAll(items: List<WeighIn>)

    @Query("DELETE FROM weigh_ins")
    suspend fun deleteAll()

    @Query("UPDATE weigh_ins SET tenths = :tenths WHERE id = :id")
    suspend fun updateTenths(id: Long, tenths: Int)

    @Query("DELETE FROM weigh_ins WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM weigh_ins")
    suspend fun count(): Int

    @Query("SELECT * FROM weigh_ins ORDER BY weighedAt DESC LIMIT 1")
    suspend fun latest(): WeighIn?
}
