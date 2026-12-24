package com.cobaem.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.cobaem.app.core.designsystem.CobaemTheme
import com.cobaem.app.feature.about.AcercaDeScreen
import com.cobaem.app.feature.academic.AcademicSectionScreen
import com.cobaem.app.feature.games.GamesHubScreen
import com.cobaem.app.feature.games.dilemas.DilemasScreen
import com.cobaem.app.feature.games.reflejo.ReflejoScreen
import com.cobaem.app.feature.home.HomeScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CobaemTheme {
                val nav = rememberNavController()
                NavHost(navController = nav, startDestination = "home") {
                    composable("home") {
                        HomeScreen(onNavigate = { route -> nav.navigate(route) })
                    }
                    composable("academic/calificaciones") {
                        AcademicSectionScreen("Calificaciones", onBack = { nav.popBackStack() })
                    }
                    composable("academic/materias") {
                        AcademicSectionScreen("Materias", onBack = { nav.popBackStack() })
                    }
                    composable("academic/calendario") {
                        AcademicSectionScreen("Calendario", onBack = { nav.popBackStack() })
                    }
                    composable("academic/pagos") {
                        AcademicSectionScreen("Pagos", onBack = { nav.popBackStack() })
                    }
                    composable("games") {
                        GamesHubScreen(
                            onOpenDilemas = { nav.navigate("games/dilemas") },
                            onOpenReflejo = { nav.navigate("games/reflejo") },
                            onBack = { nav.popBackStack() }
                        )
                    }
                    composable("games/dilemas") {
                        DilemasScreen(onBack = { nav.popBackStack() })
                    }
                    composable("games/reflejo") {
                        ReflejoScreen(onBack = { nav.popBackStack() })
                    }
                    composable("about") {
                        AcercaDeScreen(onBack = { nav.popBackStack() })
                    }
                }
            }
        }
    }
}
