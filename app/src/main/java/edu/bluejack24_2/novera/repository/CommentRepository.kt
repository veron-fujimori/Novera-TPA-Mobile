package edu.bluejack24_2.novera.repository

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.database.*
import edu.bluejack24_2.novera.model.Comment
import edu.bluejack24_2.novera.model.CommentWithUserData
import edu.bluejack24_2.novera.model.CreateCommentRequest
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import java.util.UUID

class CommentRepository {
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
    private val database: FirebaseDatabase = FirebaseDatabase.getInstance()
    private val commentsRef: DatabaseReference = database.getReference("comments")
    private val commentLikesRef: DatabaseReference = database.getReference("comment_likes")

    init {
        try {
            FirebaseDatabase.getInstance().setPersistenceEnabled(true)
        } catch (e: Exception) {
            Log.w("CommentRepository", "Persistence already enabled or failed to enable", e)
        }
    }

    suspend fun createComment(
        chapterId: String,
        novelId: String,
        request: CreateCommentRequest
    ): Result<String> {
        return try {
            val currentUser = auth.currentUser ?: throw Exception("User not logged in")
            val commentId = UUID.randomUUID().toString()

            val userDoc = firestore.collection("users")
                .document(currentUser.uid)
                .get()
                .await()

            val userNickname = userDoc.getString("nickname") ?: "Unknown User"
            val userProfileImageUrl = userDoc.getString("profileImageUrl")

            val comment = Comment(
                commentId = commentId,
                chapterId = chapterId,
                novelId = novelId,
                userId = currentUser.uid,
                userNickname = userNickname,
                userProfileImageUrl = userProfileImageUrl,
                content = request.content.trim(),
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis(),
                parentCommentId = request.parentCommentId
            )

            commentsRef.child(commentId).setValue(comment).await()

            request.parentCommentId?.let { parentId ->
                commentsRef.child(parentId).child("replyCount").setValue(ServerValue.increment(1)).await()
            }

            Log.d("CommentRepository", "Comment created successfully with ID: $commentId")
            Result.success(commentId)
        } catch (e: Exception) {
            Log.e("CommentRepository", "Failed to create comment", e)
            Result.failure(e)
        }
    }


