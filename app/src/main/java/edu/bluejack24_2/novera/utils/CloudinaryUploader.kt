package edu.bluejack24_2.novera.utils

import android.content.Context
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.io.IOException
import edu.bluejack24_2.novera.BuildConfig

class CloudinaryUploader {
    companion object {
        private suspend fun uploadImage(
            context: Context,
            imageUri: Uri,
            preset: String
        ): Result<String> {
            return withContext(Dispatchers.IO) {
                try {
                    val client = OkHttpClient()
                    
                    val cloudName = BuildConfig.CLOUDINARY_CLOUD_NAME
                    require(cloudName.isNotBlank() && preset.isNotBlank()) {
                        "Configure the Cloudinary cloud name and upload preset in local.properties"
                    }

                    val requestBodyBuilder = MultipartBody.Builder()
                        .setType(MultipartBody.FORM)
                        .addFormDataPart("upload_preset", preset)

                    when (imageUri.scheme) {
                        "content" -> {
                            val inputStream = context.contentResolver.openInputStream(imageUri)
                            if (inputStream != null) {
                                val bytes = inputStream.readBytes()
                                inputStream.close()
                                
                                val requestBody = bytes.toRequestBody("image/*".toMediaType())
                                requestBodyBuilder.addFormDataPart("file", "image.jpg", requestBody)
                            } else {
                                return@withContext Result.failure(Exception("Cannot open image file"))
                            }
                        }
                        "file" -> {
                            val file = File(imageUri.path!!)
                            if (file.exists()) {
                                val requestBody = file.asRequestBody("image/*".toMediaType())
                                requestBodyBuilder.addFormDataPart("file", file.name, requestBody)
                            } else {
                                return@withContext Result.failure(Exception("File does not exist"))
                            }
                        }
                        else -> {
                            return@withContext Result.failure(Exception("Unsupported URI scheme: ${imageUri.scheme}"))
                        }
                    }
                    
                    val request = Request.Builder()
                        .url("https://api.cloudinary.com/v1_1/$cloudName/image/upload")
                        .post(requestBodyBuilder.build())
                        .build()
                    
                    Log.d("CloudinaryUploader", "Starting upload to Cloudinary...")
                    
                    val response = client.newCall(request).execute()
                    val responseBody = response.body?.string()
                    
                    if (response.isSuccessful && responseBody != null) {
                        val jsonResponse = JSONObject(responseBody)
                        val secureUrl = jsonResponse.getString("secure_url")
                        
                        Log.d("CloudinaryUploader", "Upload successful: $secureUrl")
                        Result.success(secureUrl)
                    } else {
                        val errorMessage = "Upload failed: ${response.code} - $responseBody"
                        Log.e("CloudinaryUploader", errorMessage)
                        Result.failure(Exception(errorMessage))
                    }
                    
                } catch (e: IOException) {
                    Log.e("CloudinaryUploader", "Network error during upload", e)
                    Result.failure(e)
                } catch (e: Exception) {
                    Log.e("CloudinaryUploader", "Unexpected error during upload", e)
                    Result.failure(e)
                }
            }
        }

        suspend fun uploadNovelCover(context: Context, imageUri: Uri): Result<String> {
            return uploadImage(context, imageUri, BuildConfig.CLOUDINARY_COVER_PRESET)
        }

        suspend fun uploadProfilePicture(context: Context, imageUri: Uri): Result<String> {
            return uploadImage(context, imageUri, BuildConfig.CLOUDINARY_PROFILE_PRESET)
        }
    }
}
