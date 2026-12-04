package edu.bluejack24_2.novera.view

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import edu.bluejack24_2.novera.model.Novel
import edu.bluejack24_2.novera.navigation.BottomNavigationBar
import edu.bluejack24_2.novera.navigation.NoveraRoutes
import edu.bluejack24_2.novera.view_model.ExploreViewModel
import edu.bluejack24_2.novera.view.components.NovelDetailCard
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import edu.bluejack24_2.novera.view.components.VoiceSearchBar

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExploreScreen(
    navController: NavController,
    sortBy: String? = null,
    genre: String? = null,
    viewModel: ExploreViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isLoadingMore by viewModel.isLoadingMore.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val listState = rememberLazyListState()
    
    val initializedWithParams = remember { mutableStateOf<Set<String>>(emptySet()) }

    LaunchedEffect(sortBy, genre) {
        Log.d("ExploreScreen", "LaunchedEffect triggered - sortBy: $sortBy, genre: $genre")
        Log.d("ExploreScreen", "Current initialized params: ${initializedWithParams.value}")
        
        var shouldTriggerSearch = false
        
        if (sortBy != null) {
            val sortKey = "sort_${sortBy}"
            if (sortKey !in initializedWithParams.value) {
                Log.d("ExploreScreen", "Processing sortBy parameter: $sortBy")
                viewModel.updateSortBy(sortBy)
                initializedWithParams.value = initializedWithParams.value + sortKey
                shouldTriggerSearch = false
            }
        }
        
        if (genre != null && genre.isNotBlank()) {
            val genreKey = "genre_${genre}"
            if (genreKey !in initializedWithParams.value) {
                Log.d("ExploreScreen", "Processing genre parameter: $genre")
                val genreList = genre.split(",").map { it.trim() }.filter { it.isNotBlank() }
                Log.d("ExploreScreen", "Split genres into list: $genreList")
                Log.d("ExploreScreen", "Current UI state genres before setting: ${uiState.selectedGenres}")
                viewModel.setGenreFilters(genreList)
                Log.d("ExploreScreen", "After calling setGenreFilters")
                initializedWithParams.value = initializedWithParams.value + genreKey
                shouldTriggerSearch = false
                
                if ("initial_search" !in initializedWithParams.value) {
                    initializedWithParams.value = initializedWithParams.value + "initial_search"
                }
            }
        }
        
        if (sortBy == null && genre == null && initializedWithParams.value.isEmpty()) {
            Log.d("ExploreScreen", "No navigation parameters - doing initial search with defaults")
            viewModel.searchNovels()
            initializedWithParams.value = initializedWithParams.value + "initial_search"
        }
    }

    val shouldLoadMore by remember {
        derivedStateOf {
            val lastVisibleIndex = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val totalItems = listState.layoutInfo.totalItemsCount
            lastVisibleIndex >= totalItems - 3 && totalItems > 0
        }
    }

    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore && !isLoading && !isLoadingMore) {
            viewModel.loadMoreNovels()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Explore",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold
                        )
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            BottomNavigationBar(navController = navController)
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            VoiceSearchBar(
                query = uiState.searchQuery,
                onQueryChange = { query ->
                    viewModel.updateSearchQuery(query)
                },
                onSearch = { query ->
                    if (query.trim() != uiState.searchQuery.trim()) {
                        viewModel.updateSearchQuery(query)
                    } else {
                        viewModel.resetPagination()
                        viewModel.searchNovels()
                    }
                },
                placeholder = "Search novels...",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { viewModel.toggleGenreAccordion() },
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (uiState.selectedGenres.isNotEmpty()) 
                            MaterialTheme.colorScheme.primaryContainer 
                        else 
                            MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(
                        defaultElevation = if (uiState.selectedGenres.isNotEmpty()) 4.dp else 1.dp
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (uiState.selectedGenres.isEmpty()) {
                                "Genre"
                            } else {
                                "Genre (${uiState.selectedGenres.size})"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (uiState.selectedGenres.isNotEmpty()) 
                                MaterialTheme.colorScheme.onPrimaryContainer 
                            else 
                                MaterialTheme.colorScheme.onSurface
                        )
                        Icon(
                            imageVector = if (uiState.isGenreAccordionExpanded) 
                                Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = "Genre dropdown",
                            modifier = Modifier.size(20.dp),
                            tint = if (uiState.selectedGenres.isNotEmpty()) 
                                MaterialTheme.colorScheme.onPrimaryContainer 
                            else 
                                MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Card(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { viewModel.toggleSortAccordion() },
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (uiState.sortBy != "latest") {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                    ),
                    elevation = CardDefaults.cardElevation(
                        defaultElevation = if (uiState.sortBy != "latest") 4.dp else 1.dp
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when (uiState.sortBy) {
                                "likes" -> "Sort: Most Liked"
                                "latest" -> "Sort: Latest"
                                else -> "Sort By"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (uiState.sortBy != "latest") 
                                MaterialTheme.colorScheme.onPrimaryContainer 
                            else 
                                MaterialTheme.colorScheme.onSurface
                        )
                        Icon(
                            imageVector = if (uiState.isSortAccordionExpanded) 
                                Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = "Sort dropdown",
                            modifier = Modifier.size(20.dp),
                            tint = if (uiState.sortBy != "latest") 
                                MaterialTheme.colorScheme.onPrimaryContainer 
                            else 
                                MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (errorMessage.isNotBlank()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { viewModel.clearErrorMessage() }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "Dismiss error",
                                tint = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (uiState.isGenreAccordionExpanded) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            FlowRow(
                                modifier = Modifier.padding(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                uiState.availableGenres.forEach { genre ->
                                    FilterChip(
                                        onClick = { viewModel.toggleGenreFilter(genre) },
                                        label = { Text(genre) },
                                        selected = uiState.selectedGenres.contains(genre)
                                    )
                                }
                            }
                        }
                    }
                }

                if (uiState.isSortAccordionExpanded) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp)
                            ) {
                                val sortOptions = listOf(
                                    "latest" to "Latest",
                                    "likes" to "Most Liked"
                                )

                                sortOptions.forEach { (value, label) ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { viewModel.updateSortBy(value) }
                                            .padding(vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(
                                            selected = uiState.sortBy == value,
                                            onClick = { viewModel.updateSortBy(value) }
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(text = label)
                                    }
                                }
                            }
                        }
                    }
                }

                if (isLoading && uiState.novels.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }

                items(uiState.novels) { novel ->
                    NovelDetailCard(
                        novel = novel,
                        onClick = {
                            navController.navigate(NoveraRoutes.getNovelDetailRoute(novel.novelId))
                        }
                    )
                }

                if (isLoadingMore) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        }
                    }
                }

                if (!isLoading && uiState.novels.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "No novels found",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                )
                                Text(
                                    text = "Try adjusting your search or filters",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}