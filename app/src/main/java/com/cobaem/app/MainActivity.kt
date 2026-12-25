package com.cobaem.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.ui.graphics.toArgb
import androidx.core.view.WindowCompat
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.cobaem.app.core.designsystem.CobaemCanvas
import com.cobaem.app.core.designsystem.CobaemTheme
import com.cobaem.app.core.designsystem.CobaemWineDark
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

        @Suppress("DEPRECATION")
        window.statusBarColor = CobaemWineDark.toArgb()
        @Suppress("DEPRECATION")
        window.navigationBarColor = CobaemCanvas.toArgb()
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = true
        }

        setContent {
            CobaemTheme {
                AppUpdateAutoChecker()
                val nav = rememberNavController()
                NavHost(
                    navController = nav,
                    startDestination = "home",
                    enterTransition = { fadeIn(animationSpec = tween(180)) },
                    exitTransition = { fadeOut(animationSpec = tween(180)) },
                    popEnterTransition = { fadeIn(animationSpec = tween(180)) },
                    popExitTransition = { fadeOut(animationSpec = tween(180)) }
                ) {
                    composable("home") {
                        HomeScreen(onNavigate = { route -> nav.navigate(route) })
                    }
                    composable("auto_login") {
                        AutoLoginScreen(
                            onGoDashboard = {
                                nav.navigate("estudiante_dashboard") {
                                    popUpTo("auto_login") { inclusive = true }
                                }
                            },
                            onGoLogin = {
                                nav.navigate("login_estudiante") {
                                    popUpTo("auto_login") { inclusive = true }
                                }
                            }
                        )
                    }
                    composable("login_estudiante") {
                        LoginEstudianteScreen(
                            onLoginSuccess = {
                                nav.navigate("estudiante_dashboard") {
                                    popUpTo("login_estudiante") { inclusive = true }
                                }
                            },
                            onBack = { nav.popBackStack() }
                        )
                    }
                    composable("estudiante_dashboard") {
                        EstudianteDashboardScreen(
                            onNavigate = { route -> nav.navigate(route) },
                            onLoggedOut = {
                                nav.navigate("login_estudiante") {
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
                            onOpenHormiga = { nav.navigate("games/hormiga") },
                            onOpenDilemas = { nav.navigate("games/dilemas") },
                            onOpenReflejo = { nav.navigate("games/reflejo") },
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
