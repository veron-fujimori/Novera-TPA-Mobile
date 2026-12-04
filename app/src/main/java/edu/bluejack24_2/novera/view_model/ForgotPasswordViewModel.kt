package edu.bluejack24_2.novera.view_model

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import edu.bluejack24_2.novera.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class  ForgotPasswordUiState(
    val email: String = "",
    val otpCode: String = "",
    val newPassword: String = "",
    val isOtpSent: Boolean = false,
    val isOtpVerified: Boolean = false,
    val resetSuccess: Boolean = false,
    val currentStep: String = "EMAIL_INPUT"
)

class ForgotPasswordViewModel : ViewModel() {
    private val authRepository = AuthRepository()
    
    private val _uiState = MutableStateFlow(ForgotPasswordUiState())
    val uiState: StateFlow<ForgotPasswordUiState> = _uiState.asStateFlow()
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    private val _errorMessage = MutableStateFlow("")
    val errorMessage: StateFlow<String> = _errorMessage.asStateFlow()
    
    private val _successMessage = MutableStateFlow("")
    val successMessage: StateFlow<String> = _successMessage.asStateFlow()

    fun updateEmail(email: String) {
        _uiState.value = _uiState.value.copy(email = email.trim())
        clearMessages()
    }

    fun updateOtpCode(otpCode: String) {
        val filteredOtp = otpCode.filter { it.isDigit() }.take(6)
        _uiState.value = _uiState.value.copy(otpCode = filteredOtp)
        clearMessages()
    }

    fun updateNewPassword(password: String) {
        _uiState.value = _uiState.value.copy(newPassword = password)
        clearMessages()
    }

    fun sendOtp() {
        viewModelScope.launch {
            try {
                if (!isValidEmail(_uiState.value.email)) {
                    _errorMessage.value = "Please enter a valid email address"
                    return@launch
                }

                _isLoading.value = true
                _uiState.value = _uiState.value.copy(currentStep = "SENDING_OTP")
                clearMessages()

                Log.d("ResetPasswordViewModel", "Sending OTP to: ${_uiState.value.email}")

                val result = authRepository.sendPasswordResetOtp(_uiState.value.email)
                
                if (result.isSuccess) {
                    _uiState.value = _uiState.value.copy(
                        isOtpSent = true,
                        currentStep = "OTP_VERIFICATION"
                    )
                    _successMessage.value = "OTP code sent to your email. Please check your inbox."
                    Log.d("ResetPasswordViewModel", "OTP sent successfully")
                } else {
                    val error = result.exceptionOrNull()?.message ?: "Failed to send OTP"
                    _errorMessage.value = error
                    Log.e("ResetPasswordViewModel", "Failed to send OTP: $error")
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "An unexpected error occurred"
                Log.e("ResetPasswordViewModel", "Exception in sendOtp", e)
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun verifyOtp() {
        viewModelScope.launch {
            try {
                if (_uiState.value.otpCode.length != 6) {
                    _errorMessage.value = "Please enter a 6-digit OTP code"
                    return@launch
                }

                _isLoading.value = true
                clearMessages()

                Log.d("ResetPasswordViewModel", "Verifying OTP: ${_uiState.value.otpCode}")

                val result = authRepository.verifyPasswordResetOtp(
                    _uiState.value.email,
                    _uiState.value.otpCode
                )
                
                if (result.isSuccess && result.getOrNull() == true) {
                    _uiState.value = _uiState.value.copy(isOtpVerified = true)
                    _successMessage.value = "OTP verified successfully!"
                    Log.d("ResetPasswordViewModel", "OTP verified successfully")
                } else {
                    _errorMessage.value = "Invalid or expired OTP code"
                    Log.e("ResetPasswordViewModel", "OTP verification failed")
                }
            } catch (e: Exception) {
                _errorMessage.value = "Failed to verify OTP: ${e.message}"
                Log.e("ResetPasswordViewModel", "Exception in verifyOtp", e)
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun resetPassword() {
        viewModelScope.launch {
            try {
                if (!validateInputs()) return@launch

                _isLoading.value = true
                _uiState.value = _uiState.value.copy(currentStep = "RESETTING_PASSWORD")
                clearMessages()

                // First verify OTP
                Log.d("ResetPasswordViewModel", "Verifying OTP: ${_uiState.value.otpCode}")
                val otpResult = authRepository.verifyPasswordResetOtp(
                    _uiState.value.email,
                    _uiState.value.otpCode
                )
                
                if (otpResult.isFailure || otpResult.getOrNull() != true) {
                    _errorMessage.value = "Invalid or expired OTP code"
                    Log.e("ResetPasswordViewModel", "OTP verification failed")
                    return@launch
                }

                Log.d("ResetPasswordViewModel", "OTP verified, resetting password for: ${_uiState.value.email}")

                val result = authRepository.resetPassword(
                    _uiState.value.email,
                    _uiState.value.newPassword
                )
                
                if (result.isSuccess) {
                    _uiState.value = _uiState.value.copy(resetSuccess = true)
                    _successMessage.value = "Password reset successful!"
                    Log.d("ResetPasswordViewModel", "Password reset successfully")
                } else {
                    val error = result.exceptionOrNull()?.message ?: "Failed to reset password"
                    _errorMessage.value = error
                    Log.e("ResetPasswordViewModel", "Failed to reset password: $error")
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "An unexpected error occurred"
                Log.e("ResetPasswordViewModel", "Exception in resetPassword", e)
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun validateInputs(): Boolean {
        val state = _uiState.value

        if (state.email.isBlank()) {
            _errorMessage.value = "Email address is required"
            return false
        }

        if (!isValidEmail(state.email)) {
            _errorMessage.value = "Please enter a valid email address"
            return false
        }

        if (state.otpCode.isBlank()) {
            _errorMessage.value = "OTP code is required"
            return false
        }

        if (state.otpCode.length != 6) {
            _errorMessage.value = "OTP code must be 6 digits"
            return false
        }

        if (state.newPassword.isBlank()) {
            _errorMessage.value = "New password is required"
            return false
        }

        if (state.newPassword.length < 6) {
            _errorMessage.value = "Password must be at least 6 characters long"
            return false
        }

        return true
    }

    private fun isValidEmail(email: String): Boolean {
        return android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()
    }

    private fun clearMessages() {
        _errorMessage.value = ""
        _successMessage.value = ""
    }
}
