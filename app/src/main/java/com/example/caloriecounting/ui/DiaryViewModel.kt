package com.example.caloriecounting.ui

import android.content.Context
import android.content.SharedPreferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.caloriecounting.data.BarcodeFood
import com.example.caloriecounting.data.BarcodeFoodDao
import com.example.caloriecounting.data.DiaryBackup
import com.example.caloriecounting.data.CalendarDao
import com.example.caloriecounting.data.CalendarEntry
import com.example.caloriecounting.data.CalendarReminders
import com.example.caloriecounting.data.DayPlan
import com.example.caloriecounting.data.EveningHour
import com.example.caloriecounting.data.DaySession
import com.example.caloriecounting.data.DayWidget
import com.example.caloriecounting.data.PhaseDay
import com.example.caloriecounting.data.PhaseHold
import com.example.caloriecounting.data.PhaseSleep
import com.example.caloriecounting.data.PhaseStart
import com.example.caloriecounting.data.MorningPlan
import com.example.caloriecounting.data.RitualItem
import com.example.caloriecounting.data.StageClose
import com.example.caloriecounting.data.TaskBacklog
import com.example.caloriecounting.data.TaskDay
import com.example.caloriecounting.data.TaskDeleted
import com.example.caloriecounting.data.TaskKept
import com.example.caloriecounting.data.TaskLive
import com.example.caloriecounting.data.TaskSleep
import com.example.caloriecounting.data.TaskShift
import com.example.caloriecounting.data.earnsRedStar
import com.example.caloriecounting.data.routineComplete
import com.example.caloriecounting.data.stageWasGreen
import com.example.caloriecounting.data.stageDay
import com.example.caloriecounting.data.taskShift
import com.example.caloriecounting.data.CalorieDatabase
import com.example.caloriecounting.data.DayDraft
import com.example.caloriecounting.data.DiaryColorCount
import com.example.caloriecounting.data.EntryDao
import com.example.caloriecounting.data.BarcodeLookup
import com.example.caloriecounting.data.FoodLookup
import com.example.caloriecounting.data.GeminiAnswer
import com.example.caloriecounting.data.GeminiLookup
import com.example.caloriecounting.data.FoundProduct
import com.example.caloriecounting.data.FatSecretHistory
import com.example.caloriecounting.data.Favorite
import com.example.caloriecounting.data.FavoriteDao
import com.example.caloriecounting.data.MonthNote
import com.example.caloriecounting.data.MonthNoteDao
import com.example.caloriecounting.data.WeighInDao
import com.example.caloriecounting.data.WorkoutDao
import com.example.caloriecounting.data.WorkoutType
import com.example.caloriecounting.data.WorkoutTypeDao
import com.example.caloriecounting.data.labelsJson
import com.example.caloriecounting.data.StarPraise
import com.example.caloriecounting.data.diaryWriteMutex
import com.example.caloriecounting.ui.theme.ThemeDark
import com.example.caloriecounting.ui.theme.ThemeLight
import com.example.caloriecounting.ui.theme.ThemeSystem
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId

private enum class StageEdge { None, First, Second, Skip }

