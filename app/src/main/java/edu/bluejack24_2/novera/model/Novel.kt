package edu.bluejack24_2.novera.model

import android.net.Uri

data class Novel(
    val novelId: String = "",
    val title: String = "",
    val synopsis: String = "",
    val genres: List<String> = emptyList(),
    val coverImageUrl: String? = null,
    val authorId: String = "",
    val authorName: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val likeCount: Int = 0,
    val chapterCount: Int = 0
)

data class CreateNovelRequest(
    val title: String,
    val synopsis: String,
    val genres: List<String>, 
    val coverImageUri: Uri? = null
)

sealed class CreateNovelResult {
    object Loading : CreateNovelResult()
    object Success : CreateNovelResult()
    data class Error(val message: String) : CreateNovelResult()
}

enum class NovelGenre(val displayName: String) {
    ROMANCE("Romance"),
    FANTASY("Fantasy"),
    MYSTERY("Mystery"),
    THRILLER("Thriller"),
    SCIENCE_FICTION("Science Fiction"),
    HORROR("Horror"),
    ADVENTURE("Adventure"),
    DRAMA("Drama"),
    COMEDY("Comedy"),
    HISTORICAL_FICTION("Historical Fiction"),
    YOUNG_ADULT("Young Adult"),
    CONTEMPORARY("Contemporary"),
    PARANORMAL("Paranormal"),
    URBAN_FANTASY("Urban Fantasy"),
    OTHER("Other")
}
