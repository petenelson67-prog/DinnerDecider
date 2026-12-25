package com.pete.dinnerdecider

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.MaterialTheme
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.pete.dinnerdecider.ui.AppTheme
import com.pete.dinnerdecider.ui.screens.BackupScreen
import com.pete.dinnerdecider.ui.screens.FavoritesScreen
import com.pete.dinnerdecider.ui.screens.PantryScreen
import com.pete.dinnerdecider.ui.screens.PhotoScanScreen
import com.pete.dinnerdecider.ui.screens.RecipeDetailScreen
import com.pete.dinnerdecider.ui.screens.ShopScreen
import com.pete.dinnerdecider.ui.screens.SuggestionsScreen
import com.pete.dinnerdecider.ui.screens.WizardScreen
import com.pete.dinnerdecider.viewmodel.DinnerViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        try {
            super.onCreate(savedInstanceState)
            setContent { App() }
        } catch (t: Throwable) {
            try {
                DinnerDeciderApp.showCrash(this, Thread.currentThread(), t)
            } catch (_: Throwable) {
            }
            finish()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App() {
    AppTheme {
        val nav = rememberNavController()
        val vm: DinnerViewModel = viewModel()
        val backStackEntry by nav.currentBackStackEntryAsState()
        val currentRoute = backStackEntry?.destination?.route ?: "wizard"

        fun navigateTopLevel(route: String) {
            nav.navigate(route) {
                popUpTo("wizard") { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }

        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            when {
                                currentRoute == "wizard" -> "Dinner Decider"
                                currentRoute == "suggestions" -> "Tonight's Picks"
                                currentRoute == "shop" -> "Shop & Weekly Ads"
                                currentRoute.startsWith("recipe/") -> "Recipe Details"
                                currentRoute == "pantry" -> "Pantry"
                                currentRoute == "photo" -> "Scan Photo"
                                currentRoute == "favorites" -> "Favorites"
                                currentRoute == "backup" -> "Backup & Restore"
                                else -> "Dinner Decider"
                            }
                        )
                    },
                    actions = {
                        if (currentRoute != "backup") {
                            TextButton(onClick = { nav.navigate("backup") }) {
                                Text("Backup")
                            }
                        }
                    }
                )
            },
            bottomBar = {
                NavigationBar {
                    NavigationBarItem(
                        selected = currentRoute == "wizard",
                        onClick = { navigateTopLevel("wizard") },
                        icon = { Icon(Icons.Filled.Home, contentDescription = "Decide") },
                        label = { NavLabel("Decide") }
                    )
                    NavigationBarItem(
                        selected = currentRoute == "suggestions" || currentRoute.startsWith("recipe/"),
                        onClick = { navigateTopLevel("suggestions") },
                        icon = { Icon(Icons.Filled.Search, contentDescription = "Picks") },
                        label = { NavLabel("Picks") }
                    )
                    NavigationBarItem(
                        selected = currentRoute == "shop",
                        onClick = { navigateTopLevel("shop") },
                        icon = { Icon(Icons.Filled.ShoppingCart, contentDescription = "Shop") },
                        label = { NavLabel("Shop") }
                    )
                    NavigationBarItem(
                        selected = currentRoute == "pantry" || currentRoute == "photo",
                        onClick = { navigateTopLevel("pantry") },
                        icon = { Icon(Icons.Filled.List, contentDescription = "Pantry") },
                        label = { NavLabel("Pantry") }
                    )
                    NavigationBarItem(
                        selected = currentRoute == "favorites",
                        onClick = { navigateTopLevel("favorites") },
                        icon = { Icon(Icons.Filled.Favorite, contentDescription = "Favorites") },
                        label = { NavLabel("Saved") }
                    )
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = nav,
                startDestination = "wizard",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding()
            ) {
                composable("wizard") {
                    WizardScreen(
                        vm = vm,
                        goPantry = { navigateTopLevel("pantry") },
                        goPhoto = { nav.navigate("photo") },
                        goBackup = { nav.navigate("backup") },
                        onDone = {
                            vm.markConfigured()
                            navigateTopLevel("suggestions")
                        }
                    )
                }
                composable("suggestions") {
                    SuggestionsScreen(
                        vm = vm,
                        onOpenRecipe = { recipeId -> nav.navigate("recipe/$recipeId") },
                        onEditPreferences = { navigateTopLevel("wizard") },
                        onOpenShop = { navigateTopLevel("shop") }
                    )
                }
                composable(
                    route = "recipe/{recipeId}",
                    arguments = listOf(navArgument("recipeId") { type = NavType.StringType })
                ) { entry ->
                    val recipeId = entry.arguments?.getString("recipeId")
                    RecipeDetailScreen(
                        vm = vm,
                        recipeId = recipeId,
                        onBack = { nav.popBackStack() },
                        onOpenShop = { navigateTopLevel("shop") }
                    )
                }
                composable("shop") {
                    ShopScreen(
                        vm = vm,
                        onOpenPicks = { navigateTopLevel("suggestions") },
                        onOpenRecipe = { recipeId -> nav.navigate("recipe/$recipeId") }
                    )
                }
                composable("pantry") {
                    PantryScreen(
                        vm = vm,
                        goPhoto = { nav.navigate("photo") },
                        goBackup = { nav.navigate("backup") }
                    )
                }
                composable("photo") {
                    PhotoScanScreen(
                        vm = vm,
                        onBack = { nav.popBackStack() }
                    )
                }
                composable("favorites") {
                    FavoritesScreen(
                        vm = vm,
                        onOpenRecipe = { recipeId -> nav.navigate("recipe/$recipeId") }
                    )
                }
                composable("backup") {
                    BackupScreen(
                        vm = vm,
                        onBack = { nav.popBackStack() }
                    )
                }
            }
        }
    }
}

@Composable
private fun NavLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis
    )
}
