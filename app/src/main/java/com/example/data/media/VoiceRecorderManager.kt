package com.example.data.media

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import java.io.File
import java.util.UUID

class VoiceRecorderManager(private val context: Context) {

    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var isPausedState: Boolean = false

    val isRecording: Boolean
        get() = recorder != null

    val isPaused: Boolean
        get() = isPausedState

    fun startRecording(): File {
        stopAndReleaseInternal()
        val cacheDir = File(context.cacheDir, "captures").apply { if (!exists()) mkdirs() }
        val file = File(cacheDir, "voice_${UUID.randomUUID()}.m4a")
        outputFile = file

        val mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }

        mediaRecorder.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioEncodingBitRate(128_000)
            setAudioSamplingRate(44_100)
            setOutputFile(file.absolutePath)
            prepare()
            start()
        }

        recorder = mediaRecorder
        isPausedState = false
        return file
    }

    fun pauseRecording() {
        if (recorder != null && !isPausedState) {
            try {
                recorder?.pause()
                isPausedState = true
            } catch (_: Exception) {
            }
        }
    }

    fun resumeRecording() {
        if (recorder != null && isPausedState) {
            try {
                recorder?.resume()
                isPausedState = false
            } catch (_: Exception) {
            }
        }
    }

    fun currentNormalizedAmplitude(): Float {
        return try {
            val raw = recorder?.maxAmplitude ?: 0
            (raw / 32767f).coerceIn(0.08f, 1f)
        } catch (_: Exception) {
            0.1f
        }
    }

    fun stopAndReturnFile(): File? {
        val file = outputFile
        try {
            recorder?.stop()
        } catch (_: Exception) {
            file?.delete()
            stopAndReleaseInternal()
            return null
        }
        stopAndReleaseInternal()
        return if (file != null && file.exists() && file.length() > 0L) file else {
            file?.delete()
            null
        }
    }

    fun cancelRecording() {
        val file = outputFile
        try {
            recorder?.stop()
        } catch (_: Exception) {
        }
        stopAndReleaseInternal()
        file?.delete()
    }

    private fun stopAndReleaseInternal() {
        try {
            recorder?.reset()
            recorder?.release()
        } catch (_: Exception) {
        }
        recorder = null
        outputFile = null
        isPausedState = false
    }
}
