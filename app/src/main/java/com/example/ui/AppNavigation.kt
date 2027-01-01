package com.example.ui

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.camera.CameraScreen
import com.example.ui.camera.SiteStampViewModel
import com.example.ui.gallery.GalleryScreen
import com.example.ui.gallery.PhotoDetailScreen
import com.example.ui.settings.StampSettingsScreen
import com.example.ui.settings.TagsManagerScreen

object SiteStampRoutes {
    const val CAMERA = "camera"
    const val GALLERY = "gallery"
    const val SETTINGS = "settings"
    const val TAGS = "tags"
    const val PHOTO_DETAIL = "photo_detail/{photoId}"

    fun photoDetail(photoId: Long) = "photo_detail/$photoId"
}

@Composable
fun SiteStampNavHost(viewModel: SiteStampViewModel) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = SiteStampRoutes.CAMERA,
        enterTransition = { slideInHorizontally(tween(220)) { it / 4 } + fadeIn(tween(180)) },
        exitTransition = { fadeOut(tween(150)) },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = { slideOutHorizontally(tween(200)) { it / 4 } + fadeOut(tween(150)) },
    ) {
        composable(
            route = SiteStampRoutes.CAMERA,
            enterTransition = { fadeIn(tween(150)) },
            exitTransition = { ExitTransition.None },
        ) {
            CameraScreen(
                viewModel = viewModel,
                onOpenGallery = { navController.navigate(SiteStampRoutes.GALLERY) },
                onOpenSettings = { navController.navigate(SiteStampRoutes.SETTINGS) },
                onOpenTags = { navController.navigate(SiteStampRoutes.TAGS) },
            )
        }

        composable(SiteStampRoutes.GALLERY) {
            GalleryScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onOpenPhoto = { photoId ->
                    navController.navigate(SiteStampRoutes.photoDetail(photoId))
                },
            )
        }

        composable(
            route = SiteStampRoutes.PHOTO_DETAIL,
            arguments = listOf(navArgument("photoId") { type = NavType.LongType }),
        ) { backStackEntry ->
            val photoId = backStackEntry.arguments?.getLong("photoId") ?: return@composable
            PhotoDetailScreen(
                photoId = photoId,
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
            )
        }

        composable(SiteStampRoutes.SETTINGS) {
            StampSettingsScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onOpenTags = { navController.navigate(SiteStampRoutes.TAGS) },
            )
        }

        composable(SiteStampRoutes.TAGS) {
            TagsManagerScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
            )
        }
    }
}
