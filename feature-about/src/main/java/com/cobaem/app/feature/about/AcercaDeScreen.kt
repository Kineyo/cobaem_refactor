package com.cobaem.app.feature.about

import androidx.compose.foundation.background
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.cobaem.app.core.data.update.AppUpdater
import com.cobaem.app.core.data.update.UpdateCheckResult
import com.cobaem.app.core.data.update.UpdateReason
import com.cobaem.app.core.designsystem.*
import com.cobaem.app.core.native.NativeBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AcercaDeScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val installedVersion = remember {
        AppUpdater.getInstalledVersionName(context).ifBlank { "2.0.0" }
    }
    val shortVersionPill = remember(installedVersion) {
        "v" + installedVersion.substringBefore('-')
    }

    var autoUpdateEnabled by remember { mutableStateOf(AppUpdater.isAutoUpdateEnabled(context)) }
    var localSha256 by remember { mutableStateOf<String?>(null) }
    var isChecking by remember { mutableStateOf(false) }
    var lastCheckResult by remember { mutableStateOf<UpdateCheckResult?>(null) }
    var checkError by remember { mutableStateOf<String?>(null) }
    var dialogUpdate by remember { mutableStateOf<UpdateCheckResult?>(null) }

    LaunchedEffect(Unit) {
        localSha256 = withContext(Dispatchers.IO) {
            AppUpdater.computeInstalledApkSha256(context)
        }
    }

    fun runManualCheck() {
        if (isChecking) return
        isChecking = true
        checkError = null
        scope.launch {
            val res = AppUpdater.checkForUpdate(context)
            isChecking = false
            res.onSuccess { check ->
                lastCheckResult = check
                localSha256 = check.localSha256 ?: localSha256
                if (check.evaluation.shouldUpdate) {
                    dialogUpdate = check
                }
            }.onFailure { err ->
                checkError = err.message ?: "No se pudo verificar actualizaciones en GitHub."
            }
        }
    }

    Scaffold(
        containerColor = CobaemCanvas,
        topBar = {
            CobaemTopBar(
                title = "Acerca de",
                subtitle = "COBAEM v$installedVersion",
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
                headerTitle = "Actualizaciones Automáticas",
                shape = RoundedCornerShape(14.dp),
                shadowElevation = 2.dp,
                headerTrailing = {
                    CobaemStatusPill(
                        text = if (autoUpdateEnabled) "ACTIVO" else "MANUAL",
                        containerColor = CobaemWineDark,
                        contentColor = CobaemOnWine
                    )
                }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CobaemSurface)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Comprobar al iniciar la app",
                                style = MaterialTheme.typography.titleSmall,
                                color = CobaemTextPrimary
                            )
                            Text(
                                text = "Compara tag de GitHub y SHA-256 del APK",
                                style = MaterialTheme.typography.bodySmall,
                                color = CobaemTextSecondary
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Switch(
                            checked = autoUpdateEnabled,
                            onCheckedChange = { enabled ->
                                autoUpdateEnabled = enabled
                                AppUpdater.setAutoUpdateEnabled(context, enabled)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = CobaemOnWine,
                                checkedTrackColor = CobaemWine
                            )
                        )
                    }

                    HorizontalDivider(color = CobaemDivider, thickness = 1.dp)

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Versión instalada: $installedVersion",
                            style = MaterialTheme.typography.bodySmall,
                            color = CobaemTextPrimary
                        )
                        Text(
                            text = "SHA-256 local: ${localSha256?.let { AppUpdater.shortSha(it) } ?: "Calculando…"}",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = CobaemTextSecondary
                        )
                    }

                    checkError?.let { err ->
                        CobaemNoticeBanner(text = err, isError = true)
                    }

                    lastCheckResult?.let { check ->
                        when (check.evaluation.reason) {
                            UpdateReason.UP_TO_DATE -> {
                                CobaemNoticeBanner(
                                    text = "Estás al día (${check.release.tagName}). El SHA-256 coincide con la release de GitHub.",
                                    isSuccess = true
                                )
                            }
                            UpdateReason.SHA256_MISMATCH -> {
                                CobaemNoticeBanner(
                                    text = "Mismo tag (${check.release.tagName}), pero el SHA-256 de la release es diferente. Actualización disponible."
                                )
                            }
                            UpdateReason.NEW_VERSION -> {
                                CobaemNoticeBanner(
                                    text = "Nueva versión disponible en GitHub: ${check.release.tagName}."
                                )
                            }
                            UpdateReason.LOCAL_NEWER -> {
                                CobaemNoticeBanner(
                                    text = "Tu versión local ($installedVersion) es más reciente que la release (${check.release.tagName})."
                                )
                            }
                            UpdateReason.REMOTE_SHA_UNAVAILABLE -> {
                                CobaemNoticeBanner(
                                    text = "Mismo tag (${check.release.tagName}), pero la release no expone SHA-256 para comparar."
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { runManualCheck() },
                            enabled = !isChecking,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CobaemWine,
                                contentColor = CobaemOnWine
                            )
                        ) {
                            if (isChecking) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = CobaemOnWine
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Buscando…")
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Buscar actualizaciones")
                            }
                        }
                    }

                    val pending = lastCheckResult
                    if (pending != null && pending.evaluation.shouldUpdate) {
                        OutlinedButton(
                            onClick = { dialogUpdate = pending },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                tint = CobaemWine,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Descargar e instalar ${pending.release.tagName}",
                                color = CobaemWine
                            )
                        }
                    }
                }
            }

            CobaemBandedCard(
                headerTitle = "Información de la Aplicación",
                shape = RoundedCornerShape(14.dp),
                shadowElevation = 2.dp,
                headerTrailing = {
                    CobaemStatusPill(
                        text = shortVersionPill,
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

    dialogUpdate?.let { update ->
        AppUpdateDialog(
            update = update,
            onDismiss = { dialogUpdate = null }
        )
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
