package edu.bluejack24_2.novera.repository

import android.content.Context
import android.net.Uri
import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import edu.bluejack24_2.novera.model.*
import edu.bluejack24_2.novera.utils.CloudinaryUploader
import kotlinx.coroutines.tasks.await
import java.util.UUID
import kotlin.math.min
import kotlin.math.max

class NovelRepository(private val context: Context? = null) {
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()

    suspend fun createNovel(request: CreateNovelRequest): Result<String> {
        return try {
            val currentUser = auth.currentUser ?: throw Exception("User not logged in")
            val novelId = UUID.randomUUID().toString()
            
            Log.d("NovelRepository", "Creating novel: ${request.title}")
            
            val existingNovel = firestore.collection("novels")
                .whereEqualTo("title", request.title)
                .get()
                .await()
            
            if (!existingNovel.isEmpty) {
                throw Exception("Novel title already exists. Please choose a different title.")
            }
            
            var coverImageUrl: String? = null
            if (request.coverImageUri != null && context != null) {
                val uploadResult = CloudinaryUploader.uploadNovelCover(context, request.coverImageUri)
                if (uploadResult.isSuccess) {
                    coverImageUrl = uploadResult.getOrThrow()
                    Log.d("NovelRepository", "Cover image uploaded successfully to Cloudinary")
                } else {
                    Log.w("NovelRepository", "Cover image upload failed, creating novel without image", uploadResult.exceptionOrNull())
                }
            }
            
            val userDoc = firestore.collection("users")
                .document(currentUser.uid)
                .get()
                .await()
            
            val authorName = userDoc.getString("nickname") ?: "Unknown Author"
            
            val novel = Novel(
                novelId = novelId,
                title = request.title,
                synopsis = request.synopsis,
                genres = request.genres,
                coverImageUrl = coverImageUrl,
                authorId = currentUser.uid,
                authorName = authorName,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis(),
                likeCount = 0,
                chapterCount = 0
            )
            
            firestore.collection("novels")
                .document(novelId)
                .set(novel)
                .await()
            
            Log.d("NovelRepository", "Novel created successfully with ID: $novelId")
            Log.d("NovelRepository", "Novel data: title=${novel.title}, author=${novel.authorName}")
            Log.d("NovelRepository", "Novel genres: ${novel.genres}")
            
            Result.success(novelId)
        } catch (e: Exception) {
            Log.e("NovelRepository", "Failed to create novel", e)
            Result.failure(e)
        }
    }
    
    suspend fun checkTitleExists(title: String): Result<Boolean> {
        return try {
            val existingNovel = firestore.collection("novels")
                .whereEqualTo("title", title)
                .get()
                .await()
            
            Result.success(!existingNovel.isEmpty)
        } catch (e: Exception) {
            Log.e("NovelRepository", "Failed to check title existence", e)
            Result.failure(e)
        }
    }
    
    suspend fun getUserNovels(userId: String): Result<List<Novel>> {
        return try {
            val novels = firestore.collection("novels")
                .whereEqualTo("authorId", userId)
                .get()
                .await()
                .toObjects(Novel::class.java)
            
            Result.success(novels)
        } catch (e: Exception) {
            Log.e("NovelRepository", "Failed to get user novels", e)
            Result.failure(e)
        }
    }

