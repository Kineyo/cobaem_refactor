package com.cobaem.app.feature.home

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.HorizontalDivider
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
        AppUpdater.getInstalledVersionName(context)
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
            title = "Calendario escolar",
            subtitle = "Consulta el ciclo escolar en PDF",
            icon = Icons.Rounded.CalendarMonth,
            action = { onNavigate("calendario") }
        ),
        HomeTile(
            title = "Portal web SIADES",
            subtitle = "Abrir plataforma oficial en el navegador",
            icon = Icons.Rounded.Language,
            action = { openUrl(SiadesEndpoints.PORTAL_WEB_URL) }
        ),
        HomeTile(
            title = "Redes oficiales",
            subtitle = "Página oficial de Facebook COBAEM",
            icon = Icons.Rounded.Public,
            action = { openUrl(SiadesEndpoints.REDES_FACEBOOK_URL) }
        )
    )

    val communityTiles = listOf(
        HomeTile(
            title = "Juegos",
            subtitle = "Hormiga Run, Dilemas y Reflejo",
            icon = Icons.Rounded.SportsEsports,
            badge = "3 minijuegos",
            action = { onNavigate("games") }
        ),
        HomeTile(
            title = "Acerca de",
            subtitle = "Versión, actualizaciones y avisos",
            icon = Icons.Rounded.Info,
            action = { onNavigate("about") }
        )
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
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
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = CobaemSpacing.Sm, vertical = CobaemSpacing.Sm),
            verticalArrangement = Arrangement.spacedBy(CobaemSpacing.Sm)
        ) {
            InstitutionalHeader(showBanner = true)

            CobaemFeaturedActionCard(
                title = "Portal del Estudiante",
                subtitle = "Consulta calificaciones, materias, pagos y trámites escolares.",
                icon = Icons.Rounded.School,
                badge = "SIADES",
                onClick = { onNavigate("auto_login") }
            )

            Spacer(Modifier.height(CobaemSpacing.Xs))
            CobaemSectionHeader(title = "Servicios escolares")

            CobaemCard {
                institutionalTiles.forEachIndexed { idx, tile ->
                    if (idx > 0) {
                        HorizontalDivider(color = CobaemDivider, thickness = 1.dp)
                    }
                    CobaemDirectoryRow(
                        title = tile.title,
                        subtitle = tile.subtitle,
                        icon = tile.icon,
                        badge = tile.badge,
                        onClick = tile.action
                    )
                }
            }

            Spacer(Modifier.height(CobaemSpacing.Xs))
            CobaemSectionHeader(title = "Más en la app")

            CobaemCard {
                communityTiles.forEachIndexed { idx, tile ->
                    if (idx > 0) {
                        HorizontalDivider(color = CobaemDivider, thickness = 1.dp)
                    }
                    CobaemDirectoryRow(
                        title = tile.title,
                        subtitle = tile.subtitle,
                        icon = tile.icon,
                        badge = tile.badge,
                        onClick = tile.action
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = CobaemSpacing.Xs),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "COBAEM 2026",
                    style = MaterialTheme.typography.labelSmall,
                    color = CobaemTextMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                if (installedVersion.isNotBlank()) {
                    Text(
                        text = "Versión $installedVersion",
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = CobaemTextMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
