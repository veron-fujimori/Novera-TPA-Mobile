package edu.bluejack24_2.novera.repository

import android.content.Context
import android.net.Uri
import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import edu.bluejack24_2.novera.exceptions.InvalidCredentialsException
import edu.bluejack24_2.novera.exceptions.NetworkException
import edu.bluejack24_2.novera.exceptions.ServerException
import edu.bluejack24_2.novera.exceptions.UnknownErrorException
import edu.bluejack24_2.novera.model.LoginRequest
import edu.bluejack24_2.novera.model.RegisterRequest
import edu.bluejack24_2.novera.model.User
import edu.bluejack24_2.novera.service.OtpService
import edu.bluejack24_2.novera.service.SmtpEmailService
import edu.bluejack24_2.novera.utils.CloudinaryUploader
import kotlinx.coroutines.tasks.await
import java.util.UUID

class AuthRepository(private val context: Context? = null){
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
    private val otpService = OtpService()
    private val emailService = SmtpEmailService()

    suspend fun loginUser(request: LoginRequest): Result<String> {
        return try {
            Log.d("AuthRepository", "Starting user login for email: ${request.email}")

            val authResult = auth.signInWithEmailAndPassword(request.email, request.password).await()
            val userId = authResult.user?.uid ?: throw Exception("Failed to get user ID")

            Log.d("AuthRepository", "User logged in successfully with ID: $userId")
            Result.success(userId)
        } catch (e: Exception) {
            Log.e("AuthRepository", "User login failed", e)

            val mappedException = when (e) {
                is FirebaseAuthInvalidUserException -> InvalidCredentialsException("Invalid email or password")
                is FirebaseAuthInvalidCredentialsException -> InvalidCredentialsException("Invalid email or password")
                is java.net.UnknownHostException -> NetworkException("No internet connection")
                is FirebaseAuthException -> ServerException("Authentication server error")
                else -> UnknownErrorException("An unexpected error occurred: ${e.message}")
            }

            Result.failure(mappedException)
        }
    }

