package com.example.caloriecounting.data

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.caloriecounting.MainActivity
import com.example.caloriecounting.R
import kotlinx.coroutines.runBlocking
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.concurrent.thread

private val labelIds = intArrayOf(
    R.id.day_widget_label_0,
    R.id.day_widget_label_1,
    R.id.day_widget_label_2,
    R.id.day_widget_label_3,
    R.id.day_widget_label_4
)

private val markIds = intArrayOf(
    R.id.day_widget_mark_0,
    R.id.day_widget_mark_1,
    R.id.day_widget_mark_2,
    R.id.day_widget_mark_3,
    R.id.day_widget_mark_4
)

private const val Ink = 0xFF1C1B19.toInt()
private const val Muted = 0xFF756E66.toInt()
private const val Faint = 0xFFC8C0B4.toInt()
private const val Stamp = 0xFFC8362C.toInt()

object DayWidget {
    fun refresh(context: Context) {
        val app = context.applicationContext
        thread(name = "day-widget") {
            val manager = AppWidgetManager.getInstance(app)
            val ids = manager.getAppWidgetIds(ComponentName(app, DayWidgetProvider::class.java))
            if (ids.isEmpty()) return@thread
            val views = render(app)
            manager.updateAppWidget(ids, views)
        }
    }

    fun pin(context: Context): Boolean {
        val manager = AppWidgetManager.getInstance(context)
        if (!manager.isRequestPinAppWidgetSupported) return false
        val provider = ComponentName(context, DayWidgetProvider::class.java)
        return manager.requestPinAppWidget(provider, null, null)
    }

    fun render(context: Context): RemoteViews {
        val prefs = context.getSharedPreferences("calorie", Context.MODE_PRIVATE)
        val plan = DayPlan.read(prefs)
        val now = LocalDateTime.now()
        val today = stageDay(now)
        val tomorrow = today.plusDays(1)
        val entries = runBlocking { CalorieDatabase.get(context).calendarDao().all() }
        val epoch = today.toEpochDay()
        val started = plan.startedDay == today.toEpochDay() || plan.startedDay == now.toLocalDate().toEpochDay()
        val ritualDone = started && routineComplete(plan.items, plan.checkDay, plan.checkedIds, epoch)
        val views = RemoteViews(context.packageName, R.layout.day_widget)
        views.setTextViewText(R.id.day_widget_streak, daysLabel(streakCount(entries, today)))
        views.setTextViewText(
            R.id.day_widget_prompt,
            widgetPrompt(
                evening = now.hour >= EveningHour,
                started = started,
                ritualDone = ritualDone,
                todayClosed = dayClosed(entries, epoch),
                tomorrowReady = entries.any { it.day == tomorrow.toEpochDay() && it.block == TaskDay && it.state == TaskLive }
            )
        )
        recentMarks(entries, today).forEachIndexed { index, mark ->
            views.setTextViewText(labelIds[index], mark.label)
            views.setTextColor(labelIds[index], if (mark.today) Ink else Muted)
            when {
                mark.done -> {
                    views.setTextViewText(markIds[index], "✓")
                    views.setTextColor(markIds[index], Ink)
                }
                mark.today -> {
                    views.setTextViewText(markIds[index], "●")
                    views.setTextColor(markIds[index], Stamp)
                }
                else -> {
                    views.setTextViewText(markIds[index], "○")
                    views.setTextColor(markIds[index], Faint)
                }
            }
        }
        val open = PendingIntent.getActivity(
            context,
            1_820_000_020,
            Intent(context, MainActivity::class.java)
                .putExtra(DayPlan.ExtraOpenDay, true)
                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.day_widget_root, open)
        return views
    }
}

class DayWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val app = context.applicationContext
        thread(name = "day-widget") {
            val views = DayWidget.render(app)
            appWidgetIds.forEach { appWidgetManager.updateAppWidget(it, views) }
        }
    }
}
