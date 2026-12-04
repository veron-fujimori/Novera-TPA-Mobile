package edu.bluejack24_2.novera.view

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import edu.bluejack24_2.novera.model.Chapter
import edu.bluejack24_2.novera.model.ReadingListType
import edu.bluejack24_2.novera.navigation.BottomNavigationBar
import edu.bluejack24_2.novera.view.components.ChapterCard
import edu.bluejack24_2.novera.view_model.NovelDetailViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import edu.bluejack24_2.novera.navigation.NoveraRoutes

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NovelDetailScreen(
    navController: NavController,
    novelId: String,
    viewModel: NovelDetailViewModel = viewModel(),
    onNavigateBack: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val currentUserId by viewModel.currentUserId.collectAsState()

    LaunchedEffect(novelId) {
        viewModel.loadNovel(novelId)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = uiState.novel?.title ?: "Novel Details",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            BottomNavigationBar(navController = navController)
        },
        floatingActionButton = {
            if (uiState.novel?.authorId == currentUserId) {
                FloatingActionButton(
                    onClick = { viewModel.showAddChapterModal() },
                    containerColor = MaterialTheme.colorScheme.primary
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add Chapter"
                    )
                }
            }
        }
    ) { paddingValues ->
        if (isLoading && uiState.novel == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            uiState.novel?.let { novel ->
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        NovelHeader(
                            novel = novel,
                            isLiked = uiState.isLiked,
                            onLikeClick = { viewModel.toggleLike(novelId) },
                            onAddToListClick = { viewModel.showAddToListModal() }
                        )
                    }

                    item {
                        SynopsisSection(synopsis = novel.synopsis)
                    }

                    item {
                        ActionButtons(
                            navController = navController,
                            novelId = novelId,
                            chapters = uiState.chaptersWithProgress
                        )
                    }

                    item {
                        Text(
                            text = "Chapter List",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                    
                    if (isLoading) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(60.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    }
                    
                    val sortedChapters = uiState.chaptersWithProgress.sortedBy { it.chapter.chapterNumber }
                    items(
                        items = sortedChapters,
                        key = { it.chapter.chapterId }
                    ) { chapterWithProgress ->
                        ChapterCard(
                            chapterWithProgress = chapterWithProgress,
                            isAuthor = novel.authorId == currentUserId,
                            onClick = {
                            navController.navigate(
                                NoveraRoutes.getReadChapterRouteWithNovel(
                                    chapterWithProgress.chapter.chapterId, 
                                    novelId
                                )
                            ) {
                                popUpTo(NoveraRoutes.getNovelDetailRoute(novelId)) {
                                    inclusive = false
                                }
                                launchSingleTop = true
                            }
                        },
                    onDeleteClick = {
                        viewModel.deleteChapter(chapterWithProgress.chapter.chapterId, novelId)
                    }
                        )
                    }
                    
                    if (uiState.chaptersWithProgress.isEmpty() && !isLoading) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(120.dp)
                                    .background(
                                        MaterialTheme.colorScheme.surface,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .border(
                                        1.dp,
                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                                        RoundedCornerShape(12.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MenuBook,
                                        contentDescription = null,
                                        modifier = Modifier.size(32.dp),
                                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "No chapters available",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                    )
                                    if (novel.authorId == currentUserId) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Tap the + button to add your first chapter",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    
                    if (errorMessage.isNotEmpty()) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer
                                )
                            ) {
                                Text(
                                    text = "Error: $errorMessage",
                                    modifier = Modifier.padding(16.dp),
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }
            }
        }
        
        if (uiState.showAddToListModal) {
            AddToListModal(
                onDismiss = { viewModel.hideAddToListModal() },
                onAddToList = { listType ->
                    viewModel.addToReadingList(novelId, listType)
                }
            )
        }
        
        if (uiState.showAddChapterModal) {
            AddChapterModal(
                uiState = uiState,
                onDismiss = { viewModel.hideAddChapterModal() },
                onChapterNumberChange = viewModel::updateChapterNumber,
                onChapterTitleChange = viewModel::updateChapterTitle,
                onChapterContentChange = viewModel::updateChapterContent,
                onPublish = { viewModel.createChapter(novelId) }
            )
        }
        
        if (errorMessage.isNotEmpty()) {
            LaunchedEffect(errorMessage) {
                viewModel.clearErrorMessage()
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NovelHeader(
    novel: edu.bluejack24_2.novera.model.Novel,
    isLiked: Boolean,
    onLikeClick: () -> Unit,
    onAddToListClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth()
    ) {
        Card(
            modifier = Modifier.size(120.dp, 180.dp),
            shape = RoundedCornerShape(12.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                if (!novel.coverImageUrl.isNullOrEmpty()) {
                    AsyncImage(
                        model = novel.coverImageUrl,
                        contentDescription = "Cover of ${novel.title}",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFFECBD8E)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                Icons.Default.MenuBook,
                                contentDescription = "Novel placeholder",
                                modifier = Modifier.size(32.dp),
                                tint = Color.White
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = novel.title.take(2).uppercase(),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    fontSize = 12.sp
                                ),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
        
        Spacer(modifier = Modifier.width(16.dp))
        
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = novel.authorName,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 14.sp,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                ),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            
            Spacer(modifier = Modifier.height(3.dp))
            
            Text(
                text = novel.title,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            
            Spacer(modifier = Modifier.height(5.dp))
            
            if (novel.genres.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    novel.genres.take(3).forEach { genre ->
                        Text(
                            text = genre,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .background(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                                    RoundedCornerShape(4.dp)
                                )
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    if (novel.genres.size > 3) {
                        Text(
                            text = "+${novel.genres.size - 3}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            modifier = Modifier
                                .background(
                                    MaterialTheme.colorScheme.surfaceVariant,
                                    RoundedCornerShape(4.dp)
                                )
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(8.dp))
            }
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = when (novel.chapterCount) {
                            0 -> "No chapters"
                            1 -> "1 chapter"
                            else -> "${novel.chapterCount} chapters"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 12.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    
                    Text(
                        text = "|",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                    )
                    
                    Text(
                        text = "Updated ${formatDateForHeader(novel.updatedAt)}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
                
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Default.Favorite,
                        contentDescription = "Likes",
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = formatLikeCount(novel.likeCount),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onLikeClick,
                ) {
                    Icon(
                        imageVector = if(isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = if (isLiked) "Unlike" else "Like",
                        tint = if (isLiked) Color.Red else Color.Black,
                    )
                }
                
                IconButton(
                    onClick = onAddToListClick,
                ) {
                    Icon(
                        imageVector = Icons.Default.AddCircle,
                        contentDescription = "Add to List",
                        tint = Color(0xFFECBD8E),
                    )
                }
            }
        }
    }
}

@Composable
private fun SynopsisSection(synopsis: String) {
    Column {
        Text(
            text = "Synopsis",
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold
            )
        )

        Spacer(modifier = Modifier.height(3.dp))

        Text(
            text = synopsis.ifEmpty { "No synopsis available." },
            style = MaterialTheme.typography.bodySmall,
            lineHeight = MaterialTheme.typography.bodyLarge.lineHeight * 0.7,
            color = if (synopsis.isEmpty())
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            else
                MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun ActionButtons(
    navController: NavController,
    novelId: String,
    chapters: List<edu.bluejack24_2.novera.model.ChapterWithProgress>
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Button(
            onClick = { 
                val firstUnreadChapter = chapters.find { !it.isRead }?.chapter
                val targetChapter = firstUnreadChapter ?: chapters.firstOrNull()?.chapter
                
                targetChapter?.let { chapter ->
                    navController.navigate(
                        NoveraRoutes.getReadChapterRouteWithNovel(chapter.chapterId, novelId)
                    ) {
                        popUpTo(NoveraRoutes.getNovelDetailRoute(novelId)) {
                            inclusive = false
                        }
                        launchSingleTop = true
                    }
                }
            },
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary
            ),
            enabled = chapters.isNotEmpty()
        ) {
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Start Reading")
        }

        OutlinedButton(
            onClick = { 
                val latestChapter = chapters.maxByOrNull { it.chapter.chapterNumber }?.chapter
                
                latestChapter?.let { chapter ->
                    navController.navigate(
                        NoveraRoutes.getReadChapterRouteWithNovel(chapter.chapterId, novelId)
                    ) {
                        popUpTo(NoveraRoutes.getNovelDetailRoute(novelId)) {
                            inclusive = false
                        }
                        launchSingleTop = true
                    }
                }
            },
            modifier = Modifier.weight(1f),
            enabled = chapters.isNotEmpty()
        ) {
            Text("Latest Chapter")
        }
    }
}

@Composable
private fun AddToListModal(
    onDismiss: () -> Unit,
    onAddToList: (ReadingListType) -> Unit
) {
    var selectedList by remember { mutableStateOf(ReadingListType.DEFAULT) }
    
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(0.9f),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp)
            ) {
                Text(
                    text = "Add to Reading List",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold
                    )
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                ReadingListType.values().forEach { listType ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedList = listType }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedList == listType,
                            onClick = { selectedList = listType }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = listType.displayName,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(24.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }
                    
                    Button(
                        onClick = { onAddToList(selectedList) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Add")
                    }
                }
            }
        }
    }
}

@Composable
private fun AddChapterModal(
    uiState: edu.bluejack24_2.novera.view_model.NovelDetailUiState,
    onDismiss: () -> Unit,
    onChapterNumberChange: (String) -> Unit,
    onChapterTitleChange: (String) -> Unit,
    onChapterContentChange: (String) -> Unit,
    onPublish: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(0.95f),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState())

            ) {
                Text(
                    text = "Add New Chapter",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold
                    )
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                OutlinedTextField(
                    value = uiState.chapterNumber,
                    onValueChange = onChapterNumberChange,
                    label = { Text("Chapter Number") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                
                Spacer(modifier = Modifier.height(12.dp))
                
                OutlinedTextField(
                    value = uiState.chapterTitle,
                    onValueChange = onChapterTitleChange,
                    label = { Text("Chapter Title") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                
                Spacer(modifier = Modifier.height(12.dp))
                
                OutlinedTextField(
                    value = uiState.chapterContent,
                    onValueChange = onChapterContentChange,
                    label = { Text("Chapter Content") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp),
                    maxLines = 10
                )
                
                if (uiState.chapterError.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = uiState.chapterError,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                
                Spacer(modifier = Modifier.height(24.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }
                    
                    Button(
                        onClick = onPublish,
                        modifier = Modifier.weight(1f),
                        enabled = !uiState.isCreatingChapter
                    ) {
                        if (uiState.isCreatingChapter) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Text("Publish")
                        }
                    }
                }
            }
        }
    }
}

private fun formatDate(timestamp: Long): String {
    return try {
        val date = Date(timestamp)
        SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(date)
    } catch (e: Exception) {
        "Unknown"
    }
}

private fun formatLikeCount(count: Int): String {
    return when {
        count >= 1000000 -> "${count / 1000000}M"
        count >= 1000 -> "${count / 1000}K"
        else -> count.toString()
    }
}

private fun formatDateForHeader(timestamp: Long): String {
    return try {
        val date = Date(timestamp)
        val now = Date()
        val diff = now.time - date.time
        
        when {
            diff < 86400000 -> "today"
            diff < 604800000 -> {
                val days = (diff / 86400000).toInt()
                if (days == 1) "1 day ago" else "$days days ago"
            }
            diff < 2592000000 -> {
                val weeks = (diff / 604800000).toInt()
                if (weeks == 1) "1 week ago" else "$weeks weeks ago"
            }
            else -> SimpleDateFormat("MMM dd", Locale.getDefault()).format(date)
        }
    } catch (e: Exception) {
        "Recently"
    }
}