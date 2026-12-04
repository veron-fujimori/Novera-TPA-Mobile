package edu.bluejack24_2.novera.view_model

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import edu.bluejack24_2.novera.model.*
import edu.bluejack24_2.novera.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class RegisterViewModel(
    private val context: Context? = null,
    private val authRepository: AuthRepository = AuthRepository(context)
) : ViewModel() {

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    private val _isOtpLoading = MutableStateFlow(false)
    val isOtpLoading: StateFlow<Boolean> = _isOtpLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow("")
    val errorMessage: StateFlow<String> = _errorMessage.asStateFlow()

    fun updateNickname(nickname: String) {
        _uiState.value = _uiState.value.copy(nickname = nickname)
        clearErrorMessage()
    }

    fun updateEmail(email: String) {
        _uiState.value = _uiState.value.copy(email = email)
        clearErrorMessage()
    }

    fun updatePassword(password: String) {
        _uiState.value = _uiState.value.copy(password = password)
        clearErrorMessage()
    }

    fun updateOtp(otp: String) {
        _uiState.value = _uiState.value.copy(otp = otp)
        clearErrorMessage()
    }

    fun togglePasswordVisibility() {
        _uiState.value = _uiState.value.copy(passwordVisible = !_uiState.value.passwordVisible)
    }

    fun updateSelectedImageUri(uri: Uri?) {
        _uiState.value = _uiState.value.copy(selectedImageUri = uri)
    }

    private fun clearErrorMessage() {
        _errorMessage.value = ""
    }

    private suspend fun completeRegistrationDirectly(userId: String, state: RegisterUiState) {
        val profileImageUrl = state.selectedImageUri?.let { uri ->
            authRepository.uploadProfilePicture(userId, uri)
                .getOrNull()
        }

        val user = User(
            userId = userId,
            nickname = state.nickname,
            email = state.email,
            profileImageUrl = profileImageUrl,
            createdAt = System.currentTimeMillis(),
        )

        authRepository.saveUserToFirestore(user)
            .onSuccess {
                _uiState.value = _uiState.value.copy(registrationComplete = true)
            }
            .onFailure { exception ->
                _errorMessage.value = "Failed to save user data: ${exception.message}"
            }
    }

    fun sendOtp() {
        val state = _uiState.value
        
        if (state.email.isBlank()) {
            _errorMessage.value = "Please enter an email address first"
            return
        }
        
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(state.email).matches()) {
            _errorMessage.value = "Please enter a valid email address"
            return
        }

        viewModelScope.launch {
            _isOtpLoading.value = true
            clearErrorMessage()

            authRepository.checkEmailUnique(state.email)
                .onSuccess { isUnique ->
                    if (!isUnique) {
                        _errorMessage.value = "Email is already registered"
                        _isOtpLoading.value = false
                        return@launch
                    }
                }
                .onFailure { exception ->
                    _errorMessage.value = "Error checking email: ${exception.message}"
                    _isOtpLoading.value = false
                    return@launch
                }

            authRepository.sendRegistrationOtp(state.email)
                .onSuccess {
                    _uiState.value = _uiState.value.copy(isOtpSent = true)
                }
                .onFailure { exception ->
                    _errorMessage.value = "Failed to send verification code: ${exception.message}"
                }

            _isOtpLoading.value = false
        }
    }

    fun createAccount() {
        if (!validateBasicInput()) return

        val state = _uiState.value

        viewModelScope.launch {
            _isLoading.value = true
            clearErrorMessage()

            authRepository.checkNicknameUnique(state.nickname)
                .onSuccess { isUnique ->
                    if (!isUnique) {
                        _errorMessage.value = "Nickname is already taken"
                        _isLoading.value = false
                        return@launch
                    }
                }
                .onFailure { exception ->
                    _errorMessage.value = "Error checking nickname: ${exception.message}"
                    _isLoading.value = false
                    return@launch
                }

            if (state.otp.isNotBlank()) {
                if (state.otp.length != 6) {
                    _errorMessage.value = "Verification code must be 6 digits"
                    _isLoading.value = false
                    return@launch
                }

                if (!state.isOtpSent) {
                    _errorMessage.value = "Please send verification code first"
                    _isLoading.value = false
                    return@launch
                }

                authRepository.verifyRegistrationOtp(state.email, state.otp)
                    .onSuccess { isValid ->
                        if (!isValid) {
                            _errorMessage.value = "Invalid verification code"
                            _isLoading.value = false
                            return@launch
                        }
                    }
                    .onFailure { exception ->
                        _errorMessage.value = "OTP verification failed: ${exception.message}"
                        _isLoading.value = false
                        return@launch
                    }
            }

            val request = RegisterRequest(
                nickname = state.nickname,
                email = state.email,
                password = state.password,
                profileImageUri = state.selectedImageUri
            )

            authRepository.registerUser(request)
                .onSuccess { userId ->
                    completeRegistrationDirectly(userId, state)
                }
                .onFailure { exception ->
                    _errorMessage.value = "Registration failed: ${exception.message}"
                }

            _isLoading.value = false
        }
    }

    private fun validateBasicInput(): Boolean {
        val state = _uiState.value
        clearErrorMessage()

        return when {
            state.nickname.isBlank() -> {
                _errorMessage.value = "Please enter a nickname"
                false
            }
            state.nickname.length < 2 -> {
                _errorMessage.value = "Nickname must be at least 2 characters"
                false
            }
            state.nickname.length > 20 -> {
                _errorMessage.value = "Nickname must be 20 characters or less"
                false
            }
            state.email.isBlank() -> {
                _errorMessage.value = "Please enter an email"
                false
            }
            !android.util.Patterns.EMAIL_ADDRESS.matcher(state.email).matches() -> {
                _errorMessage.value = "Please enter a valid email address"
                false
            }
            state.password.isBlank() -> {
                _errorMessage.value = "Please enter a password"
                false
            }
            state.password.length < 6 -> {
                _errorMessage.value = "Password must be at least 6 characters"
                false
            }
            else -> true
        }
    }

    override fun onCleared() {
        super.onCleared()
    }
}

data class RegisterUiState(
    val nickname: String = "",
    val email: String = "",
    val password: String = "",
    val otp: String = "",
    val passwordVisible: Boolean = false,
    val selectedImageUri: Uri? = null,
    val registrationComplete: Boolean = false,
    val isOtpSent: Boolean = false
)
