package com.example.caloriecounting.ui

import androidx.compose.ui.graphics.Color
import com.example.caloriecounting.data.CalendarEntry
import com.example.caloriecounting.data.RitualItem
import com.example.caloriecounting.data.WorkoutType
import com.example.caloriecounting.data.inputLabels
import androidx.room.Entity
import androidx.room.PrimaryKey
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.roundToInt

@Entity(tableName = "workouts")
data class Workout(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kind: String,
    val minutes: Int,
    val kcal: Int,
    val amount: Int,
    val sets: Int,
    val doneAt: Long,
    val details: String = ""
)

enum class WorkoutKind(
    val key: String,
    val title: String,
    val color: Color
) {
    Elliptical("elliptical", "Эллипсоид", Color(0xFFFFD400)),
    Walk("walk", "Прогулка", Color(0xFF3DDE5A)),
    Pushups("pushups", "Отжимания", Color(0xFFFF4D3A)),
    Pullups("pullups", "Подтягивания", Color(0xFF3AA0FF)),
    Dumbbell("dumbbell", "Гантеля", Color(0xFFFF8F1F)),
    Reading("reading", "Чтение", Color(0xFFC6E15A));

    companion object {
        fun from(key: String): WorkoutKind = entries.firstOrNull { it.key == key } ?: Elliptical
    }
}

fun Workout.kindOf(): WorkoutKind = WorkoutKind.from(kind)

fun Workout.isCustom(): Boolean = kind.startsWith("custom:")

fun Workout.doneOn(): LocalDate =
    Instant.ofEpochMilli(doneAt).atZone(ZoneId.systemDefault()).toLocalDate()

fun Workout.spentSeconds(): Int {
    if (isCustom()) return minutes.coerceAtLeast(0) * 60
    return when (kindOf()) {
        WorkoutKind.Elliptical, WorkoutKind.Walk -> minutes.coerceAtLeast(0) * 60
        WorkoutKind.Pushups -> WorkoutMath.pushupSeconds(amount).takeIf { it > 0 } ?: minutes.coerceAtLeast(0) * 60
        WorkoutKind.Pullups -> WorkoutMath.pullupSeconds(amount).takeIf { it > 0 } ?: minutes.coerceAtLeast(0) * 60
        WorkoutKind.Dumbbell -> WorkoutMath.curlSeconds(sets, amount).takeIf { it > 0 } ?: minutes.coerceAtLeast(0) * 60
        WorkoutKind.Reading -> WorkoutMath.readingSeconds(amount).takeIf { it > 0 } ?: minutes.coerceAtLeast(0) * 60
    }
}

fun Workout.displayTitle(): String {
    if (!isCustom()) return kindOf().title
    return customSession()?.name?.takeIf { it.isNotBlank() } ?: "Своя"
}

fun Workout.displayColor(): Color {
    if (!isCustom()) return kindOf().color
    return customActivityColor(displayTitle())
}

data class TaskActivity(
    val key: String,
    val title: String,
    val color: Color
)

fun customActivityColor(name: String): Color =
    customColors[abs(name.hashCode()) % customColors.size]

fun taskActivities(types: List<WorkoutType>): List<TaskActivity> {
    val built = WorkoutKind.entries.map { TaskActivity(it.key, it.title, it.color) }
    val custom = types.map { type ->
        TaskActivity("custom:${type.id}", type.name, customActivityColor(type.name))
    }
    return built + custom
}

fun taskActivity(key: String, types: List<WorkoutType>): TaskActivity? {
    if (key.isBlank()) return null
    return taskActivities(types).firstOrNull { it.key == key }
}

data class TaskSport(
    val activity: String = "",
    val minutes: Int = 0,
    val kcal: Int = 0,
    val amount: Int = 0,
    val sets: Int = 0,
    val fields: String = ""
)

data class BuiltTaskWorkout(
    val kind: String,
    val minutes: Int,
    val kcal: Int,
    val amount: Int,
    val sets: Int,
    val details: String
)

fun CalendarEntry.sport(): TaskSport = TaskSport(
    activity = activity,
    minutes = activityMinutes,
    kcal = activityKcal,
    amount = activityAmount,
    sets = activitySets,
    fields = activityFields
)

fun encodeActivityFields(values: List<String>): String = values.joinToString("\n") { it.trim() }

fun decodeActivityFields(raw: String): List<String> {
    if (raw.isBlank()) return emptyList()
    return raw.split('\n').map { it.trim() }
}

