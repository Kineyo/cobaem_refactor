package com.cobaem.app.feature.games

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cobaem.app.core.designsystem.*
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
        containerColor = CobaemCanvas,
        topBar = {
            CobaemTopBar(
                title = "Juegos",
                subtitle = "Minijuegos COBAEM",
                onBack = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(CobaemCanvas)
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CobaemBandedCard(
                headerTitle = "Minijuegos COBAEM",
                shape = RoundedCornerShape(14.dp),
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CobaemSurface)
                ) {
                    GameRow(
                        title = "Hormiga Run",
                        desc = "Salto variable y velocidad progresiva.",
                        recordLabel = if (hormigaBest > 0) "Récord: $hormigaBest pts" else "Sin récord aún",
                        icon = Icons.Rounded.BugReport,
                        onClick = onOpenHormiga
                    )
                    HorizontalDivider(color = CobaemDivider, thickness = 1.dp)
                    GameRow(
                        title = "Dilemas en 10 Segundos",
                        desc = "Valores: Empatía, Justicia y Bienestar.",
                        recordLabel = if (dilemasBest > 0) "Partidas: $dilemasBest" else "Modo educativo",
                        icon = Icons.Rounded.Balance,
                        onClick = onOpenDilemas
                    )
                    HorizontalDivider(color = CobaemDivider, thickness = 1.dp)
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
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(CobaemWine),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = CobaemOnWine,
                modifier = Modifier.size(24.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = CobaemTextPrimary
            )
            Text(
                text = desc,
                style = MaterialTheme.typography.bodySmall,
                color = CobaemTextSecondary
            )
            CobaemStatusPill(
                text = recordLabel,
                containerColor = CobaemSurfaceSubtle,
                contentColor = CobaemWine
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = CobaemTextMuted
        )
    }
}
