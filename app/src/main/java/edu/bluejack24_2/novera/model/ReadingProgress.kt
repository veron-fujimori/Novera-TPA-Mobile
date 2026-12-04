package edu.bluejack24_2.novera.model

data class ReadingProgress(
    val progressId: String = "",
    val userId: String = "",
    val novelId: String = "",
    val chapterId: String = "",
    val chapterNumber: Int = 0,
    val readAt: Long = 0L,
    val isCompleted: Boolean = true
)

data class ChapterWithProgress(
    val chapter: Chapter,
    val isRead: Boolean = false,
    val readAt: Long? = null
)