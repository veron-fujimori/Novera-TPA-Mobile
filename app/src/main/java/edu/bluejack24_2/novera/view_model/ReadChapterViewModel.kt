package edu.bluejack24_2.novera.view_model

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import edu.bluejack24_2.novera.model.Chapter
import edu.bluejack24_2.novera.model.CommentWithUserData
import edu.bluejack24_2.novera.model.CreateCommentRequest
import edu.bluejack24_2.novera.model.Novel
import edu.bluejack24_2.novera.repository.CommentRepository
import edu.bluejack24_2.novera.repository.NovelRepository
import edu.bluejack24_2.novera.utils.ReadingPreferencesDataStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ReadChapterViewModel(
    private val novelRepository: NovelRepository = NovelRepository(null),
    private val commentRepository: CommentRepository = CommentRepository(),
    private val readingPreferencesDataStore: ReadingPreferencesDataStore? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReadChapterUiState())
    val uiState: StateFlow<ReadChapterUiState> = _uiState.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow("")
    val errorMessage: StateFlow<String> = _errorMessage.asStateFlow()

    private val _comments = MutableStateFlow<List<CommentWithUserData>>(emptyList())
    val comments: StateFlow<List<CommentWithUserData>> = _comments.asStateFlow()

    private val _isLoadingComments = MutableStateFlow(false)
    val isLoadingComments: StateFlow<Boolean> = _isLoadingComments.asStateFlow()

    private val _newCommentText = MutableStateFlow("")
    val newCommentText: StateFlow<String> = _newCommentText.asStateFlow()

    private val _isPostingComment = MutableStateFlow(false)
    val isPostingComment: StateFlow<Boolean> = _isPostingComment.asStateFlow()

    private val _isCommentsVisible = MutableStateFlow(false)
    val isCommentsVisible: StateFlow<Boolean> = _isCommentsVisible.asStateFlow()

    private val _isReadingThemeDark = MutableStateFlow(false)
    val isReadingThemeDark: StateFlow<Boolean> = _isReadingThemeDark.asStateFlow()

    private val _readingFontSize = MutableStateFlow(16f)
    val readingFontSize: StateFlow<Float> = _readingFontSize.asStateFlow()

    private val _isSettingsModalVisible = MutableStateFlow(false)
    val isSettingsModalVisible: StateFlow<Boolean> = _isSettingsModalVisible.asStateFlow()

    init {
        loadReadingPreferences()
    }

    private fun loadReadingPreferences() {
        readingPreferencesDataStore?.let { dataStore ->
            viewModelScope.launch {
                dataStore.isDarkTheme.collect { isDark ->
                    _isReadingThemeDark.value = isDark
                }
            }
            
            viewModelScope.launch {
                dataStore.fontSize.collect { fontSize ->
                    _readingFontSize.value = fontSize
                }
            }
        }
    }

    fun loadChapter(chapterId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = ""

            try {
                val chapter = novelRepository.getChapterById(chapterId)
                if (chapter != null) {
                    _uiState.value = _uiState.value.copy(currentChapter = chapter)
                    
                    loadNovelAndChapters(chapter.novelId)
                    markChapterAsRead(chapter)
                    
                    loadComments(chapterId)
                } else {
                    _errorMessage.value = "Chapter not found"
                }
            } catch (e: Exception) {
                Log.e("ReadChapterViewModel", "Failed to load chapter", e)
                _errorMessage.value = "Failed to load chapter: ${e.message}"
            }

            _isLoading.value = false
        }
    }

    private suspend fun loadNovelAndChapters(novelId: String) {
        try {
            novelRepository.getNovelById(novelId)
                .onSuccess { novel ->
                    _uiState.value = _uiState.value.copy(novel = novel)
                }
                .onFailure { exception ->
                    Log.e("ReadChapterViewModel", "Failed to load novel", exception)
                }

            novelRepository.getChaptersByNovelId(novelId)
                .onSuccess { chapters ->
                    val sortedChapters = chapters.sortedBy { it.chapterNumber }
                    _uiState.value = _uiState.value.copy(allChapters = sortedChapters)
                    
                    updateNavigationInfo()
                }
                .onFailure { exception ->
                    Log.e("ReadChapterViewModel", "Failed to load chapters", exception)
                }
        } catch (e: Exception) {
            Log.e("ReadChapterViewModel", "Failed to load novel and chapters", e)
        }
    }

    private fun updateNavigationInfo() {
        val currentChapter = _uiState.value.currentChapter ?: return
        val allChapters = _uiState.value.allChapters
        
        val currentIndex = allChapters.indexOfFirst { it.chapterId == currentChapter.chapterId }
        
        val previousChapter = if (currentIndex > 0) allChapters[currentIndex - 1] else null
        val nextChapter = if (currentIndex < allChapters.size - 1) allChapters[currentIndex + 1] else null
        
        _uiState.value = _uiState.value.copy(
            previousChapter = previousChapter,
            nextChapter = nextChapter
        )
    }

    private suspend fun markChapterAsRead(chapter: Chapter) {
        try {
            novelRepository.markChapterAsRead(
                chapterId = chapter.chapterId,
                novelId = chapter.novelId,
                chapterNumber = chapter.chapterNumber
            )
            Log.d("ReadChapterViewModel", "Marked chapter ${chapter.chapterNumber} as read")
        } catch (e: Exception) {
            Log.e("ReadChapterViewModel", "Failed to mark chapter as read", e)
        }
    }

    private fun loadComments(chapterId: String) {
        commentRepository.stopListeningToComments(chapterId)
        
        _isLoadingComments.value = true
        
        commentRepository.startListeningToComments(chapterId) { commentsWithUserData ->
            _comments.value = commentsWithUserData
            _isLoadingComments.value = false
            Log.d("ReadChapterViewModel", "Real-time update: ${commentsWithUserData.size} comments")
        }
    }

    override fun onCleared() {
        super.onCleared()
        val currentChapter = _uiState.value.currentChapter
        currentChapter?.let { 
            commentRepository.stopListeningToComments(it.chapterId)
        }
    }

    fun toggleCommentsVisibility() {
        _isCommentsVisible.value = !_isCommentsVisible.value
    }

    fun updateCommentText(text: String) {
        _newCommentText.value = text
    }

    fun postComment() {
        val currentChapter = _uiState.value.currentChapter ?: return
        val commentText = _newCommentText.value.trim()
        
        if (commentText.isBlank() || commentText.length > 250) return

        viewModelScope.launch {
            _isPostingComment.value = true

            val request = CreateCommentRequest(content = commentText)
            
            commentRepository.createComment(
                chapterId = currentChapter.chapterId,
                novelId = currentChapter.novelId,
                request = request
            ).onSuccess {
                _newCommentText.value = ""
                Log.d("ReadChapterViewModel", "Comment posted successfully - real-time listener will update UI")
            }.onFailure { exception ->
                Log.e("ReadChapterViewModel", "Failed to post comment", exception)
                _errorMessage.value = "Failed to post comment: ${exception.message}"
            }

            _isPostingComment.value = false
        }
    }

    fun toggleCommentLike(commentId: String) {
        viewModelScope.launch {
            commentRepository.toggleCommentLike(commentId)
                .onSuccess { isLiked ->
                    val updatedComments = _comments.value.map { commentWithUserData ->
                        if (commentWithUserData.comment.commentId == commentId) {
                            val updatedComment = commentWithUserData.comment.copy(
                                likeCount = if (isLiked) {
                                    commentWithUserData.comment.likeCount + 1
                                } else {
                                    maxOf(0, commentWithUserData.comment.likeCount - 1)
                                }
                            )
                            commentWithUserData.copy(
                                comment = updatedComment,
                                isLikedByCurrentUser = isLiked
                            )
                        } else {
                            commentWithUserData
                        }
                    }
                    _comments.value = updatedComments
                }
                .onFailure { exception ->
                    Log.e("ReadChapterViewModel", "Failed to toggle comment like", exception)
                }
        }
    }

    fun deleteComment(commentId: String) {
        viewModelScope.launch {
            commentRepository.deleteComment(commentId)
                .onSuccess {
                    _comments.value = _comments.value.filter { 
                        it.comment.commentId != commentId 
                    }
                    Log.d("ReadChapterViewModel", "Comment deleted successfully")
                }
                .onFailure { exception ->
                    Log.e("ReadChapterViewModel", "Failed to delete comment", exception)
                    _errorMessage.value = "Failed to delete comment: ${exception.message}"
                }
        }
    }

    fun editComment(commentId: String, newContent: String) {
        viewModelScope.launch {
            commentRepository.updateComment(commentId, newContent)
                .onSuccess {
                    val updatedComments = _comments.value.map { commentWithUserData ->
                        if (commentWithUserData.comment.commentId == commentId) {
                            val updatedComment = commentWithUserData.comment.copy(
                                content = newContent,
                                isEdited = true,
                                updatedAt = System.currentTimeMillis()
                            )
                            commentWithUserData.copy(comment = updatedComment)
                        } else {
                            commentWithUserData
                        }
                    }
                    _comments.value = updatedComments
                    Log.d("ReadChapterViewModel", "Comment edited successfully")
                }
                .onFailure { exception ->
                    Log.e("ReadChapterViewModel", "Failed to edit comment", exception)
                    _errorMessage.value = "Failed to edit comment: ${exception.message}"
                }
        }
    }

    fun navigateToPreviousChapter(): String? {
        return _uiState.value.previousChapter?.chapterId
    }

    fun navigateToNextChapter(): String? {
        return _uiState.value.nextChapter?.chapterId
    }

    fun getNovelId(): String? {
        return _uiState.value.novel?.novelId
    }

    fun clearErrorMessage() {
        _errorMessage.value = ""
    }

    fun toggleReadingTheme() {
        val newTheme = !_isReadingThemeDark.value
        _isReadingThemeDark.value = newTheme
        
        readingPreferencesDataStore?.let { dataStore ->
            viewModelScope.launch {
                dataStore.setDarkTheme(newTheme)
            }
        }
    }

    fun updateReadingFontSize(fontSize: Float) {
        _readingFontSize.value = fontSize
        
        readingPreferencesDataStore?.let { dataStore ->
            viewModelScope.launch {
                dataStore.setFontSize(fontSize)
            }
        }
    }

    fun showSettingsModal() {
        _isSettingsModalVisible.value = true
    }

    fun hideSettingsModal() {
        _isSettingsModalVisible.value = false
    }
}

data class ReadChapterUiState(
    val currentChapter: Chapter? = null,
    val novel: Novel? = null,
    val allChapters: List<Chapter> = emptyList(),
    val previousChapter: Chapter? = null,
    val nextChapter: Chapter? = null
)