fun taskWorkout(sport: TaskSport, types: List<WorkoutType>, bodyKg: Double): BuiltTaskWorkout? {
    val key = sport.activity.trim()
    if (key.isBlank()) return null
    val built = WorkoutKind.entries.firstOrNull { it.key == key }
    if (built != null) {
        val measured = measureWorkout(built, sport.minutes, sport.kcal, sport.amount, sport.sets, bodyKg) ?: return null
        return BuiltTaskWorkout(
            kind = built.key,
            minutes = measured.minutes,
            kcal = measured.kcal,
            amount = measured.amount,
            sets = measured.sets,
            details = ""
        )
    }
    if (!key.startsWith("custom:")) return null
    val typeId = key.removePrefix("custom:").toLongOrNull() ?: return null
    val type = types.firstOrNull { it.id == typeId } ?: return null
    val labels = type.inputLabels()
    val values = decodeActivityFields(sport.fields)
    if (labels.isEmpty() || values.size != labels.size) return null
    if (values.any { it.toIntOrNull()?.let { value -> value > 0 } != true }) return null
    val fields = labels.mapIndexed { index, label -> CustomField(label, values[index]) }
    return BuiltTaskWorkout(
        kind = key,
        minutes = fields.sessionMinutes(),
        kcal = fields.sessionKcal(),
        amount = 0,
        sets = 0,
        details = workoutSession(type.name, fields)
    )
}

fun taskSportReady(sport: TaskSport, types: List<WorkoutType>, bodyKg: Double): Boolean =
    sport.activity.isBlank() || taskWorkout(sport, types, bodyKg) != null

fun Workout.detail(): String {
    if (isCustom()) {
        val text = customSession()?.fields.orEmpty().joinToString(" · ") { "${it.label} ${it.value}" }
        return text.ifBlank { if (minutes > 0) "$minutes мин" else "" }
    }
    return when (kindOf()) {
        WorkoutKind.Elliptical -> "$minutes мин"
        WorkoutKind.Walk -> "$minutes мин"
        WorkoutKind.Pushups -> "$amount раз · ${formatDuration(spentSeconds())}"
        WorkoutKind.Pullups -> "$amount раз · ${formatDuration(spentSeconds())}"
        WorkoutKind.Dumbbell -> "$sets × $amount · ${formatDuration(spentSeconds())}"
        WorkoutKind.Reading -> "$amount стр. · ${formatDuration(spentSeconds())}"
    }
}

data class CustomField(val label: String, val value: String)

data class CustomSession(val name: String, val fields: List<CustomField>)

private val customColors = listOf(
    Color(0xFF2EE0D0),
    Color(0xFFFF6A4A),
    Color(0xFF6A8CFF),
    Color(0xFFD06BFF),
    Color(0xFF5CFF8A),
    Color(0xFFFFB020)
)

fun workoutSession(name: String, fields: List<CustomField>): String {
    val array = JSONArray()
    fields.forEach { field ->
        array.put(JSONObject().put("label", field.label).put("value", field.value))
    }
    return JSONObject().put("name", name).put("fields", array).toString()
}

fun Workout.customSession(): CustomSession? {
    if (!isCustom() || details.isBlank()) return null
    val root = try {
        JSONObject(details)
    } catch (_: Exception) {
        return null
    }
    val array = root.optJSONArray("fields") ?: return CustomSession(root.optString("name"), emptyList())
    val parsed = buildList {
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: continue
            val label = item.optString("label").trim()
            if (label.isNotBlank()) add(CustomField(label, item.optString("value").trim()))
        }
    }
    return CustomSession(root.optString("name").trim(), parsed)
}

fun List<CustomField>.sessionKcal(): Int =
    firstOrNull { field ->
        val label = field.label.lowercase()
        label.contains("калор") || label.contains("ккал")
    }?.value?.toIntOrNull()?.coerceAtLeast(0) ?: 0

fun List<CustomField>.sessionMinutes(): Int =
    firstOrNull { it.label.lowercase().contains("мин") }?.value?.toIntOrNull()?.coerceAtLeast(0) ?: 0

data class BuiltWorkout(val minutes: Int, val kcal: Int, val amount: Int, val sets: Int)

