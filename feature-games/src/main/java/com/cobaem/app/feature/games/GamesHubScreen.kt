package com.cobaem.app.feature.games

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GamesHubScreen(
    onOpenDilemas: () -> Unit,
    onOpenReflejo: () -> Unit,
    onBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Juegos") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Atrás") } }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GameCard(
                title = "Dilemas en 10 Segundos",
                desc = "Educativo y valores: desliza o decide con barras de Empatía, Justicia y Bienestar.",
                onClick = onOpenDilemas
            )
            GameCard(
                title = "Reflejo Matemático / Lógico (2P)",
                desc = "Pantalla partida con mitad superior rotada 180°. Primero en llegar a 10 gana.",
                onClick = onOpenReflejo
            )
        }
    }
}

@Composable
private fun GameCard(title: String, desc: String, onClick: () -> Unit) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(desc, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
