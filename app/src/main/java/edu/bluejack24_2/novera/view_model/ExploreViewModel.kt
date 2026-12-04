package edu.bluejack24_2.novera.view_model

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import edu.bluejack24_2.novera.model.Novel
import edu.bluejack24_2.novera.model.NovelGenre
import edu.bluejack24_2.novera.repository.NovelRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay

class ExploreViewModel(
    private val novelRepository: NovelRepository = NovelRepository(null)
) : ViewModel() {

    private val _uiState = MutableStateFlow(ExploreUiState())
    val uiState: StateFlow<ExploreUiState> = _uiState.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isLoadingMore = MutableStateFlow(false)
    val isLoadingMore: StateFlow<Boolean> = _isLoadingMore.asStateFlow()

    private val _errorMessage = MutableStateFlow("")
    val errorMessage: StateFlow<String> = _errorMessage.asStateFlow()

    private var currentPage = 0
    private var hasMoreData = true
    private val pageSize = 10
    
    private var searchJob: Job? = null
    private var loadJob: Job? = null

    private val availableGenres = NovelGenre.values().map { it.displayName }

    init {
        Log.d("ExploreViewModel", "ViewModel initialized - instance: ${this.hashCode()}")
        _uiState.value = _uiState.value.copy(availableGenres = availableGenres)
    }

    fun searchNovels(query: String) {
        Log.d("ExploreViewModel", "searchNovels called with query: '$query'")
        updateSearchQuery(query)
    }

    fun updateSearchQuery(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
        
        searchJob?.cancel()
        
        searchJob = viewModelScope.launch {
            delay(1000)
            resetPagination()
            searchNovels()
        }
    }

    fun toggleGenreFilter(genre: String) {
        Log.d("ExploreViewModel", "toggleGenreFilter called with: $genre")
        Log.d("ExploreViewModel", "Current selectedGenres before toggle: ${_uiState.value.selectedGenres}")
        val currentFilters = _uiState.value.selectedGenres.toMutableList()
        if (currentFilters.contains(genre)) {
            currentFilters.remove(genre)
            Log.d("ExploreViewModel", "Removed genre: $genre")
        } else {
            currentFilters.add(genre)
            Log.d("ExploreViewModel", "Added genre: $genre")
        }
        _uiState.value = _uiState.value.copy(selectedGenres = currentFilters)
        Log.d("ExploreViewModel", "Updated selectedGenres to: $currentFilters")
        resetPagination()
        searchNovels()
    }

    fun setGenreFilters(genres: List<String>) {
        Log.d("ExploreViewModel", "setGenreFilters called with: $genres")
        Log.d("ExploreViewModel", "Current selectedGenres before setGenreFilters: ${_uiState.value.selectedGenres}")
        Log.d("ExploreViewModel", "Current loading state: ${_isLoading.value}")
        
        searchJob?.cancel()
        loadJob?.cancel()
        
        val updatedState = _uiState.value.copy(selectedGenres = genres)
        _uiState.value = updatedState
        
        Log.d("ExploreViewModel", "Set selectedGenres to: ${_uiState.value.selectedGenres}")
        Log.d("ExploreViewModel", "State after update - selectedGenres: ${_uiState.value.selectedGenres}, sortBy: ${_uiState.value.sortBy}")
        
        resetPagination()
        
        if (_isLoading.value) {
            Log.d("ExploreViewModel", "Currently loading, will force restart search")
            _isLoading.value = false
        }
        searchNovels()
    }

    fun updateSortBy(sortBy: String) {
        Log.d("ExploreViewModel", "updateSortBy called with: $sortBy")
        _uiState.value = _uiState.value.copy(sortBy = sortBy)
        Log.d("ExploreViewModel", "Updated sortBy to: ${_uiState.value.sortBy}")
        resetPagination()
        searchNovels()
    }

    fun toggleGenreAccordion() {
        _uiState.value = _uiState.value.copy(
            isGenreAccordionExpanded = !_uiState.value.isGenreAccordionExpanded
        )
    }

    fun toggleSortAccordion() {
        _uiState.value = _uiState.value.copy(
            isSortAccordionExpanded = !_uiState.value.isSortAccordionExpanded
        )
    }

    fun resetPagination() {
        Log.d("ExploreViewModel", "resetPagination called - preserving selected genres: ${_uiState.value.selectedGenres}")
        currentPage = 0
        hasMoreData = true
        val currentState = _uiState.value
        _uiState.value = currentState.copy(novels = emptyList())
        Log.d("ExploreViewModel", "resetPagination completed - selectedGenres: ${_uiState.value.selectedGenres}")
    }

    fun searchNovels() {
        loadJob?.cancel()
        
        if (_isLoading.value) {
            Log.d("ExploreViewModel", "searchNovels called but already loading, forcing cancel")
            loadJob?.cancel()
            _isLoading.value = false
        }
        
        Log.d("ExploreViewModel", "searchNovels called - currentPage: $currentPage")
        Log.d("ExploreViewModel", "Current selectedGenres at start of searchNovels: ${_uiState.value.selectedGenres}")
        Log.d("ExploreViewModel", "Current state - sortBy: ${_uiState.value.sortBy}, query: '${_uiState.value.searchQuery}'")
        
        loadJob = viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = ""
            
            val state = _uiState.value
            Log.d("ExploreViewModel", "Search params - sortBy: ${state.sortBy}, genres: ${state.selectedGenres}, query: '${state.searchQuery}'")
            Log.d("ExploreViewModel", "About to call repository with filterByGenres: ${state.selectedGenres}")
            
            novelRepository.getNovelsWithPagination(
                page = currentPage,
                pageSize = pageSize,
                sortBy = state.sortBy,
                filterByGenres = state.selectedGenres,
                searchQuery = state.searchQuery
            )
                .onSuccess { novels ->
                    Log.d("ExploreViewModel", "Received ${novels.size} novels from repository with filter: ${state.selectedGenres}")
                    hasMoreData = novels.size == pageSize
                    val currentState = _uiState.value

                    val updatedNovels = if (currentPage == 0) {
                        Log.d("ExploreViewModel", "Page 0: Replacing novel list with ${novels.size} novels")
                        novels
                    } else {
                        Log.d("ExploreViewModel", "Page $currentPage: Appending ${novels.size} novels to existing ${currentState.novels.size}")
                        currentState.novels + novels
                    }
                    
                    _uiState.value = currentState.copy(novels = updatedNovels)
                    Log.d("ExploreViewModel", "Total novels in UI state: ${updatedNovels.size}")
                    Log.d("ExploreViewModel", "Current selectedGenres after update: ${_uiState.value.selectedGenres}")
                    currentPage++
                }
                .onFailure { exception ->
                    Log.e("ExploreViewModel", "Failed to load novels", exception)
                    _errorMessage.value = "Failed to load novels"
                }
            
            _isLoading.value = false
            Log.d("ExploreViewModel", "searchNovels completed - selectedGenres: ${_uiState.value.selectedGenres}")
        }
    }

    fun loadMoreNovels() {
        if (!hasMoreData || _isLoadingMore.value || _isLoading.value) return
        
        viewModelScope.launch {
            _isLoadingMore.value = true
            
            val state = _uiState.value
            novelRepository.getNovelsWithPagination(
                page = currentPage,
                pageSize = pageSize,
                sortBy = state.sortBy,
                filterByGenres = state.selectedGenres,
                searchQuery = state.searchQuery
            )
                .onSuccess { novels ->
                    hasMoreData = novels.size == pageSize
                    _uiState.value = state.copy(novels = state.novels + novels)
                    currentPage++
                }
                .onFailure { exception ->
                    Log.e("ExploreViewModel", "Failed to load more novels", exception)
                }
            
            _isLoadingMore.value = false
        }
    }

    fun clearErrorMessage() {
        _errorMessage.value = ""
    }
}

data class ExploreUiState(
    val novels: List<Novel> = emptyList(),
    val availableGenres: List<String> = emptyList(),
    val selectedGenres: List<String> = emptyList(),
    val searchQuery: String = "",
    val sortBy: String = "latest",
    val isGenreAccordionExpanded: Boolean = false,
    val isSortAccordionExpanded: Boolean = false
)