package edu.bluejack24_2.novera.model

data class Comment(
    val commentId: String = "",
    val chapterId: String = "",
    val novelId: String = "",
    val userId: String = "",
    val userNickname: String = "",
    val userProfileImageUrl: String? = null,
    val content: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val isEdited: Boolean = false,
    val likeCount: Int = 0,
    val replyCount: Int = 0,
    val parentCommentId: String? = null
)

data class CreateCommentRequest(
    val content: String,
    val parentCommentId: String? = null
)

data class CommentWithUserData(
    val comment: Comment,
    val isLikedByCurrentUser: Boolean = false,
    val canEdit: Boolean = false,
    val canDelete: Boolean = false
)

sealed class CommentResult {
    object Loading : CommentResult()
    data class Success(val comments: List<CommentWithUserData>) : CommentResult()
    data class Error(val message: String) : CommentResult()
}

sealed class CreateCommentResult {
    object Loading : CreateCommentResult()
    object Success : CreateCommentResult()
    data class Error(val message: String) : CreateCommentResult()
}