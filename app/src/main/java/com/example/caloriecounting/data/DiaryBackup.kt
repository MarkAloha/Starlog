package com.example.caloriecounting.data

import com.example.caloriecounting.ui.FoodEntry
import com.example.caloriecounting.ui.GoalMark
import com.example.caloriecounting.ui.StarRules
import com.example.caloriecounting.ui.WeighIn
import com.example.caloriecounting.ui.Workout
import com.example.caloriecounting.ui.WorkoutKind
import com.example.caloriecounting.ui.theme.ThemeDark
import com.example.caloriecounting.ui.theme.ThemeLight
import com.example.caloriecounting.ui.theme.ThemeSystem
import org.json.JSONArray
import org.json.JSONObject
import java.time.YearMonth

data class DiaryBackup(
    val goal: Int?,
    val entries: List<FoodEntry>,
    val workouts: List<Workout>?,
    val workoutTypes: List<WorkoutType>? = null,
    val favorites: List<Favorite>? = null,
    val weighIns: List<WeighIn>? = null,
    val barcodes: List<BarcodeFood>? = null,
    val calendar: List<CalendarEntry>? = null,
    val monthNotes: List<MonthNote>? = null,
    val goalHistory: List<GoalMark>? = null,
    val starRules: StarRules? = null,
    val male: Boolean? = null,
    val heightCm: Int? = null,
    val ageYears: Int? = null,
    val startWeight: Int? = null,
    val goalWeight: Int? = null,
    val theme: String? = null,
    val ritual: List<String>? = null,
    val morningMinute: Int? = null,
    val timerMinutes: Int? = null
)

object DiaryBackupCodec {
    private val kinds = WorkoutKind.entries.map { it.key }.toSet()

    fun encode(backup: DiaryBackup): String {
        val foods = JSONArray()
        backup.entries.sortedBy { it.eatenAt }.forEach { entry ->
            foods.put(
                JSONObject()
                    .put("name", entry.name)
                    .put("kcal", entry.kcal)
                    .put("eatenAt", entry.eatenAt)
                    .put("grams", entry.grams)
                    .put("kcalPer100g", entry.kcalPer100g)
            )
        }
        val sport = JSONArray()
        backup.workouts.orEmpty().sortedBy { it.doneAt }.forEach { workout ->
            sport.put(
                JSONObject()
                    .put("kind", workout.kind)
                    .put("minutes", workout.minutes)
                    .put("kcal", workout.kcal)
                    .put("amount", workout.amount)
                    .put("sets", workout.sets)
                    .put("doneAt", workout.doneAt)
                    .put("details", workout.details)
            )
        }
        val types = JSONArray()
        backup.workoutTypes.orEmpty().sortedBy { it.id }.forEach { type ->
            types.put(
                JSONObject()
                    .put("id", type.id)
                    .put("name", type.name)
                    .put("fields", type.fields)
            )
        }
        val favorites = JSONArray()
        backup.favorites.orEmpty().sortedBy { it.name }.forEach { item ->
            favorites.put(
                JSONObject()
                    .put("name", item.name)
                    .put("grams", item.grams)
                    .put("kcal", item.kcal)
            )
        }
        val weights = JSONArray()
        backup.weighIns.orEmpty().sortedBy { it.weighedAt }.forEach { item ->
            weights.put(JSONObject().put("tenths", item.tenths).put("weighedAt", item.weighedAt))
        }
        val barcodes = JSONArray()
        backup.barcodes.orEmpty().sortedBy { it.code }.forEach { item ->
            barcodes.put(
                JSONObject()
                    .put("code", item.code)
                    .put("name", item.name)
                    .put("kcalPer100g", item.kcalPer100g)
            )
        }
        val calendar = JSONArray()
        backup.calendar.orEmpty().sortedWith(compareBy({ it.day }, { it.id })).forEach { item ->
            calendar.put(
                JSONObject()
                    .put("day", item.day)
                    .put("text", item.text)
                    .put("color", item.color)
                    .put("notify", item.notify)
                    .put("minute", item.minute)
                    .put("block", item.block)
                    .put("origin", item.origin)
                    .put("done", item.done)
                    .put("doneAt", item.doneAt)
                    .put("state", item.state)
                    .put("detail", item.detail)
                    .put("comment", item.comment)
                    .put("postponed", item.postponed)
                    .put("activity", item.activity)
                    .put("activityMinutes", item.activityMinutes)
                    .put("activityKcal", item.activityKcal)
                    .put("activityAmount", item.activityAmount)
                    .put("activitySets", item.activitySets)
                    .put("activityFields", item.activityFields)
            )
        }
        val months = JSONArray()
        backup.monthNotes.orEmpty().sortedBy { it.month }.forEach { item ->
            months.put(JSONObject().put("month", item.month).put("text", item.text))
        }
        val history = JSONArray()
        backup.goalHistory.orEmpty().sortedBy { it.day }.forEach { item ->
            history.put(JSONObject().put("day", item.day).put("kcal", item.kcal))
        }
        val star = backup.starRules
        val root = JSONObject()
            .put("version", 3)
            .put("goal", backup.goal ?: 0)
            .put("entries", foods)
            .put("workouts", sport)
            .put("workoutTypes", types)
            .put("favorites", favorites)
            .put("weighIns", weights)
            .put("barcodes", barcodes)
            .put("calendar", calendar)
            .put("monthNotes", months)
            .put("goalHistory", history)
        if (star != null) {
            root.put(
                "star",
                JSONObject()
                    .put("elliptical", star.ellipticalMinutes)
                    .put("pages", star.pages)
                    .put("pushups", star.pushups)
            )
        }
        backup.male?.let { root.put("male", it) }
        backup.heightCm?.let { root.put("heightCm", it) }
        backup.ageYears?.let { root.put("ageYears", it) }
        backup.startWeight?.let { root.put("startWeight", it) }
        backup.goalWeight?.let { root.put("goalWeight", it) }
        backup.theme?.let { root.put("theme", it) }
        backup.ritual?.let { items ->
            val ritual = JSONArray()
            items.forEach { ritual.put(it) }
            root.put("ritual", ritual)
        }
        backup.morningMinute?.let { root.put("morningMinute", it) }
        backup.timerMinutes?.let { root.put("timerMinutes", it) }
        return root.toString(2)
    }

