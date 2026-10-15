package com.example.caloriecounting.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

const val DiaryColorCount = 10

@Entity(tableName = "calendar_entries")
data class CalendarEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val day: Long,
    val text: String,
    val color: Int,
    val notify: Boolean
)

data class DayDraft(
    val id: Long = 0,
    val text: String = "",
    val color: Int = 0,
    val notify: Boolean = false
)

@Entity(tableName = "month_notes")
data class MonthNote(
    @PrimaryKey val month: String,
    val text: String
)

@Dao
interface CalendarDao {
    @Query("SELECT * FROM calendar_entries ORDER BY day ASC, id ASC")
    fun observeAll(): Flow<List<CalendarEntry>>

    @Query("SELECT * FROM calendar_entries WHERE day = :day ORDER BY id ASC")
    suspend fun forDay(day: Long): List<CalendarEntry>

    @Query("SELECT * FROM calendar_entries WHERE id = :id")
    suspend fun byId(id: Long): CalendarEntry?

    @Query("SELECT * FROM calendar_entries WHERE notify = 1")
    suspend fun notifying(): List<CalendarEntry>

    @Insert
    suspend fun insert(entry: CalendarEntry): Long

    @Query("DELETE FROM calendar_entries")
    suspend fun deleteAll()

    @Query("UPDATE calendar_entries SET text = :text, color = :color, notify = :notify WHERE id = :id")
    suspend fun update(id: Long, text: String, color: Int, notify: Boolean)

    @Query("DELETE FROM calendar_entries WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface MonthNoteDao {
    @Query("SELECT * FROM month_notes")
    fun observeAll(): Flow<List<MonthNote>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: MonthNote)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(notes: List<MonthNote>)

    @Query("DELETE FROM month_notes WHERE month = :month")
    suspend fun delete(month: String)

    @Query("DELETE FROM month_notes")
    suspend fun deleteAll()
}
