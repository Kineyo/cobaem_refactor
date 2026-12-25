package com.cobaem.app.feature.about

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cobaem.app.core.data.update.AppUpdater
import com.cobaem.app.core.data.update.DownloadState
import com.cobaem.app.core.data.update.UpdateCheckResult
import com.cobaem.app.core.data.update.UpdateReason
import com.cobaem.app.core.designsystem.*
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

@Composable
fun AppUpdateAutoChecker() {
    val context = LocalContext.current
    var pendingUpdate by remember { mutableStateOf<UpdateCheckResult?>(null) }

    LaunchedEffect(Unit) {
        if (!AppUpdater.shouldRunAutoCheck(context)) return@LaunchedEffect
        AppUpdater.markAutoCheckStarted()
        val result = AppUpdater.checkForUpdate(context)
        val check = result.getOrNull()
        if (check != null && check.evaluation.shouldUpdate) {
            pendingUpdate = check
        }
    }

    pendingUpdate?.let { update ->
        AppUpdateDialog(
            update = update,
            onDismiss = { pendingUpdate = null }
        )
    }
}

@Composable
fun AppUpdateDialog(
    update: UpdateCheckResult,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var downloadState by remember(update) { mutableStateOf<DownloadState>(DownloadState.Idle) }
    var pendingApkFile by remember(update) { mutableStateOf<File?>(null) }
    var installError by remember(update) { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        val file = pendingApkFile
        if (file != null && file.exists() && AppUpdater.canInstallPackages(context)) {
            AppUpdater.launchApkInstaller(context, file)
                .onFailure { installError = it.message ?: "No se pudo abrir el instalador." }
        }
    }

    fun startInstall(file: File) {
        installError = null
        if (!AppUpdater.canInstallPackages(context)) {
            pendingApkFile = file
            runCatching {
                permissionLauncher.launch(AppUpdater.createInstallPermissionIntent(context))
            }.onFailure {
                installError = "Habilita el permiso para instalar apps desconocidas en Ajustes."
            }
            return
        }
        AppUpdater.launchApkInstaller(context, file)
            .onFailure { installError = it.message ?: "No se pudo abrir el instalador." }
    }

    fun startDownload() {
        installError = null
        scope.launch {
            val res = AppUpdater.downloadAndVerifyApk(context, update.release) { state ->
                downloadState = state
            }
            res.onSuccess { apkFile ->
                pendingApkFile = apkFile
                startInstall(apkFile)
            }
        }
    }

    val isBusy = downloadState is DownloadState.Downloading || downloadState is DownloadState.Verifying
    val isShaMismatch = update.evaluation.reason == UpdateReason.SHA256_MISMATCH
    val titleText = if (isShaMismatch) {
        "Actualización de compilación"
    } else {
        "Actualización disponible"
    }
    val reasonMessage = if (isShaMismatch) {
        "La versión instalada y el tag ${update.release.tagName} coinciden, pero el SHA-256 de la release es distinto. Se recomienda actualizar."
    } else {
        "Hay una nueva versión disponible en GitHub (${update.release.tagName})."
    }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        containerColor = CobaemSurface,
        shape = RoundedCornerShape(16.dp),
        icon = {
            Icon(
                imageVector = Icons.Rounded.SystemUpdate,
                contentDescription = null,
                tint = CobaemWine,
                modifier = Modifier.size(30.dp)
            )
        },
        title = {
            Text(
                text = titleText,
                style = MaterialTheme.typography.titleLarge,
                color = CobaemTextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CobaemNoticeBanner(text = reasonMessage)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CobaemSurfaceSubtle, RoundedCornerShape(10.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Instalada: ${update.localVersionName.ifBlank { "desconocida" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = CobaemTextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Tag GitHub: ${update.release.tagName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = CobaemWine,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "SHA local:   ${AppUpdater.shortSha(update.localSha256)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = CobaemTextSecondary
                    )
                    Text(
                        text = "SHA release: ${AppUpdater.shortSha(update.release.remoteSha256)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = CobaemTextSecondary
                    )
                    if (update.release.apkSizeBytes > 0L) {
                        val sizeMb = update.release.apkSizeBytes.toDouble() / (1024.0 * 1024.0)
                        Text(
                            text = "Archivo: ${update.release.apkName} (${String.format(Locale.US, "%.1f", sizeMb)} MB)",
                            style = MaterialTheme.typography.labelSmall,
                            color = CobaemTextMuted
                        )
                    }
                }

                if (update.release.releaseNotes.isNotBlank() && downloadState is DownloadState.Idle) {
                    Text(
                        text = "Notas de la release:",
                        style = MaterialTheme.typography.labelMedium,
                        color = CobaemTextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = update.release.releaseNotes.take(400),
                        style = MaterialTheme.typography.bodySmall,
                        color = CobaemTextSecondary
                    )
                }

                when (val state = downloadState) {
                    is DownloadState.Downloading -> {
                        val pct = (state.progress * 100f).toInt()
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = if (state.totalBytes > 0L) {
                                    "Descargando APK… $pct%"
                                } else {
                                    "Descargando APK… ${state.downloadedBytes / 1024} KB"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = CobaemTextPrimary,
                                fontWeight = FontWeight.Medium
                            )
                            if (state.totalBytes > 0L) {
                                LinearProgressIndicator(
                                    progress = { state.progress },
                                    modifier = Modifier.fillMaxWidth(),
                                    color = CobaemWine,
                                    trackColor = CobaemSurfaceSubtle
                                )
                            } else {
                                LinearProgressIndicator(
                                    modifier = Modifier.fillMaxWidth(),
                                    color = CobaemWine,
                                    trackColor = CobaemSurfaceSubtle
                                )
                            }
                        }
                    }
                    is DownloadState.Verifying -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = CobaemWine
                            )
                            Text(
                                text = "Verificando integridad SHA-256…",
                                style = MaterialTheme.typography.bodySmall,
                                color = CobaemTextPrimary
                            )
                        }
                    }
                    is DownloadState.ReadyToInstall -> {
                        CobaemNoticeBanner(
                            text = "APK verificado (SHA-256: ${AppUpdater.shortSha(state.verifiedSha256)}). Listo para instalar.",
                            isSuccess = true
                        )
                    }
                    is DownloadState.Error -> {
                        CobaemNoticeBanner(text = state.message, isError = true)
                    }
                    DownloadState.Idle -> Unit
                }

                installError?.let { err ->
                    CobaemNoticeBanner(text = err, isError = true)
                }
            }
        },
        confirmButton = {
            when (val state = downloadState) {
                is DownloadState.ReadyToInstall -> {
                    Button(
                        onClick = { startInstall(state.apkFile) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CobaemWine,
                            contentColor = CobaemOnWine
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.InstallMobile,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Instalar")
                    }
                }
                else -> {
                    Button(
                        onClick = { startDownload() },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CobaemWine,
                            contentColor = CobaemOnWine
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (downloadState is DownloadState.Error) "Reintentar" else "Actualizar ahora")
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isBusy
            ) {
                Text(
                    text = if (downloadState is DownloadState.ReadyToInstall) "Cerrar" else "Más tarde",
                    color = CobaemWine
                )
            }
        }
    )
}