    suspend fun getCommentsByChapterId(chapterId: String): Result<List<CommentWithUserData>> {
        return try {
            val currentUserId = auth.currentUser?.uid
            Log.d("CommentRepository", "Fetching comments for chapter: $chapterId")

            val commentsSnapshot = suspendCancellableCoroutine<DataSnapshot> { continuation ->
                val listener = object : ValueEventListener {
                    override fun onDataChange(snapshot: DataSnapshot) {
                        Log.d("CommentRepository", "Received all comments snapshot with ${snapshot.childrenCount} total items")
                        continuation.resume(snapshot)
                    }

                    override fun onCancelled(error: DatabaseError) {
                        Log.e("CommentRepository", "Database query cancelled: ${error.message}")
                        tryIndexedQuery(chapterId, continuation)
                    }
                }
                
                commentsRef.addListenerForSingleValueEvent(listener)
                
                continuation.invokeOnCancellation {
                    commentsRef.removeEventListener(listener)
                }
            }

            val allCommentsMap = mutableMapOf<String, Comment>()
            var commentsForChapter = 0
            
            commentsSnapshot.children.forEach { commentSnapshot ->
                try {
                    val comment = commentSnapshot.getValue(Comment::class.java)
                    if (comment != null) {
                        allCommentsMap[comment.commentId] = comment
                        if (comment.chapterId == chapterId) {
                            commentsForChapter++
                        }
                        Log.d("CommentRepository", "Parsed comment: ${comment.commentId} for chapter: ${comment.chapterId}")
                    }
                } catch (e: Exception) {
                    Log.e("CommentRepository", "Failed to parse comment: ${commentSnapshot.key}", e)
                }
            }
            
            Log.d("CommentRepository", "Total comments in DB: ${allCommentsMap.size}, for chapter $chapterId: $commentsForChapter")

            val comments = allCommentsMap.values.filter { comment ->
                comment.chapterId == chapterId && comment.parentCommentId == null
            }.sortedByDescending { 
                it.createdAt 
            }

            Log.d("CommentRepository", "Filtered ${comments.size} top-level comments for chapter $chapterId")

            val commentsWithUserData = if (currentUserId != null && comments.isNotEmpty()) {
                try {
                    val likedCommentsSnapshot = suspendCancellableCoroutine<DataSnapshot> { continuation ->
                        val likesQuery = commentLikesRef.orderByChild("userId").equalTo(currentUserId)
                        
                        val likesListener = object : ValueEventListener {
                            override fun onDataChange(snapshot: DataSnapshot) {
                                continuation.resume(snapshot)
                            }

                            override fun onCancelled(error: DatabaseError) {
                                Log.w("CommentRepository", "Failed to get likes: ${error.message}")
                                continuation.resumeWithException(Exception("Failed to get likes"))
                            }
                        }
                        
                        likesQuery.addListenerForSingleValueEvent(likesListener)
                        
                        continuation.invokeOnCancellation {
                            likesQuery.removeEventListener(likesListener)
                        }
                    }

                    val likedCommentIds = likedCommentsSnapshot.children.mapNotNull { 
                        it.child("commentId").getValue(String::class.java) 
                    }.toSet()

                    comments.map { comment ->
                        CommentWithUserData(
                            comment = comment,
                            isLikedByCurrentUser = likedCommentIds.contains(comment.commentId),
                            canEdit = comment.userId == currentUserId,
                            canDelete = comment.userId == currentUserId
                        )
                    }
                } catch (e: Exception) {
                    Log.w("CommentRepository", "Failed to get like status, proceeding without", e)
                    comments.map { comment ->
                        CommentWithUserData(
                            comment = comment,
                            isLikedByCurrentUser = false,
                            canEdit = comment.userId == currentUserId,
                            canDelete = comment.userId == currentUserId
                        )
                    }
                }
            } else {
                comments.map { comment ->
                    CommentWithUserData(
                        comment = comment,
                        isLikedByCurrentUser = false,
                        canEdit = false,
                        canDelete = false
                    )
                }
            }

            Log.d("CommentRepository", "Successfully retrieved ${commentsWithUserData.size} comments for chapter $chapterId")
            Result.success(commentsWithUserData)
        } catch (e: Exception) {
            Log.e("CommentRepository", "Failed to get comments for chapter $chapterId", e)
            Result.failure(e)
        }
    }

