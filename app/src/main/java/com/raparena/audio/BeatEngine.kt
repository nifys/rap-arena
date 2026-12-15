package com.raparena.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.sin

class BeatEngine {
    private var track: AudioTrack? = null
    private var volume = 0.8f

    fun setVolume(value: Float) {
        volume = value.coerceIn(0f, 1f)
        track?.setVolume(volume)
    }

    fun startBattleBeat() {
        stop()
        val sampleRate = 22050
        val beats = 16
        val frames = sampleRate * beats * 60 / 90
        val pcm = ShortArray(frames)
        var step = 0
        val beatFrames = sampleRate * 60 / 90
        repeat(frames) { i ->
            val inBeat = i % beatFrames
            val kick = if (inBeat < sampleRate / 18) sin(2 * PI * (70 - inBeat / 120.0) * i / sampleRate) * (1f - inBeat / (sampleRate / 18f)) else 0.0
            val hat = if (inBeat > beatFrames * 0.5 && inBeat < beatFrames * 0.65) (((i * 1103515245L) % 1000) / 1000.0 - 0.5) * 0.12 else 0.0
            val snare = if (i % beatFrames > beatFrames / 2 && i % beatFrames < beatFrames / 2 + sampleRate / 25) (((i * 12345L) % 997) / 997.0 - 0.5) * 0.22 else 0.0
            val bass = if (step++ % beatFrames < beatFrames) sin(2 * PI * if ((i / beatFrames) % 4 == 0) 55.0 else 65.0 * i / sampleRate) * 0.16 else 0.0
            pcm[i] = ((kick + hat + snare + bass) * 22000).toInt().coerceIn(-32768, 32767).toShort()
        }
        track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(pcm.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
            .apply {
                write(pcm, 0, pcm.size)
                setLoopPoints(0, pcm.size, -1)
                setVolume(volume)
                play()
            }
    }

    fun stop() {
        track?.stop()
        track?.release()
        track = null
    }

    fun release() = stop()
}
