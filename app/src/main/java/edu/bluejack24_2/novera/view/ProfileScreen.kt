package edu.bluejack24_2.novera.view

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import edu.bluejack24_2.novera.model.Novel
import edu.bluejack24_2.novera.navigation.BottomNavigationBar
import edu.bluejack24_2.novera.navigation.NoveraRoutes
import edu.bluejack24_2.novera.view.components.NovelCard
import edu.bluejack24_2.novera.view.components.NovelDetailCard
import edu.bluejack24_2.novera.view_model.ProfileViewModel
import edu.bluejack24_2.novera.view_model.StatisticsType
import edu.bluejack24_2.novera.view_model.MyListType

private fun isFuzzyMatch(text: String, query: String): Boolean {
    if (query.isBlank()) return true
    if (text.isBlank()) return false
    
    val textLower = text.lowercase()
    val queryLower = query.lowercase()
    
    if (textLower.contains(queryLower) || queryLower.contains(textLower)) {
        return true
    }

    if (kotlin.math.abs(textLower.length - queryLower.length) > queryLower.length) {
        return false
    }
    
    if (textLower.length >= 3 && queryLower.length >= 3 && textLower.length <= queryLower.length * 2) {
        val distance = damerauLevenshteinDistance(textLower, queryLower)
        val maxLength = maxOf(textLower.length, queryLower.length)
        val similarity = (maxLength - distance).toDouble() / maxLength
        
        if (similarity >= 0.6) {
            return true
        }
    }
    
    val textWords = textLower.split(" ", "-", "_", ".", ",").filter { it.isNotBlank() && it.length >= 2 }
    
    return textWords.any { word ->
        when {
            word.contains(queryLower) || queryLower.contains(word) -> true
            kotlin.math.abs(word.length - queryLower.length) > queryLower.length -> false
            word.length >= 2 && queryLower.length >= 2 -> {
                val distance = damerauLevenshteinDistance(word, queryLower)
                val maxLength = maxOf(word.length, queryLower.length)
                val similarity = (maxLength - distance).toDouble() / maxLength
                
                when {
                    maxLength <= 3 -> distance <= 1
                    maxLength <= 5 -> similarity >= 0.6
                    else -> similarity >= 0.7
                }
            }
            else -> false
        }
    }
}

