package edu.bluejack24_2.novera.view_model

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import edu.bluejack24_2.novera.model.Novel
import edu.bluejack24_2.novera.model.Chapter
import edu.bluejack24_2.novera.model.ChapterWithProgress
import edu.bluejack24_2.novera.model.CreateChapterRequest
import edu.bluejack24_2.novera.model.ReadingListType
import edu.bluejack24_2.novera.repository.NovelRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class NovelDetailViewModel(
    private val novelRepository: NovelRepository = NovelRepository(null)
) : ViewModel() {

    private val _uiState = MutableStateFlow(NovelDetailUiState())
    val uiState: StateFlow<NovelDetailUiState> = _uiState.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow("")
    val errorMessage: StateFlow<String> = _errorMessage.asStateFlow()

    private val _currentUserId = MutableStateFlow<String?>(null)
    val currentUserId: StateFlow<String?> = _currentUserId.asStateFlow()

    init {
        _currentUserId.value = novelRepository.getCurrentUserId()
    }

    fun loadNovel(novelId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = ""
            
            novelRepository.getNovelById(novelId)
                .onSuccess { novel ->
                    _uiState.value = _uiState.value.copy(novel = novel)
                    
                    loadChapters(novelId)
                    loadLikeStatus(novelId)
                }
                .onFailure { exception ->
                    Log.e("NovelDetailViewModel", "Failed to load novel", exception)
                    _errorMessage.value = "Failed to load novel details"
                }
            
            _isLoading.value = false
        }
    }

    private suspend fun loadChapters(novelId: String) {
        Log.d("NovelDetailViewModel", "Loading chapters for novel: $novelId")

        novelRepository.getChaptersWithProgress(novelId)
            .onSuccess { chaptersWithProgress ->
                _uiState.value = _uiState.value.copy(
                    chaptersWithProgress = chaptersWithProgress,
                    chapters = chaptersWithProgress.map { it.chapter } 
                )
                Log.d("NovelDetailViewModel", "Loaded ${chaptersWithProgress.size} chapters with progress")
            }
            .onFailure { exception ->
                novelRepository.getChaptersByNovelId(novelId)
                    .onSuccess { chapters ->
                        val chaptersWithProgress = chapters.map { chapter ->
                            ChapterWithProgress(
                                chapter = chapter,
                                isRead = false,
                                readAt = null
                            )
                        }
                        _uiState.value = _uiState.value.copy(
                            chaptersWithProgress = chaptersWithProgress,
                            chapters = chapters
                        )
                        Log.d("NovelDetailViewModel", "Loaded ${chapters.size} chapters without progress (fallback)")
                    }
                    .onFailure { fallbackException ->
                        Log.e("NovelDetailViewModel", "Fallback chapter loading also failed", fallbackException)
                    }
            }
    }

    private suspend fun loadLikeStatus(novelId: String) {
        novelRepository.isNovelLiked(novelId)
            .onSuccess { isLiked ->
                _uiState.value = _uiState.value.copy(isLiked = isLiked)
            }
            .onFailure { exception ->
                Log.e("NovelDetailViewModel", "Failed to load like status", exception)
            }
    }

    fun toggleLike(novelId: String) {
        viewModelScope.launch {
            novelRepository.toggleLike(novelId)
                .onSuccess { newLikeStatus ->
                    _uiState.value = _uiState.value.copy(isLiked = newLikeStatus)
                    loadNovel(novelId)
                }
                .onFailure { exception ->
                    Log.e("NovelDetailViewModel", "Failed to toggle like", exception)
                    _errorMessage.value = "Failed to update like status"
                }
        }
    }

    fun showAddToListModal() {
        _uiState.value = _uiState.value.copy(showAddToListModal = true)
    }

    fun hideAddToListModal() {
        _uiState.value = _uiState.value.copy(showAddToListModal = false)
    }

    fun addToReadingList(novelId: String, listType: ReadingListType) {
        viewModelScope.launch {
            novelRepository.addToReadingList(novelId, listType.displayName)
                .onSuccess {
                    _uiState.value = _uiState.value.copy(showAddToListModal = false)
                }
                .onFailure { exception ->
                    Log.e("NovelDetailViewModel", "Failed to add to reading list", exception)
                    _errorMessage.value = "Failed to add to reading list"
                }
        }
    }

    fun showAddChapterModal() {
        _uiState.value = _uiState.value.copy(showAddChapterModal = true)
    }

    fun hideAddChapterModal() {
        _uiState.value = _uiState.value.copy(
            showAddChapterModal = false,
            chapterNumber = "",
            chapterTitle = "",
            chapterContent = "",
            chapterError = "",
            isCreatingChapter = false
        )
    }

    fun updateChapterNumber(number: String) {
        _uiState.value = _uiState.value.copy(chapterNumber = number)
    }

    fun updateChapterTitle(title: String) {
        _uiState.value = _uiState.value.copy(chapterTitle = title)
    }

    fun updateChapterContent(content: String) {
        _uiState.value = _uiState.value.copy(chapterContent = content)
    }

    fun createChapter(novelId: String) {
        val state = _uiState.value
        
        if (state.chapterNumber.isBlank() || state.chapterTitle.isBlank() || state.chapterContent.isBlank()) {
            _uiState.value = state.copy(chapterError = "All fields are required")
            return
        }

        val chapterNum = state.chapterNumber.toIntOrNull()
        if (chapterNum == null || chapterNum < 0) {
            _uiState.value = state.copy(chapterError = "Chapter number can not be negative")
            return
        }

        viewModelScope.launch {
            _uiState.value = state.copy(isCreatingChapter = true, chapterError = "")
            
            val request = CreateChapterRequest(
                chapterNumber = chapterNum,
                title = state.chapterTitle,
                content = state.chapterContent
            )

            novelRepository.createChapter(novelId, request)
                .onSuccess {
                    _uiState.value = _uiState.value.copy(isCreatingChapter = false)
                    hideAddChapterModal()
                    loadChapters(novelId)
                    loadNovel(novelId)
                }
                .onFailure { exception ->
                    _uiState.value = _uiState.value.copy(
                        chapterError = exception.message ?: "Failed to create chapter",
                        isCreatingChapter = false
                    )
                }
        }
    }

    fun deleteChapter(chapterId: String, novelId: String) {
        viewModelScope.launch {
            novelRepository.deleteChapter(chapterId, novelId)
                .onSuccess {
                    loadChapters(novelId)
                    loadNovel(novelId)
                }
                .onFailure { exception ->
                    Log.e("NovelDetailViewModel", "Failed to delete chapter", exception)
                    _errorMessage.value = "Failed to delete chapter"
                }
        }
    }

    fun clearErrorMessage() {
        _errorMessage.value = ""
    }
}

data class NovelDetailUiState(
    val novel: Novel? = null,
    val chapters: List<Chapter> = emptyList(),
    val chaptersWithProgress: List<ChapterWithProgress> = emptyList(),
    val isLiked: Boolean = false,
    val showAddToListModal: Boolean = false,
    val showAddChapterModal: Boolean = false,
    val chapterNumber: String = "",
    val chapterTitle: String = "",
    val chapterContent: String = "",
    val chapterError: String = "",
    val isCreatingChapter: Boolean = false
)