    suspend fun getTopNovels(limit: Int = 10): Result<List<Novel>> {
        return try {
            val novels = firestore.collection("novels")
                .orderBy("likeCount", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .limit(limit.toLong())
                .get()
                .await()
                .toObjects(Novel::class.java)
            
            Result.success(novels)
        } catch (e: Exception) {
            Log.e("NovelRepository", "Failed to get top novels", e)
            Result.failure(e)
        }
    }
    
    suspend fun getRecommendedNovels(userGenres: List<String>, limit: Int = 10): Result<List<Novel>> {
        return try {
            if (userGenres.isEmpty()) {
                return getTopNovels(limit)
            }
            
            val currentUserId = auth.currentUser?.uid
            
            val allNovels = firestore.collection("novels")
                .get()
                .await()
                .toObjects(Novel::class.java)
            
            val filteredNovels = allNovels.filter { novel ->
                novel.genres.any { genre -> userGenres.contains(genre) }
            }
            
            val finalNovels = if (currentUserId != null) {
                val userLikes = firestore.collection("likes")
                    .whereEqualTo("userId", currentUserId)
                    .get()
                    .await()
                    .documents
                    .mapNotNull { it.getString("novelId") }
                
                filteredNovels.filter { novel -> !userLikes.contains(novel.novelId) }
            } else {
                filteredNovels
            }
            
            val sortedNovels = finalNovels.sortedByDescending { it.likeCount }
            val limitedNovels = sortedNovels.take(limit)
            
            Log.d("NovelRepository", "Recommended novels: ${limitedNovels.size} found based on genre: $userGenres, sorted by likes")
            
            Result.success(limitedNovels)
        } catch (e: Exception) {
            Log.e("NovelRepository", "Failed to get recommended novels", e)
            Result.failure(e)
        }
    }
    
    suspend fun getNovelById(novelId: String): Result<Novel?> {
        return try {
            val novel = firestore.collection("novels")
                .document(novelId)
                .get()
                .await()
                .toObject(Novel::class.java)
            
            Result.success(novel)
        } catch (e: Exception) {
            Log.e("NovelRepository", "Failed to get novel by ID", e)
            Result.failure(e)
        }
    }
    
    suspend fun getNovelsWithPagination(
        page: Int = 0,
        pageSize: Int = 10,
        sortBy: String = "latest",
        filterByGenres: List<String> = emptyList(),
        searchQuery: String = ""
    ): Result<List<Novel>> {
        return try {
            Log.d("NovelRepository", "Fetching novels - page: $page, pageSize: $pageSize, sortBy: $sortBy")
            Log.d("NovelRepository", "filterByGenres parameter: $filterByGenres")
            
            val allNovels = firestore.collection("novels")
                .get()
                .await()
                .toObjects(Novel::class.java)
            
            Log.d("NovelRepository", "Total novels in collection: ${allNovels.size}")
            
            var filteredNovels = allNovels
            
            if (filterByGenres.isNotEmpty()) {
                Log.d("NovelRepository", "Applying genre filter with genres: $filterByGenres")
                
                allNovels.take(3).forEachIndexed { index, novel ->
                    Log.d("NovelRepository", "Sample novel $index: '${novel.title}' has genres: ${novel.genres}")
                }
                
                filteredNovels = filteredNovels.filter { novel ->
                    val hasMatchingGenre = novel.genres.any { genre -> filterByGenres.contains(genre) }
                    if (hasMatchingGenre) {
                        Log.d("NovelRepository", "Novel '${novel.title}' matches filter - novel genres: ${novel.genres}, filter genres: $filterByGenres")
                    }
                    hasMatchingGenre
                }
                Log.d("NovelRepository", "After genre filter: ${filteredNovels.size} novels remain")
            } else {
                Log.d("NovelRepository", "No genre filter applied - filterByGenres is empty")
            }
            
            if (searchQuery.isNotBlank()) {
                Log.d("NovelRepository", "Searching for: '$searchQuery'")
                filteredNovels = filteredNovels.filter { novel ->
                    val exactMatch = novel.title.contains(searchQuery, ignoreCase = true) ||
                            novel.authorName.contains(searchQuery, ignoreCase = true) ||
                            novel.synopsis.contains(searchQuery, ignoreCase = true)
                    
                    if (exactMatch) {
                        Log.d("NovelRepository", "Exact match found: '${novel.title}'")
                        true
                    } else {
                        val titleFuzzy = isFuzzyMatch(novel.title, searchQuery)
                        val authorFuzzy = isFuzzyMatch(novel.authorName, searchQuery)
                        val synopsisFuzzy = isFuzzyMatch(novel.synopsis, searchQuery)
                        
                        val fuzzyMatch = titleFuzzy || authorFuzzy || synopsisFuzzy
                        if (fuzzyMatch) {
                            Log.d("NovelRepository", "Fuzzy match found: '${novel.title}' (title:$titleFuzzy, author:$authorFuzzy, synopsis:$synopsisFuzzy)")
                        }
                        fuzzyMatch
                    }
                }
                Log.d("NovelRepository", "After fuzzy search filter: ${filteredNovels.size}")
            }
            
            val sortedNovels = when (sortBy) {
                "likes" -> filteredNovels.sortedByDescending { it.likeCount }
                "latest" -> filteredNovels.sortedByDescending { it.createdAt }
                "updated" -> filteredNovels.sortedByDescending { it.updatedAt.takeIf { it > 0 } ?: it.createdAt }
                "title" -> filteredNovels.sortedBy { it.title }
                else -> filteredNovels.sortedByDescending { it.createdAt }
            }
            
            val startIndex = page * pageSize
            val endIndex = min(startIndex + pageSize, sortedNovels.size)
            
            val paginatedNovels = if (startIndex < sortedNovels.size) {
                sortedNovels.subList(startIndex, endIndex)
            } else {
                emptyList()
            }

            Result.success(paginatedNovels)
        } catch (e: Exception) {
            Log.e("NovelRepository", "Failed to get novels with pagination", e)
            Result.failure(e)
        }
    }
    
    suspend fun createChapter(novelId: String, request: CreateChapterRequest): Result<String> {
        return try {
            val currentUser = auth.currentUser ?: throw Exception("User not logged in")
            val chapterId = UUID.randomUUID().toString()
            
            val existingChapter = firestore.collection("chapters")
                .whereEqualTo("novelId", novelId)
                .whereEqualTo("chapterNumber", request.chapterNumber)
                .get()
                .await()
            
            if (!existingChapter.isEmpty) {
                throw Exception("Chapter number ${request.chapterNumber} already exists for this novel.")
            }
            
            val chapter = Chapter(
                novelId = novelId,
                chapterNumber = request.chapterNumber,
                title = request.title,
                content = request.content,
                authorId = currentUser.uid,
                createdAt = System.currentTimeMillis()
            )
            
            firestore.collection("chapters")
                .document(chapterId)
                .set(chapter)
                .await()
            
            val novel = firestore.collection("novels")
                .document(novelId)
                .get()
                .await()
                .toObject(Novel::class.java)
            
            novel?.let {
                firestore.collection("novels")
                    .document(novelId)
                    .update(
                        mapOf(
                            "chapterCount" to it.chapterCount + 1,
                            "updatedAt" to System.currentTimeMillis()
                        )
                    )
                    .await()
            }
            
            Result.success(chapterId)
        } catch (e: Exception) {
            Log.e("NovelRepository", "Failed to create chapter", e)
            Result.failure(e)
        }
    }
    
    suspend fun getChaptersByNovelId(novelId: String): Result<List<Chapter>> {
        return try {
            Log.d("NovelRepository", "Fetching chapters for novelId: $novelId")
            
            val querySnapshot = firestore.collection("chapters")
                .whereEqualTo("novelId", novelId)
                .get()
                .await()
            
            val chapters = querySnapshot.documents.map { document ->
                val chapter = document.toObject(Chapter::class.java)!!
                chapter.copy(chapterId = document.id)
            }.sortedBy { it.chapterNumber }
            
            Log.d("NovelRepository", "Found ${chapters.size} chapters")
            chapters.forEachIndexed { index, chapter ->
                Log.d("NovelRepository", "Chapter $index: ${chapter.chapterNumber} - ${chapter.title} (ID: ${chapter.chapterId})")
            }
            
            Result.success(chapters)
        } catch (e: Exception) {
            Log.e("NovelRepository", "Failed to get chapters", e)
            Result.failure(e)
        }
    }
    
    suspend fun getChapterById(chapterId: String): Chapter? {
        return try {
            Log.d("NovelRepository", "Fetching chapter with ID: $chapterId")
            
            val document = firestore.collection("chapters")
                .document(chapterId)
                .get()
                .await()
            
            if (document.exists()) {
                val chapter = document.toObject(Chapter::class.java)
                chapter?.copy(chapterId = document.id)
            } else {
                Log.e("NovelRepository", "Chapter not found with ID: $chapterId")
                null
            }
        } catch (e: Exception) {
            Log.e("NovelRepository", "Failed to get chapter by ID", e)
            null
        }
    }

    suspend fun deleteChapter(chapterId: String, novelId: String): Result<Unit> {
        return try {
            val currentUser = auth.currentUser ?: throw Exception("User not logged in")
            
            val chapter = firestore.collection("chapters")
                .document(chapterId)
                .get()
                .await()
                .toObject(Chapter::class.java)
            
            if (chapter?.authorId != currentUser.uid) {
                throw Exception("You can only delete your own chapters")
            }
            
            firestore.collection("chapters")
                .document(chapterId)
                .delete()
                .await()
            
            val novel = firestore.collection("novels")
                .document(novelId)
                .get()
                .await()
                .toObject(Novel::class.java)
            
            novel?.let {
                firestore.collection("novels")
                    .document(novelId)
                    .update(
                        mapOf(
                            "chapterCount" to max(0, it.chapterCount - 1),
                            "updatedAt" to System.currentTimeMillis()
                        )
                    )
                    .await()
            }
            
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("NovelRepository", "Failed to delete chapter", e)
            Result.failure(e)
        }
    }
    
    suspend fun toggleLike(novelId: String): Result<Boolean> {
        return try {
            val currentUser = auth.currentUser ?: throw Exception("User not logged in")
            val likeId = "${currentUser.uid}_$novelId"
            
            val existingLike = firestore.collection("likes")
                .document(likeId)
                .get()
                .await()
            
            val isLiked = existingLike.exists()
            
            if (isLiked) {
                firestore.collection("likes")
                    .document(likeId)
                    .delete()
                    .await()
                
                firestore.collection("novels")
                    .document(novelId)
                    .update("likeCount", com.google.firebase.firestore.FieldValue.increment(-1))
                    .await()
            } else {
                firestore.collection("likes")
                    .document(likeId)
                    .set(mapOf(
                        "userId" to currentUser.uid,
                        "novelId" to novelId,
                        "createdAt" to System.currentTimeMillis()
                    ))
                    .await()
                
                firestore.collection("novels")
                    .document(novelId)
                    .update("likeCount", com.google.firebase.firestore.FieldValue.increment(1))
                    .await()
            }
            
            Result.success(!isLiked)
        } catch (e: Exception) {
            Log.e("NovelRepository", "Failed to toggle like", e)
            Result.failure(e)
        }
    }
    
    suspend fun isNovelLiked(novelId: String): Result<Boolean> {
        return try {
            val currentUser = auth.currentUser ?: return Result.success(false)
            val likeId = "${currentUser.uid}_$novelId"
            
            val like = firestore.collection("likes")
                .document(likeId)
                .get()
                .await()
            
            Result.success(like.exists())
        } catch (e: Exception) {
            Log.e("NovelRepository", "Failed to check like status", e)
            Result.failure(e)
        }
    }

    suspend fun addToReadingList(novelId: String, listType: String): Result<Unit> {
        return try {
            val currentUser = auth.currentUser ?: throw Exception("User not logged in")
            val listId = "${currentUser.uid}_$listType"
            
            val existingList = firestore.collection("reading_lists")
                .document(listId)
                .get()
                .await()
            
            if (!existingList.exists()) {
                val readingList = ReadingList(
                    listId = listId,
                    userId = currentUser.uid,
                    name = listType,
                    createdAt = System.currentTimeMillis(),
                    novelIds = listOf(novelId)
                )
                
                firestore.collection("reading_lists")
                    .document(listId)
                    .set(readingList)
                    .await()
            } else {
                firestore.collection("reading_lists")
                    .document(listId)
                    .update("novelIds", com.google.firebase.firestore.FieldValue.arrayUnion(novelId))
                    .await()
            }
            
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("NovelRepository", "Failed to add to reading list", e)
            Result.failure(e)
        }
    }
    
    suspend fun markChapterAsRead(chapterId: String, novelId: String, chapterNumber: Int): Result<Unit> {
        return try {
            val currentUser = auth.currentUser ?: throw Exception("User not logged in")
            val progressId = "${currentUser.uid}_${chapterId}"
            
            val readingProgress = ReadingProgress(
                progressId = progressId,
                userId = currentUser.uid,
                novelId = novelId,
                chapterId = chapterId,
                chapterNumber = chapterNumber,
                readAt = System.currentTimeMillis(),
                isCompleted = true
            )
            
            firestore.collection("reading_progress")
                .document(progressId)
                .set(readingProgress)
                .await()
            
            Log.d("NovelRepository", "Marked chapter $chapterNumber as read for user ${currentUser.uid}")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("NovelRepository", "Failed to mark chapter as read", e)
            Result.failure(e)
        }
    }

    suspend fun getUserReadingProgress(novelId: String): Result<List<ReadingProgress>> {
        return try {
            val currentUser = auth.currentUser ?: return Result.success(emptyList())
            
            val progress = firestore.collection("reading_progress")
                .whereEqualTo("userId", currentUser.uid)
                .whereEqualTo("novelId", novelId)
                .get()
                .await()
                .toObjects(ReadingProgress::class.java)
            
            Log.d("NovelRepository", "Found ${progress.size} read chapters for user in novel $novelId")
            Result.success(progress)
        } catch (e: Exception) {
            Log.e("NovelRepository", "Failed to get reading progress", e)
            Result.failure(e)
        }
    }

    suspend fun getChaptersWithProgress(novelId: String): Result<List<ChapterWithProgress>> {
        return try {
            Log.d("NovelRepository", "Getting chapters with progress for novel: $novelId")
            
            val chaptersResult = getChaptersByNovelId(novelId)
            if (chaptersResult.isFailure) {
                Log.e("NovelRepository", "Failed to get chapters: ${chaptersResult.exceptionOrNull()?.message}")
                return Result.failure(chaptersResult.exceptionOrNull() ?: Exception("Failed to load chapters"))
            }
            
            val chapters = chaptersResult.getOrNull() ?: emptyList()
            Log.d("NovelRepository", "Found ${chapters.size} chapters for novel $novelId")
            
            val progressResult = getUserReadingProgress(novelId)
            val progress = progressResult.getOrNull() ?: emptyList()
            Log.d("NovelRepository", "Found ${progress.size} reading progress records")
            
            val chaptersWithProgress = chapters.map { chapter ->
                val readProgress = progress.find { it.chapterId == chapter.chapterId }
                ChapterWithProgress(
                    chapter = chapter,
                    isRead = readProgress != null,
                    readAt = readProgress?.readAt
                )
            }
            
            Log.d("NovelRepository", "Combined ${chaptersWithProgress.size} chapters with progress data")
            Result.success(chaptersWithProgress)
        } catch (e: Exception) {
            Log.e("NovelRepository", "Failed to get chapters with progress", e)
            Result.failure(e)
        }
    }

    suspend fun getUserPreferredGenres(): Result<List<String>> {
        return try {
            val currentUser = auth.currentUser ?: return Result.success(emptyList())
            
            val userLikes = firestore.collection("likes")
                .whereEqualTo("userId", currentUser.uid)
                .get()
                .await()
            
            if (userLikes.isEmpty) {
                return Result.success(listOf("Romance"))
            }
            
            val likedNovelIds = userLikes.documents.map { it.getString("novelId") ?: "" }
            
            val likedNovels = mutableListOf<Novel>()
            for (novelId in likedNovelIds) {
                if (novelId.isNotEmpty()) {
                    val novel = firestore.collection("novels")
                        .document(novelId)
                        .get()
                        .await()
                        .toObject(Novel::class.java)
                    
                    if (novel != null) {
                        likedNovels.add(novel)
                    }
                }
            }
            
            val genreCount = mutableMapOf<String, Int>()
            likedNovels.forEach { novel ->
                novel.genres.forEach { genre ->
                    genreCount[genre] = genreCount.getOrDefault(genre, 0) + 1
                }
            }
            
            if (genreCount.isEmpty()) {
                return Result.success(listOf("Romance"))
            }
            
            val maxCount = genreCount.values.maxOrNull() ?: 0
            
            val topGenres = genreCount.filter { it.value == maxCount }.keys.toList()
            
            val selectedGenre = topGenres.random()
            
            Log.d("NovelRepository", "User preferred genre based on likes: $selectedGenre (from $topGenres)")
            
            Result.success(listOf(selectedGenre))
        } catch (e: Exception) {
            Log.e("NovelRepository", "Failed to get user preferred genres", e)
            Result.failure(e)
        }
    }

    fun getCurrentUserId(): String? {
        return auth.currentUser?.uid
    }
    
    suspend fun getUserLikedNovels(userId: String, limit: Int? = null): Result<List<Novel>> {
        return try {
            Log.d("NovelRepository", "Getting liked novels for user: $userId, limit: $limit")
            
            val userLikes = firestore.collection("likes")
                .whereEqualTo("userId", userId)
                .get()
                .await()
            
            Log.d("NovelRepository", "Found ${userLikes.documents.size} likes for user")
            
            val sortedLikes = userLikes.documents
                .sortedByDescending { it.getLong("createdAt") ?: 0L }
                .let { docs ->
                    if (limit != null) docs.take(limit) else docs
                }
            
            val likedNovelIds = sortedLikes.mapNotNull { 
                val novelId = it.getString("novelId")
                Log.d("NovelRepository", "Like document - novelId: $novelId, createdAt: ${it.getLong("createdAt")}")
                novelId
            }
            
            Log.d("NovelRepository", "Novel IDs to fetch: $likedNovelIds")

            val likedNovels = mutableListOf<Novel>()
            for (novelId in likedNovelIds) {
                val novelDoc = firestore.collection("novels")
                    .document(novelId)
                    .get()
                    .await()
                
                val novel = novelDoc.toObject(Novel::class.java)
                if (novel != null) {
                    val novelWithId = novel.copy(novelId = novelDoc.id)
                    Log.d("NovelRepository", "Successfully fetched novel: ${novelWithId.title} (ID: ${novelWithId.novelId})")
                    likedNovels.add(novelWithId)
                } else {
                    Log.w("NovelRepository", "Novel not found for ID: $novelId")
                }
            }
            
            Log.d("NovelRepository", "Returning ${likedNovels.size} liked novels")
            Result.success(likedNovels)
        } catch (e: Exception) {
            Log.e("NovelRepository", "Failed to get user liked novels", e)
            Result.failure(e)
        }
    }
    
    suspend fun getUserReadNovels(userId: String, limit: Int? = null): Result<List<Novel>> {
        return try {
            Log.d("NovelRepository", "Getting read novels for user: $userId, limit: $limit")
            
            val readingProgress = firestore.collection("reading_progress")
                .whereEqualTo("userId", userId)
                .get()
                .await()
            
            Log.d("NovelRepository", "Found ${readingProgress.documents.size} reading progress entries")
            
            val readNovelIds = readingProgress.documents
                .sortedByDescending { it.getLong("readAt") ?: 0L }
                .mapNotNull { 
                    val novelId = it.getString("novelId")
                    Log.d("NovelRepository", "Reading progress - novelId: $novelId, readAt: ${it.getLong("readAt")}")
                    novelId
                }
                .distinct()
                .let { novelIds ->
                    if (limit != null) novelIds.take(limit) else novelIds
                }
            
            Log.d("NovelRepository", "Unique novel IDs to fetch: $readNovelIds")
            
            val readNovels = mutableListOf<Novel>()
            for (novelId in readNovelIds) {
                val novelDoc = firestore.collection("novels")
                    .document(novelId)
                    .get()
                    .await()
                
                val novel = novelDoc.toObject(Novel::class.java)
                if (novel != null) {
                    val novelWithId = novel.copy(novelId = novelDoc.id)
                    Log.d("NovelRepository", "Successfully fetched read novel: ${novelWithId.title} (ID: ${novelWithId.novelId})")
                    readNovels.add(novelWithId)
                } else {
                    Log.w("NovelRepository", "Novel not found for ID: $novelId")
                }
            }
            
            Log.d("NovelRepository", "Returning ${readNovels.size} read novels")
            Result.success(readNovels)
        } catch (e: Exception) {
            Log.e("NovelRepository", "Failed to get user read novels", e)
            Result.failure(e)
        }
    }
    
    suspend fun getUserReadingLists(userId: String): Result<List<ReadingList>> {
        return try {
            val readingListsSnapshot = firestore.collection("reading_lists")
                .whereEqualTo("userId", userId)
                .get()
                .await()
            
            val readingLists = readingListsSnapshot.documents
                .mapNotNull { it.toObject(ReadingList::class.java) }
                .sortedByDescending { it.createdAt }
            
            Result.success(readingLists)
        } catch (e: Exception) {
            Log.e("NovelRepository", "Failed to get user reading lists", e)
            Result.failure(e)
        }
    }
    
    suspend fun getNovelsFromReadingList(readingList: ReadingList): Result<List<Novel>> {
        return try {
            val novels = mutableListOf<Novel>()
            for (novelId in readingList.novelIds) {
                val novelDoc = firestore.collection("novels")
                    .document(novelId)
                    .get()
                    .await()
                
                val novel = novelDoc.toObject(Novel::class.java)
                if (novel != null) {
                    val novelWithId = novel.copy(novelId = novelDoc.id)
                    novels.add(novelWithId)
                }
            }
            
            Result.success(novels)
        } catch (e: Exception) {
            Log.e("NovelRepository", "Failed to get novels from reading list", e)
            Result.failure(e)
        }
    }
    
    private fun isFuzzyMatch(text: String, query: String): Boolean {
        val textLower = text.lowercase()
        val queryLower = query.lowercase()
        
        if (queryLower.isBlank() || queryLower.length == 1) {
            return textLower.contains(queryLower)
        }
        
        if (queryLower.length <= 2) {
            return textLower.contains(queryLower)
        }
        
        if (textLower.contains(queryLower)) {
            return true
        }

        if (kotlin.math.abs(textLower.length - queryLower.length) > queryLower.length) {
            return false
        }
        
        if (textLower.length >= 3 && textLower.length <= queryLower.length * 2) {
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

                word.length >= 2 -> {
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
}