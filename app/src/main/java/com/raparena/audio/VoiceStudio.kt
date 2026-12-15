package com.raparena.audio

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.media.audiofx.BassBoost
import android.media.audiofx.EnvironmentalReverb
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.PresetReverb
import java.io.File

data class VoiceEffects(
    val pitch: Float = 1f,
    val bassBoost: Boolean = false,
    val radio: Boolean = false,
    val echo: Boolean = false,
    val reverb: Boolean = false,
    val distortion: Boolean = false,
    val robot: Boolean = false,
    val normalize: Boolean = true
)

class VoiceStudio(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var player: MediaPlayer? = null
    var recordingFile: File? = null

    fun startRecording(): Boolean = try {
        val file = File(context.cacheDir, "battle_${System.currentTimeMillis()}.m4a")
        val r = MediaRecorder().apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioEncodingBitRate(128000)
            setAudioSamplingRate(44100)
            setOutputFile(file.absolutePath)
            prepare()
            start()
        }
        recorder = r
        recordingFile = file
        true
    } catch (_: Throwable) { false }

    fun stopRecording() {
        try { recorder?.stop() } catch (_: Throwable) {}
        recorder?.release()
        recorder = null
    }

    fun play(effects: VoiceEffects = VoiceEffects()) {
        val file = recordingFile ?: return
        stopPlayback()
        player = MediaPlayer().apply {
            setDataSource(file.absolutePath)
            prepare()
            val session = audioSessionId
            if (session != 0) {
                if (effects.normalize) LoudnessEnhancer(session).apply {
                    setTargetGain(700); enabled = true
                }
                if (effects.bassBoost) BassBoost(0, session).apply {
                    setStrength(900); enabled = true
                }
                if (effects.reverb) EnvironmentalReverb(0, session).apply {
                    roomLevel = -200
                    reverbLevel = 300
                    decayTime = 3000
                    enabled = true
                } else if (effects.echo) {
                    PresetReverb(0, session).apply {
                        preset = PresetReverb.PRESET_LARGEHALL
                        enabled = true
                    }
                }
                if (effects.robot || effects.radio) {
                    EnvironmentalReverb(0, session).apply {
                        roomLevel = if (effects.radio) -100 else -500
                        reverbLevel = 100
                        enabled = true
                    }
                }
                if (effects.distortion) LoudnessEnhancer(session).apply {
                    setTargetGain(1600); enabled = true
                }
            }
            playbackParams = playbackParams.setPitch(
                when {
                    effects.robot -> 0.72f
                    effects.radio -> 1.12f
                    else -> effects.pitch
                }
            )
            setOnCompletionListener { stopPlayback() }
            start()
        }
    }

    fun stopPlayback() {
        try { player?.stop() } catch (_: Throwable) {}
        player?.release()
        player = null
    }

    fun release() {
        stopPlayback()
        recorder?.release()
        recorder = null
    }
}
