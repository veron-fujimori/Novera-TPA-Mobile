package edu.bluejack24_2.novera.view

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Comment
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import edu.bluejack24_2.novera.navigation.BottomNavigationBar
import edu.bluejack24_2.novera.navigation.NoveraRoutes
import edu.bluejack24_2.novera.view.components.CommentSection
import edu.bluejack24_2.novera.view.components.ReadingSettingsModal
import edu.bluejack24_2.novera.view_model.ReadChapterViewModel
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import edu.bluejack24_2.novera.R
import edu.bluejack24_2.novera.utils.ReadingPreferencesDataStore

object ReadingTheme {
    val LightBackground = Color(0xFFFAFAFA)
    val LightTextColor = Color(0xFF333333)
    
    val DarkBackground = Color(0xFF202124)
    val DarkTextColor = Color(0xFFE0E0E0)
    
    val TopBarBackground = Color(0xFFF5E6D3)
    val TitleColor = Color(0xFF8B5A2B)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReadChapterScreen(
    navController: NavController,
    chapterId: String,
    novelId: String? = null,
    onNavigateBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val readingPreferencesDataStore = remember { ReadingPreferencesDataStore(context) }
    
    val viewModel: ReadChapterViewModel = viewModel {
        ReadChapterViewModel(
            readingPreferencesDataStore = readingPreferencesDataStore
        )
    }
    
    val uiState by viewModel.uiState.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    
    val comments by viewModel.comments.collectAsState()
    val isLoadingComments by viewModel.isLoadingComments.collectAsState()
    val newCommentText by viewModel.newCommentText.collectAsState()
    val isPostingComment by viewModel.isPostingComment.collectAsState()
    val isCommentsVisible by viewModel.isCommentsVisible.collectAsState()
    
    val isReadingThemeDark by viewModel.isReadingThemeDark.collectAsState()
    val readingFontSize by viewModel.readingFontSize.collectAsState()
    val isSettingsModalVisible by viewModel.isSettingsModalVisible.collectAsState()
    
    val readingBackgroundColor = if (isReadingThemeDark) {
        ReadingTheme.DarkBackground
    } else {
        ReadingTheme.LightBackground
    }
    
    val readingTextColor = if (isReadingThemeDark) {
        ReadingTheme.DarkTextColor
    } else {
        ReadingTheme.LightTextColor
    }

    LaunchedEffect(chapterId) {
        viewModel.loadChapter(chapterId)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = uiState.currentChapter?.title ?: stringResource(R.string.loading),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Medium
                        ),
                        maxLines = 1
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = { 
                            val targetNovelId = novelId ?: viewModel.getNovelId()
                            if (targetNovelId != null) {
                                navController.navigate(NoveraRoutes.getNovelDetailRoute(targetNovelId)) {
                                    popUpTo(NoveraRoutes.getNovelDetailRoute(targetNovelId)) {
                                        inclusive = false
                                    }
                                    launchSingleTop = true
                                }
                            } else {
                                navController.popBackStack()
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.FormatListBulleted,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.toggleCommentsVisibility() }
                    ) {
                        BadgedBox(
                            badge = {
                                if (comments.isNotEmpty()) {
                                    Badge(containerColor = Color(0xFF8B5A2B)) {
                                        Text(
                                            text = comments.size.toString(),
                                            color = Color.White,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Comment,
                                contentDescription = stringResource(R.string.comments),
                                tint = if (isCommentsVisible) Color(0xFF8B5A2B) else Color.Black
                            )
                        }
                    }
                    
                    IconButton(onClick = { viewModel.showSettingsModal() }) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = stringResource(R.string.settings)
                        )
                    }
                }
            )
        },
        bottomBar = {
            Column {
                CommentSection(
                    isVisible = isCommentsVisible,
                    comments = comments,
                    isLoadingComments = isLoadingComments,
                    newCommentText = newCommentText,
                    isPostingComment = isPostingComment,
                    onCommentTextChange = viewModel::updateCommentText,
                    onPostComment = viewModel::postComment,
                    onToggleCommentLike = viewModel::toggleCommentLike,
                    onDeleteComment = viewModel::deleteComment,
                    onEditComment = viewModel::editComment
                )
                
                ChapterNavigationBar(
                    previousChapter = uiState.previousChapter,
                    nextChapter = uiState.nextChapter,
                    onPreviousClick = {
                        viewModel.navigateToPreviousChapter()?.let { prevChapterId ->
                            navController.navigate(
                                NoveraRoutes.getReadChapterRouteWithNovel(
                                    prevChapterId, 
                                    novelId ?: viewModel.getNovelId() ?: ""
                                )
                            ) {
                                popUpTo(navController.currentDestination?.route ?: "") {
                                    inclusive = true
                                }
                                launchSingleTop = true
                            }
                        }
                    },
                    onNextClick = {
                        viewModel.navigateToNextChapter()?.let { nextChapterId ->
                            navController.navigate(
                                NoveraRoutes.getReadChapterRouteWithNovel(
                                    nextChapterId, 
                                    novelId ?: viewModel.getNovelId() ?: ""
                                )
                            ) {
                                popUpTo(navController.currentDestination?.route ?: "") {
                                    inclusive = true
                                }
                                launchSingleTop = true
                            }
                        }
                    },
                    onAllChaptersClick = {
                        val targetNovelId = novelId ?: viewModel.getNovelId()
                        if (targetNovelId != null) {
                            navController.navigate(NoveraRoutes.getNovelDetailRoute(targetNovelId)) {
                                popUpTo(NoveraRoutes.getNovelDetailRoute(targetNovelId)) {
                                    inclusive = false
                                }
                                launchSingleTop = true
                            }
                        }
                    }
                )
                BottomNavigationBar(navController = navController)
            }
        },
        containerColor = readingBackgroundColor
    ) { paddingValues ->
        
        ReadingSettingsModal(
            isVisible = isSettingsModalVisible,
            isDarkTheme = isReadingThemeDark,
            fontSize = readingFontSize,
            onDismiss = viewModel::hideSettingsModal,
            onThemeToggle = viewModel::toggleReadingTheme,
            onFontSizeChange = viewModel::updateReadingFontSize
        )
        
        if (isLoading && uiState.currentChapter == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = Color(0xFF8B5A2B)
                )
            }
        } else if (errorMessage.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = stringResource(R.string.error),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                        color = readingTextColor.copy(alpha = 0.7f)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { viewModel.clearErrorMessage() }
                    ) {
                        Text(stringResource(R.string.retry))
                    }
                }
            }
        } else {
            uiState.currentChapter?.let { chapter ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    Text(
                        text = stringResource(R.string.chapter_title, chapter.chapterNumber),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        ),
                        color = ReadingTheme.TitleColor,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    Text(
                        text = chapter.title.uppercase(),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            letterSpacing = 1.sp
                        ),
                        color = readingTextColor,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    
                    Spacer(modifier = Modifier.height(24.dp))
                    
                    Text(
                        text = chapter.content,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = readingFontSize.sp,
                            lineHeight = (readingFontSize * 1.5f).sp
                        ),
                        color = readingTextColor,
                        textAlign = TextAlign.Justify,
                        modifier = Modifier.fillMaxWidth()
                    )
                    
                    Spacer(modifier = Modifier.height(if (isCommentsVisible) 200.dp else 120.dp))
                }
            }
        }
    }
}

@Composable
private fun ChapterNavigationBar(
    previousChapter: edu.bluejack24_2.novera.model.Chapter?,
    nextChapter: edu.bluejack24_2.novera.model.Chapter?,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    onAllChaptersClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = ReadingTheme.TopBarBackground,
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (previousChapter != null) {
                Button(
                    onClick = onPreviousClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF8B5A2B),
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.height(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowLeft,
                        contentDescription = "Previous",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = "Prev",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            } else {
                Spacer(modifier = Modifier.width(70.dp))
            }
            
            Button(
                onClick = onAllChaptersClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent,
                    contentColor = Color(0xFF8B5A2B)
                ),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                modifier = Modifier.height(36.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.FormatListBulleted,
                    contentDescription = "All Chapters",
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(2.dp))
                Text(
                    text = "All Chapter",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }
            
            if (nextChapter != null) {
                Button(
                    onClick = onNextClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF8B5A2B),
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.height(36.dp)
                ) {
                    Text(
                        text = "Next",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowRight,
                        contentDescription = "Next",
                        modifier = Modifier.size(16.dp)
                    )
                }
            } else {
                Spacer(modifier = Modifier.width(70.dp))
            }
        }
    }
}