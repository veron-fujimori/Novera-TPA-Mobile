package edu.bluejack24_2.novera.navigation

object NoveraRoutes {
    const val LANDING = "landing"
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val FORGOT_PASSWORD = "forgot_password"
    
    const val HOME = "home"
    const val EXPLORE = "explore"
    const val CREATE_NOVEL = "create_novel"
    const val PROFILE = "profile"
    
    const val NOVEL_DETAIL = "novel_detail/{novelId}"
    const val READ_CHAPTER = "read_chapter/{chapterId}"
    const val READ_CHAPTER_WITH_NOVEL = "read_chapter/{chapterId}?novelId={novelId}"
    
    fun getNovelDetailRoute(novelId: String): String {
        return "novel_detail/$novelId"
    }
    
    fun getReadChapterRoute(chapterId: String): String {
        return "read_chapter/$chapterId"
    }
    
    fun getReadChapterRouteWithNovel(chapterId: String, novelId: String): String {
        return "read_chapter/$chapterId?novelId=$novelId"
    }
    
    fun getExploreRoute(sortBy: String? = null, genre: String? = null): String {
        val params = mutableListOf<String>()
        sortBy?.let { params.add("sortBy=$it") }
        genre?.let { params.add("genre=$it") }
        
        return if (params.isNotEmpty()) {
            "explore?${params.joinToString("&")}"
        } else {
            "explore"
        }
    }
}