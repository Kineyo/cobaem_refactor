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
                .padding(16.dp)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shadowElevation = 2.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    GameRow(
                        title = "Hormiga Run",
                        desc = "Salto variable y velocidad progresiva.",
                        recordLabel = if (hormigaBest > 0) "Récord: $hormigaBest pts" else "Sin récord aún",
                        icon = Icons.Rounded.BugReport,
                        onClick = onOpenHormiga
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                    GameRow(
                        title = "Dilemas en 10 Segundos",
                        desc = "Valores: Empatía, Justicia y Bienestar.",
                        recordLabel = if (dilemasBest > 0) "Partidas: $dilemasBest" else "Modo educativo",
                        icon = Icons.Rounded.Balance,
                        onClick = onOpenDilemas
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                    GameRow(
                        title = "Reflejo Matemático / Lógico (2P)",
                        desc = "Pantalla partida: cálculo, comparación y Stroop.",
                        recordLabel = if (reflejoBest > 0) "Partidas: $reflejoBest" else "Primero en llegar a 10",
                        icon = Icons.Rounded.Calculate,
                        onClick = onOpenReflejo
                    )
                }
            }
        }
    }
}

@Composable
private fun GameRow(
    title: String,
    desc: String,
    recordLabel: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(30.dp)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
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
