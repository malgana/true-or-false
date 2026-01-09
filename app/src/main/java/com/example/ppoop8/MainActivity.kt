package com.example.ppoop8

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ppoop8.api.ClaudeApiService
import com.example.ppoop8.data.ApiKeyManager
import com.example.ppoop8.data.AppDatabase
import com.example.ppoop8.repository.ClaudeRepository
import com.example.ppoop8.ui.screens.*
import com.example.ppoop8.ui.theme.Ppoop8Theme

class MainActivity : ComponentActivity() {
    
    private lateinit var apiKeyManager: ApiKeyManager
    private lateinit var database: AppDatabase
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        apiKeyManager = ApiKeyManager(this)
        database = AppDatabase.getDatabase(this)
        
        setContent {
            Ppoop8Theme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    TruthOrLieApp(
                        apiKeyManager = apiKeyManager,
                        database = database
                    )
                }
            }
        }
    }
}

@Composable
fun TruthOrLieApp(
    apiKeyManager: ApiKeyManager,
    database: AppDatabase
) {
    val navController = rememberNavController()
    val hasApiKey = remember { apiKeyManager.hasApiKey() }
    val startDestination = if (hasApiKey) "main_menu" else "api_key"
    
    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        // Экран ввода API ключа
        composable("api_key") {
            val viewModel = remember { ApiKeyViewModel(apiKeyManager) }
            ApiKeyScreen(
                viewModel = viewModel,
                onApiKeySaved = {
                    navController.navigate("main_menu") {
                        popUpTo("api_key") { inclusive = true }
                    }
                }
            )
        }
        
        // Главное меню
        composable("main_menu") {
            MainMenuScreen(
                onPlayClick = {
                    navController.navigate("theme_selection")
                },
                onSettingsClick = {
                    navController.navigate("settings")
                },
                onStatisticsClick = {
                    navController.navigate("statistics")
                }
            )
        }
        
        // Выбор темы
        composable("theme_selection") {
            ThemeSelectionScreen(
                onThemeSelected = { theme ->
                    navController.navigate("game/${theme.id}")
                },
                onBackClick = {
                    navController.popBackStack()
                }
            )
        }
        
        // Игра
        composable(
            route = "game/{themeId}",
            arguments = listOf(navArgument("themeId") { type = NavType.StringType })
        ) { backStackEntry ->
            val themeId = backStackEntry.arguments?.getString("themeId") ?: "random"
            val theme = remember { availableThemes.find { it.id == themeId } ?: availableThemes.last() }
            
            val apiKey = apiKeyManager.getApiKey()
            if (apiKey != null) {
                val apiService = remember(apiKey) { ClaudeApiService.create(apiKey) }
                val repository = remember(apiService) { ClaudeRepository(apiService) }
                val viewModel = remember(repository, theme) {
                    GameViewModel(repository, database, theme)
                }
                
                GameScreen(
                    viewModel = viewModel,
                    theme = theme,
                    onBackClick = {
                        navController.popBackStack()
                    },
                    onGameFinished = { correctAnswers, totalQuestions ->
                        navController.navigate("result/$correctAnswers/$totalQuestions/${theme.id}") {
                            popUpTo("game/${theme.id}") { inclusive = true }
                        }
                    }
                )
            }
        }
        
        // Результаты
        composable(
            route = "result/{correctAnswers}/{totalQuestions}/{themeId}",
            arguments = listOf(
                navArgument("correctAnswers") { type = NavType.IntType },
                navArgument("totalQuestions") { type = NavType.IntType },
                navArgument("themeId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val correctAnswers = backStackEntry.arguments?.getInt("correctAnswers") ?: 0
            val totalQuestions = backStackEntry.arguments?.getInt("totalQuestions") ?: 10
            val themeId = backStackEntry.arguments?.getString("themeId") ?: "random"
            
            ResultScreen(
                correctAnswers = correctAnswers,
                totalQuestions = totalQuestions,
                onPlayAgainClick = {
                    navController.navigate("game/$themeId") {
                        popUpTo("result/$correctAnswers/$totalQuestions/$themeId") { inclusive = true }
                    }
                },
                onHomeClick = {
                    navController.navigate("main_menu") {
                        popUpTo("main_menu") { inclusive = true }
                    }
                }
            )
        }
        
        // Настройки
        composable("settings") {
            val viewModel = remember { SettingsViewModel(apiKeyManager) }
            SettingsScreen(
                viewModel = viewModel,
                onBackClick = {
                    navController.popBackStack()
                }
            )
        }
        
        // Статистика
        composable("statistics") {
            val viewModel = remember { StatisticsViewModel(database) }
            StatisticsScreen(
                viewModel = viewModel,
                onBackClick = {
                    navController.popBackStack()
                }
            )
        }
    }
}
