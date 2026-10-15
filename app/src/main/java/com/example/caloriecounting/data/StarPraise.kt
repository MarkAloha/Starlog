package com.example.caloriecounting.data

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.caloriecounting.MainActivity
import com.example.caloriecounting.R
import com.example.caloriecounting.ui.DefaultDailyGoal
import com.example.caloriecounting.ui.FoodEntry
import com.example.caloriecounting.ui.GoalMark
import com.example.caloriecounting.ui.StarRules
import com.example.caloriecounting.ui.Workout
import com.example.caloriecounting.ui.earnedStar
import com.example.caloriecounting.ui.limitOn
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

private const val StarChannelId = "star_day"
private const val StarPrefs = "calorie"
private const val PraisedKey = "star_praised_day"
private const val ExtraDay = "star_day"
private const val SoonRequest = 1_810_000_001
private const val NextRequest = 1_810_000_002
private const val NoticeId = 1_810_000_003
private const val PraiseHour = 9

object StarPraise {
    private val lock = Any()

    fun sync(
        context: Context,
        entries: List<FoodEntry>,
        workouts: List<Workout>,
        history: List<GoalMark>,
        rules: StarRules,
        goal: Int
    ) {
        synchronized(lock) {
            val now = LocalDateTime.now()
            val today = now.toLocalDate()
            val yesterday = today.minusDays(1)
            val praised = praisedDay(context)
            if (isStar(yesterday, entries, workouts, history, rules, goal) && praised != yesterday.toEpochDay()) {
                val at = praiseAt(yesterday)
                if (now.isBefore(at)) schedule(context, SoonRequest, yesterday, at)
                else {
                    cancel(context, SoonRequest)
                    show(context, yesterday)
                }
            } else {
                cancel(context, SoonRequest)
            }
            if (isStar(today, entries, workouts, history, rules, goal)) {
                schedule(context, NextRequest, today, praiseAt(today))
            } else {
                cancel(context, NextRequest)
            }
        }
    }

    suspend fun refresh(context: Context) {
        val db = CalorieDatabase.get(context)
        val prefs = context.getSharedPreferences(StarPrefs, Context.MODE_PRIVATE)
        val goal = prefs.getInt("daily_goal", DefaultDailyGoal).coerceAtLeast(1)
        val history = decodeHistory(prefs.getString("goal_history", null))
        val rules = StarRules(
            ellipticalMinutes = prefs.getInt("star_elliptical", 30).coerceIn(1, 999),
            pages = prefs.getInt("star_pages", 30).coerceIn(1, 999),
            pushups = prefs.getInt("star_pushups", 30).coerceIn(1, 999)
        )
        sync(context, db.entryDao().all(), db.workoutDao().all(), history, rules, goal)
    }

    suspend fun onAlarm(context: Context, starDay: Long) {
        val date = try {
            LocalDate.ofEpochDay(starDay)
        } catch (_: Exception) {
            return
        }
        val db = CalorieDatabase.get(context)
        val prefs = context.getSharedPreferences(StarPrefs, Context.MODE_PRIVATE)
        val goal = prefs.getInt("daily_goal", DefaultDailyGoal).coerceAtLeast(1)
        val history = decodeHistory(prefs.getString("goal_history", null))
        val rules = StarRules(
            ellipticalMinutes = prefs.getInt("star_elliptical", 30).coerceIn(1, 999),
            pages = prefs.getInt("star_pages", 30).coerceIn(1, 999),
            pushups = prefs.getInt("star_pushups", 30).coerceIn(1, 999)
        )
        val entries = db.entryDao().all()
        val workouts = db.workoutDao().all()
        synchronized(lock) {
            if (praisedDay(context) != date.toEpochDay() && isStar(date, entries, workouts, history, rules, goal)) {
                show(context, date)
            }
        }
        sync(context, entries, workouts, history, rules, goal)
    }

    private fun isStar(
        date: LocalDate,
        entries: List<FoodEntry>,
        workouts: List<Workout>,
        history: List<GoalMark>,
        rules: StarRules,
        goal: Int
    ): Boolean = earnedStar(date, entries, workouts, limitOn(date, history, goal), rules)

    private fun praiseAt(starDay: LocalDate): LocalDateTime =
        starDay.plusDays(1).atTime(PraiseHour, 0)

    private fun praisedDay(context: Context): Long =
        context.getSharedPreferences(StarPrefs, Context.MODE_PRIVATE).getLong(PraisedKey, Long.MIN_VALUE)

    private fun show(context: Context, starDay: LocalDate) {
        if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        context.getSharedPreferences(StarPrefs, Context.MODE_PRIVATE)
            .edit()
            .putLong(PraisedKey, starDay.toEpochDay())
            .commit()
        val manager = context.getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(StarChannelId, "Звёздный день", NotificationManager.IMPORTANCE_DEFAULT)
        manager.createNotificationChannel(channel)
        val open = PendingIntent.getActivity(
            context,
            NoticeId,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val text = "Вчера был звёздный день. Поздравляю!"
        val notification = NotificationCompat.Builder(context, StarChannelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Звёздный день")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(open)
            .build()
        NotificationManagerCompat.from(context).notify(NoticeId, notification)
    }

    private fun schedule(context: Context, request: Int, starDay: LocalDate, at: LocalDateTime) {
        val alarm = context.getSystemService(AlarmManager::class.java)
        val pending = pending(context, request, starDay.toEpochDay())
        val trigger = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        if (trigger <= System.currentTimeMillis()) {
            alarm.cancel(pending)
            return
        }
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(StarChannelId, "Звёздный день", NotificationManager.IMPORTANCE_DEFAULT)
        )
        try {
            alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
        } catch (_: SecurityException) {
            alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
        }
    }

    private fun cancel(context: Context, request: Int) {
        val alarm = context.getSystemService(AlarmManager::class.java)
        alarm.cancel(pending(context, request, 0L))
    }

    private fun pending(context: Context, request: Int, starDay: Long): PendingIntent {
        val intent = Intent(context, StarAlarmReceiver::class.java).putExtra(ExtraDay, starDay)
        return PendingIntent.getBroadcast(
            context,
            request,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun decodeHistory(raw: String?): List<GoalMark> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(',').mapNotNull { part ->
            val bits = part.split(':')
            if (bits.size != 2) return@mapNotNull null
            val day = bits[0].toLongOrNull() ?: return@mapNotNull null
            val kcal = bits[1].toIntOrNull()?.takeIf { it > 0 } ?: return@mapNotNull null
            GoalMark(day, kcal)
        }.sortedBy { it.day }
    }
}

class StarAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val day = intent.getLongExtra(ExtraDay, Long.MIN_VALUE)
        if (day == Long.MIN_VALUE) return
        val pending = goAsync()
        Thread {
            try {
                kotlinx.coroutines.runBlocking { StarPraise.onAlarm(context, day) }
            } finally {
                pending.finish()
            }
        }.start()
    }
}