    suspend fun registerUser(request: RegisterRequest): Result<String> {
        return try {
            val authResult = auth.createUserWithEmailAndPassword(request.email, request.password).await()
            val userId = authResult.user?.uid ?: throw Exception("Failed to get user ID")
            auth.signOut()
            Result.success(userId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun uploadProfilePicture(userId: String, imageUri: Uri): Result<String> {
        return context?.let { ctx ->
            try {
                CloudinaryUploader.uploadProfilePicture(ctx, imageUri)
            } catch (e: Exception) {
                Result.failure(e)
            }
        } ?: Result.failure(Exception("Context is required for uploading images"))
    }

    suspend fun saveUserToFirestore(user: User): Result<Unit> {
        return try {
            firestore.collection("users")
                .document(user.userId)
                .set(user)
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun getCurrentUserId(): String? {
        return auth.currentUser?.uid
    }

    fun getCurrentUser() = auth.currentUser

    suspend fun getUserData(userId: String): Result<Map<String, Any>> {
        return try {
            val userDoc = firestore.collection("users")
                .document(userId)
                .get()
                .await()

            if (userDoc.exists()) {
                Result.success(userDoc.data ?: emptyMap())
            } else {
                Result.failure(Exception("User data not found"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendPasswordResetEmail(email: String): Result<Unit> {
        return try {
            auth.sendPasswordResetEmail(email).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun verifyOtpAndResetPassword(email: String, otp: String, newPassword: String): Result<Unit> {
        return try {
            val isOtpValid = otpService.verifyOtp(email, otp).getOrThrow()

            if (isOtpValid) {
                val user = auth.currentUser
                user?.updatePassword(newPassword)?.await()
                Result.success(Unit)
            } else {
                Result.failure(Exception("Invalid OTP"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun checkEmailExists(email: String): Result<Boolean> {
        return try {
            val userQuery = firestore.collection("users")
                .whereEqualTo("email", email)
                .get()
                .await()

            val exists = !userQuery.isEmpty
            Log.d("AuthRepository", "Email $email exists: $exists")
            Result.success(exists)

        } catch (e: Exception) {
            Log.e("AuthRepository", "Failed to check email existence", e)
            Result.failure(e)
        }
    }

    suspend fun sendPasswordResetOtp(email: String): Result<Unit> {
        return try {
            Log.d("AuthRepository", "Sending password reset OTP to: $email")

            val emailExists = checkEmailExists(email).getOrThrow()
            if (!emailExists) {
                return Result.failure(Exception("Email address not found in our records"))
            }

            val otpCode = otpService.generateOtp(email).getOrThrow()

            emailService.sendOtpEmail(email, otpCode).getOrThrow()

            Log.d("AuthRepository", "Password reset OTP sent successfully to: $email")
            Result.success(Unit)

        } catch (e: Exception) {
            Log.e("AuthRepository", "Failed to send password reset OTP", e)
            Result.failure(e)
        }
    }

    suspend fun verifyPasswordResetOtp(email: String, otpCode: String): Result<Boolean> {
        return try {
            Log.d("AuthRepository", "Verifying password reset OTP for: $email")

            val isValid = otpService.verifyOtp(email, otpCode).getOrThrow()

            Log.d("AuthRepository", "OTP verification result for $email: $isValid")
            Result.success(isValid)

        } catch (e: Exception) {
            Log.e("AuthRepository", "Failed to verify password reset OTP", e)
            Result.failure(e)
        }
    }

    suspend fun resetPassword(email: String, newPassword: String): Result<Unit> {
        return try {
            Log.d("AuthRepository", "Initiating password reset for: $email")

            auth.sendPasswordResetEmail(email).await()

            emailService.sendPasswordResetConfirmation(email)

            Log.d("AuthRepository", "Password reset email sent for: $email")
            Result.success(Unit)

        } catch (e: Exception) {
            Log.e("AuthRepository", "Failed to initiate password reset", e)
            Result.failure(e)
        }
    }

    suspend fun checkNicknameUnique(nickname: String): Result<Boolean> {
        return try {
            Log.d("AuthRepository", "Checking if nickname is unique: $nickname")

            val userQuery = firestore.collection("users")
                .whereEqualTo("nickname", nickname)
                .get()
                .await()

            val isUnique = userQuery.isEmpty
            Log.d("AuthRepository", "Nickname $nickname is unique: $isUnique")
            Result.success(isUnique)

        } catch (e: Exception) {
            Log.e("AuthRepository", "Failed to check nickname uniqueness", e)
            Result.failure(e)
        }
    }

    suspend fun checkEmailUnique(email: String): Result<Boolean> {
        return try {
            Log.d("AuthRepository", "Checking if email is unique: $email")

            val userQuery = firestore.collection("users")
                .whereEqualTo("email", email)
                .get()
                .await()

            val isUnique = userQuery.isEmpty
            Log.d("AuthRepository", "Email $email is unique: $isUnique")
            Result.success(isUnique)

        } catch (e: Exception) {
            Log.e("AuthRepository", "Failed to check email uniqueness", e)
            Result.failure(e)
        }
    }

    suspend fun sendRegistrationOtp(email: String): Result<Unit> {
        return try {
            Log.d("AuthRepository", "Sending registration OTP to: $email")

            val otpCode = otpService.generateOtp(email).getOrThrow()

            emailService.sendRegistrationOtpEmail(email, otpCode).getOrThrow()

            Log.d("AuthRepository", "Registration OTP sent successfully to: $email")
            Result.success(Unit)

        } catch (e: Exception) {
            Log.e("AuthRepository", "Failed to send registration OTP", e)
            Result.failure(e)
        }
    }

    suspend fun verifyRegistrationOtp(email: String, otpCode: String): Result<Boolean> {
        return try {
            Log.d("AuthRepository", "Verifying registration OTP for: $email")

            val isValid = otpService.verifyOtp(email, otpCode).getOrThrow()

            Log.d("AuthRepository", "OTP verification result for $email: $isValid")
            Result.success(isValid)

        } catch (e: Exception) {
            Log.e("AuthRepository", "Failed to verify registration OTP", e)
            Result.failure(e)
        }
    }
}
