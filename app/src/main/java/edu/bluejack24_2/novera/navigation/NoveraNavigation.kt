package edu.bluejack24_2.novera.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import edu.bluejack24_2.novera.view.*

@Composable
fun NoveraNavigation(navController: NavHostController) {
    NavHost(
        navController = navController,
        startDestination = NoveraRoutes.LANDING
    ) {
        composable(NoveraRoutes.LANDING) {
            LandingScreen(
                onNavigateToLogin = {
                    navController.navigate(NoveraRoutes.LOGIN) {
                        popUpTo(NoveraRoutes.LANDING) { inclusive = true }
                    }
                },
                onNavigateToHome = {
                    navController.navigate(NoveraRoutes.HOME) {
                        popUpTo(NoveraRoutes.LANDING) { inclusive = true }
                    }
                }
            )
        }
        
        composable(NoveraRoutes.LOGIN) {
            LoginScreen(
                onNavigateToMain = {
                    navController.navigate(NoveraRoutes.HOME) {
                        popUpTo(NoveraRoutes.LOGIN) { inclusive = true }
                    }
                },
                onNavigateToRegister = {
                    navController.navigate(NoveraRoutes.REGISTER)
                },
                onNavigateToForgotPassword = {
                    navController.navigate(NoveraRoutes.FORGOT_PASSWORD)
                }
            )
        }

        composable(NoveraRoutes.REGISTER) {
            RegisterScreen(
                onNavigateToLogin = {
                    navController.navigate(NoveraRoutes.LOGIN) {
                        popUpTo(NoveraRoutes.LOGIN) { inclusive = true }
                    }
                }
            )
        }

        composable(NoveraRoutes.FORGOT_PASSWORD) {
            ForgotPasswordScreen(
                onNavigateToLogin = {
                    navController.navigate(NoveraRoutes.LOGIN) {
                        popUpTo(NoveraRoutes.FORGOT_PASSWORD) { inclusive = true }
                    }
                }
            )
        }

        composable(NoveraRoutes.HOME) {
            HomeScreen(navController = navController)
        }

        composable(
            route = "${NoveraRoutes.EXPLORE}?sortBy={sortBy}&genre={genre}",
            arguments = listOf(
                navArgument("sortBy") { 
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
                navArgument("genre") { 
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val sortBy = backStackEntry.arguments?.getString("sortBy")
            val genre = backStackEntry.arguments?.getString("genre")
            ExploreScreen(
                navController = navController,
                sortBy = sortBy,
                genre = genre
            )
        }

        composable(NoveraRoutes.CREATE_NOVEL) {
            CreateNovelScreen(navController = navController)
        }

        composable(NoveraRoutes.PROFILE) {
            ProfileScreen(
                navController = navController,
                onNavigateToLogin = {
                    navController.navigate(NoveraRoutes.LOGIN) {
                        popUpTo(NoveraRoutes.PROFILE) { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = NoveraRoutes.NOVEL_DETAIL,
            arguments = listOf(navArgument("novelId") { type = NavType.StringType })
        ) { backStackEntry ->
            val novelId = backStackEntry.arguments?.getString("novelId") ?: ""
            NovelDetailScreen(
                navController = navController,
                novelId = novelId,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = NoveraRoutes.READ_CHAPTER_WITH_NOVEL,
            arguments = listOf(
                navArgument("chapterId") { type = NavType.StringType },
                navArgument("novelId") { 
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val chapterId = backStackEntry.arguments?.getString("chapterId") ?: ""
            val novelId = backStackEntry.arguments?.getString("novelId")
            
            ReadChapterScreen(
                navController = navController,
                chapterId = chapterId,
                novelId = novelId,
                onNavigateBack = {
                    if (novelId != null) {
                        navController.navigate(NoveraRoutes.getNovelDetailRoute(novelId)) {
                            popUpTo(NoveraRoutes.getNovelDetailRoute(novelId)) {
                                inclusive = false
                            }
                            launchSingleTop = true
                        }
                    } else {
                        navController.popBackStack()
                    }
                }
            )
        }

        composable(
            route = NoveraRoutes.READ_CHAPTER,
            arguments = listOf(navArgument("chapterId") { type = NavType.StringType })
        ) { backStackEntry ->
            val chapterId = backStackEntry.arguments?.getString("chapterId") ?: ""
            
            ReadChapterScreen(
                navController = navController,
                chapterId = chapterId,
                novelId = null,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}