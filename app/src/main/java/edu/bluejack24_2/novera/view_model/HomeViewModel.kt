package edu.bluejack24_2.novera.view_model

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import edu.bluejack24_2.novera.model.Novel
import edu.bluejack24_2.novera.repository.AuthRepository
import edu.bluejack24_2.novera.repository.NovelRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class HomeViewModel(
    private val novelRepository: NovelRepository = NovelRepository(null),
    private val authRepository: AuthRepository = AuthRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow("")
    val errorMessage: StateFlow<String> = _errorMessage.asStateFlow()

    init {
        loadHomeData()
    }

    fun loadHomeData() {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = ""
            
            try {
                val currentUser = authRepository.getCurrentUser()
                val userData = currentUser?.let { 
                    authRepository.getUserData(it.uid).getOrNull() 
                }
                
                val topNovelsResult = novelRepository.getTopNovels(10)
                topNovelsResult.onSuccess { novels ->
                    _uiState.value = _uiState.value.copy(
                        topNovels = novels,
                        userName = userData?.get("nickname") as? String ?: "User",
                        userProfileImageUrl = userData?.get("profileImageUrl") as? String
                    )
                }.onFailure { exception ->
                    Log.e("HomeViewModel", "Failed to load top novels", exception)
                    _errorMessage.value = "Failed to load top novels"
                }
                
                val userPreferredGenresResult = novelRepository.getUserPreferredGenres()
                userPreferredGenresResult.onSuccess { userGenres ->
                    Log.d("HomeViewModel", "Got user preferred genres: $userGenres (count: ${userGenres.size})")
                    val recommendedNovelsResult = novelRepository.getRecommendedNovels(userGenres, 10)
                    recommendedNovelsResult.onSuccess { novels ->
                        _uiState.value = _uiState.value.copy(
                            recommendedNovels = novels,
                            userGenres = userGenres
                        )
                    }.onFailure { exception ->
                        Log.e("HomeViewModel", "Failed to load recommended novels", exception)
                        _errorMessage.value = "Failed to load recommended novels"
                    }
                }.onFailure { exception ->
                    Log.e("HomeViewModel", "Failed to get user preferred genres", exception)
                    val defaultGenres = listOf("Romance")
                    Log.d("HomeViewModel", "Using fallback genres: $defaultGenres")
                    val recommendedNovelsResult = novelRepository.getRecommendedNovels(defaultGenres, 10)
                    recommendedNovelsResult.onSuccess { novels ->
                        _uiState.value = _uiState.value.copy(
                            recommendedNovels = novels,
                            userGenres = defaultGenres
                        )
                    }
                }
                
            } catch (e: Exception) {
                Log.e("HomeViewModel", "Failed to load home data", e)
                _errorMessage.value = "Failed to load data"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun refreshData() {
        loadHomeData()
    }

    fun clearErrorMessage() {
        _errorMessage.value = ""
    }
}

data class HomeUiState(
    val userName: String = "",
    val userProfileImageUrl: String? = null,
    val topNovels: List<Novel> = emptyList(),
    val recommendedNovels: List<Novel> = emptyList(),
    val userGenres: List<String> = emptyList()
)
