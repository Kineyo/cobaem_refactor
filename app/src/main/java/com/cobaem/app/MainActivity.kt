package com.cobaem.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.toArgb
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.cobaem.app.core.designsystem.CobaemCanvas
import com.cobaem.app.core.designsystem.CobaemTheme
import com.cobaem.app.core.designsystem.CobaemWine
import com.cobaem.app.feature.about.AcercaDeScreen
import com.cobaem.app.feature.about.AppUpdateAutoChecker
import com.cobaem.app.feature.academic.*
import com.cobaem.app.feature.games.GamesHubScreen
import com.cobaem.app.feature.games.dilemas.DilemasScreen
import com.cobaem.app.feature.games.hormiga.HormigaRunScreen
import com.cobaem.app.feature.games.reflejo.ReflejoScreen
import com.cobaem.app.feature.home.HomeScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val wineBarArgb = CobaemWine.toArgb()
        val creamBarArgb = CobaemCanvas.toArgb()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(wineBarArgb),
            navigationBarStyle = SystemBarStyle.light(creamBarArgb, creamBarArgb)
        )

        setContent {
            CobaemTheme {
                val nav = rememberNavController()
                val backStackEntry by nav.currentBackStackEntryAsState()
                val currentRoute = backStackEntry?.destination?.route
                val allowUpdateDialog = currentRoute == "home" || currentRoute == "about"

                fun navigateSingleTop(route: String) {
                    nav.navigate(route) {
                        launchSingleTop = true
                    }
                }

                AppUpdateAutoChecker(allowDialog = allowUpdateDialog)

                NavHost(
                    navController = nav,
                    startDestination = "home",
                    enterTransition = { fadeIn(animationSpec = tween(180)) },
                    exitTransition = { fadeOut(animationSpec = tween(180)) },
                    popEnterTransition = { fadeIn(animationSpec = tween(180)) },
                    popExitTransition = { fadeOut(animationSpec = tween(180)) }
                ) {
                    composable("home") {
                        HomeScreen(onNavigate = ::navigateSingleTop)
                    }
                    composable("auto_login") {
                        AutoLoginScreen(
                            onGoDashboard = {
                                nav.navigate("estudiante_dashboard") {
                                    launchSingleTop = true
                                    popUpTo("auto_login") { inclusive = true }
                                }
                            },
                            onGoLogin = {
                                nav.navigate("login_estudiante") {
                                    launchSingleTop = true
                                    popUpTo("auto_login") { inclusive = true }
                                }
                            }
                        )
                    }
                    composable("login_estudiante") {
                        LoginEstudianteScreen(
                            onLoginSuccess = {
                                nav.navigate("estudiante_dashboard") {
                                    launchSingleTop = true
                                    popUpTo("login_estudiante") { inclusive = true }
                                }
                            },
                            onBack = { nav.popBackStack() }
                        )
                    }
                    composable("estudiante_dashboard") {
                        EstudianteDashboardScreen(
                            onNavigate = ::navigateSingleTop,
                            onLoggedOut = {
                                nav.navigate("login_estudiante") {
                                    launchSingleTop = true
                                    popUpTo("estudiante_dashboard") { inclusive = true }
                                }
                            },
                            onBack = { nav.popBackStack() }
                        )
                    }
                    composable("academic/calificaciones") {
                        CalificacionesScreen(onBack = { nav.popBackStack() })
                    }
                    composable("academic/materias") {
                        MateriasScreen(onBack = { nav.popBackStack() })
                    }
                    composable("academic/pagos") {
                        PagosScreen(onBack = { nav.popBackStack() })
                    }
                    composable("academic/docentes") {
                        DocentesScreen(onBack = { nav.popBackStack() })
                    }
                    composable("academic/evaluacion") {
                        EvaluacionDocenteScreen(onBack = { nav.popBackStack() })
                    }
                    composable("academic/solicitud/constancia") {
                        SolicitudesScreen(tipo = "constancia", onBack = { nav.popBackStack() })
                    }
                    composable("academic/solicitud/credencial") {
                        SolicitudesScreen(tipo = "credencial", onBack = { nav.popBackStack() })
                    }
                    composable("calendario") {
                        CalendarioScreen(onBack = { nav.popBackStack() })
                    }
                    composable("docente_dashboard") {
                        DocenteDashboardScreen(onBack = { nav.popBackStack() })
                    }
                    composable("games") {
                        GamesHubScreen(
                            onOpenHormiga = { navigateSingleTop("games/hormiga") },
                            onOpenDilemas = { navigateSingleTop("games/dilemas") },
                            onOpenReflejo = { navigateSingleTop("games/reflejo") },
                            onBack = { nav.popBackStack() }
                        )
                    }
                    composable("games/hormiga") {
                        HormigaRunScreen(onBack = { nav.popBackStack() })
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