private fun damerauLevenshteinDistance(s1: String, s2: String): Int {
    val len1 = s1.length
    val len2 = s2.length
    
    if (len1 == 0) return len2
    if (len2 == 0) return len1
    
    val maxDist = len1 + len2
    val h = HashMap<Char, Int>()
    
    for (i in 0 until len1) h[s1[i]] = 0
    for (i in 0 until len2) h[s2[i]] = 0
    
    val bigInt = Array(len1 + 2) { IntArray(len2 + 2) }
    
    bigInt[0][0] = maxDist
    for (i in 0..len1) {
        bigInt[i + 1][0] = maxDist
        bigInt[i + 1][1] = i
    }
    for (j in 0..len2) {
        bigInt[0][j + 1] = maxDist
        bigInt[1][j + 1] = j
    }
    
    for (i in 1..len1) {
        var db = 0
        for (j in 1..len2) {
            val i1 = h[s2[j - 1]] ?: 0
            val j1 = db
            var cost = 1
            if (s1[i - 1] == s2[j - 1]) {
                cost = 0
                db = j
            }
            
            bigInt[i + 1][j + 1] = minOf(
                bigInt[i][j] + cost,
                bigInt[i + 1][j] + 1,
                bigInt[i][j + 1] + 1,
                bigInt[i1][j1] + (i - i1 - 1) + 1 + (j - j1 - 1)
            )
        }
        h[s1[i - 1]] = i
    }
    
    return bigInt[len1 + 1][len2 + 1]
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    navController: NavController,
    onNavigateToLogin: () -> Unit = {}
) {
    val context = LocalContext.current
    val viewModel: ProfileViewModel = viewModel { ProfileViewModel(context) }
    
    val uiState by viewModel.uiState.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val showNicknameModal by viewModel.showNicknameModal.collectAsState()
    val showStatisticsModal by viewModel.showStatisticsModal.collectAsState()
    val selectedStatisticsType by viewModel.selectedStatisticsType.collectAsState()
    val statisticsSearchQuery by viewModel.statisticsSearchQuery.collectAsState()

    val showMyListModal by viewModel.showMyListModal.collectAsState()
    val selectedMyListType by viewModel.selectedMyListType.collectAsState()
    val myListSearchQuery by viewModel.myListSearchQuery.collectAsState()
    val myListNovels by viewModel.myListNovels.collectAsState()

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { viewModel.updateProfilePicture(it) }
    }

    LaunchedEffect(errorMessage) {
        if (errorMessage.isNotBlank()) {
            Toast.makeText(context, errorMessage, Toast.LENGTH_SHORT).show()
            viewModel.clearErrorMessage()
        }
    }

    Scaffold(
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
            ) {
                TopAppBar(
                    title = {
                        Text(
                            text = "Profile",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp
                            ),
                            color = Color.Black
                        )
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                viewModel.logout()
                                onNavigateToLogin()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Logout,
                                contentDescription = "Logout",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent
                    )
                )
            }
        },
        bottomBar = {
            BottomNavigationBar(navController = navController)
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        if (isLoading && uiState.user == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.primary
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                item {
                    ProfileWithStatisticsSection(
                        user = uiState.user,
                        onProfilePictureClick = { imagePickerLauncher.launch("image/*") },
                        onEditNicknameClick = { viewModel.showNicknameModal() },
                        novelsLiked = uiState.novelsLikedCount,
                        novelsRead = uiState.novelsReadCount,
                        novelsWritten = uiState.novelsWrittenCount,
                        onNovelsLikedClick = { viewModel.showStatisticsModal(StatisticsType.LIKED) },
                        onNovelsReadClick = { viewModel.showStatisticsModal(StatisticsType.READ) },
                        onNovelsWrittenClick = { viewModel.showStatisticsModal(StatisticsType.WRITTEN) }
                    )
                }

                item {
                    MyListsSection(
                        onDefaultClick = { viewModel.showMyListModal(MyListType.DEFAULT) },
                        onMostFavoriteClick = { viewModel.showMyListModal(MyListType.MOST_FAVORITE) },
                        onAwesomeClick = { viewModel.showMyListModal(MyListType.AWESOME) }
                    )
                }

                item {
                    NovelSection(
                        title = "Recently Liked",
                        novels = uiState.recentlyLikedNovels,
                        navController = navController
                    )
                }

                item {
                    NovelSection(
                        title = "Recently Read",
                        novels = uiState.recentlyReadNovels,
                        navController = navController
                    )
                }
            }
        }

        if (showNicknameModal) {
            NicknameEditModal(
                currentNickname = uiState.user?.nickname ?: "",
                onDismiss = { viewModel.hideNicknameModal() },
                onSave = { newNickname -> viewModel.updateNickname(newNickname) }
            )
        }

        if (showStatisticsModal && selectedStatisticsType != null) {
            StatisticsModal(
                statisticsType = selectedStatisticsType!!,
                uiState = uiState,
                searchQuery = statisticsSearchQuery,
                onSearchQueryChange = { viewModel.updateStatisticsSearchQuery(it) },
                onDismiss = { viewModel.hideStatisticsModal() },
                navController = navController
            )
        }

        if (showMyListModal && selectedMyListType != null) {
            MyListModal(
                myListType = selectedMyListType!!,
                novels = myListNovels,
                searchQuery = myListSearchQuery,
                onSearchQueryChange = { viewModel.updateMyListSearchQuery(it) },
                onDismiss = { viewModel.hideMyListModal() },
                navController = navController
            )
        }
    }
}

