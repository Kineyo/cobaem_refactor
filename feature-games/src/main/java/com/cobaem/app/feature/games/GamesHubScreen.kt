package com.cobaem.app.feature.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.cobaem.app.core.designsystem.CobaemTopBar
import com.cobaem.app.core.native.NativeBridge

@Composable
fun GamesHubScreen(
    onOpenHormiga: () -> Unit,
    onOpenDilemas: () -> Unit,
    onOpenReflejo: () -> Unit,
    onBack: () -> Unit
) {
    val hormigaBest = remember { NativeBridge.getHighScore("hormiga_run") }
    val dilemasBest = remember { NativeBridge.getHighScore("dilemas") }
    val reflejoBest = remember { NativeBridge.getHighScore("reflejo_2p") }

    Scaffold(
        topBar = {
            CobaemTopBar(
                title = "Juegos",
                subtitle = "3 minijuegos con motor C++17",
                onBack = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GameCard(
                title = "Hormiga Run",
                desc = "El clásico runner de la mascota escolar. Salto variable y velocidad progresiva.",
                recordLabel = if (hormigaBest > 0) "Récord: $hormigaBest pts" else "Sin récord aún",
                icon = Icons.Rounded.BugReport,
                onClick = onOpenHormiga
            )
            GameCard(
                title = "Dilemas en 10 Segundos",
                desc = "Juego de valores: decide o desliza cuidando Empatía, Justicia y Bienestar.",
                recordLabel = if (dilemasBest > 0) "Partidas: $dilemasBest" else "Modo educativo",
                icon = Icons.Rounded.Balance,
                onClick = onOpenDilemas
            )
            GameCard(
                title = "Reflejo Matemático / Lógico (2P)",
                desc = "Pantalla partida (mitad superior rotada 180°). Retos de cálculo, comparación y Stroop.",
                recordLabel = if (reflejoBest > 0) "Partidas: $reflejoBest" else "Primero en llegar a 10",
                icon = Icons.Rounded.Calculate,
                onClick = onOpenReflejo
            )
        }
    }
}

@Composable
private fun GameCard(
    title: String,
    desc: String,
    recordLabel: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(30.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = recordLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
