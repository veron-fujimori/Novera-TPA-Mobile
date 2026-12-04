package edu.bluejack24_2.novera.model

import android.net.Uri

data class User(
    val userId: String = "",
    val nickname: String = "",
    val email: String = "",
    val profileImageUrl: String? = null,
    val createdAt: Long = 0L,
)

data class RegisterRequest(
    val nickname: String,
    val email: String,
    val password: String,
    val profileImageUri: Uri? = null
)

data class LoginRequest(
    val email: String,
    val password: String
)

data class ForgotPasswordRequest(
    val email: String,
    val otpCode: String,
    val newPassword: String
)

enum class ForgotPasswordStep {
    EMAIL_INPUT,
    OTP_VERIFICATION,
    PASSWORD_RESET,
    SUCCESS
}

sealed class RegisterResult {
    object Loading : RegisterResult()
    object Success : RegisterResult()
    data class Error(val message: String) : RegisterResult()
}

sealed class LoginResult {
    object Loading : LoginResult()
    object Success : LoginResult()
    data class Error(val message: String) : LoginResult()
}

sealed class ForgotPasswordResult {
    object Loading : ForgotPasswordResult()
    object Success : ForgotPasswordResult()
    data class Error(val message: String) : ForgotPasswordResult()
}