fun measureWorkout(
    kind: WorkoutKind,
    minutes: Int,
    kcal: Int,
    amount: Int,
    sets: Int,
    bodyKg: Double
): BuiltWorkout? {
    fun positive(value: Int) = value.takeIf { it > 0 }
    return when (kind) {
        WorkoutKind.Elliptical -> {
            val taken = positive(minutes) ?: return null
            val burned = positive(kcal) ?: return null
            BuiltWorkout(taken, burned, 0, 0)
        }
        WorkoutKind.Walk -> {
            val taken = positive(minutes) ?: return null
            BuiltWorkout(taken, WorkoutMath.walkKcal(taken, bodyKg), 0, 0)
        }
        WorkoutKind.Pushups -> {
            val reps = positive(amount) ?: return null
            BuiltWorkout(WorkoutMath.pushupMinutes(reps), WorkoutMath.pushupKcal(reps, bodyKg), reps, 0)
        }
        WorkoutKind.Pullups -> {
            val reps = positive(amount) ?: return null
            BuiltWorkout(WorkoutMath.pullupMinutes(reps), WorkoutMath.pullupKcal(reps, bodyKg), reps, 0)
        }
        WorkoutKind.Dumbbell -> {
            val takenSets = positive(sets) ?: return null
            val reps = positive(amount) ?: return null
            BuiltWorkout(
                WorkoutMath.curlMinutes(takenSets, reps),
                WorkoutMath.curlKcal(takenSets, reps, bodyKg),
                reps,
                takenSets
            )
        }
        WorkoutKind.Reading -> {
            val pages = positive(amount) ?: return null
            BuiltWorkout(WorkoutMath.readingMinutes(pages), WorkoutMath.readingKcal(pages, bodyKg), pages, 0)
        }
    }
}

fun routinePlans(items: List<RitualItem>, checked: Boolean, bodyKg: Double): List<Pair<RitualItem, BuiltWorkout>> {
    if (!checked) return emptyList()
    return items.mapNotNull { item ->
        val kind = WorkoutKind.entries.firstOrNull { it.key == item.workout } ?: return@mapNotNull null
        val built = measureWorkout(kind, item.minutes, item.kcal, item.amount, item.sets, bodyKg) ?: return@mapNotNull null
        item to built
    }
}

object WorkoutMath {
    private const val DefaultBodyKg = 70.0

    fun walkKcal(minutes: Int, bodyKg: Double = DefaultBodyKg): Int = netKcal(met = 3.5, minutes = minutes, bodyKg = bodyKg)

    fun pushupKcal(reps: Int, bodyKg: Double = DefaultBodyKg): Int = netKcal(met = 8.0, minutes = reps * 3.0 / 60.0, bodyKg = bodyKg)

    fun pushupSeconds(reps: Int): Int = reps.coerceAtLeast(0) * 3

    fun pushupMinutes(reps: Int): Int = minutesFrom(pushupSeconds(reps))

    fun pullupKcal(reps: Int, bodyKg: Double = DefaultBodyKg): Int = netKcal(met = 8.0, minutes = reps * 4.0 / 60.0, bodyKg = bodyKg)

    fun pullupSeconds(reps: Int): Int = reps.coerceAtLeast(0) * 4

    fun pullupMinutes(reps: Int): Int = minutesFrom(pullupSeconds(reps))

    fun curlKcal(sets: Int, reps: Int, bodyKg: Double = DefaultBodyKg): Int =
        netKcal(met = 5.0, minutes = sets * reps * 3.0 / 60.0, bodyKg = bodyKg)

    fun curlSeconds(sets: Int, reps: Int): Int {
        if (sets <= 0 || reps <= 0) return 0
        return sets * reps * 4 + (sets - 1) * 60
    }

    fun curlMinutes(sets: Int, reps: Int): Int = minutesFrom(curlSeconds(sets, reps))

    fun readingKcal(pages: Int, bodyKg: Double = DefaultBodyKg): Int = netKcal(met = 1.3, minutes = pages * 2.0, bodyKg = bodyKg)

    fun readingSeconds(pages: Int): Int = pages.coerceAtLeast(0) * 120

    fun readingMinutes(pages: Int): Int = minutesFrom(readingSeconds(pages))

    private fun minutesFrom(seconds: Int): Int =
        if (seconds <= 0) 0 else (seconds / 60.0).roundToInt().coerceAtLeast(1)

    private fun netKcal(met: Double, minutes: Double, bodyKg: Double): Int {
        if (minutes <= 0.0) return 0
        val kg = bodyKg.coerceIn(30.0, 300.0)
        return ((met - 1.0) * kg * minutes / 60.0).roundToInt().coerceAtLeast(1)
    }

    private fun netKcal(met: Double, minutes: Int, bodyKg: Double): Int = netKcal(met, minutes.toDouble(), bodyKg)
}

fun formatMinutes(minutes: Int): String = formatDuration(minutes.coerceAtLeast(0) * 60)

fun formatDuration(seconds: Int): String {
    if (seconds <= 0) return "0 мин"
    if (seconds < 60) return "$seconds сек"
    val minutes = seconds / 60
    val rest = seconds % 60
    if (minutes < 60) return if (rest == 0) "$minutes мин" else "$minutes мин $rest сек"
    val hours = minutes / 60
    val minRest = minutes % 60
    return if (minRest == 0) "$hours ч" else "$hours ч $minRest мин"
}
