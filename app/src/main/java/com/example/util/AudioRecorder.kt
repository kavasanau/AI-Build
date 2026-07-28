package com.example.util

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import java.io.File

class AudioRecorder(private val context: Context) {
    private var mediaRecorder: MediaRecorder? = null
    private var mediaPlayer: MediaPlayer? = null
    private var currentFile: File? = null

    fun startRecording(): File? {
        stopRecording()
        val file = File(context.cacheDir, "worry_record_${System.currentTimeMillis()}.aac")
        currentFile = file

        mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setOutputFile(file.absolutePath)
            try {
                prepare()
                start()
                Log.d("AudioRecorder", "Started recording into: ${file.absolutePath}")
            } catch (e: Exception) {
                Log.e("AudioRecorder", "Failed to start recording", e)
                return null
            }
        }
        return file
    }

    fun stopRecording() {
        try {
            mediaRecorder?.apply {
                stop()
                release()
            }
        } catch (e: Exception) {
            Log.e("AudioRecorder", "Failed to stop recording cleanly", e)
        }
        mediaRecorder = null
    }

    fun startPlayback(file: File, onCompletion: () -> Unit) {
        stopPlayback()
        if (!file.exists()) return

        mediaPlayer = MediaPlayer().apply {
            try {
                setDataSource(file.absolutePath)
                prepare()
                start()
                setOnCompletionListener {
                    stopPlayback()
                    onCompletion()
                }
                Log.d("AudioRecorder", "Started playing recording")
            } catch (e: Exception) {
                Log.e("AudioRecorder", "Failed to start playback", e)
                onCompletion()
            }
        }
    }

    fun stopPlayback() {
        try {
            mediaPlayer?.apply {
                if (isPlaying) {
                    stop()
                }
                release()
            }
        } catch (e: Exception) {
            Log.e("AudioRecorder", "Failed to stop playback cleanly", e)
        }
        mediaPlayer = null
    }
}
