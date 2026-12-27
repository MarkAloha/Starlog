package com.example.caloriecounting.data

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

const val DiaryColorCount = 10
const val TaskDay = 0
const val TaskSleep = 1
const val TaskBacklog = 2
const val TaskLive = 0
const val TaskKept = 1
const val TaskDeleted = 2
const val DefaultNotifyMinute = 9 * 60

@Entity(tableName = "calendar_entries")
data class CalendarEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val day: Long,
    val text: String,
    val color: Int,
    val notify: Boolean,
    @ColumnInfo(defaultValue = "540") val minute: Int = DefaultNotifyMinute,
    @ColumnInfo(defaultValue = "0") val block: Int = TaskDay,
    @ColumnInfo(defaultValue = "0") val done: Boolean = false,
    @ColumnInfo(defaultValue = "0") val doneAt: Long = 0,
    @ColumnInfo(defaultValue = "''") val detail: String = "",
    @ColumnInfo(defaultValue = "''") val comment: String = "",
    @ColumnInfo(defaultValue = "0") val state: Int = TaskLive,
    @ColumnInfo(defaultValue = "0") val origin: Int = TaskDay,
    @ColumnInfo(defaultValue = "0") val postponed: Long = 0,
    @ColumnInfo(defaultValue = "''") val activity: String = "",
    @ColumnInfo(defaultValue = "0") val activityMinutes: Int = 0,
    @ColumnInfo(defaultValue = "0") val activityKcal: Int = 0,
    @ColumnInfo(defaultValue = "0") val activityAmount: Int = 0,
    @ColumnInfo(defaultValue = "0") val activitySets: Int = 0,
    @ColumnInfo(defaultValue = "''") val activityFields: String = "",
    @ColumnInfo(defaultValue = "0") val workoutId: Long = 0
)

data class DayDraft(
    val id: Long = 0,
    val text: String = "",
    val color: Int = 0,
    val notify: Boolean = false,
    val minute: Int = DefaultNotifyMinute,
    val block: Int = TaskDay,
    val done: Boolean = false,
    val detail: String = ""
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

    @Query("SELECT * FROM calendar_entries ORDER BY day ASC, id ASC")
    suspend fun all(): List<CalendarEntry>

    @Query("SELECT * FROM calendar_entries WHERE day = :day ORDER BY id ASC")
    suspend fun forDay(day: Long): List<CalendarEntry>

    @Query("SELECT * FROM calendar_entries WHERE id = :id")
    suspend fun byId(id: Long): CalendarEntry?

    @Query("SELECT * FROM calendar_entries WHERE notify = 1 AND state = 0")
    suspend fun notifying(): List<CalendarEntry>

    @Insert
    suspend fun insert(entry: CalendarEntry): Long

    @Query("DELETE FROM calendar_entries")
    suspend fun deleteAll()

    @Query("UPDATE calendar_entries SET text = :text, color = :color, notify = :notify, minute = :minute, block = :block, done = :done, detail = :detail, activity = :activity, activityMinutes = :activityMinutes, activityKcal = :activityKcal, activityAmount = :activityAmount, activitySets = :activitySets, activityFields = :activityFields WHERE id = :id")
    suspend fun update(
        id: Long,
        text: String,
        color: Int,
        notify: Boolean,
        minute: Int,
        block: Int,
        done: Boolean,
        detail: String,
        activity: String,
        activityMinutes: Int,
        activityKcal: Int,
        activityAmount: Int,
        activitySets: Int,
        activityFields: String
    )

    @Query("UPDATE calendar_entries SET workoutId = :workoutId WHERE id = :id")
    suspend fun setWorkout(id: Long, workoutId: Long)

    @Query("UPDATE calendar_entries SET done = :done, doneAt = :doneAt WHERE id = :id AND state = :live")
    suspend fun setDone(id: Long, done: Boolean, doneAt: Long, live: Int)

    @Query("UPDATE calendar_entries SET day = :day, block = :block, origin = :block, done = 0, doneAt = 0, state = 0, postponed = :postponed WHERE id = :id")
    suspend fun place(id: Long, day: Long, block: Int, postponed: Long)

    @Query("UPDATE calendar_entries SET state = :state, notify = 0 WHERE id = :id")
    suspend fun setState(id: Long, state: Int)

    @Query("UPDATE calendar_entries SET comment = :comment WHERE id = :id")
    suspend fun setComment(id: Long, comment: String)

    @Query("UPDATE calendar_entries SET block = :block, notify = :notify WHERE id = :id")
    suspend fun moveBlock(id: Long, block: Int, notify: Boolean)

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
