package edu.bluejack24_2.novera.model

data class Chapter(
    val chapterId: String = "",
    val novelId: String = "",
    val chapterNumber: Int = 0,
    val title: String = "",
    val content: String = "",
    val authorId: String = "",
    val createdAt: Long = 0L,
)

data class CreateChapterRequest(
    val chapterNumber: Int,
    val title: String,
    val content: String
)

data class ReadingList(
    val listId: String = "",
    val userId: String = "",
    val name: String = "",
    val createdAt: Long = 0L,
    val novelIds: List<String> = emptyList()
)

enum class ReadingListType(val displayName: String) {
    DEFAULT("Default"),
    MOST_FAVORITE("Most Favorite"),
    AWESOME("Awesome")
}
