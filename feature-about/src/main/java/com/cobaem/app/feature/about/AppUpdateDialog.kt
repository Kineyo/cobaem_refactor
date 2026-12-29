package com.cobaem.app.feature.about

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
fun AppUpdateAutoChecker(allowDialog: Boolean = true) {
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

    if (allowDialog) {
        pendingUpdate?.let { update ->
            AppUpdateDialog(
                update = update,
                onDismiss = { pendingUpdate = null }
            )
        }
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
        containerColor = CobaemSurfaceOverlay,
        titleContentColor = CobaemTextPrimary,
        textContentColor = CobaemTextSecondary,
        shape = MaterialTheme.shapes.extraLarge,
        icon = {
            Icon(
                imageVector = Icons.Rounded.SystemUpdate,
                contentDescription = null,
                tint = CobaemGold,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(
                text = titleText,
                style = MaterialTheme.typography.titleLarge,
                color = CobaemTextPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(CobaemSpacing.Xs)
            ) {
                CobaemNoticeBanner(text = reasonMessage, isWarning = isShaMismatch)

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = CobaemSurface,
                    border = BorderStroke(1.dp, CobaemBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(CobaemSpacing.Sm),
                        verticalArrangement = Arrangement.spacedBy(CobaemSpacing.Micro)
                    ) {
                        Text(
                            text = "Instalada: ${update.localVersionName.ifBlank { "desconocida" }}",
                            style = MaterialTheme.typography.bodySmall.tabular(),
                            color = CobaemTextPrimary
                        )
                        Text(
                            text = "Tag GitHub: ${update.release.tagName}",
                            style = MaterialTheme.typography.labelMedium.tabular(),
                            color = CobaemGold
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
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = CobaemTextMuted
                            )
                        }
                    }
                }

                if (update.release.releaseNotes.isNotBlank() && downloadState is DownloadState.Idle) {
                    Text(
                        text = "Notas de la release:",
                        style = MaterialTheme.typography.labelMedium,
                        color = CobaemTextPrimary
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
                        Column(verticalArrangement = Arrangement.spacedBy(CobaemSpacing.Xs)) {
                            Text(
                                text = if (state.totalBytes > 0L) {
                                    "Descargando APK… $pct%"
                                } else {
                                    "Descargando APK… ${state.downloadedBytes / 1024} KB"
                                },
                                style = MaterialTheme.typography.bodySmall.tabular(),
                                color = CobaemTextPrimary
                            )
                            if (state.totalBytes > 0L) {
                                LinearProgressIndicator(
                                    progress = { state.progress },
                                    modifier = Modifier.fillMaxWidth(),
                                    color = CobaemGold,
                                    trackColor = CobaemSurface
                                )
                            } else {
                                LinearProgressIndicator(
                                    modifier = Modifier.fillMaxWidth(),
                                    color = CobaemGold,
                                    trackColor = CobaemSurface
                                )
                            }
                        }
                    }
                    is DownloadState.Verifying -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(CobaemSpacing.Xs)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = CobaemGold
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
                        shape = MaterialTheme.shapes.medium,
                        colors = cobaemAccentButtonColors(),
                        modifier = Modifier.heightIn(min = CobaemSpacing.TouchTarget)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.InstallMobile,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(CobaemSpacing.Xs))
                        Text("Instalar")
                    }
                }
                else -> {
                    Button(
                        onClick = { startDownload() },
                        enabled = !isBusy,
                        shape = MaterialTheme.shapes.medium,
                        colors = cobaemPrimaryButtonColors(),
                        modifier = Modifier.heightIn(min = CobaemSpacing.TouchTarget)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(CobaemSpacing.Xs))
                        Text(if (downloadState is DownloadState.Error) "Reintentar" else "Actualizar ahora")
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isBusy,
                colors = ButtonDefaults.textButtonColors(contentColor = CobaemTextSecondary),
                modifier = Modifier.heightIn(min = CobaemSpacing.TouchTarget)
            ) {
                Text(if (downloadState is DownloadState.ReadyToInstall) "Cerrar" else "Más tarde")
            }
        }
    )
}
