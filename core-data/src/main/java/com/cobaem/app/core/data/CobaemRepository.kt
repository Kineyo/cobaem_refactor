package com.cobaem.app.core.data

data class DashboardEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val route: String
)

object CobaemRepository {
    val menuEntries: List<DashboardEntry> = listOf(
        DashboardEntry("calificaciones", "Calificaciones", "Consulta tus parciales", "academic/calificaciones"),
        DashboardEntry("materias", "Materias", "Plan de estudios y horarios", "academic/materias"),
        DashboardEntry("calendario", "Calendario", "Fechas escolares", "academic/calendario"),
        DashboardEntry("pagos", "Pagos", "Referencia y estatus", "academic/pagos"),
        DashboardEntry("juegos", "Juegos", "Dilemas y Reflejo 2P", "games"),
        DashboardEntry("acerca", "Acerca de", "Arquitectura, MIT y créditos", "about")
    )
}
