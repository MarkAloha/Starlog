package com.example.caloriecounting.data

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.caloriecounting.MainActivity
import com.example.caloriecounting.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

data class RitualItem(
    val id: Long,
    val text: String,
    val detail: String = "",
    val workout: String = "",
    val minutes: Int = 0,
    val amount: Int = 0,
    val sets: Int = 0,
    val kcal: Int = 0
)

const val PhaseStart = "start"
const val PhaseDay = "day"
const val PhaseSleep = "sleep"
const val PhaseHold = "hold"

data class DaySession(val phase: String = PhaseStart, val at: Long = 0L)

data class MorningPlan(
    val items: List<RitualItem> = emptyList(),
    val nextId: Long = 1L,
    val checkedIds: Set<Long> = emptySet(),
    val checkDay: Long = Long.MIN_VALUE,
    val startedDay: Long = Long.MIN_VALUE,
    val startedAt: Long = 0L,
    val morningMinute: Int = DefaultMorningMinute,
    val timerMinutes: Int = DefaultTimerMinutes,
    val routineDoneDay: Long = Long.MIN_VALUE,
    val routineAppliedDay: Long = Long.MIN_VALUE
)

object DayPlan {
    const val ExtraOpenDay = "open_day"
    private const val PrefsName = "calorie"
    private const val ItemsKey = "ritual_items"
    private const val NextIdKey = "ritual_next_id"
    private const val ChecksKey = "ritual_checks"
    private const val CheckDayKey = "ritual_check_day"
    private const val StartedDayKey = "ritual_started_day"
    private const val StartedAtKey = "ritual_started_at"
    private const val MorningKey = "morning_minute"
    private const val TimerKey = "morning_timer"
    private const val RoutineDoneKey = "ritual_done_day"
    private const val RoutineAppliedKey = "ritual_applied_day"
    private const val RoutineAtKey = "ritual_done_at"
    private const val PhaseKey = "day_phase"
    private const val PhaseAtKey = "day_phase_at"
    private const val LookKey = "day_look_color"
    private const val ChannelId = "day_flow"
    private const val MorningRequest = 1_820_000_001
    private const val EveningRequest = 1_820_000_002
    private const val MidnightRequest = 1_820_000_003
    private const val MorningNotice = 1_820_000_011
    private const val EveningNotice = 1_820_000_012

    private val openState = MutableStateFlow(0)
    val openTicks = openState.asStateFlow()

    fun requestOpen() {
        openState.value = openState.value + 1
    }

    fun read(prefs: SharedPreferences): MorningPlan {
        val items = decodeItems(prefs.getString(ItemsKey, null))
        val storedNext = prefs.getLong(NextIdKey, 1L)
        val nextId = maxOf(storedNext, (items.maxOfOrNull { it.id } ?: 0L) + 1L)
        return MorningPlan(
            items = items,
            nextId = nextId,
            checkedIds = prefs.getString(ChecksKey, null).orEmpty().split(',').mapNotNull { it.toLongOrNull() }.toSet(),
            checkDay = prefs.getLong(CheckDayKey, Long.MIN_VALUE),
            startedDay = prefs.getLong(StartedDayKey, Long.MIN_VALUE),
            startedAt = prefs.getLong(StartedAtKey, 0L),
            morningMinute = prefs.getInt(MorningKey, DefaultMorningMinute).coerceIn(0, 1439),
            timerMinutes = prefs.getInt(TimerKey, DefaultTimerMinutes).coerceIn(1, 180),
            routineDoneDay = prefs.getLong(RoutineDoneKey, Long.MIN_VALUE),
            routineAppliedDay = prefs.getLong(RoutineAppliedKey, Long.MIN_VALUE)
        )
    }

