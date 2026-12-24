package com.cobaem.app.feature.about

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cobaem.app.core.native.NativeBridge

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AcercaDeScreen(onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Acerca de") },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text("Atrás") }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            InfoCard(
                title = "¿Cómo funciona la app?",
                body = "Aplicación modular diseñada para reducir latencia y consumo de memoria, " +
                    "compatible desde Android 5.0 (API 21). El frontend usa navegación bajo demanda " +
                    "y el núcleo nativo ejecuta cálculos ligeros y lógica de minijuegos."
            )
            InfoCard(
                title = "Lenguajes y tecnologías",
                body = "• Kotlin + Jetpack Compose (UI estética e íconos vectoriales XML)\n" +
                    "• C++17 vía NDK/CMake (núcleo nativo: ${NativeBridge.coreInfo()})\n" +
                    "• Lua 5.4 (mini-tareas y reglas configurables)"
            )
            InfoCard(
                title = "Módulos del proyecto",
                body = ":app · :core-designsystem · :core-data · :core-native · " +
                    ":feature-home · :feature-academic · :feature-games · :feature-about"
            )
            InfoCard(
                title = "Código abierto — Licencia MIT",
                body = "Esta aplicación es de código abierto bajo licencia MIT. " +
                    "Cualquier persona puede estudiarla, modificarla y redistribuirla libremente " +
                    "manteniendo el aviso de copyright correspondiente."
            )
            InfoCard(
                title = "Propiedad intelectual de COBAEM",
                body = "Todo lo relacionado con COBAEM —incluyendo logotipos, mascota, nombres e " +
                    "identidad institucional— es propiedad exclusiva de SAESC / Dirección General de COBAEM."
            )
        }
    }
}

@Composable
private fun InfoCard(title: String, body: String) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(body, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
