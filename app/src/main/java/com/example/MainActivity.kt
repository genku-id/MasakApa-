package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.RecipeViewModel
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Instantiate RecipeViewModel using standard factory pattern
        val viewModel = ViewModelProvider(
            this,
            RecipeViewModel.Companion.Factory(application)
        )[RecipeViewModel::class.java]

        setContent {
            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNavigation(viewModel)
                }
            }
        }
    }
}

@Composable
fun AppNavigation(viewModel: RecipeViewModel) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "splash"
    ) {
        composable("splash") {
            SplashScreen {
                navController.navigate("login") {
                    popUpTo("splash") { inclusive = true }
                }
            }
        }

        composable("login") {
            LoginScreen {
                navController.navigate("home") {
                    popUpTo("login") { inclusive = true }
                }
            }
        }

        composable("home") {
            HomeScreen(
                viewModel = viewModel,
                onNavigateToSearch = { navController.navigate("search") },
                onNavigateToFridge = { navController.navigate("fridge") },
                onNavigateToTaste = { navController.navigate("taste") },
                onNavigateToAiChef = { navController.navigate("ai_chef") },
                onNavigateToFavorites = { navController.navigate("favorites") },
                onNavigateToProfile = { navController.navigate("profile") },
                onNavigateToDetails = { id -> navController.navigate("detail/$id") }
            )
        }

        composable("search") {
            CariResepScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onNavigateToDetails = { id -> navController.navigate("detail/$id") }
            )
        }

        composable("fridge") {
            IsiKulkaskuScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onNavigateToDetails = { id -> navController.navigate("detail/$id") }
            )
        }

        composable("taste") {
            LagiPengenApaScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onNavigateToDetails = { id -> navController.navigate("detail/$id") }
            )
        }

        composable("ai_chef") {
            AiChefScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onNavigateToDetails = { id -> navController.navigate("detail/$id") }
            )
        }

        composable("favorites") {
            FavoritScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onNavigateToDetails = { id -> navController.navigate("detail/$id") }
            )
        }

        composable("profile") {
            ProfilScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onLogout = {
                    navController.navigate("login") {
                        popUpTo("home") { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = "detail/{recipeId}",
            arguments = listOf(navArgument("recipeId") { type = NavType.IntType })
        ) { backStackEntry ->
            val recipeId = backStackEntry.arguments?.getInt("recipeId") ?: 0
            DetailResepScreen(
                viewModel = viewModel,
                recipeId = recipeId,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
