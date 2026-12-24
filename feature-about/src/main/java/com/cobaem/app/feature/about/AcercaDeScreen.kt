package com.cobaem.app.feature.about

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.unit.dp
import com.cobaem.app.core.designsystem.CobaemTopBar
import com.cobaem.app.core.designsystem.InstitutionalHeader
import com.cobaem.app.core.native.NativeBridge

@Composable
fun AcercaDeScreen(onBack: () -> Unit) {
    Scaffold(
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
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            InstitutionalHeader(showBanner = false)

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    InfoRow(
                        icon = Icons.Rounded.Gavel,
                        title = "Aviso Legal",
                        body = "Esta aplicación es una herramienta estudiantil independiente para consultar de forma ágil y offline información académica publicada en el portal oficial SIADES del Colegio de Bachilleres del Estado de México."
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                    InfoRow(
                        icon = Icons.Rounded.Memory,
                        title = "Arquitectura",
                        body = "Frontend delgado en Kotlin + Jetpack Compose.\nBackend nativo: ${NativeBridge.coreInfo()}.\nSincronización diaria de bajo consumo mediante WorkManager."
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                    InfoRow(
                        icon = Icons.Rounded.Security,
                        title = "Privacidad y Seguridad",
                        body = "Las credenciales y cookies de sesión se almacenan cifradas localmente con Android Keystore. Los datos académicos se guardan en una base SQLite3 privada del dispositivo."
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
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
    Column(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Text(title, style = MaterialTheme.typography.titleMedium)
        }
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
