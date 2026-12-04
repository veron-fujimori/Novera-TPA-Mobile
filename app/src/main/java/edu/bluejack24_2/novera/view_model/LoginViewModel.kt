package edu.bluejack24_2.novera.view_model

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import android.util.Log
import edu.bluejack24_2.novera.exceptions.InvalidCredentialsException
import edu.bluejack24_2.novera.exceptions.NetworkException
import edu.bluejack24_2.novera.exceptions.ServerException
import edu.bluejack24_2.novera.exceptions.UnknownErrorException
import edu.bluejack24_2.novera.model.LoginRequest
import edu.bluejack24_2.novera.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class LoginViewModel(
    private val authRepository: AuthRepository = AuthRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow("")
    val errorMessage: StateFlow<String> = _errorMessage.asStateFlow()

    fun updateEmail(email: String) {
        _uiState.value = _uiState.value.copy(email = email.trim())
        clearErrorMessage()
    }

    fun updatePassword(password: String) {
        _uiState.value = _uiState.value.copy(password = password)
        clearErrorMessage()
    }

    fun togglePasswordVisibility() {
        _uiState.value = _uiState.value.copy(passwordVisible = !_uiState.value.passwordVisible)
    }

    private fun clearErrorMessage() {
        _errorMessage.value = ""
    }

    private fun validateInput(): Boolean {
        val state = _uiState.value
        clearErrorMessage()

        return when {
            state.email.isBlank() -> {
                _errorMessage.value = "Please enter an email"
                false
            }
            !isValidEmail(state.email) -> {
                _errorMessage.value = "Please enter a valid email address"
                false
            }
            state.password.isBlank() -> {
                _errorMessage.value = "Please enter a password"
                false
            }
            else -> true
        }
    }

    private fun isValidEmail(email: String): Boolean {
        val trimmedEmail = email.trim()
        val isValid = trimmedEmail.isNotBlank() && 
               trimmedEmail.contains("@") &&
               trimmedEmail.contains(".") &&
               android.util.Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()
        
        Log.d("LoginViewModel", "Email validation: '$trimmedEmail' -> $isValid")
        return isValid
    }

    fun loginUser() {
        if (!validateInput()) return

        val state = _uiState.value
        val request = LoginRequest(
            email = state.email,
            password = state.password
        )

        viewModelScope.launch {
            _isLoading.value = true
            clearErrorMessage()

            authRepository.loginUser(request)
                .onSuccess {
                    _uiState.value = _uiState.value.copy(loginSuccess = true)
                }
                .onFailure { exception ->
                    when (exception) {
                        is InvalidCredentialsException -> {
                            _errorMessage.value = "Invalid email or password. Please try again."
                        }
                        is NetworkException -> {
                            _errorMessage.value = "No internet connection. Please check your network."
                        }
                        is ServerException -> {
                            _errorMessage.value = "Authentication server error. Please try again later."
                        }
                        is UnknownErrorException -> {
                            _errorMessage.value = exception.message ?: "An unexpected error occurred."
                        }
                        else -> {
                            _errorMessage.value = "An unknown error occurred: ${exception.message}"
                        }
                    }
                }
            _isLoading.value = false
        }
    }
}

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val passwordVisible: Boolean = false,
    val loginSuccess: Boolean = false
)
