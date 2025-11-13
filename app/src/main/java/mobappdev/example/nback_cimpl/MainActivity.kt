package mobappdev.example.nback_cimpl

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import mobappdev.example.nback_cimpl.ui.screens.HomeScreen
import mobappdev.example.nback_cimpl.ui.theme.NBack_CImplTheme
import mobappdev.example.nback_cimpl.ui.viewmodels.GameVM
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import mobappdev.example.nback_cimpl.ui.screens.GameScreen
import mobappdev.example.nback_cimpl.ui.screens.SettingsScreen
import mobappdev.example.nback_cimpl.ui.screens.NbackRouting
import mobappdev.example.nback_cimpl.ui.screens.GameOverScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NBack_CImplTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val gameViewModel: GameVM = viewModel(factory = GameVM.Factory)
                    val navController = rememberNavController()

                    NavHost(
                        navController = navController,
                        startDestination = NbackRouting.Home.name
                    ) {
                        composable(route = NbackRouting.Home.name) {
                            HomeScreen(
                                vm = gameViewModel,
                                onStartGameClicked = {
                                    navController.navigate(NbackRouting.Game.name)
                                },
                                onNavigateToSettings = {
                                    navController.navigate(NbackRouting.Settings.name)
                                }
                            )
                        }

                        composable(route = NbackRouting.Game.name) {
                            GameScreen(vm = gameViewModel,  onNavigateBack = {
                                val finalScore = gameViewModel.score.value
                                navController.navigate("${NbackRouting.GameOver.name}/$finalScore") {
                                    popUpTo(NbackRouting.Home.name)
                                }
                            }
                        )
                        }
                        composable(route = NbackRouting.Settings.name) {
                            SettingsScreen(
                                vm = gameViewModel,
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }
                        composable(
                            route = "${NbackRouting.GameOver.name}/{score}",
                            arguments = listOf(navArgument("score") { type =
                                NavType.IntType })
                        ) { backStackEntry ->
                            val finalScore = backStackEntry.arguments?.getInt("score") ?: 0
                            GameOverScreen(
                                score = finalScore,
                                onPlayAgain = {
                                    navController.navigate(NbackRouting.Game.name) {
                                        popUpTo(NbackRouting.Home.name)
                                    }
                                },
                                onReturnHome = {
                                    navController.popBackStack()
                                }
                            )
                        }
                    }

                }
            }
        }
    }
}