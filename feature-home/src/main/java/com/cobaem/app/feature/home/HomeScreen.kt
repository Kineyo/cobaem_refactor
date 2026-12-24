package com.cobaem.app.feature.home

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.cobaem.app.core.data.SiadesEndpoints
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

    fun openUrl(url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    val tiles = listOf(
        HomeTile(
            title = "Estudiante",
            subtitle = "Calificaciones y trámites",
            icon = Icons.Rounded.School,
            action = { onNavigate("auto_login") }
        ),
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
            title = "Juegos",
            subtitle = "Hormiga Run y 2 más",
            icon = Icons.Rounded.SportsEsports,
            badge = "3",
            action = { onNavigate("games") }
        ),
        HomeTile(
            title = "Redes",
            subtitle = "Facebook COBAEM",
            icon = Icons.Rounded.Public,
            action = { openUrl(SiadesEndpoints.REDES_FACEBOOK_URL) }
        ),
        HomeTile(
            title = "Acerca de",
            subtitle = "Arquitectura y licencia",
            icon = Icons.Rounded.Info,
            action = { onNavigate("about") }
        )
    )

    Scaffold(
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
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            InstitutionalHeader(showBanner = true)

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OfflinePin,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Consulta offline disponible · Sincronización diaria automática",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Cuadrícula de 2 columnas
            val rows = tiles.chunked(2)
            rows.forEach { rowItems ->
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
                    if (rowItems.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            Text(
                text = "Copyright © COBAEM 2026 · v2.0.0-modular",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.88f),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 10.dp)
            )
        }
    }
}
