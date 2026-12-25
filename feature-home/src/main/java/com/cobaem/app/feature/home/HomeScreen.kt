package com.cobaem.app.feature.home

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.cobaem.app.core.data.SiadesEndpoints
import com.cobaem.app.core.data.update.AppUpdater
import com.cobaem.app.core.designsystem.*

private data class HomeTile(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val badge: String? = null,
    val action: () -> Unit
)

@Composable
fun HomeScreen(onNavigate: (String) -> Unit) {
    val context = LocalContext.current
    val installedVersion = remember {
        AppUpdater.getInstalledVersionName(context).ifBlank { "2.0.1" }
    }

    fun openUrl(url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    val institutionalTiles = listOf(
        HomeTile(
            title = "Docentes",
            subtitle = "Panel y acceso web",
            icon = Icons.Rounded.Badge,
            action = { onNavigate("docente_dashboard") }
        ),
        HomeTile(
            title = "Calendario",
            subtitle = "Ciclo escolar PDF",
            icon = Icons.Rounded.CalendarMonth,
            action = { onNavigate("calendario") }
        ),
        HomeTile(
            title = "Portal Web",
            subtitle = "SIADES oficial",
            icon = Icons.Rounded.Language,
            action = { openUrl(SiadesEndpoints.PORTAL_WEB_URL) }
        ),
        HomeTile(
            title = "Redes Oficiales",
            subtitle = "Facebook COBAEM",
            icon = Icons.Rounded.Public,
            action = { openUrl(SiadesEndpoints.REDES_FACEBOOK_URL) }
        )
    )

    val communityTiles = listOf(
        HomeTile(
            title = "Juegos",
            subtitle = "Hormiga Run y 2 más",
            icon = Icons.Rounded.SportsEsports,
            badge = "3",
            action = { onNavigate("games") }
        ),
        HomeTile(
            title = "Acerca de",
            subtitle = "Arquitectura y licencia",
            icon = Icons.Rounded.Info,
            action = { onNavigate("about") }
        )
    )

    Scaffold(
        containerColor = CobaemCanvas,
        topBar = {
            CobaemTopBar(
                title = "COBAEM",
                subtitle = "Colegio de Bachilleres del Estado de México"
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(CobaemCanvas)
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            InstitutionalHeader(showBanner = true)

            CobaemFeaturedActionCard(
                title = "Portal del Estudiante",
                subtitle = "Consulta calificaciones, materias, pagos y trámites escolares.",
                icon = Icons.Rounded.School,
                badge = "SIADES",
                onClick = { onNavigate("auto_login") }
            )

            CobaemSectionHeader(title = "Servicios Institucionales")

            institutionalTiles.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowItems.forEach { tile ->
                        SectionTileCard(
                            title = tile.title,
                            subtitle = tile.subtitle,
                            icon = tile.icon,
                            badge = tile.badge,
                            onClick = tile.action,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            CobaemSectionHeader(title = "Comunidad y Aplicación")

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                communityTiles.forEach { tile ->
                    SectionTileCard(
                        title = tile.title,
                        subtitle = tile.subtitle,
                        icon = tile.icon,
                        badge = tile.badge,
                        onClick = tile.action,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Text(
                text = "Copyright © COBAEM 2026 · v$installedVersion",
                style = MaterialTheme.typography.labelSmall,
                color = CobaemTextMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 10.dp)
            )
        }
    }
}