    fun decode(text: String): DiaryBackup? {
        val root = try {
            JSONObject(text)
        } catch (_: Exception) {
            return null
        }
        val version = root.optInt("version", 1)
        if (version !in 1..3) return null
        val array = root.optJSONArray("entries") ?: return null
        val goal = root.optInt("goal", -1).takeIf { it in 1..20_000 }
        val entries = buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: return null
                val name = item.optString("name").trim()
                val kcal = item.optInt("kcal", -1)
                val eatenAt = item.optLong("eatenAt", 0L)
                if (name.isBlank() || kcal <= 0 || eatenAt <= 0L) return null
                add(
                    FoodEntry(
                        name = name,
                        kcal = kcal,
                        eatenAt = eatenAt,
                        grams = item.optInt("grams", 0).coerceAtLeast(0),
                        kcalPer100g = item.optInt("kcalPer100g", 0).coerceAtLeast(0)
                    )
                )
            }
        }
        val workouts = if (version == 1 || !root.has("workouts")) {
            null
        } else {
            decodeWorkouts(root.optJSONArray("workouts") ?: return null) ?: return null
        }
        val workoutTypes = if (!root.has("workoutTypes")) {
            null
        } else {
            decodeTypes(root.optJSONArray("workoutTypes") ?: return null) ?: return null
        }
        return DiaryBackup(
            goal = goal,
            entries = entries,
            workouts = workouts,
            workoutTypes = workoutTypes,
            favorites = if (root.has("favorites")) {
                decodeFavorites(root.optJSONArray("favorites") ?: return null) ?: return null
            } else {
                null
            },
            weighIns = if (root.has("weighIns")) {
                decodeWeights(root.optJSONArray("weighIns") ?: return null) ?: return null
            } else {
                null
            },
            barcodes = if (root.has("barcodes")) {
                decodeBarcodes(root.optJSONArray("barcodes") ?: return null) ?: return null
            } else {
                null
            },
            calendar = if (root.has("calendar")) {
                decodeCalendar(root.optJSONArray("calendar") ?: return null) ?: return null
            } else {
                null
            },
            monthNotes = if (root.has("monthNotes")) {
                decodeMonths(root.optJSONArray("monthNotes") ?: return null) ?: return null
            } else {
                null
            },
            goalHistory = if (root.has("goalHistory")) {
                decodeHistory(root.optJSONArray("goalHistory") ?: return null) ?: return null
            } else {
                null
            },
            starRules = if (root.has("star")) decodeStar(root.optJSONObject("star") ?: return null) ?: return null else null,
            male = if (root.has("male")) root.optBoolean("male") else null,
            heightCm = root.optInt("heightCm", -1).takeIf { root.has("heightCm") && it in 120..230 },
            ageYears = root.optInt("ageYears", -1).takeIf { root.has("ageYears") && it in 10..100 },
            startWeight = root.optInt("startWeight", -1).takeIf { root.has("startWeight") && it in 300..3000 },
            goalWeight = root.optInt("goalWeight", -1).takeIf { root.has("goalWeight") && it in 300..3000 },
            theme = root.optString("theme").takeIf { root.has("theme") && it in setOf(ThemeSystem, ThemeLight, ThemeDark) },
            ritual = if (root.has("ritual")) decodeRitual(root.optJSONArray("ritual") ?: return null) else null,
            morningMinute = root.optInt("morningMinute", -1).takeIf { root.has("morningMinute") && it in 0..1439 },
            timerMinutes = root.optInt("timerMinutes", -1).takeIf { root.has("timerMinutes") && it in 1..180 }
        )
    }

    private fun decodeWorkouts(array: JSONArray): List<Workout>? = buildList {
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: return null
            val kind = item.optString("kind")
            val minutes = item.optInt("minutes", -1)
            val kcal = item.optInt("kcal", -1)
            val amount = item.optInt("amount", -1)
            val sets = item.optInt("sets", -1)
            val doneAt = item.optLong("doneAt", 0L)
            val custom = kind.startsWith("custom:") && kind.removePrefix("custom:").toLongOrNull() != null
            if ((!custom && kind !in kinds) || minutes < 0 || amount < 0 || sets < 0 || doneAt <= 0L) {
                return null
            }
            if (custom) {
                if (kcal < 0) return null
            } else if (kcal <= 0) {
                return null
            }
            add(
                Workout(
                    kind = kind,
                    minutes = minutes,
                    kcal = kcal,
                    amount = amount,
                    sets = sets,
                    doneAt = doneAt,
                    details = item.optString("details")
                )
            )
        }
    }

    private fun decodeTypes(array: JSONArray): List<WorkoutType>? = buildList {
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: return null
            val id = item.optLong("id", 0L)
            val name = item.optString("name").trim()
            val fields = item.optString("fields")
            if (id <= 0L || name.isBlank()) return null
            val labels = try {
                JSONArray(fields)
            } catch (_: Exception) {
                return null
            }
            if (labels.length() == 0) return null
            add(WorkoutType(id = id, name = name, fields = fields))
        }
    }

    private fun decodeFavorites(array: JSONArray): List<Favorite>? = buildList {
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: return null
            val name = item.optString("name").trim()
            val grams = item.optInt("grams", -1)
            val kcal = item.optInt("kcal", -1)
            if (name.isBlank() || grams < 0 || kcal <= 0) return null
            add(Favorite(name = name, grams = grams, kcal = kcal))
        }
    }

    private fun decodeWeights(array: JSONArray): List<WeighIn>? = buildList {
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: return null
            val tenths = item.optInt("tenths", -1)
            val weighedAt = item.optLong("weighedAt", 0L)
            if (tenths !in 300..3000 || weighedAt <= 0L) return null
            add(WeighIn(tenths = tenths, weighedAt = weighedAt))
        }
    }

    private fun decodeBarcodes(array: JSONArray): List<BarcodeFood>? = buildList {
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: return null
            val code = item.optString("code").filter(Char::isDigit)
            val name = item.optString("name").trim()
            val kcal = item.optInt("kcalPer100g", -1)
            if (code.isBlank() || name.isBlank() || kcal <= 0) return null
            add(BarcodeFood(code = code, name = name, kcalPer100g = kcal))
        }
    }

    private fun decodeCalendar(array: JSONArray): List<CalendarEntry>? = buildList {
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: return null
            val day = item.optLong("day", Long.MIN_VALUE)
            val text = item.optString("text").trim()
            val color = item.optInt("color", -1)
            if (day == Long.MIN_VALUE || text.isBlank() || color !in 0..9) return null
            val minute = item.optInt("minute", DefaultNotifyMinute)
            val rawBlock = item.optInt("block", TaskDay)
            val block = when (rawBlock) {
                TaskSleep -> TaskSleep
                TaskBacklog -> TaskBacklog
                else -> TaskDay
            }
            val rawState = item.optInt("state", TaskLive)
            val state = when (rawState) {
                TaskKept -> TaskKept
                TaskDeleted -> TaskDeleted
                else -> TaskLive
            }
            val rawOrigin = item.optInt("origin", block)
            val origin = when (rawOrigin) {
                TaskSleep -> TaskSleep
                TaskBacklog -> TaskBacklog
                else -> TaskDay
            }
            add(
                CalendarEntry(
                    day = day,
                    text = text,
                    color = color,
                    notify = item.optBoolean("notify"),
                    minute = if (minute in 0..1439) minute else DefaultNotifyMinute,
                    block = block,
                    origin = origin,
                    done = item.optBoolean("done"),
                    doneAt = item.optLong("doneAt", 0L).coerceAtLeast(0L),
                    state = state,
                    detail = item.optString("detail").trim().take(400),
                    comment = item.optString("comment").trim().take(400),
                    postponed = item.optLong("postponed", 0L).coerceAtLeast(0L),
                    activity = item.optString("activity").trim().take(80),
                    activityMinutes = item.optInt("activityMinutes", 0).coerceAtLeast(0),
                    activityKcal = item.optInt("activityKcal", 0).coerceAtLeast(0),
                    activityAmount = item.optInt("activityAmount", 0).coerceAtLeast(0),
                    activitySets = item.optInt("activitySets", 0).coerceAtLeast(0),
                    activityFields = item.optString("activityFields").trim().take(400)
                )
            )
        }
    }

    private fun decodeRitual(array: JSONArray): List<String> = buildList {
        for (index in 0 until array.length()) {
            val text = array.optString(index).trim()
            if (text.isNotEmpty()) add(text.take(200))
        }
    }

    private fun decodeMonths(array: JSONArray): List<MonthNote>? = buildList {
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: return null
            val month = item.optString("month")
            val text = item.optString("text").trim()
            if (text.isBlank() || runCatching { YearMonth.parse(month) }.isFailure) return null
            add(MonthNote(month = month, text = text))
        }
    }

    private fun decodeHistory(array: JSONArray): List<GoalMark>? = buildList {
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: return null
            val day = item.optLong("day", Long.MIN_VALUE)
            val kcal = item.optInt("kcal", -1)
            if (day == Long.MIN_VALUE || kcal !in 1..20_000) return null
            add(GoalMark(day, kcal))
        }
    }.sortedBy { it.day }

    private fun decodeStar(item: JSONObject): StarRules? {
        val elliptical = item.optInt("elliptical", -1)
        val pages = item.optInt("pages", -1)
        val pushups = item.optInt("pushups", -1)
        if (elliptical !in 1..999 || pages !in 1..999 || pushups !in 1..999) return null
        return StarRules(elliptical, pages, pushups)
    }
}

fun recordsLabel(count: Int): String {
    val mod100 = count % 100
    val mod10 = count % 10
    val word = when {
        mod100 in 11..14 -> "записей"
        mod10 == 1 -> "запись"
        mod10 in 2..4 -> "записи"
        else -> "записей"
    }
    return "$count $word"
}