    fun write(prefs: SharedPreferences, plan: MorningPlan) {
        prefs.edit()
            .putString(ItemsKey, encodeItems(plan.items))
            .putLong(NextIdKey, plan.nextId)
            .putString(ChecksKey, plan.checkedIds.joinToString(","))
            .putLong(CheckDayKey, plan.checkDay)
            .putLong(StartedDayKey, plan.startedDay)
            .putLong(StartedAtKey, plan.startedAt)
            .putInt(MorningKey, plan.morningMinute.coerceIn(0, 1439))
            .putInt(TimerKey, plan.timerMinutes.coerceIn(1, 180))
            .putLong(RoutineDoneKey, plan.routineDoneDay)
            .putLong(RoutineAppliedKey, plan.routineAppliedDay)
            .commit()
    }

    fun readSession(prefs: SharedPreferences): DaySession = DaySession(
        phase = prefs.getString(PhaseKey, PhaseStart) ?: PhaseStart,
        at = prefs.getLong(PhaseAtKey, 0L)
    )

    fun writeSession(prefs: SharedPreferences, session: DaySession) {
        prefs.edit().putString(PhaseKey, session.phase).putLong(PhaseAtKey, session.at).commit()
    }

    fun readColorful(prefs: SharedPreferences): Boolean = prefs.getBoolean(LookKey, false)

    fun writeColorful(prefs: SharedPreferences, colorful: Boolean) {
        prefs.edit().putBoolean(LookKey, colorful).commit()
    }

    fun readRoutineAt(prefs: SharedPreferences): Map<Long, Long> {
        val raw = prefs.getString(RoutineAtKey, null) ?: return emptyMap()
        return runCatching {
            val json = JSONObject(raw)
            json.keys().asSequence().mapNotNull { key ->
                val day = key.toLongOrNull() ?: return@mapNotNull null
                val at = json.optLong(key, 0L)
                if (at > 0L) day to at else null
            }.toMap()
        }.getOrDefault(emptyMap())
    }

    fun writeRoutineAt(prefs: SharedPreferences, times: Map<Long, Long>) {
        val json = JSONObject()
        times.filter { it.value > 0L }.forEach { (day, at) -> json.put(day.toString(), at) }
        prefs.edit().putString(RoutineAtKey, json.toString()).commit()
    }

    fun advance(session: DaySession, now: LocalDateTime): DaySession {
        if (session.phase == PhaseStart) return session
        val day = stageDay(now)
        val zone = ZoneId.systemDefault()
        val seven = day.atTime(7, 0).atZone(zone).toInstant().toEpochMilli()
        if (session.at < seven) return DaySession(PhaseStart, 0L)
        val eighteen = day.atTime(EveningHour, 0).atZone(zone).toInstant().toEpochMilli()
        val nowMillis = now.atZone(zone).toInstant().toEpochMilli()
        if (session.phase == PhaseDay && nowMillis >= eighteen && session.at < eighteen) {
            return DaySession(PhaseSleep, eighteen)
        }
        return session
    }

