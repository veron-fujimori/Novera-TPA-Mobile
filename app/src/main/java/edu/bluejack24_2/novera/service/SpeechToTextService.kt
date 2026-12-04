package edu.bluejack24_2.novera.service

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.asRequestBody
import org.json.JSONObject
import java.io.File
import java.io.IOException

class SpeechToTextService {
    private val client = OkHttpClient()
    private val baseUrl = "https://reinhartgw-speechToText.hf.space"
    
    suspend fun transcribeAudio(audioFile: File): Result<String> = withContext(Dispatchers.IO) {
        try {
            Log.d("SpeechToTextService", "Starting transcription for file: ${audioFile.name}")
            
            val requestBody = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart(
                    "audio",
                    audioFile.name,
                    audioFile.asRequestBody("audio/*".toMediaType())
                )
                .build()

            val request = Request.Builder()
                .url("$baseUrl/transcribe")
                .post(requestBody)
                .build()

            val response = client.newCall(request).execute()
            
            if (response.isSuccessful) {
                val responseBody = response.body?.string()
                val json = JSONObject(responseBody ?: "")
                
                if (json.getBoolean("success")) {
                    val transcription = json.getString("transcription")
                    Log.d("SpeechToTextService", "Transcription successful: $transcription")
                    Result.success(transcription)
                } else {
                    val error = json.optString("error", "Unknown error")
                    Log.e("SpeechToTextService", "API error: $error")
                    Result.failure(Exception(error))
                }
            } else {
                Log.e("SpeechToTextService", "HTTP error: ${response.code}")
                Result.failure(Exception("HTTP ${response.code}: ${response.message}"))
            }
        } catch (e: Exception) {
            Log.e("SpeechToTextService", "Transcription failed", e)
            Result.failure(e)
        }
    }
    
    suspend fun checkHealth(): Boolean = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url("$baseUrl/health")
                .get()
                .build()

            val response = client.newCall(request).execute()
            
            if (response.isSuccessful) {
                val responseBody = response.body?.string()
                val json = JSONObject(responseBody ?: "")
                json.optString("status") == "healthy"
            } else {
                false
            }
        } catch (e: Exception) {
            Log.e("SpeechToTextService", "Health check failed", e)
            false
        }
    }
}