    private fun tryIndexedQuery(chapterId: String, continuation: CancellableContinuation<DataSnapshot>) {
        Log.d("CommentRepository", "Trying indexed query for chapter: $chapterId")
        val query = commentsRef.orderByChild("chapterId").equalTo(chapterId)
        
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                Log.d("CommentRepository", "Indexed query received data snapshot with ${snapshot.childrenCount} items")
                continuation.resume(snapshot)
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e("CommentRepository", "Indexed query also failed: ${error.message}")
                continuation.resumeWithException(
                    Exception("Failed to fetch comments: ${error.message}")
                )
            }
        }
        
        query.addListenerForSingleValueEvent(listener)
        
        continuation.invokeOnCancellation {
            query.removeEventListener(listener)
        }
    }

    suspend fun toggleCommentLike(commentId: String): Result<Boolean> {
        return try {
            val currentUser = auth.currentUser ?: throw Exception("User not logged in")
            val likeId = "${currentUser.uid}_$commentId"

            val existingLikeSnapshot = suspendCancellableCoroutine<DataSnapshot> { continuation ->
                commentLikesRef.child(likeId).addListenerForSingleValueEvent(object : ValueEventListener {
                    override fun onDataChange(snapshot: DataSnapshot) {
                        continuation.resume(snapshot)
                    }

                    override fun onCancelled(error: DatabaseError) {
                        continuation.resumeWithException(error.toException())
                    }
                })
            }

            val isLiked = existingLikeSnapshot.exists()

            if (isLiked) {
                commentLikesRef.child(likeId).removeValue().await()

                commentsRef.child(commentId).child("likeCount").setValue(ServerValue.increment(-1)).await()
            } else {
                val likeData = mapOf(
                    "userId" to currentUser.uid,
                    "commentId" to commentId,
                    "createdAt" to ServerValue.TIMESTAMP
                )
                commentLikesRef.child(likeId).setValue(likeData).await()

                commentsRef.child(commentId).child("likeCount").setValue(ServerValue.increment(1)).await()
            }

            Result.success(!isLiked)
        } catch (e: Exception) {
            Log.e("CommentRepository", "Failed to toggle comment like", e)
            Result.failure(e)
        }
    }

    suspend fun deleteComment(commentId: String): Result<Unit> {
        return try {
            val currentUser = auth.currentUser ?: throw Exception("User not logged in")

            val commentSnapshot = suspendCancellableCoroutine<DataSnapshot> { continuation ->
                commentsRef.child(commentId).addListenerForSingleValueEvent(object : ValueEventListener {
                    override fun onDataChange(snapshot: DataSnapshot) {
                        continuation.resume(snapshot)
                    }

                    override fun onCancelled(error: DatabaseError) {
                        continuation.resumeWithException(error.toException())
                    }
                })
            }

            val comment = commentSnapshot.getValue(Comment::class.java)
            if (comment?.userId != currentUser.uid) {
                throw Exception("You can only delete your own comments")
            }

            commentsRef.child(commentId).removeValue().await()

            val likesSnapshot = suspendCancellableCoroutine<DataSnapshot> { continuation ->
                commentLikesRef.orderByChild("commentId").equalTo(commentId)
                    .addListenerForSingleValueEvent(object : ValueEventListener {
                        override fun onDataChange(snapshot: DataSnapshot) {
                            continuation.resume(snapshot)
                        }

                        override fun onCancelled(error: DatabaseError) {
                            continuation.resumeWithException(error.toException())
                        }
                    })
            }

            for (likeSnapshot in likesSnapshot.children) {
                likeSnapshot.ref.removeValue().await()
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("CommentRepository", "Failed to delete comment", e)
            Result.failure(e)
        }
    }

    suspend fun updateComment(commentId: String, newContent: String): Result<Unit> {
        return try {
            val currentUser = auth.currentUser ?: throw Exception("User not logged in")

            val commentSnapshot = suspendCancellableCoroutine<DataSnapshot> { continuation ->
                commentsRef.child(commentId).addListenerForSingleValueEvent(object : ValueEventListener {
                    override fun onDataChange(snapshot: DataSnapshot) {
                        continuation.resume(snapshot)
                    }

                    override fun onCancelled(error: DatabaseError) {
                        continuation.resumeWithException(error.toException())
                    }
                })
            }

            val comment = commentSnapshot.getValue(Comment::class.java)
            if (comment?.userId != currentUser.uid) {
                throw Exception("You can only edit your own comments")
            }

            val updates = mapOf(
                "content" to newContent.trim(),
                "updatedAt" to ServerValue.TIMESTAMP,
                "isEdited" to true
            )
            commentsRef.child(commentId).updateChildren(updates).await()

            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("CommentRepository", "Failed to update comment", e)
            Result.failure(e)
        }
    }

    suspend fun testConnection(): Result<String> {
        return try {
            val testRef = database.getReference("test")
            testRef.setValue("connection_test").await()
            
            val snapshot = suspendCancellableCoroutine<DataSnapshot> { continuation ->
                testRef.addListenerForSingleValueEvent(object : ValueEventListener {
                    override fun onDataChange(snapshot: DataSnapshot) {
                        continuation.resume(snapshot)
                    }

                    override fun onCancelled(error: DatabaseError) {
                        continuation.resumeWithException(error.toException())
                    }
                })
            }
            
            val value = snapshot.getValue(String::class.java)
            Log.d("CommentRepository", "Connection test successful: $value")
            
            debugDatabaseStructure()
            
            Result.success("Connection successful: $value")
        } catch (e: Exception) {
            Log.e("CommentRepository", "Connection test failed", e)
            Result.failure(e)
        }
    }

    suspend fun debugDatabaseStructure(): Result<String> {
        return try {
            val snapshot = suspendCancellableCoroutine<DataSnapshot> { continuation ->
                commentsRef.addListenerForSingleValueEvent(object : ValueEventListener {
                    override fun onDataChange(snapshot: DataSnapshot) {
                        continuation.resume(snapshot)
                    }

                    override fun onCancelled(error: DatabaseError) {
                        continuation.resumeWithException(error.toException())
                    }
                })
            }
            
            val debugInfo = StringBuilder()
            debugInfo.append("Total comments in database: ${snapshot.childrenCount}\n")
            
            snapshot.children.forEachIndexed { index, child ->
                if (index < 5) {
                    debugInfo.append("Comment ${index + 1}:\n")
                    debugInfo.append("  Key: ${child.key}\n")
                    child.children.forEach { field ->
                        debugInfo.append("  ${field.key}: ${field.value}\n")
                    }
                    debugInfo.append("\n")
                }
            }
            
            Log.d("CommentRepository", debugInfo.toString())
            Result.success(debugInfo.toString())
        } catch (e: Exception) {
            Log.e("CommentRepository", "Failed to debug database structure", e)
            Result.failure(e)
        }
    }

    fun startListeningToComments(chapterId: String, callback: (List<CommentWithUserData>) -> Unit) {
        Log.d("CommentRepository", "Starting real-time listener for chapter: $chapterId")
        
        val query = commentsRef.orderByChild("chapterId").equalTo(chapterId)
        
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val currentUserId = auth.currentUser?.uid
                        Log.d("CommentRepository", "Real-time update: ${snapshot.childrenCount} comments received")

                        val comments = snapshot.children.mapNotNull {
                            try {
                                it.getValue(Comment::class.java)
                            } catch (e: Exception) {
                                Log.e("CommentRepository", "Failed to parse comment: ${it.key}", e)
                                null
                            }
                        }.filter { 
                            it.parentCommentId == null
                        }.sortedByDescending { 
                            it.createdAt 
                        }

                        val commentsWithUserData = if (currentUserId != null && comments.isNotEmpty()) {
                            try {
                                val likedCommentsSnapshot = suspendCancellableCoroutine<DataSnapshot> { continuation ->
                                    commentLikesRef.orderByChild("userId").equalTo(currentUserId)
                                        .addListenerForSingleValueEvent(object : ValueEventListener {
                                            override fun onDataChange(snapshot: DataSnapshot) {
                                                continuation.resume(snapshot)
                                            }

                                            override fun onCancelled(error: DatabaseError) {
                                                Log.w("CommentRepository", "Failed to get likes: ${error.message}")
                                                continuation.resumeWithException(Exception("Failed to get likes"))
                                            }
                                        })
                                }

                                val likedCommentIds = likedCommentsSnapshot.children.mapNotNull { 
                                    it.child("commentId").getValue(String::class.java) 
                                }.toSet()

                                comments.map { comment ->
                                    CommentWithUserData(
                                        comment = comment,
                                        isLikedByCurrentUser = likedCommentIds.contains(comment.commentId),
                                        canEdit = comment.userId == currentUserId,
                                        canDelete = comment.userId == currentUserId
                                    )
                                }
                            } catch (e: Exception) {
                                Log.w("CommentRepository", "Failed to get like status", e)
                                comments.map { comment ->
                                    CommentWithUserData(
                                        comment = comment,
                                        isLikedByCurrentUser = false,
                                        canEdit = comment.userId == currentUserId,
                                        canDelete = comment.userId == currentUserId
                                    )
                                }
                            }
                        } else {
                            comments.map { comment ->
                                CommentWithUserData(
                                    comment = comment,
                                    isLikedByCurrentUser = false,
                                    canEdit = false,
                                    canDelete = false
                                )
                            }
                        }

                        Log.d("CommentRepository", "Real-time update processed: ${commentsWithUserData.size} comments")
                        CoroutineScope(Dispatchers.Main).launch {
                            callback(commentsWithUserData)
                        }
                    } catch (e: Exception) {
                        Log.e("CommentRepository", "Error processing real-time update", e)
                        CoroutineScope(Dispatchers.Main).launch {
                            callback(emptyList())
                        }
                    }
                }
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e("CommentRepository", "Real-time listener cancelled: ${error.message}")
                CoroutineScope(Dispatchers.Main).launch {
                    callback(emptyList())
                }
            }
        }

        query.addValueEventListener(listener)
        
        activeListeners[chapterId] = listener
    }

    fun stopListeningToComments(chapterId: String) {
        activeListeners[chapterId]?.let { listener ->
            val query = commentsRef.orderByChild("chapterId").equalTo(chapterId)
            query.removeEventListener(listener)
            activeListeners.remove(chapterId)
            Log.d("CommentRepository", "Stopped listening to comments for chapter: $chapterId")
        }
    }

    private val activeListeners = mutableMapOf<String, ValueEventListener>()
}