class DiaryViewModel(
    private val dao: EntryDao,
    private val favoritesDao: FavoriteDao,
    private val workoutsDao: WorkoutDao,
    private val weighInsDao: WeighInDao,
    private val barcodeFoodDao: BarcodeFoodDao,
    private val workoutTypesDao: WorkoutTypeDao,
    private val calendarDao: CalendarDao,
    private val monthNoteDao: MonthNoteDao,
    private val appContext: Context,
    private val prefs: SharedPreferences
) : ViewModel() {
    val entries = dao.observeAll()
    val favorites = favoritesDao.observeAll()
    val workouts = workoutsDao.observeAll()
    val workoutTypes = workoutTypesDao.observeAll()
    val weighIns = weighInsDao.observeAll()
    val calendarEntries = calendarDao.observeAll()
    val monthNotes = monthNoteDao.observeAll()
    val barcodes = barcodeFoodDao.observeAll()
    private val goalState = MutableStateFlow(
        prefs.getInt(GoalKey, DefaultDailyGoal).coerceAtLeast(1)
    )
    val goal = goalState.asStateFlow()
    private val goalHistoryState = MutableStateFlow(decodeGoalHistory(prefs.getString(GoalHistoryKey, null)))
    val goalHistory = goalHistoryState.asStateFlow()
    private val startWeightState = MutableStateFlow(prefs.getInt(StartWeightKey, DefaultStartTenths))
    val startWeight = startWeightState.asStateFlow()
    private val goalWeightState = MutableStateFlow(prefs.getInt(GoalWeightKey, DefaultGoalTenths))
    val goalWeight = goalWeightState.asStateFlow()
    private val maleState = MutableStateFlow(prefs.getBoolean(MaleKey, true))
    val male = maleState.asStateFlow()
    private val heightState = MutableStateFlow(prefs.getInt(HeightKey, DefaultHeightCm))
    val heightCm = heightState.asStateFlow()
    private val ageState = MutableStateFlow(prefs.getInt(AgeKey, DefaultAge))
    val ageYears = ageState.asStateFlow()
    private val foodBaseKeyState = MutableStateFlow(prefs.getString(FoodBaseKey, "").orEmpty())
    val foodBaseKey = foodBaseKeyState.asStateFlow()
    private val geminiKeyState = MutableStateFlow(prefs.getString(GeminiKey, "").orEmpty())
    val geminiKey = geminiKeyState.asStateFlow()
    private val themeState = MutableStateFlow(savedTheme(prefs.getString(ThemeKey, ThemeSystem)))
    val themeMode = themeState.asStateFlow()
    private val starState = MutableStateFlow(readStar(prefs))
    val starRules = starState.asStateFlow()
    private val morningState = MutableStateFlow(DayPlan.read(prefs))
    val morning = morningState.asStateFlow()
    private val routineAtState = MutableStateFlow(DayPlan.readRoutineAt(prefs))
    val routineDoneAt = routineAtState.asStateFlow()
    private val sessionState = MutableStateFlow(DayPlan.readSession(prefs))
    val session = sessionState.asStateFlow()
    private val reportState = MutableStateFlow(readReport(prefs))
    val dayReport = reportState.asStateFlow()
    private val redStarState = MutableStateFlow(readRedStars(prefs))
    val redStars = redStarState.asStateFlow()
    private val taskRoll = Mutex()
    private val routineLock = Mutex()
    @Volatile private var lastRollKey: String? = null
    private val lookState = MutableStateFlow(DayPlan.readColorful(prefs))
    val colorful = lookState.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            FatSecretHistory.importIfNeeded(prefs)
            seedWeights()
            applyBasal()
        }
        viewModelScope.launch(Dispatchers.IO) {
            rememberPastRoutineTimes()
        }
        viewModelScope.launch(Dispatchers.IO) {
            calendarDao.notifying().forEach { CalendarReminders.schedule(appContext, it) }
            DayPlan.schedule(appContext)
            val now = LocalDateTime.now()
            catchStage(now)
            rollTasks(now)
            lastRollKey = rollKey(now)
            DayWidget.refresh(appContext)
        }
        viewModelScope.launch(Dispatchers.IO) {
            combine(dao.observeAll(), workoutsDao.observeAll(), goalHistory, starRules, goal) { entries, workouts, history, rules, currentGoal ->
                StarPraise.sync(appContext, entries, workouts, history, rules, currentGoal)
            }.collect { }
        }
    }

    fun saveCalendarDay(day: LocalDate, drafts: List<DayDraft>) {
        val epoch = day.toEpochDay()
        viewModelScope.launch(Dispatchers.IO) {
            val existing = calendarDao.forDay(epoch)
            val clean = drafts.map {
                it.copy(
                    text = it.text.trim().take(400),
                    color = it.color.coerceIn(0, DiaryColorCount - 1)
                )
            }.filter { it.text.isNotEmpty() }
            val keep = clean.map { it.id }.filter { it > 0L }.toSet()
            existing.filter { it.state == TaskLive && it.id !in keep }.forEach { entry ->
                calendarDao.deleteById(entry.id)
                CalendarReminders.cancel(appContext, entry.id)
            }
            clean.forEach { draft ->
                val minute = draft.minute.coerceIn(0, 1439)
                val block = if (draft.block == TaskSleep) TaskSleep else TaskDay
                val id = if (draft.id > 0L && existing.any { it.id == draft.id }) {
                    val kept = existing.first { it.id == draft.id }
                    calendarDao.update(
                        draft.id,
                        draft.text,
                        draft.color,
                        draft.notify,
                        minute,
                        block,
                        draft.done,
                        draft.detail,
                        kept.activity,
                        kept.activityMinutes,
                        kept.activityKcal,
                        kept.activityAmount,
                        kept.activitySets,
                        kept.activityFields
                    )
                    draft.id
                } else {
                    calendarDao.insert(
                        CalendarEntry(
                            day = epoch,
                            text = draft.text,
                            color = draft.color,
                            notify = draft.notify,
                            minute = minute,
                            block = block,
                            origin = block,
                            done = draft.done,
                            detail = draft.detail
                        )
                    )
                }
                val stored = CalendarEntry(
                    id = id,
                    day = epoch,
                    text = draft.text,
                    color = draft.color,
                    notify = draft.notify,
                    minute = minute,
                    block = block,
                    done = draft.done,
                    detail = draft.detail
                )
                if (draft.notify) CalendarReminders.schedule(appContext, stored)
                else CalendarReminders.cancel(appContext, id)
            }
            remindTomorrowFirstStage()
            DayWidget.refresh(appContext)
        }
    }

    fun addTask(day: LocalDate, block: Int, text: String, detail: String = "", sport: TaskSport = TaskSport()) {
        val clean = text.trim().take(400)
        if (clean.isEmpty()) return
        val slot = if (block == TaskSleep) TaskSleep else TaskDay
        viewModelScope.launch(Dispatchers.IO) {
            if (!taskSportReady(sport, workoutTypesDao.all(), bodyKg())) return@launch
            calendarDao.insert(
                CalendarEntry(
                    day = day.toEpochDay(),
                    text = clean,
                    color = 0,
                    notify = false,
                    block = slot,
                    origin = slot,
                    detail = detail.trim().take(400),
                    activity = sport.activity.trim().take(80),
                    activityMinutes = sport.minutes.coerceAtLeast(0),
                    activityKcal = sport.kcal.coerceAtLeast(0),
                    activityAmount = sport.amount.coerceAtLeast(0),
                    activitySets = sport.sets.coerceAtLeast(0),
                    activityFields = sport.fields.trim().take(400)
                )
            )
            remindTomorrowFirstStage()
            DayWidget.refresh(appContext)
        }
    }

    private suspend fun remindTomorrowFirstStage() {
        val now = LocalDateTime.now()
        if (now.hour < EveningHour) return
        val tomorrow = LocalDate.now().plusDays(1).toEpochDay()
        val tasks = calendarDao.forDay(tomorrow).filter { it.block == TaskDay && it.state == TaskLive }
        if (tasks.isEmpty()) CalendarReminders.cancelTomorrowFirst(appContext)
        else CalendarReminders.showTomorrowFirst(appContext, tasks)
    }

    fun toggleRoutine() {
        val today = stageDay(LocalDateTime.now()).toEpochDay()
        val current = morningState.value
        val ids = current.items.filter { it.text.isNotBlank() }.map { it.id }.toSet()
        val complete = routineComplete(current.items, current.checkDay, current.checkedIds, today)
        val next = if (complete) {
            current.copy(
                checkDay = today,
                checkedIds = emptySet(),
                routineDoneDay = Long.MIN_VALUE
            )
        } else {
            current.copy(
                checkDay = today,
                checkedIds = ids,
                routineDoneDay = if (ids.isEmpty()) Long.MIN_VALUE else today
            )
        }
        morningState.value = next
        DayPlan.write(prefs, next)
        rememberRoutineTime(today, complete && ids.isNotEmpty())
        if (!complete && ids.isNotEmpty()) {
            viewModelScope.launch(Dispatchers.IO) { applyRoutine(stageDay(LocalDateTime.now())) }
        }
        DayWidget.refresh(appContext)
    }

    fun toggleTask(id: Long, done: Boolean) {
        if (id <= 0L) return
        viewModelScope.launch(Dispatchers.IO) {
            val task = calendarDao.byId(id) ?: return@launch
            if (done) {
                if (!recordTaskWorkout(task)) return@launch
            } else {
                clearTaskWorkout(task)
            }
            calendarDao.setDone(id, done, if (done) System.currentTimeMillis() else 0L, TaskLive)
            DayWidget.refresh(appContext)
        }
    }

    fun placeTask(id: Long, day: LocalDate, block: Int) {
        if (id <= 0L) return
        val slot = if (block == TaskSleep) TaskSleep else TaskDay
        viewModelScope.launch(Dispatchers.IO) {
            val current = calendarDao.byId(id) ?: return@launch
            clearTaskWorkout(current)
            val target = day.toEpochDay()
            val postponed = if (current.day != target) current.day else current.postponed
            calendarDao.place(id, target, slot, postponed)
            remindTomorrowFirstStage()
            DayWidget.refresh(appContext)
        }
    }

    fun startMorning() {
        val today = LocalDate.now().toEpochDay()
        val current = morningState.value
        if (current.startedDay == today && current.startedAt > 0L) return
        val next = current.copy(startedDay = today, startedAt = System.currentTimeMillis())
        morningState.value = next
        DayPlan.write(prefs, next)
        DayWidget.refresh(appContext)
    }

    fun syncDay(now: LocalDateTime) {
        val edge = catchStage(now)
        val key = rollKey(now)
        val roll = key != lastRollKey
        if (roll) lastRollKey = key
        if (!roll && edge == StageEdge.None) return
        val ended = stageDay(now).minusDays(1).toEpochDay()
        val today = stageDay(now).toEpochDay()
        viewModelScope.launch(Dispatchers.IO) {
            when (edge) {
                StageEdge.First -> noteFirstStage(today)
                StageEdge.Second -> noteSecondStage(ended)
                StageEdge.Skip -> {
                    noteFirstStage(ended)
                    noteSecondStage(ended)
                }
                StageEdge.None -> Unit
            }
            if (roll) rollTasks(now)
        }
    }

    private fun catchStage(now: LocalDateTime): StageEdge {
        val before = sessionState.value
        val after = DayPlan.advance(before, now)
        if (after != before) {
            sessionState.value = after
            DayPlan.writeSession(prefs, after)
        }
        val day = stageDay(now)
        val due = when {
            before.phase == PhaseDay && after.phase == PhaseSleep -> day
            before.phase != PhaseStart && after.phase == PhaseStart -> {
                if (before.phase == PhaseSleep) offerReport(day.minusDays(1).toEpochDay())
                day.minusDays(1)
            }
            after.phase == PhaseSleep && routineComplete(
                morningState.value.items,
                morningState.value.checkDay,
                morningState.value.checkedIds,
                day.toEpochDay()
            ) && morningState.value.routineAppliedDay != day.toEpochDay() -> day
            else -> null
        }
        if (due != null) viewModelScope.launch(Dispatchers.IO) { applyRoutine(due) }
        return when {
            before.phase == PhaseDay && after.phase == PhaseSleep -> StageEdge.First
            before.phase == PhaseSleep && after.phase == PhaseStart -> StageEdge.Second
            before.phase == PhaseDay && after.phase == PhaseStart -> StageEdge.Skip
            else -> StageEdge.None
        }
    }

    fun beginDay() {
        val now = LocalDateTime.now()
        val phase = if (now.hour >= EveningHour) PhaseSleep else PhaseDay
        saveSession(DaySession(phase, System.currentTimeMillis()))
        startMorning()
    }

    fun finishDayStage() {
        val now = LocalDateTime.now()
        saveSession(DaySession(PhaseSleep, System.currentTimeMillis()))
        val day = stageDay(now).toEpochDay()
        viewModelScope.launch(Dispatchers.IO) {
            noteFirstStage(day)
            applyRoutine(stageDay(now))
            rollTasks(now, StageClose(day, TaskDay, TaskSleep))
        }
    }

    private suspend fun applyRoutine(day: LocalDate) {
        routineLock.withLock {
            val plan = morningState.value
            if (plan.routineAppliedDay == day.toEpochDay()) return
            val checked = routineComplete(plan.items, plan.checkDay, plan.checkedIds, day.toEpochDay())
            if (!checked) return
            val marked = plan.copy(
                routineAppliedDay = day.toEpochDay(),
                routineDoneDay = day.toEpochDay()
            )
            morningState.value = marked
            DayPlan.write(prefs, marked)
            rememberRoutineTime(day.toEpochDay(), true)
            val tenths = weighInsDao.latest()?.tenths ?: startWeightState.value
            val kg = tenths / 10.0
            val zone = ZoneId.systemDefault()
            val moment = if (day == LocalDate.now()) LocalDateTime.now() else day.atTime(12, 0)
            val at = moment.atZone(zone).toInstant().toEpochMilli()
            routinePlans(plan.items, true, kg).forEach { (item, built) ->
                workoutsDao.insert(
                    Workout(
                        kind = item.workout,
                        minutes = built.minutes,
                        kcal = built.kcal,
                        amount = built.amount,
                        sets = built.sets,
                        doneAt = at,
                        details = "ritual:${item.id}"
                    )
                )
            }
            DayWidget.refresh(appContext)
        }
    }

    fun finishSecondStage() {
        val now = LocalDateTime.now()
        val day = stageDay(now)
        offerReport(day.toEpochDay())
        saveSession(DaySession(PhaseHold, System.currentTimeMillis()))
        viewModelScope.launch(Dispatchers.IO) {
            applyRoutine(day)
            noteSecondStage(day.toEpochDay())
            rollTasks(now, StageClose(day.toEpochDay(), TaskSleep, TaskBacklog))
        }
    }

    fun restartDay() {
        val now = LocalDateTime.now()
        val day = stageDay(now)
        viewModelScope.launch(Dispatchers.IO) {
            noteSecondStage(day.toEpochDay())
            rollTasks(now, StageClose(day.toEpochDay(), TaskSleep, TaskBacklog))
        }
        val reset = morningState.value.copy(startedDay = Long.MIN_VALUE, startedAt = 0L)
        morningState.value = reset
        DayPlan.write(prefs, reset)
        saveSession(DaySession(PhaseDay, System.currentTimeMillis()))
        startMorning()
    }

    private suspend fun noteFirstStage(day: Long) {
        if (prefs.getLong(ClosedKey, Long.MIN_VALUE) == day) return
        val tasks = calendarDao.forDay(day).filter { it.block == TaskDay && it.state == TaskLive }
        prefs.edit()
            .putLong(MarkDayKey, day)
            .putBoolean(MarkFirstHadKey, tasks.isNotEmpty())
            .putBoolean(MarkFirstGreenKey, stageWasGreen(tasks))
            .putBoolean(
                MarkRoutineKey,
                routineComplete(
                    morningState.value.items,
                    morningState.value.checkDay,
                    morningState.value.checkedIds,
                    day
                )
            )
            .commit()
    }

    private suspend fun noteSecondStage(day: Long) {
        if (prefs.getLong(ClosedKey, Long.MIN_VALUE) == day) return
        prefs.edit().putLong(ClosedKey, day).commit()
        val rows = calendarDao.forDay(day)
        val second = rows.filter { it.block == TaskSleep && it.state == TaskLive }
        val marked = prefs.getLong(MarkDayKey, Long.MIN_VALUE) == day
        val firstHad = marked && prefs.getBoolean(MarkFirstHadKey, false)
        val firstGreen = marked && prefs.getBoolean(MarkFirstGreenKey, false)
        val routine = routineComplete(
            morningState.value.items,
            morningState.value.checkDay,
            morningState.value.checkedIds,
            day
        ) || (marked && prefs.getBoolean(MarkRoutineKey, false))
        val anyDone = rows.any { it.state != TaskDeleted && it.done }
        if (earnsRedStar(firstHad, firstGreen, second.isNotEmpty(), stageWasGreen(second), routine, anyDone)) {
            val next = redStarState.value + day
            redStarState.value = next
            prefs.edit().putString(RedStarsKey, next.joinToString(",")).apply()
        }
    }

    fun dismissDayReport() {
        val day = reportState.value ?: return
        reportState.value = null
        prefs.edit().remove(ReportPendingKey).putLong(ReportSeenKey, day).apply()
    }

    private fun offerReport(day: Long) {
        if (prefs.getLong(ReportSeenKey, Long.MIN_VALUE) == day) return
        reportState.value = day
        prefs.edit().putLong(ReportPendingKey, day).apply()
    }

    private suspend fun rollTasks(now: LocalDateTime, close: StageClose? = null) {
        taskRoll.withLock {
            val entries = calendarDao.all()
            var changed = false
            entries.forEach { task ->
                when (val shift = taskShift(task, now, close)) {
                    TaskShift.Stay -> Unit
                    TaskShift.Archive -> {
                        calendarDao.setState(task.id, TaskKept)
                        CalendarReminders.cancel(appContext, task.id)
                        changed = true
                    }
                    is TaskShift.Move -> if (shift.block != task.block) {
                        val notify = shift.block != TaskBacklog && task.notify
                        calendarDao.moveBlock(task.id, shift.block, notify)
                        if (!notify) CalendarReminders.cancel(appContext, task.id)
                        changed = true
                    }
                }
            }
            if (changed) DayWidget.refresh(appContext)
        }
    }

    private fun rollKey(now: LocalDateTime): String {
        val cycle = stageDay(now)
        val evening = now.toLocalDate() > cycle || !now.isBefore(cycle.atTime(EveningHour, 0))
        return "$cycle-${if (evening) "evening" else "day"}"
    }

    fun toggleLook() {
        val next = !lookState.value
        lookState.value = next
        DayPlan.writeColorful(prefs, next)
    }

    fun commentTask(id: Long, comment: String) {
        if (id <= 0L) return
        val notes = comment.trim().take(400)
        viewModelScope.launch(Dispatchers.IO) {
            calendarDao.setComment(id, notes)
        }
    }

    fun updateTask(task: CalendarEntry, text: String, detail: String, sport: TaskSport = task.sport()) {
        val clean = text.trim().take(400)
        if (task.id <= 0L || clean.isEmpty()) return
        val notes = detail.trim().take(400)
        val mark = sport.activity.trim().take(80)
        viewModelScope.launch(Dispatchers.IO) {
            val types = workoutTypesDao.all()
            val kg = bodyKg()
            if (!taskSportReady(sport.copy(activity = mark), types, kg)) return@launch
            val current = calendarDao.byId(task.id) ?: return@launch
            calendarDao.update(
                task.id,
                clean,
                task.color,
                task.notify,
                task.minute,
                task.block,
                current.done,
                notes,
                mark,
                sport.minutes.coerceAtLeast(0),
                sport.kcal.coerceAtLeast(0),
                sport.amount.coerceAtLeast(0),
                sport.sets.coerceAtLeast(0),
                sport.fields.trim().take(400)
            )
            val saved = current.copy(
                text = clean,
                detail = notes,
                activity = mark,
                activityMinutes = sport.minutes.coerceAtLeast(0),
                activityKcal = sport.kcal.coerceAtLeast(0),
                activityAmount = sport.amount.coerceAtLeast(0),
                activitySets = sport.sets.coerceAtLeast(0),
                activityFields = sport.fields.trim().take(400)
            )
            if (current.done) {
                if (mark.isBlank()) clearTaskWorkout(saved) else recordTaskWorkout(saved)
            }
            if (task.notify) {
                CalendarReminders.schedule(appContext, saved)
            }
            DayWidget.refresh(appContext)
        }
    }

    fun deleteTask(id: Long) {
        if (id <= 0L) return
        viewModelScope.launch(Dispatchers.IO) {
            calendarDao.byId(id)?.let { clearTaskWorkout(it) }
            calendarDao.setDone(id, false, 0L, TaskLive)
            calendarDao.moveBlock(id, TaskBacklog, false)
            CalendarReminders.cancel(appContext, id)
            DayWidget.refresh(appContext)
        }
    }

    fun removeTask(id: Long) {
        if (id <= 0L) return
        viewModelScope.launch(Dispatchers.IO) {
            calendarDao.byId(id)?.let { clearTaskWorkout(it) }
            calendarDao.deleteById(id)
            CalendarReminders.cancel(appContext, id)
            DayWidget.refresh(appContext)
        }
    }

    private suspend fun bodyKg(): Double {
        val tenths = weighInsDao.latest()?.tenths ?: startWeightState.value
        return tenths / 10.0
    }

    private suspend fun recordTaskWorkout(task: CalendarEntry): Boolean {
        val built = taskWorkout(task.sport(), workoutTypesDao.all(), bodyKg())
        if (task.activity.isBlank()) return true
        if (built == null) return false
        val day = LocalDate.ofEpochDay(task.day)
        val moment = if (day == LocalDate.now()) LocalDateTime.now() else day.atTime(12, 0)
        val doneAt = moment.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        if (task.workoutId > 0L) workoutsDao.deleteById(task.workoutId)
        val workoutId = workoutsDao.insert(
            Workout(
                kind = built.kind,
                minutes = built.minutes,
                kcal = built.kcal,
                amount = built.amount,
                sets = built.sets,
                doneAt = doneAt,
                details = built.details
            )
        )
        calendarDao.setWorkout(task.id, workoutId)
        return true
    }

    private suspend fun clearTaskWorkout(task: CalendarEntry) {
        if (task.workoutId > 0L) workoutsDao.deleteById(task.workoutId)
        if (task.workoutId != 0L) calendarDao.setWorkout(task.id, 0L)
    }

    private fun rememberRoutineTime(day: Long, done: Boolean) {
        val current = routineAtState.value
        val next = if (done) {
            if (day in current) current else current + (day to System.currentTimeMillis())
        } else {
            current - day
        }
        if (next == current) return
        routineAtState.value = next
        DayPlan.writeRoutineAt(prefs, next)
    }

    private suspend fun rememberPastRoutineTimes() {
        val stored = routineAtState.value.toMutableMap()
        val zone = ZoneId.systemDefault()
        workoutsDao.all().forEach { workout ->
            if (!workout.details.startsWith("ritual:") || workout.doneAt <= 0L) return@forEach
            val day = java.time.Instant.ofEpochMilli(workout.doneAt).atZone(zone).toLocalDate().toEpochDay()
            val known = stored[day]
            if (known == null || workout.doneAt < known) stored[day] = workout.doneAt
        }
        if (stored == routineAtState.value) return
        routineAtState.value = stored
        DayPlan.writeRoutineAt(prefs, stored)
    }

    private fun saveSession(session: DaySession) {
        sessionState.value = session
        DayPlan.writeSession(prefs, session)
    }

    fun toggleRitual(id: Long) {
        val today = stageDay(LocalDateTime.now()).toEpochDay()
        val current = morningState.value
        if (current.items.none { it.id == id }) return
        val base = if (current.checkDay == today) current.checkedIds else emptySet()
        val checked = if (id in base) base - id else base + id
        val complete = routineComplete(current.items, today, checked, today)
        val next = current.copy(
            checkDay = today,
            checkedIds = checked,
            routineDoneDay = if (complete) today else Long.MIN_VALUE
        )
        morningState.value = next
        DayPlan.write(prefs, next)
        rememberRoutineTime(today, complete)
        if (complete) {
            viewModelScope.launch(Dispatchers.IO) { applyRoutine(stageDay(LocalDateTime.now())) }
        }
        DayWidget.refresh(appContext)
    }

    fun saveMorning(items: List<RitualItem>, minute: Int, timerMinutes: Int) {
        val current = morningState.value
        var nextId = current.nextId
        val saved = items.mapNotNull { item ->
            val text = item.text.trim().take(200)
            if (text.isEmpty()) return@mapNotNull null
            val id = if (item.id > 0L) item.id else {
                val fresh = nextId
                nextId += 1
                fresh
            }
            item.copy(id = id, text = text, detail = item.detail.trim().take(400))
        }
        val ids = saved.map { it.id }.toSet()
        val checked = current.checkedIds.filter { it in ids }.toSet()
        val today = stageDay(LocalDateTime.now()).toEpochDay()
        val complete = routineComplete(saved, current.checkDay, checked, today)
        val next = current.copy(
            items = saved,
            nextId = nextId,
            checkedIds = checked,
            morningMinute = minute.coerceIn(0, 1439),
            timerMinutes = timerMinutes.coerceIn(1, 180),
            routineDoneDay = if (complete) today else Long.MIN_VALUE
        )
        morningState.value = next
        DayPlan.write(prefs, next)
        rememberRoutineTime(today, complete)
        DayPlan.schedule(appContext)
        DayWidget.refresh(appContext)
    }

    private fun restoreMorning(items: List<String>?, minute: Int?, timer: Int?) {
        val current = morningState.value
        val saved = mutableListOf<RitualItem>()
        var id = 1L
        if (items != null) {
            items.forEach { raw ->
                val text = raw.trim().take(200)
                if (text.isNotEmpty()) {
                    saved += RitualItem(id, text)
                    id += 1
                }
            }
        }
        val next = current.copy(
            items = if (items == null) current.items else saved,
            nextId = if (items == null) current.nextId else id,
            checkedIds = if (items == null) current.checkedIds else emptySet(),
            checkDay = if (items == null) current.checkDay else Long.MIN_VALUE,
            morningMinute = minute?.coerceIn(0, 1439) ?: current.morningMinute,
            timerMinutes = timer?.coerceIn(1, 180) ?: current.timerMinutes
        )
        morningState.value = next
        DayPlan.write(prefs, next)
        DayPlan.schedule(appContext)
        DayWidget.refresh(appContext)
    }

    fun saveMonthNote(month: YearMonth, text: String) {
        val key = month.toString()
        val clean = text.trim().take(2000)
        viewModelScope.launch(Dispatchers.IO) {
            if (clean.isEmpty()) monthNoteDao.delete(key)
            else monthNoteDao.upsert(MonthNote(month = key, text = clean))
        }
    }

    fun add(name: String, kcal: Int, grams: Int, kcalPer100g: Int, day: LocalDate) {
        val moment = if (day == LocalDate.now()) {
            LocalDateTime.now()
        } else {
            day.atTime(12, 0)
        }
        viewModelScope.launch {
            dao.insert(
                FoodEntry(
                    name = name.trim(),
                    kcal = kcal,
                    eatenAt = moment.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
                    grams = grams.coerceAtLeast(0),
                    kcalPer100g = kcalPer100g.coerceAtLeast(0)
                )
            )
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch { dao.deleteById(id) }
    }

    fun update(id: Long, name: String, kcal: Int, grams: Int, kcalPer100g: Int) {
        val clean = name.trim()
        if (id <= 0L || clean.isEmpty() || kcal <= 0) return
        viewModelScope.launch {
            dao.update(id, clean, kcal, grams.coerceAtLeast(0), kcalPer100g.coerceAtLeast(0))
        }
    }

    fun saveFavorite(name: String, grams: Int, kcal: Int) {
        val clean = name.trim()
        if (clean.isEmpty() || kcal <= 0 || grams < 0) return
        viewModelScope.launch {
            val exists = favoritesDao.all().any {
                it.name.equals(clean, ignoreCase = true) && it.grams == grams
            }
            if (!exists) {
                favoritesDao.insert(Favorite(name = clean, grams = grams, kcal = kcal))
            }
        }
    }

    fun deleteFavorite(id: Long) {
        viewModelScope.launch { favoritesDao.deleteById(id) }
    }

    fun addWorkoutType(name: String, labels: List<String>) {
        val clean = name.trim()
        val fields = labels.map { it.trim() }.filter { it.isNotBlank() }
        if (clean.isBlank() || fields.isEmpty()) return
        viewModelScope.launch {
            workoutTypesDao.insert(WorkoutType(name = clean, fields = labelsJson(fields)))
        }
    }

    fun updateWorkoutType(id: Long, name: String, labels: List<String>) {
        val clean = name.trim()
        val fields = labels.map { it.trim() }.filter { it.isNotBlank() }
        if (id <= 0L || clean.isBlank() || fields.isEmpty()) return
        viewModelScope.launch {
            workoutTypesDao.update(id, clean, labelsJson(fields))
        }
    }

    fun deleteWorkoutType(id: Long) {
        viewModelScope.launch { workoutTypesDao.deleteById(id) }
    }

    fun addCustomWorkout(typeId: Long, day: LocalDate, minutes: Int, kcal: Int, details: String) {
        if (typeId <= 0L || details.isBlank()) return
        val moment = if (day == LocalDate.now()) LocalDateTime.now() else day.atTime(12, 0)
        viewModelScope.launch {
            workoutsDao.insert(
                Workout(
                    kind = "custom:$typeId",
                    minutes = minutes.coerceAtLeast(0),
                    kcal = kcal.coerceAtLeast(0),
                    amount = 0,
                    sets = 0,
                    doneAt = moment.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
                    details = details
                )
            )
        }
    }

    fun addWorkout(kind: WorkoutKind, day: LocalDate, minutes: Int, kcal: Int, amount: Int, sets: Int) {
        if (kcal <= 0) return
        val moment = if (day == LocalDate.now()) LocalDateTime.now() else day.atTime(12, 0)
        viewModelScope.launch {
            workoutsDao.insert(
                Workout(
                    kind = kind.key,
                    minutes = minutes.coerceAtLeast(0),
                    kcal = kcal,
                    amount = amount.coerceAtLeast(0),
                    sets = sets.coerceAtLeast(0),
                    doneAt = moment.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                )
            )
        }
    }

    fun deleteWorkout(id: Long) {
        viewModelScope.launch { workoutsDao.deleteById(id) }
    }

    fun updateWorkout(id: Long, minutes: Int, kcal: Int, amount: Int, sets: Int, details: String) {
        if (id <= 0L || kcal < 0) return
        viewModelScope.launch {
            workoutsDao.update(
                id,
                minutes.coerceAtLeast(0),
                kcal,
                amount.coerceAtLeast(0),
                sets.coerceAtLeast(0),
                details
            )
        }
    }

    fun logWeight(day: LocalDate, tenths: Int) {
        if (tenths !in 300..3000) return
        val zone = ZoneId.systemDefault()
        val start = day.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val moment = if (day == LocalDate.now()) {
            LocalDateTime.now()
        } else {
            day.atTime(8, 0)
        }.atZone(zone).toInstant().toEpochMilli()
        viewModelScope.launch {
            val existing = weighInsDao.onDay(start, end)
            if (existing == null) {
                weighInsDao.insert(WeighIn(tenths = tenths, weighedAt = moment))
            } else {
                weighInsDao.updateTenths(existing.id, tenths)
            }
            applyBasal(tenths)
        }
    }

    fun deleteWeight(id: Long) {
        viewModelScope.launch {
            weighInsDao.deleteById(id)
            applyBasal()
        }
    }

    fun setWeightAnchors(startTenths: Int, goalTenths: Int) {
        val start = startTenths.coerceIn(300, 3000)
        val goal = goalTenths.coerceIn(300, 3000)
        startWeightState.value = start
        goalWeightState.value = goal
        prefs.edit().putInt(StartWeightKey, start).putInt(GoalWeightKey, goal).apply()
        viewModelScope.launch { applyBasal() }
    }

    suspend fun findBarcode(code: String): BarcodeLookup {
        val clean = code.filter(Char::isDigit)
        if (clean.isEmpty()) return BarcodeLookup(null)
        val saved = barcodeFoodDao.byCode(clean)
        if (saved != null) {
            return BarcodeLookup(FoundProduct(saved.name, saved.kcalPer100g, saved.code))
        }
        return FoodLookup.byBarcode(clean, foodBaseKeyState.value)
    }

    fun rememberBarcode(code: String, name: String, kcalPer100g: Int) {
        val clean = code.filter(Char::isDigit)
        val title = name.trim()
        if (clean.isEmpty() || title.isEmpty() || kcalPer100g <= 0) return
        viewModelScope.launch(Dispatchers.IO) {
            val existing = barcodeFoodDao.byCode(clean)
            if (existing == null) {
                barcodeFoodDao.insert(BarcodeFood(code = clean, name = title, kcalPer100g = kcalPer100g))
            } else {
                barcodeFoodDao.update(clean, title, kcalPer100g)
            }
        }
    }

    fun setFoodBaseKey(key: String) {
        val clean = key.trim()
        foodBaseKeyState.value = clean
        prefs.edit().putString(FoodBaseKey, clean).apply()
    }

    fun setGeminiKey(key: String) {
        val clean = key.trim()
        geminiKeyState.value = clean
        prefs.edit().putString(GeminiKey, clean).apply()
    }

    fun setTheme(mode: String) {
        val clean = savedTheme(mode)
        themeState.value = clean
        prefs.edit().putString(ThemeKey, clean).apply()
    }

    fun setStarRules(ellipticalMinutes: Int, pages: Int, pushups: Int) {
        val rules = StarRules(
            ellipticalMinutes = ellipticalMinutes.coerceIn(1, 999),
            pages = pages.coerceIn(1, 999),
            pushups = pushups.coerceIn(1, 999)
        )
        starState.value = rules
        prefs.edit()
            .putInt(StarEllipticalKey, rules.ellipticalMinutes)
            .putInt(StarPagesKey, rules.pages)
            .putInt(StarPushupsKey, rules.pushups)
            .apply()
    }

    suspend fun askGemini(code: String): GeminiAnswer = GeminiLookup.ask(code, geminiKeyState.value)

    fun setBody(male: Boolean, heightCm: Int, ageYears: Int) {
        val height = heightCm.coerceIn(120, 230)
        val age = ageYears.coerceIn(10, 100)
        maleState.value = male
        heightState.value = height
        ageState.value = age
        prefs.edit().putBoolean(MaleKey, male).putInt(HeightKey, height).putInt(AgeKey, age).apply()
        viewModelScope.launch { applyBasal() }
    }

    private suspend fun applyBasal(weightTenths: Int? = null) {
        val tenths = weightTenths ?: weighInsDao.latest()?.tenths ?: startWeightState.value
        val kcal = basalKcal(
            weightKg = tenths / 10.0,
            male = maleState.value,
            heightCm = heightState.value,
            ageYears = ageState.value
        ) ?: return
        setGoal(kcal)
    }

    private fun seedWeights() {
        if (!prefs.contains(StartWeightKey)) {
            prefs.edit().putInt(StartWeightKey, DefaultStartTenths).putInt(GoalWeightKey, DefaultGoalTenths).apply()
        }
    }

    fun setGoal(kcal: Int) {
        rememberGoal(kcal)
    }

    private fun rememberGoal(kcal: Int) {
        val value = kcal.coerceIn(1, 20_000)
        val previous = goalState.value.coerceIn(1, 20_000)
        val today = LocalDate.now().toEpochDay()
        val stored = goalHistoryState.value
        val next = when {
            stored.isEmpty() && value == previous -> stored
            stored.isEmpty() -> listOf(GoalMark(0L, previous), GoalMark(today, value))
                .distinctBy { it.day }
                .sortedBy { it.day }
            stored.maxBy { it.day }.kcal == value -> stored
            else -> (stored.filterNot { it.day == today } + GoalMark(today, value)).sortedBy { it.day }
        }
        goalState.value = value
        goalHistoryState.value = next
        val editor = prefs.edit().putInt(GoalKey, value)
        if (next.isNotEmpty()) editor.putString(GoalHistoryKey, encodeGoalHistory(next))
        editor.apply()
    }

    fun replaceAll(backup: DiaryBackup) {
        viewModelScope.launch(Dispatchers.IO) {
            diaryWriteMutex.withLock {
                FatSecretHistory.markImported(prefs)
                dao.deleteAll()
                if (backup.entries.isNotEmpty()) {
                    dao.insertAll(backup.entries.map { it.copy(id = 0) })
                }
                backup.goal?.let { rememberGoal(it) }
                val workouts = backup.workouts
                if (workouts != null) {
                    workoutsDao.deleteAll()
                    if (workouts.isNotEmpty()) {
                        workoutsDao.insertAll(workouts.map { it.copy(id = 0) })
                    }
                }
                val workoutTypes = backup.workoutTypes
                if (workoutTypes != null) {
                    workoutTypesDao.deleteAll()
                    if (workoutTypes.isNotEmpty()) {
                        workoutTypesDao.insertAll(workoutTypes)
                    }
                }
                backup.favorites?.let { items ->
                    favoritesDao.deleteAll()
                    if (items.isNotEmpty()) favoritesDao.insertAll(items.map { it.copy(id = 0) })
                }
                backup.weighIns?.let { items ->
                    weighInsDao.deleteAll()
                    if (items.isNotEmpty()) weighInsDao.insertAll(items.map { it.copy(id = 0) })
                }
                backup.barcodes?.let { items ->
                    barcodeFoodDao.deleteAll()
                    if (items.isNotEmpty()) barcodeFoodDao.insertAll(items.map { it.copy(id = 0) })
                }
                backup.calendar?.let { items ->
                    calendarDao.notifying().forEach { CalendarReminders.cancel(appContext, it.id) }
                    calendarDao.deleteAll()
                    items.forEach { entry ->
                        val id = calendarDao.insert(entry.copy(id = 0, workoutId = 0))
                        val stored = entry.copy(id = id)
                        if (stored.notify) CalendarReminders.schedule(appContext, stored)
                    }
                }
                backup.monthNotes?.let { items ->
                    monthNoteDao.deleteAll()
                    if (items.isNotEmpty()) monthNoteDao.upsertAll(items)
                }
                backup.goalHistory?.let { marks ->
                    goalHistoryState.value = marks
                    prefs.edit().putString(GoalHistoryKey, encodeGoalHistory(marks)).apply()
                }
                backup.starRules?.let { setStarRules(it.ellipticalMinutes, it.pages, it.pushups) }
                if (backup.ritual != null || backup.morningMinute != null || backup.timerMinutes != null) {
                    restoreMorning(backup.ritual, backup.morningMinute, backup.timerMinutes)
                }
                backup.theme?.let { setTheme(it) }
                val editor = prefs.edit()
                backup.male?.let { maleState.value = it; editor.putBoolean(MaleKey, it) }
                backup.heightCm?.let { heightState.value = it; editor.putInt(HeightKey, it) }
                backup.ageYears?.let { ageState.value = it; editor.putInt(AgeKey, it) }
                backup.startWeight?.let { startWeightState.value = it; editor.putInt(StartWeightKey, it) }
                backup.goalWeight?.let { goalWeightState.value = it; editor.putInt(GoalWeightKey, it) }
                editor.apply()
                applyBasal()
            }
        }
    }

    companion object {
        private const val GoalKey = "daily_goal"
        private const val GoalHistoryKey = "goal_history"

        private fun decodeGoalHistory(raw: String?): List<GoalMark> {
            if (raw.isNullOrBlank()) return emptyList()
            return raw.split(',').mapNotNull { part ->
                val bits = part.split(':')
                if (bits.size != 2) return@mapNotNull null
                val day = bits[0].toLongOrNull() ?: return@mapNotNull null
                val kcal = bits[1].toIntOrNull()?.takeIf { it > 0 } ?: return@mapNotNull null
                GoalMark(day, kcal)
            }.sortedBy { it.day }
        }

        private fun encodeGoalHistory(marks: List<GoalMark>): String =
            marks.joinToString(",") { "${it.day}:${it.kcal}" }
        private const val StartWeightKey = "start_weight_tenths"
        private const val GoalWeightKey = "goal_weight_tenths"
        private const val MaleKey = "sex_male"
        private const val HeightKey = "height_cm"
        private const val AgeKey = "age_years"
        private const val FoodBaseKey = "foodbase_key"
        private const val GeminiKey = "gemini_key"
        private const val ThemeKey = "theme_mode"
        private const val ReportPendingKey = "day_report_pending"
        private const val ReportSeenKey = "day_report_seen"
        private const val MarkDayKey = "stage_mark_day"
        private const val MarkFirstHadKey = "stage_mark_first_had"
        private const val MarkFirstGreenKey = "stage_mark_first_green"
        private const val MarkRoutineKey = "stage_mark_routine"
        private const val ClosedKey = "stage_closed_day"
        private const val RedStarsKey = "red_star_days"

        private fun readRedStars(prefs: SharedPreferences): Set<Long> =
            prefs.getString(RedStarsKey, null).orEmpty().split(',').mapNotNull { it.toLongOrNull() }.toSet()

        private fun readReport(prefs: SharedPreferences): Long? {
            val day = prefs.getLong(ReportPendingKey, Long.MIN_VALUE)
            if (day == Long.MIN_VALUE || day == prefs.getLong(ReportSeenKey, Long.MIN_VALUE)) return null
            return day
        }
        private const val StarEllipticalKey = "star_elliptical"
        private const val StarPagesKey = "star_pages"
        private const val StarPushupsKey = "star_pushups"

        private fun readStar(prefs: SharedPreferences): StarRules = StarRules(
            ellipticalMinutes = prefs.getInt(StarEllipticalKey, 30).coerceIn(1, 999),
            pages = prefs.getInt(StarPagesKey, 30).coerceIn(1, 999),
            pushups = prefs.getInt(StarPushupsKey, 30).coerceIn(1, 999)
        )

        private fun savedTheme(mode: String?): String = when (mode) {
            ThemeLight, ThemeDark -> mode
            else -> ThemeSystem
        }
        private const val DefaultStartTenths = 700
        private const val DefaultGoalTenths = 700
        private const val DefaultHeightCm = 170
        private const val DefaultAge = 30

        fun factory(context: Context): ViewModelProvider.Factory {
            val appContext = context.applicationContext
            return object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val prefs = appContext.getSharedPreferences("calorie", Context.MODE_PRIVATE)
                    @Suppress("UNCHECKED_CAST")
                    val database = CalorieDatabase.get(appContext)
                    return DiaryViewModel(
                        database.entryDao(),
                        database.favoriteDao(),
                        database.workoutDao(),
                        database.weighInDao(),
                        database.barcodeFoodDao(),
                        database.workoutTypeDao(),
                        database.calendarDao(),
                        database.monthNoteDao(),
                        appContext,
                        prefs
                    ) as T
                }
            }
        }
    }
}
