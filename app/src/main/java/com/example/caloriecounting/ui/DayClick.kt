package com.example.caloriecounting.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

object DayClick {
    private const val Rate = 44100
    private const val Key = "day_sound"

    val names = listOf("Стук", "Щелчок", "Пузырь", "Дерево")
    private val clips = listOf(::knock, ::tick, ::bubble, ::wood)
    private val tracks = arrayOfNulls<AudioTrack>(clips.size)

    @Volatile
    var index: Int = 0
        private set

    fun load(context: Context) {
        index = clips.lastIndex
        context.getSharedPreferences("calorie", Context.MODE_PRIVATE).edit().putInt(Key, index).apply()
    }

    fun name(): String = names[index]

    fun next(context: Context): String {
        load(context)
        index = (index + 1) % clips.size
        context.getSharedPreferences("calorie", Context.MODE_PRIVATE).edit().putInt(Key, index).apply()
        play()
        return names[index]
    }

    fun play() {
        val slot = index.coerceIn(0, clips.lastIndex)
        val audio = tracks[slot] ?: build(clips[slot]()).also { tracks[slot] = it }
        try {
            audio.stop()
        } catch (_: IllegalStateException) {
        }
        try {
            audio.reloadStaticData()
        } catch (_: IllegalStateException) {
        }
        audio.play()
    }

    private fun build(pcm: ShortArray): AudioTrack {
        val audio = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(Rate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(pcm.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        audio.write(pcm, 0, pcm.size)
        return audio
    }

    private fun sample(seconds: Double, body: (Double) -> Double): ShortArray {
        val count = (Rate * seconds).toInt()
        return ShortArray(count) { i ->
            val t = i / Rate.toDouble()
            (body(t) * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
    }

    private fun knock() = sample(0.09) { t ->
        sin(2.0 * PI * 110.0 * t) * exp(-18.0 * t) * 0.9
    }

    private fun tick() = sample(0.035) { t ->
        sin(2.0 * PI * 2100.0 * t) * exp(-160.0 * t)
    }

    private fun bubble() = sample(0.14) { t ->
        val freq = 680.0 - 460.0 * (t / 0.14)
        sin(2.0 * PI * freq * t) * exp(-12.0 * t) * 0.7
    }

    private fun wood() = sample(0.05) { t ->
        val noise = ((t * 9973.0) % 1.0) * 2.0 - 1.0
        (noise * 0.45 + sin(2.0 * PI * 240.0 * t) * 0.55) * exp(-55.0 * t)
    }
}
