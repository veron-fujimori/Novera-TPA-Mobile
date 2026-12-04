package edu.bluejack24_2.novera.service

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

data class OtpData(
    val email: String = "",
    val otp: String = "",
    val createdAt: Long = 0L,
    val expiresAt: Long = 0L
)

class OtpService {
    private val firestore = FirebaseFirestore.getInstance()
    private val otpCollection = "otp_codes"
    
    private val otpExpirationTime = 5 * 60 * 1000L

    suspend fun generateOtp(email: String): Result<String> {
        return try {
            Log.d("OtpService", "Generating OTP for email: $email")
            
            val otpCode = Random.nextInt(100000, 999999).toString()
            val currentTime = System.currentTimeMillis()
            val expirationTime = currentTime + otpExpirationTime
            
            deleteExistingOtp(email)
            
            val otpData = OtpData(
                email = email,
                otp = otpCode,
                createdAt = currentTime,
                expiresAt = expirationTime
            )
            
            firestore.collection(otpCollection)
                .add(otpData)
                .await()
            
            Log.d("OtpService", "OTP generated and stored successfully for $email")
            Result.success(otpCode)
            
        } catch (e: Exception) {
            Log.e("OtpService", "Failed to generate OTP for $email", e)
            Result.failure(e)
        }
    }

    suspend fun verifyOtp(email: String, otpCode: String): Result<Boolean> {
        return try {
            Log.d("OtpService", "Verifying OTP for email: $email")
            
            val currentTime = System.currentTimeMillis()
            
            val querySnapshot = firestore.collection(otpCollection)
                .whereEqualTo("email", email)
                .whereEqualTo("otp", otpCode)
                .get()
                .await()
            
            if (querySnapshot.isEmpty) {
                Log.d("OtpService", "Invalid OTP code for $email")
                return Result.success(false)
            }
            
            val otpDocument = querySnapshot.documents.first()
            val otpData = otpDocument.toObject(OtpData::class.java)
            
            if (otpData == null) {
                Log.e("OtpService", "Failed to parse OTP data for $email")
                return Result.success(false)
            }
            
            if (currentTime > otpData.expiresAt) {
                Log.d("OtpService", "OTP expired for $email")
                otpDocument.reference.delete().await()
                return Result.success(false)
            }
            
            otpDocument.reference.delete().await()
            
            Log.d("OtpService", "OTP verified successfully for $email")
            Result.success(true)
            
        } catch (e: Exception) {
            Log.e("OtpService", "Failed to verify OTP for $email", e)
            Result.failure(e)
        }
    }

    private suspend fun deleteExistingOtp(email: String) {
        try {
            val querySnapshot = firestore.collection(otpCollection)
                .whereEqualTo("email", email)
                .get()
                .await()
            
            val batch = firestore.batch()
            querySnapshot.documents.forEach { document ->
                batch.delete(document.reference)
            }
            batch.commit().await()
            
            Log.d("OtpService", "Deleted existing OTPs for $email")
        } catch (e: Exception) {
            Log.e("OtpService", "Failed to delete existing OTPs for $email", e)
        }
    }

    suspend fun cleanupExpiredOtps(): Result<Int> {
        return try {
            val currentTime = System.currentTimeMillis()
            
            val expiredOtps = firestore.collection(otpCollection)
                .whereLessThan("expiresAt", currentTime)
                .get()
                .await()
            
            val batch = firestore.batch()
            expiredOtps.documents.forEach { document ->
                batch.delete(document.reference)
            }
            batch.commit().await()
            
            val deletedCount = expiredOtps.size()
            Log.d("OtpService", "Cleaned up $deletedCount expired OTP codes")
            Result.success(deletedCount)
            
        } catch (e: Exception) {
            Log.e("OtpService", "Failed to cleanup expired OTPs", e)
            Result.failure(e)
        }
    }
}
