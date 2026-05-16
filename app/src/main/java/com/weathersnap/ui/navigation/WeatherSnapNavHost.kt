package com.weathersnap.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.weathersnap.ui.screens.weather.WeatherScreen
import androidx.navigation.NavType
import androidx.navigation.navArgument
import java.net.URLDecoder
import com.weathersnap.ui.screens.report.CreateReportScreen
import com.weathersnap.ui.screens.camera.CameraScreen
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.weathersnap.ui.screens.report.SavedReportsScreen

@Composable
fun WeatherSnapNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Weather.route,
        modifier = modifier,
        enterTransition = { slideIntoContainer(androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection.Left, animationSpec = androidx.compose.animation.core.tween(300)) },
        exitTransition = { slideOutOfContainer(androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection.Left, animationSpec = androidx.compose.animation.core.tween(300)) },
        popEnterTransition = { slideIntoContainer(androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection.Right, animationSpec = androidx.compose.animation.core.tween(300)) },
        popExitTransition = { slideOutOfContainer(androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection.Right, animationSpec = androidx.compose.animation.core.tween(300)) }
    ) {
        composable(Screen.Weather.route) {
            WeatherScreen(
                onNavigateToSavedReports = { navController.navigate(Screen.SavedReports.route) },
                onNavigateToCreateReport = { weatherDataJson ->
                    navController.navigate(Screen.CreateReport.createRoute(weatherDataJson))
                }
            )
        }
        composable(
            route = Screen.CreateReport.route,
            arguments = listOf(navArgument("weatherDataJson") { type = NavType.StringType })
        ) { backStackEntry ->
            val weatherDataJson = backStackEntry.arguments?.getString("weatherDataJson") ?: ""
            val decodedJson = URLDecoder.decode(weatherDataJson, "UTF-8")
            
            val rawImagePath by backStackEntry.savedStateHandle.getStateFlow<String?>("raw_image_path", null).collectAsState()
            
            CreateReportScreen(
                weatherDataJson = decodedJson,
                rawImagePath = rawImagePath,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToCamera = { navController.navigate(Screen.Camera.route) },
                onNavigateToSavedReports = { 
                    navController.navigate(Screen.SavedReports.route) {
                        popUpTo(Screen.Weather.route)
                    }
                },
                onImageProcessed = {
                    backStackEntry.savedStateHandle.remove<String>("raw_image_path")
                }
            )
        }
        composable(Screen.Camera.route) {
            CameraScreen(
                onNavigateBack = { navController.popBackStack() },
                onImageCaptured = { path ->
                    navController.previousBackStackEntry?.savedStateHandle?.set("raw_image_path", path)
                    navController.popBackStack()
                }
            )
        }
        composable(Screen.SavedReports.route) {
            SavedReportsScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}

@Composable
fun PlaceholderScreen(title: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            color = MaterialTheme.colorScheme.onBackground,
            style = MaterialTheme.typography.titleLarge
        )
    }
}