@Composable
private fun ProfileWithStatisticsSection(
    user: edu.bluejack24_2.novera.model.User?,
    onProfilePictureClick: () -> Unit,
    onEditNicknameClick: () -> Unit,
    novelsLiked: Int,
    novelsRead: Int,
    novelsWritten: Int,
    onNovelsLikedClick: () -> Unit,
    onNovelsReadClick: () -> Unit,
    onNovelsWrittenClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
                modifier = Modifier
                    .size(120.dp)
                    .clip(CircleShape)
                    .clickable { onProfilePictureClick() }
                    .border(
                        width = 3.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                                MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f),
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                            )
                        ),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                    if (user?.profileImageUrl != null) {
                        AsyncImage(
                            model = user.profileImageUrl,
                            contentDescription = "Profile Picture",
                            modifier = Modifier
                                .size(126.dp)
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "Default Profile",
                            modifier = Modifier.size(62.dp),
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Surface(
                    modifier = Modifier
                        .clickable { onEditNicknameClick() }
                        .padding(4.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Transparent
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = user?.nickname ?: "User",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 26.sp
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                        
                        Spacer(modifier = Modifier.width(8.dp))
                        
                        Surface(
                            modifier = Modifier.size(36.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit Nickname",
                                    modifier = Modifier.size(20.dp),
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = user?.email ?: "",
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatisticItem(
                        count = novelsLiked,
                        label = "Novels\nLiked",
                        color = MaterialTheme.colorScheme.primary,
                        onClick = onNovelsLikedClick
                    )
                    StatisticItem(
                        count = novelsRead,
                        label = "Novels\nRead",
                        color = MaterialTheme.colorScheme.primary,
                        onClick = onNovelsReadClick
                    )
                    StatisticItem(
                        count = novelsWritten,
                        label = "Novels\nWritten",
                        color = MaterialTheme.colorScheme.primary,
                        onClick = onNovelsWrittenClick
                    )
                }
            }
        }
    

@Composable
private fun StatisticItem(
    count: Int,
    label: String,
    color: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clickable { onClick() }
            .padding(8.dp),
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(12.dp)
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp
                ),
                color = color
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun MyListsSection(
    onDefaultClick: () -> Unit,
    onMostFavoriteClick: () -> Unit,
    onAwesomeClick: () -> Unit
) {
    Column {
        Text(
            text = "My Reading Lists",
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp
            ),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MyListCard(
                title = "Default",
                color = MaterialTheme.colorScheme.primary,
                gradient = Brush.verticalGradient(
                    colors = listOf(MaterialTheme.colorScheme.primary.copy(alpha = 0.13f), MaterialTheme.colorScheme.secondary.copy(alpha = 0.10f), Color.Transparent)
                ),
                onClick = onDefaultClick,
                modifier = Modifier.weight(1f)
            )

            MyListCard(
                title = "Most Favorite",
                color = MaterialTheme.colorScheme.primary,
                gradient = Brush.verticalGradient(
                    colors = listOf(MaterialTheme.colorScheme.primary.copy(alpha = 0.13f), MaterialTheme.colorScheme.secondary.copy(alpha = 0.10f), Color.Transparent)
                ),
                onClick = onMostFavoriteClick,
                modifier = Modifier.weight(1f)
            )

            MyListCard(
                title = "Awesome",
                color = MaterialTheme.colorScheme.primary,
                gradient = Brush.verticalGradient(
                    colors = listOf(MaterialTheme.colorScheme.primary.copy(alpha = 0.13f), MaterialTheme.colorScheme.secondary.copy(alpha = 0.10f), Color.Transparent)
                ),
                onClick = onAwesomeClick,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun MyListCard(
    title: String,
    color: Color,
    gradient: Brush,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .height(56.dp)
            .clickable { onClick() }
            .shadow(
                elevation = 6.dp,
                shape = RoundedCornerShape(16.dp),
                spotColor = color.copy(alpha = 0.3f)
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp
                ),
                color = color,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
            )
        }
    }
}

@Composable
private fun NovelSection(
    title: String,
    novels: List<Novel>,
    navController: NavController
) {
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp
            ),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        if (novels.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(horizontal = 4.dp)
            ) {
                items(novels.take(10)) { novel ->
                    NovelCard(
                        novel = novel,
                        onClick = {
                            navController.navigate(NoveraRoutes.getNovelDetailRoute(novel.novelId))
                        }
                    )
                }
            }
        } else {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = 4.dp,
                        shape = RoundedCornerShape(16.dp),
                        spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                    ),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .background(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.05f),
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.MenuBook,
                            contentDescription = null,
                            modifier = Modifier.size(40.dp),
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No novels yet",
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.Medium,
                                fontSize = 16.sp
                            ),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                        )
                        Text(
                            text = "Start exploring to see novels here",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 14.sp
                            ),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NicknameEditModal(
    currentNickname: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var nickname by remember { mutableStateOf(currentNickname) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .shadow(
                    elevation = 16.dp,
                    shape = RoundedCornerShape(24.dp),
                    spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                ),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier.padding(32.dp)
            ) {
                Text(
                    text = "Edit Nickname",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp
                    ),
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(24.dp))

                OutlinedTextField(
                    value = nickname,
                    onValueChange = { nickname = it },
                    label = { 
                        Text(
                            "Nickname",
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                        ) 
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                        focusedLabelColor = MaterialTheme.colorScheme.primary,
                        unfocusedLabelColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                        cursorColor = MaterialTheme.colorScheme.primary
                    )
                )

                Spacer(modifier = Modifier.height(32.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        colors = androidx.compose.material3.ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                        )
                    ) {
                        Text(
                            "Cancel",
                            fontWeight = FontWeight.Medium,
                            fontSize = 16.sp
                        )
                    }

                    Button(
                        onClick = {
                            if (nickname.isNotBlank()) {
                                onSave(nickname)
                            }
                        },
                        modifier = Modifier.weight(1f),
                        enabled = nickname.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            "Save",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatisticsModal(
    statisticsType: StatisticsType,
    uiState: edu.bluejack24_2.novera.view_model.ProfileUiState,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onDismiss: () -> Unit,
    navController: NavController
) {
    val novels = when (statisticsType) {
        StatisticsType.LIKED -> uiState.recentlyLikedNovels
        StatisticsType.READ -> uiState.recentlyReadNovels
        StatisticsType.WRITTEN -> uiState.writtenNovels
    }

    val filteredNovels = remember(novels, searchQuery) {
        if (searchQuery.isBlank()) {
            novels
        } else {
            novels.filter { novel ->
                val exactMatch = novel.title.contains(searchQuery, ignoreCase = true) ||
                        novel.authorName.contains(searchQuery, ignoreCase = true) ||
                        novel.synopsis.contains(searchQuery, ignoreCase = true) ||
                        novel.genres.any { it.contains(searchQuery, ignoreCase = true) }
                
                if (exactMatch) {
                    true
                } else {
                    val titleFuzzy = isFuzzyMatch(novel.title, searchQuery)
                    val authorFuzzy = isFuzzyMatch(novel.authorName, searchQuery)
                    val synopsisFuzzy = isFuzzyMatch(novel.synopsis, searchQuery)
                    val genreFuzzy = novel.genres.any { isFuzzyMatch(it, searchQuery) }
                    
                    titleFuzzy || authorFuzzy || synopsisFuzzy || genreFuzzy
                }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                .clickable { onDismiss() },
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .fillMaxSize(0.9f)
                    .clickable {},
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = statisticsType.displayName,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${novels.size} novels",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }
                        IconButton(
                            onClick = onDismiss
                        ) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "Close",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    if (novels.isNotEmpty()) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            placeholder = { 
                                Text(
                                    "Search novels...",
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                ) 
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "Search",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            trailingIcon = {
                                if (searchQuery.isNotBlank()) {
                                    IconButton(
                                        onClick = { onSearchQueryChange("") }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Clear,
                                            contentDescription = "Clear search",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                cursorColor = MaterialTheme.colorScheme.primary
                            )
                        )
                        
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        when {
                            novels.isEmpty() -> {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.MenuBook,
                                            contentDescription = null,
                                            modifier = Modifier.size(64.dp),
                                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                                        )
                                        Spacer(modifier = Modifier.height(16.dp))
                                        Text(
                                            text = when (statisticsType) {
                                                StatisticsType.LIKED -> "No novels liked yet"
                                                StatisticsType.READ -> "No novels read yet"
                                                StatisticsType.WRITTEN -> "No novels written yet"
                                            },
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                        )
                                    }
                                }
                            }
                            filteredNovels.isEmpty() -> {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "No novels match your search",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                    )
                                }
                            }
                            else -> {
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    contentPadding = PaddingValues(bottom = 16.dp)
                                ) {
                                    items(filteredNovels) { novel ->
                                        NovelDetailCard(
                                            novel = novel,
                                            onClick = {
                                                onDismiss()
                                                navController.navigate(NoveraRoutes.getNovelDetailRoute(novel.novelId))
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MyListModal(
    myListType: MyListType,
    novels: List<Novel>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onDismiss: () -> Unit,
    navController: NavController
) {
    val filteredNovels = remember(novels, searchQuery) {
        if (searchQuery.isBlank()) {
            novels
        } else {
            novels.filter { novel ->
                val exactMatch = novel.title.contains(searchQuery, ignoreCase = true) ||
                        novel.authorName.contains(searchQuery, ignoreCase = true) ||
                        novel.synopsis.contains(searchQuery, ignoreCase = true) ||
                        novel.genres.any { it.contains(searchQuery, ignoreCase = true) }
                
                if (exactMatch) {
                    true
                } else {
                    val titleFuzzy = isFuzzyMatch(novel.title, searchQuery)
                    val authorFuzzy = isFuzzyMatch(novel.authorName, searchQuery)
                    val synopsisFuzzy = isFuzzyMatch(novel.synopsis, searchQuery)
                    val genreFuzzy = novel.genres.any { isFuzzyMatch(it, searchQuery) }
                    
                    titleFuzzy || authorFuzzy || synopsisFuzzy || genreFuzzy
                }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                .clickable { onDismiss() },
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .fillMaxSize(0.9f)
                    .clickable {},
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.surface,
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.05f)
                                )
                            )
                        )
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = myListType.displayName,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${novels.size} novels",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }
                        IconButton(
                            onClick = onDismiss
                        ) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "Close",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    if (novels.isNotEmpty()) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            placeholder = { 
                                Text(
                                    "Search novels in this list...",
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                ) 
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "Search",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            trailingIcon = {
                                if (searchQuery.isNotBlank()) {
                                    IconButton(
                                        onClick = { onSearchQueryChange("") }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Clear,
                                            contentDescription = "Clear search",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                cursorColor = MaterialTheme.colorScheme.primary
                            )
                        )
                        
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        when {
                            novels.isEmpty() -> {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.MenuBook,
                                            contentDescription = null,
                                            modifier = Modifier.size(64.dp),
                                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                                        )
                                        Spacer(modifier = Modifier.height(16.dp))
                                        Text(
                                            text = "No novels in ${myListType.displayName} list yet",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = "Add novels to this list to see them here",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                            filteredNovels.isEmpty() -> {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "No novels match your search",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                    )
                                }
                            }
                            else -> {
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    contentPadding = PaddingValues(bottom = 16.dp)
                                ) {
                                    items(filteredNovels) { novel ->
                                        NovelDetailCard(
                                            novel = novel,
                                            onClick = {
                                                onDismiss()
                                                navController.navigate(NoveraRoutes.getNovelDetailRoute(novel.novelId))
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
}