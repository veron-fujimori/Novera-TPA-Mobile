package edu.bluejack24_2.novera.utils

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import java.io.File
import java.io.IOException

class AudioRecordingManager(private val context: Context) {
    private var mediaRecorder: MediaRecorder? = null
    private var isRecording = false
    private var outputFile: File? = null

    fun hasAudioPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun startRecording(): File? {
        if (!hasAudioPermission()) {
            Log.e("AudioRecordingManager", "Audio permission not granted")
            return null
        }

        try {
            outputFile = File(context.cacheDir, "audio_${System.currentTimeMillis()}.mp4")
            
            mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)    
                setAudioSamplingRate(16000) 
                setAudioEncodingBitRate(128000) 
                setOutputFile(outputFile?.absolutePath)
                
                prepare()
                start()
            }
            
            isRecording = true
            Log.d("AudioRecordingManager", "Recording started: ${outputFile?.absolutePath}")
            return outputFile
            
        } catch (e: IOException) {
            Log.e("AudioRecordingManager", "Failed to start recording", e)
            cleanup()
            return null
        }
    }

    fun stopRecording(): File? {
        if (!isRecording || mediaRecorder == null) {
            Log.w("AudioRecordingManager", "Not currently recording")
            return null
        }

        try {
            mediaRecorder?.apply {
                stop()
                release()
            }
            mediaRecorder = null
            isRecording = false
            
            Log.d("AudioRecordingManager", "Recording stopped: ${outputFile?.absolutePath}")
            return outputFile
            
        } catch (e: Exception) {
            Log.e("AudioRecordingManager", "Failed to stop recording", e)
            cleanup()
            return null
        }
    }

    fun cancelRecording() {
        try {
            if (isRecording) {
                mediaRecorder?.apply {
                    stop()
                    release()
                }
            }
        } catch (e: Exception) {
            Log.w("AudioRecordingManager", "Error during cancel", e)
        } finally {
            cleanup()
        }
    }

    private fun cleanup() {
        mediaRecorder?.release()
        mediaRecorder = null
        isRecording = false
        outputFile?.delete()
        outputFile = null
    }

    fun isCurrentlyRecording(): Boolean = isRecording
}