package edu.bluejack24_2.novera.view_model

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import edu.bluejack24_2.novera.model.Novel
import edu.bluejack24_2.novera.model.ReadingList
import edu.bluejack24_2.novera.model.User
import edu.bluejack24_2.novera.repository.AuthRepository
import edu.bluejack24_2.novera.repository.NovelRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.async

enum class StatisticsType(val displayName: String) {
    LIKED("Novels Liked"),
    READ("Novels Read"), 
    WRITTEN("Novels Written")
}

enum class MyListType(val displayName: String, val listId: String) {
    DEFAULT("Default", "Default"),
    MOST_FAVORITE("Most Favorite", "Most Favorite"),
    AWESOME("Awesome", "Awesome")
}

class ProfileViewModel(
    private val context: Context? = null,
    private val authRepository: AuthRepository = AuthRepository(context),
    private val novelRepository: NovelRepository = NovelRepository(context)
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow("")
    val errorMessage: StateFlow<String> = _errorMessage.asStateFlow()

    private val _showNicknameModal = MutableStateFlow(false)
    val showNicknameModal: StateFlow<Boolean> = _showNicknameModal.asStateFlow()

    private val _showListModal = MutableStateFlow(false)
    val showListModal: StateFlow<Boolean> = _showListModal.asStateFlow()

    private val _selectedList = MutableStateFlow<ReadingList?>(null)
    val selectedList: StateFlow<ReadingList?> = _selectedList.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _showStatisticsModal = MutableStateFlow(false)
    val showStatisticsModal: StateFlow<Boolean> = _showStatisticsModal.asStateFlow()

    private val _selectedStatisticsType = MutableStateFlow<StatisticsType?>(null)
    val selectedStatisticsType: StateFlow<StatisticsType?> = _selectedStatisticsType.asStateFlow()

    private val _statisticsSearchQuery = MutableStateFlow("")
    val statisticsSearchQuery: StateFlow<String> = _statisticsSearchQuery.asStateFlow()

    private val _showMyListModal = MutableStateFlow(false)
    val showMyListModal: StateFlow<Boolean> = _showMyListModal.asStateFlow()

    private val _selectedMyListType = MutableStateFlow<MyListType?>(null)
    val selectedMyListType: StateFlow<MyListType?> = _selectedMyListType.asStateFlow()

    private val _myListSearchQuery = MutableStateFlow("")
    val myListSearchQuery: StateFlow<String> = _myListSearchQuery.asStateFlow()

    private val _myListNovels = MutableStateFlow<List<Novel>>(emptyList())
    val myListNovels: StateFlow<List<Novel>> = _myListNovels.asStateFlow()

    init {
        loadProfile()
    }

    fun loadProfile() {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = ""

            try {
                val currentUser = authRepository.getCurrentUser()
                if (currentUser == null) {
                    _errorMessage.value = "User not logged in"
                    return@launch
                }

                Log.d("ProfileViewModel", "Loading profile for user: ${currentUser.uid}")

                authRepository.getUserData(currentUser.uid)
                    .onSuccess { userData ->
                        val user = User(
                            userId = currentUser.uid,
                            nickname = userData["nickname"] as? String ?: "User",
                            email = userData["email"] as? String ?: "",
                            profileImageUrl = userData["profileImageUrl"] as? String,
                            createdAt = userData["createdAt"] as? Long ?: 0L,
                        )
                        _uiState.value = _uiState.value.copy(user = user)
                        Log.d("ProfileViewModel", "User data loaded: ${user.nickname}")
                    }
                    .onFailure { exception ->
                        Log.e("ProfileViewModel", "Failed to load user data", exception)
                        _errorMessage.value = "Failed to load user data"
                    }

                val loadStatisticsJob = async { loadUserStatistics(currentUser.uid) }
                val loadReadingListsJob = async { loadUserReadingLists(currentUser.uid) }
                val loadLikedNovelsJob = async { loadRecentlyLikedNovels(currentUser.uid) }
                val loadReadNovelsJob = async { loadRecentlyReadNovels(currentUser.uid) }
                val loadWrittenNovelsJob = async { loadWrittenNovels(currentUser.uid) }

                loadStatisticsJob.await()
                loadReadingListsJob.await()
                loadLikedNovelsJob.await()
                loadReadNovelsJob.await()
                loadWrittenNovelsJob.await()

                Log.d("ProfileViewModel", "All profile data loaded successfully")

            } catch (e: Exception) {
                Log.e("ProfileViewModel", "Failed to load profile", e)
                _errorMessage.value = "Failed to load profile: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    private suspend fun loadUserStatistics(userId: String) {
        try {
            Log.d("ProfileViewModel", "Loading user statistics for userId: $userId")
            
            val likedNovelsResult = novelRepository.getUserLikedNovels(userId)
            val likedCount = likedNovelsResult.getOrNull()?.size ?: 0
            Log.d("ProfileViewModel", "Liked novels count: $likedCount")

            val readNovelsResult = novelRepository.getUserReadNovels(userId)
            val readCount = readNovelsResult.getOrNull()?.size ?: 0
            Log.d("ProfileViewModel", "Read novels count: $readCount")

            val writtenNovelsResult = novelRepository.getUserNovels(userId)
            val writtenCount = writtenNovelsResult.getOrNull()?.size ?: 0
            Log.d("ProfileViewModel", "Written novels count: $writtenCount")

            _uiState.value = _uiState.value.copy(
                novelsLikedCount = likedCount,
                novelsReadCount = readCount,
                novelsWrittenCount = writtenCount
            )
            
            Log.d("ProfileViewModel", "User statistics updated - Liked: $likedCount, Read: $readCount, Written: $writtenCount")
        } catch (e: Exception) {
            Log.e("ProfileViewModel", "Failed to load user statistics", e)
        }
    }

    private suspend fun loadUserReadingLists(userId: String) {
        try {
            val readingListsResult = novelRepository.getUserReadingLists(userId)
            readingListsResult.onSuccess { lists ->
                _uiState.value = _uiState.value.copy(readingLists = lists)
            }
        } catch (e: Exception) {
            Log.e("ProfileViewModel", "Failed to load reading lists", e)
        }
    }

    private suspend fun loadRecentlyLikedNovels(userId: String) {
        try {
            Log.d("ProfileViewModel", "Loading recently liked novels for userId: $userId")
            val novelsResult = novelRepository.getUserLikedNovels(userId, limit = 10)
            novelsResult.onSuccess { novels ->
                Log.d("ProfileViewModel", "Loaded ${novels.size} recently liked novels")
                novels.forEach { novel ->
                    Log.d("ProfileViewModel", "Liked novel: ${novel.title} (ID: ${novel.novelId})")
                }
                _uiState.value = _uiState.value.copy(recentlyLikedNovels = novels)
            }.onFailure { exception ->
                Log.e("ProfileViewModel", "Failed to load recently liked novels", exception)
            }
        } catch (e: Exception) {
            Log.e("ProfileViewModel", "Failed to load recently liked novels", e)
        }
    }

    private suspend fun loadRecentlyReadNovels(userId: String) {
        try {
            Log.d("ProfileViewModel", "Loading recently read novels for userId: $userId")
            val novelsResult = novelRepository.getUserReadNovels(userId, limit = 10)
            novelsResult.onSuccess { novels ->
                Log.d("ProfileViewModel", "Loaded ${novels.size} recently read novels")
                novels.forEach { novel ->
                    Log.d("ProfileViewModel", "Read novel: ${novel.title} (ID: ${novel.novelId})")
                }
                _uiState.value = _uiState.value.copy(recentlyReadNovels = novels)
            }.onFailure { exception ->
                Log.e("ProfileViewModel", "Failed to load recently read novels", exception)
            }
        } catch (e: Exception) {
            Log.e("ProfileViewModel", "Failed to load recently read novels", e)
        }
    }

    private suspend fun loadWrittenNovels(userId: String) {
        try {
            val novelsResult = novelRepository.getUserNovels(userId)
            novelsResult.onSuccess { novels ->
                _uiState.value = _uiState.value.copy(writtenNovels = novels)
            }
        } catch (e: Exception) {
            Log.e("ProfileViewModel", "Failed to load written novels", e)
        }
    }

    fun updateProfilePicture(imageUri: Uri) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val currentUser = authRepository.getCurrentUser()
                if (currentUser != null) {
                    authRepository.uploadProfilePicture(currentUser.uid, imageUri)
                        .onSuccess { imageUrl ->
                            val updatedUser = _uiState.value.user?.copy(profileImageUrl = imageUrl)
                            if (updatedUser != null) {
                                authRepository.saveUserToFirestore(updatedUser)
                                    .onSuccess {
                                        _uiState.value = _uiState.value.copy(user = updatedUser)
                                    }
                            }
                        }
                        .onFailure { exception ->
                            Log.e("ProfileViewModel", "Failed to upload profile picture", exception)
                            _errorMessage.value = "Failed to update profile picture"
                        }
                }
            } catch (e: Exception) {
                Log.e("ProfileViewModel", "Failed to update profile picture", e)
                _errorMessage.value = "Failed to update profile picture"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun showNicknameModal() {
        _showNicknameModal.value = true
    }

    fun hideNicknameModal() {
        _showNicknameModal.value = false
    }

    fun updateNickname(newNickname: String) {
        viewModelScope.launch {
            try {
                val currentUser = _uiState.value.user
                if (currentUser != null) {
                    val updatedUser = currentUser.copy(nickname = newNickname)
                    authRepository.saveUserToFirestore(updatedUser)
                        .onSuccess {
                            _uiState.value = _uiState.value.copy(user = updatedUser)
                            hideNicknameModal()
                        }
                        .onFailure { exception ->
                            Log.e("ProfileViewModel", "Failed to update nickname", exception)
                            _errorMessage.value = "Failed to update nickname"
                        }
                }
            } catch (e: Exception) {
                Log.e("ProfileViewModel", "Failed to update nickname", e)
                _errorMessage.value = "Failed to update nickname"
            }
        }
    }

    fun showListModal(readingList: ReadingList) {
        _selectedList.value = readingList
        _showListModal.value = true
    }

    fun hideListModal() {
        _showListModal.value = false
        _selectedList.value = null
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun getFilteredNovels(novels: List<Novel>): List<Novel> {
        val query = _searchQuery.value
        return if (query.isBlank()) {
            novels
        } else {
            novels.filter { novel ->
                novel.title.contains(query, ignoreCase = true) ||
                novel.authorName.contains(query, ignoreCase = true) ||
                novel.synopsis.contains(query, ignoreCase = true) ||
                novel.genres.any { it.contains(query, ignoreCase = true) }
            }
        }
    }

    fun showStatisticsModal(type: StatisticsType) {
        _selectedStatisticsType.value = type
        _statisticsSearchQuery.value = ""
        _showStatisticsModal.value = true
    }

    fun hideStatisticsModal() {
        _showStatisticsModal.value = false
        _selectedStatisticsType.value = null
        _statisticsSearchQuery.value = ""
    }

    fun updateStatisticsSearchQuery(query: String) {
        _statisticsSearchQuery.value = query
    }

    fun showMyListModal(type: MyListType) {
        _selectedMyListType.value = type
        _myListSearchQuery.value = ""
        _showMyListModal.value = true
        loadMyListNovels(type)
    }

    fun hideMyListModal() {
        _showMyListModal.value = false
        _selectedMyListType.value = null
        _myListSearchQuery.value = ""
        _myListNovels.value = emptyList()
    }

    fun updateMyListSearchQuery(query: String) {
        _myListSearchQuery.value = query
    }

    private fun loadMyListNovels(type: MyListType) {
        viewModelScope.launch {
            try {
                val currentUser = authRepository.getCurrentUser()
                if (currentUser == null) {
                    _myListNovels.value = emptyList()
                    return@launch
                }

                val listId = "${currentUser.uid}_${type.listId}"
                Log.d("ProfileViewModel", "Loading novels for list: $listId")

                val readingListResult = novelRepository.getUserReadingLists(currentUser.uid)
                readingListResult.onSuccess { readingLists ->
                    val targetList = readingLists.find { it.name == type.listId }
                    if (targetList != null) {
                        val novelsResult = novelRepository.getNovelsFromReadingList(targetList)
                        novelsResult.onSuccess { novels ->
                            Log.d("ProfileViewModel", "Loaded ${novels.size} novels for ${type.displayName}")
                            _myListNovels.value = novels
                        }.onFailure { exception ->
                            Log.e("ProfileViewModel", "Failed to load novels from list", exception)
                            _myListNovels.value = emptyList()
                        }
                    } else {
                        Log.d("ProfileViewModel", "List ${type.displayName} not found, showing empty list")
                        _myListNovels.value = emptyList()
                    }
                }.onFailure { exception ->
                    Log.e("ProfileViewModel", "Failed to load reading lists", exception)
                    _myListNovels.value = emptyList()
                }
            } catch (e: Exception) {
                Log.e("ProfileViewModel", "Failed to load my list novels", e)
                _myListNovels.value = emptyList()
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            try {
                authRepository.getCurrentUser()?.let {
                    com.google.firebase.auth.FirebaseAuth.getInstance().signOut()
                }
            } catch (e: Exception) {
                Log.e("ProfileViewModel", "Failed to logout", e)
            }
        }
    }

    fun clearErrorMessage() {
        _errorMessage.value = ""
    }

    fun refreshProfile() {
        Log.d("ProfileViewModel", "Refreshing profile data")
        loadProfile()
    }

    fun refreshStatistics() {
        viewModelScope.launch {
            try {
                val currentUser = authRepository.getCurrentUser()
                if (currentUser != null) {
                    Log.d("ProfileViewModel", "Refreshing statistics for user: ${currentUser.uid}")
                    loadUserStatistics(currentUser.uid)
                    loadRecentlyLikedNovels(currentUser.uid)
                    loadRecentlyReadNovels(currentUser.uid)
                }
            } catch (e: Exception) {
                Log.e("ProfileViewModel", "Failed to refresh statistics", e)
            }
        }
    }
}

data class ProfileUiState(
    val user: User? = null,
    val novelsLikedCount: Int = 0,
    val novelsReadCount: Int = 0,
    val novelsWrittenCount: Int = 0,
    val readingLists: List<ReadingList> = emptyList(),
    val recentlyLikedNovels: List<Novel> = emptyList(),
    val recentlyReadNovels: List<Novel> = emptyList(),
    val writtenNovels: List<Novel> = emptyList()
)