    fun schedule(context: Context) {
        val minute = read(context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE)).morningMinute
        val alarm = context.getSystemService(AlarmManager::class.java)
        ensureChannel(context)
        arm(context, alarm, MorningRequest, "morning", nextMinute(minute))
        arm(context, alarm, EveningRequest, "evening", nextMinute(EveningHour * 60))
        arm(context, alarm, MidnightRequest, "midnight", nextMidnight())
    }

    fun showMorning(context: Context) {
        notify(
            context,
            MorningNotice,
            "Начало дня",
            "Пора начать утро."
        )
    }

    fun showEvening(context: Context) {
        val today = LocalDate.now()
        val tomorrow = today.plusDays(1)
        val entries = runBlocking {
            val dao = CalorieDatabase.get(context).calendarDao()
            dao.forDay(today.toEpochDay()) + dao.forDay(tomorrow.toEpochDay())
        }
        val sleep = entries.filter { it.day == today.toEpochDay() && it.block == TaskSleep && it.state == TaskLive }
        val tomorrowTasks = entries.filter { it.day == tomorrow.toEpochDay() && it.block == TaskDay && it.state == TaskLive }
        if (tomorrowTasks.isNotEmpty()) CalendarReminders.showTomorrowFirst(context, tomorrowTasks)
        val lines = buildList {
            add("Пора настроить следующий день.")
            if (sleep.isEmpty()) add("Список перед сном пуст.")
            else add("Перед сном: " + sleep.joinToString { it.text })
            if (tomorrowTasks.isEmpty()) add("На завтра заданий ещё нет.")
        }
        notify(context, EveningNotice, "Вечер", lines.joinToString("\n"))
    }

    private fun notify(context: Context, id: Int, title: String, text: String) {
        if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        ensureChannel(context)
        val open = PendingIntent.getActivity(
            context,
            id,
            Intent(context, MainActivity::class.java)
                .putExtra(ExtraOpenDay, true)
                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, ChannelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(open)
            .build()
        NotificationManagerCompat.from(context).notify(id, notification)
    }

    private fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(ChannelId, "День", NotificationManager.IMPORTANCE_DEFAULT)
        )
    }

    private fun arm(context: Context, alarm: AlarmManager, request: Int, kind: String, trigger: Long) {
        val pending = pending(context, request, kind)
        try {
            alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
        } catch (_: SecurityException) {
            alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
        }
    }

    private fun pending(context: Context, request: Int, kind: String): PendingIntent {
        val intent = Intent(context, DayAlarmReceiver::class.java).putExtra("kind", kind)
        return PendingIntent.getBroadcast(
            context,
            request,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun nextMinute(minute: Int): Long {
        val now = LocalDateTime.now()
        var at = now.toLocalDate().atTime(minute / 60, minute % 60)
        if (!at.isAfter(now)) at = at.plusDays(1)
        return at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    private fun nextMidnight(): Long {
        val at = LocalDate.now().plusDays(1).atStartOfDay().plusMinutes(1)
        return at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    private fun encodeItems(items: List<RitualItem>): String =
        items.joinToString("\n") { item ->
            JSONObject()
                .put("id", item.id)
                .put("text", item.text)
                .put("detail", item.detail)
                .put("workout", item.workout)
                .put("minutes", item.minutes)
                .put("amount", item.amount)
                .put("sets", item.sets)
                .put("kcal", item.kcal)
                .toString()
        }

    private fun decodeItems(raw: String?): List<RitualItem> =
        raw.orEmpty().lineSequence().mapNotNull { line ->
            val trimmed = line.trim()
            if (trimmed.startsWith("{")) decodeRitualJson(trimmed) else decodeRitualLine(trimmed)
        }.toList()

    private fun decodeRitualJson(line: String): RitualItem? {
        val obj = try {
            JSONObject(line)
        } catch (_: Exception) {
            return null
        }
        val id = obj.optLong("id")
        val text = obj.optString("text").trim()
        if (id <= 0L || text.isEmpty()) return null
        return RitualItem(
            id = id,
            text = text,
            detail = obj.optString("detail").trim().take(400),
            workout = obj.optString("workout").trim(),
            minutes = obj.optInt("minutes"),
            amount = obj.optInt("amount"),
            sets = obj.optInt("sets"),
            kcal = obj.optInt("kcal")
        )
    }

    private fun decodeRitualLine(line: String): RitualItem? {
        val tab = line.indexOf('\t')
        if (tab <= 0) return null
        val id = line.substring(0, tab).toLongOrNull() ?: return null
        val text = line.substring(tab + 1).trim()
        if (id <= 0L || text.isEmpty()) return null
        return RitualItem(id, text)
    }
}

class DayAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val kind = intent.getStringExtra("kind") ?: return
        val pending = goAsync()
        Thread {
            try {
                when (kind) {
                    "morning" -> DayPlan.showMorning(context)
                    "evening" -> DayPlan.showEvening(context)
                }
                DayPlan.schedule(context)
                DayWidget.refresh(context)
            } finally {
                pending.finish()
            }
        }.start()
    }
}
