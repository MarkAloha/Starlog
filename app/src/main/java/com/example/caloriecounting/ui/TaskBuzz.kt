package com.example.caloriecounting.ui

import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator

object TaskBuzz {
    val names = listOf("Яркая", "Тик", "Щелчок", "Двойной", "Тяжёлый", "Волна")
    private const val Key = "task_buzz_bright"

    fun name(context: Context): String = names[read(context)]

    fun play(context: Context) {
        val vibrator = context.getSystemService(Vibrator::class.java) ?: return
        vibrator.vibrate(effect(read(context), vibrator))
    }

    fun next(context: Context): String {
        val prefs = context.getSharedPreferences("calorie", Context.MODE_PRIVATE)
        val index = (read(context) + 1) % names.size
        prefs.edit().putInt(Key, index).apply()
        play(context)
        return names[index]
    }

    private fun read(context: Context): Int {
        val stored = context.getSharedPreferences("calorie", Context.MODE_PRIVATE).getInt(Key, 0)
        return stored.coerceIn(0, names.lastIndex)
    }

    private fun effect(index: Int, vibrator: Vibrator): VibrationEffect = when (index) {
        0 -> bright(vibrator)
        1 -> VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
        3 -> VibrationEffect.createPredefined(VibrationEffect.EFFECT_DOUBLE_CLICK)
        4 -> VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK)
        5 -> VibrationEffect.createWaveform(
            longArrayOf(0, 18, 36, 22),
            intArrayOf(0, 255, 0, 140),
            -1
        )
        else -> VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
    }

    private fun bright(vibrator: Vibrator): VibrationEffect {
        val click = VibrationEffect.Composition.PRIMITIVE_CLICK
        val tick = VibrationEffect.Composition.PRIMITIVE_TICK
        if (vibrator.areAllPrimitivesSupported(click, tick)) {
            return VibrationEffect.startComposition()
                .addPrimitive(click, 0.55f)
                .addPrimitive(tick, 1f, 40)
                .compose()
        }
        return VibrationEffect.createWaveform(
            longArrayOf(0, 14, 36, 20),
            intArrayOf(0, 150, 0, 255),
            -1
        )
    }
}
