package edu.bluejack24_2.novera.view_model

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import edu.bluejack24_2.novera.model.CreateNovelRequest
import edu.bluejack24_2.novera.repository.NovelRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class CreateNovelViewModel(
    context: Context? = null,
    private val novelRepository: NovelRepository = NovelRepository(context)
) : ViewModel() {

    private val _uiState = MutableStateFlow(CreateNovelUiState())
    val uiState: StateFlow<CreateNovelUiState> = _uiState.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow("")
    val errorMessage: StateFlow<String> = _errorMessage.asStateFlow()

    private val _successMessage = MutableStateFlow("")
    val successMessage: StateFlow<String> = _successMessage.asStateFlow()

    val genreOptions = listOf(
        "Romance", "Fantasy", "Mystery", "Thriller", "Science Fiction",
        "Horror", "Adventure", "Drama", "Comedy", "Historical Fiction",
        "Young Adult", "Contemporary", "Paranormal", "Urban Fantasy", "Other"
    )

    fun updateTitle(title: String) {
        _uiState.value = _uiState.value.copy(title = title)
        clearMessages()
    }

    fun updateSynopsis(synopsis: String) {
        _uiState.value = _uiState.value.copy(synopsis = synopsis)
        clearMessages()
    }

    fun updateGenre(genre: String) {
        val currentGenres = _uiState.value.selectedGenres.toMutableList()
        if (currentGenres.contains(genre)) {
            currentGenres.remove(genre)
        } else {
            currentGenres.add(genre)
        }
        _uiState.value = _uiState.value.copy(selectedGenres = currentGenres)
        clearMessages()
    }

    fun updateCoverImage(uri: Uri?) {
        _uiState.value = _uiState.value.copy(coverImageUri = uri)
        clearMessages()
    }

    private fun clearMessages() {
        _errorMessage.value = ""
        _successMessage.value = ""
    }

    private fun validateInput(): Boolean {
        val state = _uiState.value
        clearMessages()

        return when {
            state.title.isBlank() -> {
                _errorMessage.value = "Please enter a title"
                false
            }
            state.title.length > 30 -> {
                _errorMessage.value = "Title must be 30 characters or less"
                false
            }
            state.synopsis.isBlank() -> {
                _errorMessage.value = "Please enter a synopsis"
                false
            }
            state.synopsis.length > 250 -> {
                _errorMessage.value = "Synopsis must be 250 characters or less"
                false
            }
            state.selectedGenres.isEmpty() -> {
                _errorMessage.value = "Please select at least one genre"
                false
            }
            state.selectedGenres.size > 3 -> {
                _errorMessage.value = "Please select maximum 3 genres"
                false
            }
            else -> {
                true
            }
        }
    }

    fun createNovel() {
        if (!validateInput()) return

        val state = _uiState.value

        if (state.coverImageUri != null) {
            if (state.coverImageUri.scheme == "file") {
                val path = state.coverImageUri.path
                if (path.isNullOrBlank()) {
                    _errorMessage.value = "Invalid image file. Please select a valid image."
                    return
                }
                val file = java.io.File(path)
                if (!file.exists()) {
                    _errorMessage.value = "Selected image file does not exist."
                    return
                }
            }
        }

        viewModelScope.launch {
            _isLoading.value = true
            clearMessages()

            val request = CreateNovelRequest(
                title = state.title.trim(),
                synopsis = state.synopsis.trim(),
                genres = state.selectedGenres,
                coverImageUri = state.coverImageUri
            )

            novelRepository.createNovel(request)
                .onSuccess { novelId ->
                    Log.d("CreateNovelViewModel", "Novel created successfully: $novelId")
                    _successMessage.value = "Novel published successfully!"
                    resetForm()
                }
                .onFailure { exception ->
                    Log.e("CreateNovelViewModel", "Failed to create novel", exception)
                    _errorMessage.value = exception.message ?: "Failed to create novel"
                }

            _isLoading.value = false
        }
    }

    private fun resetForm() {
        _uiState.value = CreateNovelUiState()
    }

    fun clearSuccessMessage() {
        _successMessage.value = ""
    }

    fun clearErrorMessage() {
        _errorMessage.value = ""
    }
}

data class CreateNovelUiState(
    val title: String = "",
    val synopsis: String = "",
    val selectedGenres: List<String> = emptyList(),
    val coverImageUri: Uri? = null
)
