package com.cobaem.app.feature.academic

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.cobaem.app.core.data.AlumnoPerfil
import com.cobaem.app.core.data.CobaemRepository
import com.cobaem.app.core.designsystem.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class StudentMenuTile(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val route: String
)

private fun decodePreviewBitmap(context: Context, uri: Uri): Bitmap? = runCatching {
    val maxTarget = 320
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, bounds)
    }
    var sampleSize = 1
    while ((bounds.outWidth / sampleSize) > maxTarget * 2 ||
        (bounds.outHeight / sampleSize) > maxTarget * 2
    ) {
        sampleSize *= 2
    }
    val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    context.contentResolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, opts)
    }
}.getOrNull()

@Composable
fun EstudianteDashboardScreen(
    onNavigate: (String) -> Unit,
    onLoggedOut: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val repo = remember { CobaemRepository.getInstance(context) }
    val scope = rememberCoroutineScope()

    val isGuest = remember { repo.isGuestSessionActive() }
    val syncRev by repo.syncRevision.collectAsState()
    val bgSyncing by repo.isBackgroundSyncing.collectAsState()
    val bgStatus by repo.syncStatusMessage.collectAsState()
    var perfil by remember { mutableStateOf(repo.loadDashboard()) }
    var lastSync by remember { mutableLongStateOf(repo.lastGlobalSyncEpoch()) }
    var syncing by remember { mutableStateOf(false) }
    var syncNotice by remember { mutableStateOf<String?>(null) }
    var showEditDialog by remember { mutableStateOf(false) }

    LaunchedEffect(syncRev) {
        perfil = repo.loadDashboard()
        lastSync = repo.lastGlobalSyncEpoch()
    }

    LaunchedEffect(Unit) {
        if (!isGuest && repo.hasSavedSession() && !repo.isBackgroundSyncing.value) {
            val res = repo.syncAll(force = false)
            if (res.isSuccess && (res.getOrNull() ?: 0) > 0) {
                perfil = repo.loadDashboard()
                lastSync = repo.lastGlobalSyncEpoch()
            }
        }
    }

    val avatarPath = perfil.fotoEfectivaPath
    val avatarBitmap = remember(avatarPath) {
        if (avatarPath.isNotBlank()) {
            val f = File(avatarPath)
            if (f.exists()) BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap() else null
        } else null
    }

    val lastSyncLabel = remember(lastSync, isGuest) {
        when {
            isGuest -> "Sesión temporal en memoria (no se guarda)"
            lastSync <= 0L -> "Sin sincronizar"
            else -> {
                val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
                "Actualizado: ${sdf.format(Date(lastSync * 1000L))}"
            }
        }
    }

    val academicTiles = listOf(
        StudentMenuTile("Materias", "Carga académica actual", Icons.Rounded.MenuBook, "academic/materias"),
        StudentMenuTile("Docentes", "Profesores asignados", Icons.Rounded.Groups, "academic/docentes"),
        StudentMenuTile("Evaluación Docente", "Estatus de encuestas", Icons.Rounded.RateReview, "academic/evaluacion"),
        StudentMenuTile("Pagos", "Referencias y vigencias", Icons.Rounded.Payments, "academic/pagos")
    )

    val tramiteTiles = listOf(
        StudentMenuTile("Constancias", "Solicitar constancia", Icons.Rounded.Description, "academic/solicitud/constancia"),
        StudentMenuTile("Credencial", "Solicitar credencial", Icons.Rounded.ContactPage, "academic/solicitud/credencial")
    )

    val topBarSubtitle = if (isGuest) {
        "Modo Invitado · ${perfil.matricula.ifBlank { "Temporal" }}"
    } else {
        perfil.matricula.ifBlank { "Modo offline" }
    }

    fun exitToAccess() {
        if (isGuest) {
            scope.launch {
                repo.exitGuestSession()
                onLoggedOut()
            }
        } else {
            // Salir al selector SIN borrar credenciales ni datos del titular
            onLoggedOut()
        }
    }

    Scaffold(
        containerColor = CobaemCanvas,
        topBar = {
            CobaemTopBar(
                title = "Panel de Estudiante",
                subtitle = topBarSubtitle,
                onBack = onBack,
                actions = {
                    IconButton(
                        onClick = {
                            if (syncing) return@IconButton
                            syncing = true
                            syncNotice = null
                            scope.launch {
                                val res = repo.syncAll(force = true)
                                syncing = false
                                if (res.isSuccess) {
                                    perfil = repo.loadDashboard()
                                    lastSync = repo.lastGlobalSyncEpoch()
                                    syncNotice = "Datos sincronizados correctamente."
                                } else {
                                    syncNotice = res.exceptionOrNull()?.message
                                        ?: "Sin conexión (mostrando datos offline)."
                                }
                            }
                        }
                    ) {
                        if (syncing || bgSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = CobaemOnWine
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Sync,
                                contentDescription = "Sincronizar",
                                tint = CobaemOnWine
                            )
                        }
                    }
                    IconButton(onClick = ::exitToAccess) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = if (isGuest) "Salir de Modo Invitado" else "Salir o cambiar cuenta",
                            tint = CobaemOnWine
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(CobaemCanvas)
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (isGuest) {
                CobaemCard(
                    shape = RoundedCornerShape(14.dp),
                    shadowElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CobaemSurface)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CobaemNoticeBanner(
                            text = "Modo Invitado activo: las credenciales y datos consultados no se guardan en este dispositivo."
                        )
                        OutlinedButton(
                            onClick = ::exitToAccess,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CobaemWine),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = CobaemSurface,
                                contentColor = CobaemWine
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Salir de Modo Invitado", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // Ficha institucional del estudiante
            CobaemCard(
                shape = RoundedCornerShape(14.dp),
                shadowElevation = 3.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CobaemWine)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (avatarBitmap != null) {
                        Image(
                            bitmap = avatarBitmap,
                            contentDescription = "Foto del estudiante",
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .border(2.dp, CobaemOnWine, CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(CobaemWineDark)
                                .border(2.dp, CobaemOnWine, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = CobaemOnWine,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = perfil.nombreMostrado.ifBlank { "Estudiante COBAEM" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = CobaemOnWine,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Matrícula: ${perfil.matricula.ifBlank { "—" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = CobaemOnWineMuted
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (perfil.estado.isNotBlank()) {
                                CobaemStatusPill(
                                    text = perfil.estado,
                                    containerColor = CobaemWineDark,
                                    contentColor = CobaemOnWine
                                )
                            }
                            if (isGuest) {
                                CobaemStatusPill(
                                    text = "Invitado",
                                    containerColor = CobaemCharcoalDark,
                                    contentColor = CobaemOnWine
                                )
                            }
                        }
                    }
                    if (!isGuest && perfil.matricula.isNotBlank()) {
                        IconButton(
                            onClick = { showEditDialog = true },
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(CobaemWineDark)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Editar nombre y foto de perfil",
                                tint = CobaemOnWine,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CobaemSurface)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ProfileStat("Semestre", perfil.semestre.ifBlank { "—" }, Modifier.weight(1f))
                        ProfileStat("Grupo", perfil.grupoActual.ifBlank { "—" }, Modifier.weight(1.2f))
                        ProfileStat("Inscrito", perfil.inscrito.ifBlank { "—" }, Modifier.weight(0.9f))
                    }
                    HorizontalDivider(color = CobaemDivider, thickness = 1.dp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ProfileStat(
                            "Plantel",
                            perfil.plantel.ifBlank { "—" },
                            Modifier.weight(1f)
                        )
                        ProfileStat(
                            "Capacitación",
                            perfil.capacitacion.ifBlank { "—" },
                            Modifier.weight(1.4f)
                        )
                    }
                }

                HorizontalDivider(color = CobaemDivider, thickness = 1.dp)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CobaemSurfaceSubtle)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (bgSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = CobaemWine
                        )
                    } else {
                        Icon(
                            imageVector = if (isGuest) Icons.Rounded.PersonOutline else Icons.Rounded.OfflinePin,
                            contentDescription = null,
                            tint = CobaemWine,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = bgStatus ?: syncNotice ?: lastSyncLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = CobaemTextSecondary
                    )
                }
            }

            CobaemSectionHeader(title = "Consulta Académica")

            CobaemFeaturedActionCard(
                title = "Calificaciones",
                subtitle = "Parciales, promedios por semestre y recuperaciones.",
                icon = Icons.Rounded.Assessment,
                onClick = { onNavigate("academic/calificaciones") }
            )

            academicTiles.chunked(2).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    row.forEach { tile ->
                        SectionTileCard(
                            title = tile.title,
                            subtitle = tile.subtitle,
                            icon = tile.icon,
                            onClick = { onNavigate(tile.route) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            CobaemSectionHeader(title = "Trámites Escolares")

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                tramiteTiles.forEach { tile ->
                    SectionTileCard(
                        title = tile.title,
                        subtitle = tile.subtitle,
                        icon = tile.icon,
                        onClick = { onNavigate(tile.route) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    if (showEditDialog && !isGuest) {
        EditProfileDialog(
            perfil = perfil,
            officialBitmap = remember(perfil.fotoLocalPath) {
                if (perfil.fotoLocalPath.isNotBlank()) {
                    val f = File(perfil.fotoLocalPath)
                    if (f.exists()) BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap() else null
                } else null
            },
            currentBitmap = avatarBitmap,
            onDismiss = { showEditDialog = false },
            onSave = { newCustomName, pendingUri, restoreOfficial, onDone ->
                scope.launch {
                    val res = repo.saveProfileCustomization(
                        customNombre = newCustomName,
                        pendingPhotoUri = pendingUri,
                        restoreOfficialPhoto = restoreOfficial
                    )
                    if (res.isSuccess) {
                        perfil = res.getOrDefault(repo.loadDashboard())
                        syncNotice = "Perfil actualizado (no se sobrescribe al sincronizar)."
                        onDone(null)
                        showEditDialog = false
                    } else {
                        onDone(res.exceptionOrNull()?.message ?: "No se pudo guardar el perfil.")
                    }
                }
            }
        )
    }
}

@Composable
private fun EditProfileDialog(
    perfil: AlumnoPerfil,
    officialBitmap: ImageBitmap?,
    currentBitmap: ImageBitmap?,
    onDismiss: () -> Unit,
    onSave: (String, Uri?, Boolean, (String?) -> Unit) -> Unit
) {
    val context = LocalContext.current
    var nameInput by remember(perfil.customNombre) { mutableStateOf(perfil.customNombre) }
    var pendingPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var pendingPreview by remember { mutableStateOf<ImageBitmap?>(null) }
    var restoreOfficialPhoto by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(pendingPhotoUri) {
        val uri = pendingPhotoUri
        pendingPreview = if (uri != null) {
            withContext(Dispatchers.IO) {
                decodePreviewBitmap(context, uri)?.asImageBitmap()
            }
        } else {
            null
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            pendingPhotoUri = uri
            restoreOfficialPhoto = false
            errorMsg = null
        }
    }

    val previewBitmap = when {
        pendingPreview != null -> pendingPreview
        restoreOfficialPhoto -> officialBitmap
        else -> currentBitmap
    }
    val hasCustomPhoto = perfil.customFotoPath.isNotBlank() || pendingPhotoUri != null

    Dialog(onDismissRequest = { if (!saving) onDismiss() }) {
        CobaemBandedCard(
            headerTitle = "Editar Perfil",
            shape = RoundedCornerShape(16.dp),
            shadowElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CobaemSurface)
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (previewBitmap != null) {
                    Image(
                        bitmap = previewBitmap,
                        contentDescription = "Vista previa de foto de perfil",
                        modifier = Modifier
                            .size(92.dp)
                            .clip(CircleShape)
                            .border(2.dp, CobaemWine, CircleShape),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .clip(CircleShape)
                            .background(CobaemSurfaceSubtle)
                            .border(2.dp, CobaemWine, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = CobaemWine,
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }

                OutlinedButton(
                    onClick = { photoPicker.launch("image/*") },
                    enabled = !saving,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CobaemWine),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = CobaemSurface,
                        contentColor = CobaemWine
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Elegir foto de galería", fontWeight = FontWeight.SemiBold)
                }

                if (hasCustomPhoto && !restoreOfficialPhoto) {
                    TextButton(
                        onClick = {
                            pendingPhotoUri = null
                            restoreOfficialPhoto = true
                        },
                        enabled = !saving,
                        colors = ButtonDefaults.textButtonColors(contentColor = CobaemTextSecondary)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Restore,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Restaurar foto oficial")
                    }
                }

                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { if (it.length <= 80) nameInput = it },
                    label = { Text("Nombre mostrado") },
                    placeholder = { Text(perfil.nombreCompleto.ifBlank { "Nombre personalizado" }) },
                    singleLine = true,
                    colors = cobaemOutlinedTextFieldColors(),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = if (perfil.nombreCompleto.isNotBlank()) {
                        "Nombre oficial SIADES: ${perfil.nombreCompleto}. Déjalo vacío para usar el oficial; la búsqueda por matrícula no se altera."
                    } else {
                        "Tu nombre y foto se guardan en una tabla local separada y no se sobrescriben al sincronizar."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = CobaemTextMuted,
                    modifier = Modifier.fillMaxWidth()
                )

                if (!errorMsg.isNullOrBlank()) {
                    CobaemNoticeBanner(text = errorMsg!!, isError = true)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !saving,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CobaemBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = CobaemSurface,
                            contentColor = CobaemTextPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Text("Cancelar", fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = {
                            if (saving) return@Button
                            saving = true
                            errorMsg = null
                            onSave(nameInput, pendingPhotoUri, restoreOfficialPhoto) { err ->
                                saving = false
                                errorMsg = err
                            }
                        },
                        enabled = !saving,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CobaemWine,
                            contentColor = CobaemOnWine,
                            disabledContainerColor = CobaemSurfaceSubtle,
                            disabledContentColor = CobaemTextMuted
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        if (saving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = CobaemOnWine
                            )
                        } else {
                            Text("Guardar", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = CobaemTextMuted
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = CobaemTextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
