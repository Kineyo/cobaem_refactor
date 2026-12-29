package com.cobaem.app.feature.games

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.cobaem.app.core.designsystem.*
import com.cobaem.app.core.native.NativeBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun GamesHubScreen(
    onOpenHormiga: () -> Unit,
    onOpenDilemas: () -> Unit,
    onOpenReflejo: () -> Unit,
    onBack: () -> Unit
) {
    var hormigaBest by remember { mutableIntStateOf(0) }
    var dilemasBest by remember { mutableIntStateOf(0) }
    var reflejoBest by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        val scores = withContext(Dispatchers.IO) {
            Triple(
                NativeBridge.getHighScore("hormiga_run"),
                NativeBridge.getHighScore("dilemas"),
                NativeBridge.getHighScore("reflejo_2p")
            )
        }
        hormigaBest = scores.first
        dilemasBest = scores.second
        reflejoBest = scores.third
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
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
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(CobaemSpacing.Sm),
            verticalArrangement = Arrangement.spacedBy(CobaemSpacing.Sm)
        ) {
            CobaemBandedCard(headerTitle = "Minijuegos COBAEM") {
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
            .padding(CobaemSpacing.Sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CobaemSpacing.Sm)
    ) {
        Box(
            modifier = Modifier
                .size(CobaemSpacing.TouchTarget)
                .clip(MaterialTheme.shapes.medium)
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
            verticalArrangement = Arrangement.spacedBy(CobaemSpacing.Micro)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = CobaemTextPrimary
            )
            Text(
                text = desc,
                style = MaterialTheme.typography.bodySmall,
                color = CobaemTextSecondary
            )
            Spacer(Modifier.height(2.dp))
            CobaemStatusPill(
                text = recordLabel,
                containerColor = CobaemGoldSoft,
                contentColor = CobaemGold,
                borderColor = CobaemGradeYellowBorder
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = CobaemGold
        )
    }
}
