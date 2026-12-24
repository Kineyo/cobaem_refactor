package com.cobaem.app.feature.about

import androidx.compose.foundation.background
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.cobaem.app.core.designsystem.*
import com.cobaem.app.core.native.NativeBridge

@Composable
fun AcercaDeScreen(onBack: () -> Unit) {
    Scaffold(
        containerColor = CobaemCanvas,
        topBar = {
            CobaemTopBar(
                title = "Acerca de",
                subtitle = "COBAEM v2.0.0-modular",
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
            InstitutionalHeader(showBanner = false)

            CobaemBandedCard(
                headerTitle = "Información de la Aplicación",
                shape = RoundedCornerShape(14.dp),
                shadowElevation = 2.dp,
                headerTrailing = {
                    CobaemStatusPill(
                        text = "v2.0",
                        containerColor = CobaemWineDark,
                        contentColor = CobaemOnWine
                    )
                }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CobaemSurface)
                ) {
                    InfoRow(
                        icon = Icons.Rounded.Gavel,
                        title = "Aviso Legal",
                        body = "Esta aplicación es una herramienta estudiantil independiente para consultar de forma ágil y offline información académica publicada en el portal oficial SIADES del Colegio de Bachilleres del Estado de México."
                    )
                    HorizontalDivider(color = CobaemDivider, thickness = 1.dp)
                    InfoRow(
                        icon = Icons.Rounded.Memory,
                        title = "Arquitectura",
                        body = "Frontend delgado en Kotlin + Jetpack Compose.\nBackend nativo: ${NativeBridge.coreInfo()}.\nSincronización diaria de bajo consumo mediante WorkManager."
                    )
                    HorizontalDivider(color = CobaemDivider, thickness = 1.dp)
                    InfoRow(
                        icon = Icons.Rounded.Security,
                        title = "Privacidad y Seguridad",
                        body = "Las credenciales y cookies de sesión se almacenan cifradas localmente con Android Keystore. Los datos académicos se guardan en una base SQLite3 privada del dispositivo."
                    )
                    HorizontalDivider(color = CobaemDivider, thickness = 1.dp)
                    InfoRow(
                        icon = Icons.Rounded.Description,
                        title = "Licencia",
                        body = "Distribuido bajo licencia MIT. © 2026 COBAEM Refactor."
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoRow(icon: ImageVector, title: String, body: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(CobaemWine),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = CobaemOnWine,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = CobaemTextPrimary
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = CobaemTextSecondary
            )
        }
    }
}
