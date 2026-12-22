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
import kotlinx.coroutines.runBlocking
import java.time.LocalDate
import java.time.ZoneId

private const val ChannelId = "diary"
private const val ExtraId = "entry_id"
private const val TomorrowFirstId = 1_820_000_021

object CalendarReminders {
    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(ChannelId, "Дневник", NotificationManager.IMPORTANCE_DEFAULT)
        manager.createNotificationChannel(channel)
    }

    fun schedule(context: Context, entry: CalendarEntry) {
        val alarm = context.getSystemService(AlarmManager::class.java)
        val pending = pending(context, entry.id)
        val minute = entry.minute.coerceIn(0, 1439)
        val trigger = LocalDate.ofEpochDay(entry.day)
            .atTime(minute / 60, minute % 60)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
        if (!entry.notify || trigger <= System.currentTimeMillis()) {
            alarm.cancel(pending)
            return
        }
        ensureChannel(context)
        try {
            alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
        } catch (_: SecurityException) {
            alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
        }
    }

    fun cancel(context: Context, id: Long) {
        val alarm = context.getSystemService(AlarmManager::class.java)
        alarm.cancel(pending(context, id))
        NotificationManagerCompat.from(context).cancel(id.toInt())
    }

    fun show(context: Context, entry: CalendarEntry) {
        if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        ensureChannel(context)
        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, ChannelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Дневник")
            .setContentText(entry.text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(entry.text))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(open)
            .build()
        NotificationManagerCompat.from(context).notify(entry.id.toInt(), notification)
    }

    fun showTomorrowFirst(context: Context, tasks: List<CalendarEntry>) {
        val names = tasks.map { it.text.trim() }.filter { it.isNotEmpty() }
        if (names.isEmpty()) return
        if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        ensureChannel(context)
        val text = "Завтра есть запись на первый этап: " + names.joinToString(", ")
        val open = PendingIntent.getActivity(
            context,
            TomorrowFirstId,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, ChannelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Первый этап")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(open)
            .build()
        NotificationManagerCompat.from(context).notify(TomorrowFirstId, notification)
    }

    fun cancelTomorrowFirst(context: Context) {
        NotificationManagerCompat.from(context).cancel(TomorrowFirstId)
    }

    private fun pending(context: Context, id: Long): PendingIntent {
        val intent = Intent(context, CalendarAlarmReceiver::class.java).putExtra(ExtraId, id)
        return PendingIntent.getBroadcast(
            context,
            id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

class CalendarAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(ExtraId, 0L)
        if (id <= 0L) return
        val pending = goAsync()
        Thread {
            try {
                val entry = runBlocking { CalorieDatabase.get(context).calendarDao().byId(id) }
                if (entry != null && entry.notify) CalendarReminders.show(context, entry)
            } finally {
                pending.finish()
            }
        }.start()
    }
}

class CalendarBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pending = goAsync()
        Thread {
            try {
                val entries = runBlocking { CalorieDatabase.get(context).calendarDao().notifying() }
                entries.forEach { CalendarReminders.schedule(context, it) }
                runBlocking { StarPraise.refresh(context) }
                DayPlan.schedule(context)
                DayWidget.refresh(context)
            } finally {
                pending.finish()
            }
        }.start()
    }
}
