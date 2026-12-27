package com.example.caloriecounting.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.caloriecounting.ui.FoodEntry
import com.example.caloriecounting.ui.WeighIn
import com.example.caloriecounting.ui.Workout
import kotlinx.coroutines.flow.Flow

@Dao
interface EntryDao {
    @Query("SELECT * FROM entries ORDER BY eatenAt ASC")
    fun observeAll(): Flow<List<FoodEntry>>

    @Query("SELECT * FROM entries ORDER BY eatenAt ASC")
    suspend fun all(): List<FoodEntry>

    @Insert
    suspend fun insert(entry: FoodEntry)

    @Insert
    suspend fun insertAll(entries: List<FoodEntry>)

    @Query("DELETE FROM entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE entries SET name = :name, kcal = :kcal, grams = :grams, kcalPer100g = :kcalPer100g WHERE id = :id")
    suspend fun update(id: Long, name: String, kcal: Int, grams: Int, kcalPer100g: Int)

    @Query("DELETE FROM entries")
    suspend fun deleteAll()
}

@Database(
    entities = [FoodEntry::class, Favorite::class, Workout::class, WeighIn::class, BarcodeFood::class, WorkoutType::class, CalendarEntry::class, MonthNote::class],
    version = 16,
    exportSchema = false
)
abstract class CalorieDatabase : RoomDatabase() {
    abstract fun entryDao(): EntryDao

    abstract fun favoriteDao(): FavoriteDao

    abstract fun workoutDao(): WorkoutDao

    abstract fun weighInDao(): WeighInDao

    abstract fun barcodeFoodDao(): BarcodeFoodDao

    abstract fun workoutTypeDao(): WorkoutTypeDao

    abstract fun calendarDao(): CalendarDao

    abstract fun monthNoteDao(): MonthNoteDao

    companion object {
        @Volatile
        private var instance: CalorieDatabase? = null

        fun get(context: Context): CalorieDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    CalorieDatabase::class.java,
                    "calories.db"
                ).addMigrations(
                    MIGRATION_1_2,
                    MIGRATION_2_3,
                    MIGRATION_3_4,
                    MIGRATION_4_5,
                    MIGRATION_5_6,
                    MIGRATION_6_7,
                    MIGRATION_7_8,
                    MIGRATION_8_9,
                    MIGRATION_9_10,
                    MIGRATION_10_11,
                    MIGRATION_11_12,
                    MIGRATION_12_13,
                    MIGRATION_13_14,
                    MIGRATION_14_15,
                    MIGRATION_15_16
                ).build().also { instance = it }
            }
        }
    }
}

private val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `favorites` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`name` TEXT NOT NULL, " +
                "`grams` INTEGER NOT NULL, " +
                "`kcal` INTEGER NOT NULL)"
        )
    }
}

private val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `workouts` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`kind` TEXT NOT NULL, " +
                "`minutes` INTEGER NOT NULL, " +
                "`kcal` INTEGER NOT NULL, " +
                "`amount` INTEGER NOT NULL, " +
                "`sets` INTEGER NOT NULL, " +
                "`doneAt` INTEGER NOT NULL)"
        )
    }
}

private val MIGRATION_15_16 = object : Migration(15, 16) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `calendar_entries` ADD COLUMN `activityMinutes` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `calendar_entries` ADD COLUMN `activityKcal` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `calendar_entries` ADD COLUMN `activityAmount` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `calendar_entries` ADD COLUMN `activitySets` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `calendar_entries` ADD COLUMN `activityFields` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `calendar_entries` ADD COLUMN `workoutId` INTEGER NOT NULL DEFAULT 0")
    }
}

private val MIGRATION_14_15 = object : Migration(14, 15) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `calendar_entries` ADD COLUMN `activity` TEXT NOT NULL DEFAULT ''")
    }
}

private val MIGRATION_13_14 = object : Migration(13, 14) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `calendar_entries` ADD COLUMN `postponed` INTEGER NOT NULL DEFAULT 0")
    }
}

private val MIGRATION_12_13 = object : Migration(12, 13) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `calendar_entries` ADD COLUMN `doneAt` INTEGER NOT NULL DEFAULT 0")
    }
}

private val MIGRATION_11_12 = object : Migration(11, 12) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `calendar_entries` ADD COLUMN `comment` TEXT NOT NULL DEFAULT ''")
    }
}

private val MIGRATION_10_11 = object : Migration(10, 11) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `calendar_entries` ADD COLUMN `state` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `calendar_entries` ADD COLUMN `origin` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("UPDATE `calendar_entries` SET `origin` = `block`")
    }
}

private val MIGRATION_9_10 = object : Migration(9, 10) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `calendar_entries` ADD COLUMN `detail` TEXT NOT NULL DEFAULT ''")
    }
}

private val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `calendar_entries` ADD COLUMN `minute` INTEGER NOT NULL DEFAULT 540")
        db.execSQL("ALTER TABLE `calendar_entries` ADD COLUMN `block` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `calendar_entries` ADD COLUMN `done` INTEGER NOT NULL DEFAULT 0")
    }
}

private val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `entries` ADD COLUMN `grams` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `entries` ADD COLUMN `kcalPer100g` INTEGER NOT NULL DEFAULT 0")
    }
}

private val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `calendar_entries` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`day` INTEGER NOT NULL, " +
                "`text` TEXT NOT NULL, " +
                "`color` INTEGER NOT NULL, " +
                "`notify` INTEGER NOT NULL)"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `month_notes` (" +
                "`month` TEXT NOT NULL, " +
                "`text` TEXT NOT NULL, " +
                "PRIMARY KEY(`month`))"
        )
    }
}

private val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `workouts` ADD COLUMN `details` TEXT NOT NULL DEFAULT ''")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `workout_types` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`name` TEXT NOT NULL, " +
                "`fields` TEXT NOT NULL)"
        )
    }
}

private val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `barcode_foods` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`code` TEXT NOT NULL, " +
                "`name` TEXT NOT NULL, " +
                "`kcalPer100g` INTEGER NOT NULL)"
        )
        db.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_barcode_foods_code` ON `barcode_foods` (`code`)"
        )
    }
}

private val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `weigh_ins` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`tenths` INTEGER NOT NULL, " +
                "`weighedAt` INTEGER NOT NULL)"
        )
    }
}
