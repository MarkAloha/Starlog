package com.example.caloriecounting.ui

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

object DayClick {
    private const val Rate = 44100
    private val pcm: ShortArray = ShortArray((Rate * 0.06).toInt()) { index ->
        val t = index / Rate.toDouble()
        val body = sin(2.0 * PI * 320.0 * t) * exp(-34.0 * t)
        val tick = sin(2.0 * PI * 920.0 * t) * exp(-80.0 * t)
        ((body * 0.62 + tick * 0.38) * Short.MAX_VALUE).toInt()
            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            .toShort()
    }

    @Volatile
    private var track: AudioTrack? = null

    fun play() {
        val audio = track ?: build().also { track = it }
        try {
            audio.stop()
        } catch (_: IllegalStateException) {
        }
        audio.reloadStaticData()
        audio.play()
    }

    private fun build(): AudioTrack {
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
}
