package com.cobaem.app.feature.academic

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.MenuBook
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

private fun decodeFileBitmap(path: String): ImageBitmap? {
    if (path.isBlank()) return null
    val f = File(path)
    if (!f.exists()) return null
    return BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap()
}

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

    var perfil by remember {
        mutableStateOf(
            AlumnoPerfil(
                matricula = "", nombreCompleto = "", estado = "", inscrito = "",
                capacitacion = "", semestre = "", grupoActual = "", plantel = "",
                fotoLocalPath = "", updatedAt = 0L, valid = false
            )
        )
    }
    var lastSync by remember { mutableLongStateOf(0L) }
    var avatarBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var officialBitmap by remember { mutableStateOf<ImageBitmap?>(null) }

    var syncing by remember { mutableStateOf(false) }
    var syncNotice by remember { mutableStateOf<String?>(null) }
    var syncNoticeIsError by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showAccountDialog by remember { mutableStateOf(false) }

    fun handleBackToHome() {
        if (isGuest) {
            scope.launch {
                repo.exitGuestSession()
                onBack()
            }
        } else {
            onBack()
        }
    }

    // Si es Modo Invitado, destruir automáticamente la sesión temporal al volver a Home
    BackHandler(enabled = isGuest) {
        handleBackToHome()
    }

    LaunchedEffect(syncRev) {
        val loaded = withContext(Dispatchers.IO) {
            val p = repo.loadDashboard()
            val epoch = repo.lastGlobalSyncEpoch()
            val effBmp = decodeFileBitmap(p.fotoEfectivaPath)
            val offBmp = decodeFileBitmap(p.fotoLocalPath)
            Triple(p, epoch, Pair(effBmp, offBmp))
        }
        perfil = loaded.first
        lastSync = loaded.second
        avatarBitmap = loaded.third.first
        officialBitmap = loaded.third.second
    }

    LaunchedEffect(Unit) {
        if (!isGuest) {
            val canAutoSync = withContext(Dispatchers.IO) {
                repo.hasSavedSession() && !repo.isBackgroundSyncing.value
            }
            if (canAutoSync) {
                val res = repo.syncAll(force = false)
                if (res.isFailure) {
                    syncNoticeIsError = true
                    syncNotice = res.exceptionOrNull()?.message
                        ?: "Sin conexión (mostrando datos offline)."
                } else {
                    syncNoticeIsError = false
                }
            }
        }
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
        StudentMenuTile("Materias", "Carga académica actual", Icons.AutoMirrored.Rounded.MenuBook, "academic/materias"),
        StudentMenuTile("Docentes", "Profesores asignados", Icons.Rounded.Groups, "academic/docentes"),
        StudentMenuTile("Evaluación docente", "Estatus de encuestas", Icons.Rounded.RateReview, "academic/evaluacion"),
        StudentMenuTile("Pagos", "Referencias y vigencias", Icons.Rounded.Payments, "academic/pagos")
    )

    val tramiteTiles = listOf(
        StudentMenuTile("Constancias", "Solicitar constancia", Icons.Rounded.Description, "academic/solicitud/constancia"),
        StudentMenuTile("Credencial", "Solicitar credencial", Icons.Rounded.ContactPage, "academic/solicitud/credencial")
    )

    val topBarSubtitle = if (isGuest) {
        if (perfil.matricula.isNotBlank()) "Modo invitado (${perfil.matricula})" else "Modo invitado"
    } else {
        perfil.matricula.ifBlank { "Modo offline" }
    }

    fun exitGuestToAccess() {
        scope.launch {
            repo.exitGuestSession()
            onLoggedOut()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CobaemTopBar(
                title = "Panel de Estudiante",
                subtitle = topBarSubtitle,
                onBack = ::handleBackToHome,
                actions = {
                    IconButton(
                        onClick = {
                            if (syncing || bgSyncing) return@IconButton
                            syncing = true
                            syncNotice = null
                            syncNoticeIsError = false
                            scope.launch {
                                val res = repo.syncAll(force = true)
                                syncing = false
                                if (res.isSuccess) {
                                    syncNoticeIsError = false
                                    syncNotice = "Datos sincronizados correctamente."
                                } else {
                                    syncNoticeIsError = true
                                    syncNotice = res.exceptionOrNull()?.message
                                        ?: "Sin conexión (mostrando datos offline)."
                                }
                            }
                        },
                        modifier = Modifier.size(CobaemSpacing.TouchTarget)
                    ) {
                        if (syncing || bgSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = CobaemGold
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Sync,
                                contentDescription = "Sincronizar",
                                tint = CobaemTextPrimary
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            if (isGuest) exitGuestToAccess() else showAccountDialog = true
                        },
                        modifier = Modifier.size(CobaemSpacing.TouchTarget)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = if (isGuest) "Salir de Modo Invitado" else "Opciones de cuenta",
                            tint = CobaemTextPrimary
                        )
                    }
                }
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
            if (isGuest) {
                CobaemCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(CobaemSpacing.Sm),
                        verticalArrangement = Arrangement.spacedBy(CobaemSpacing.Xs)
                    ) {
                        CobaemNoticeBanner(
                            text = "Estás en modo invitado. Al salir se borrarán los datos de esta consulta.",
                            isWarning = true
                        )
                        OutlinedButton(
                            onClick = ::exitGuestToAccess,
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, CobaemGold),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = CobaemSurface,
                                contentColor = CobaemGold
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(CobaemSpacing.TouchTarget)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(CobaemSpacing.Xs))
                            Text("Salir de Modo Invitado")
                        }
                    }
                }
            }

            // Ficha protagonista del estudiante (Nivel 2)
            CobaemElevatedCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CobaemWine)
                        .padding(CobaemSpacing.Sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(CobaemSpacing.Sm)
                ) {
                    val bmp = avatarBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = "Foto del estudiante",
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .border(2.dp, CobaemGold, CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(CobaemWineDark)
                                .border(2.dp, CobaemGold, CircleShape),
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
                        verticalArrangement = Arrangement.spacedBy(CobaemSpacing.Micro)
                    ) {
                        Text(
                            text = perfil.nombreMostrado.ifBlank { "Estudiante COBAEM" },
                            style = MaterialTheme.typography.titleMedium,
                            color = CobaemOnWine,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Matrícula: ${perfil.matricula.ifBlank { "—" }}",
                            style = MaterialTheme.typography.bodySmall.tabular(),
                            color = CobaemOnWineMuted
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(CobaemSpacing.Xs),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (perfil.estado.isNotBlank()) {
                                CobaemStatusPill(
                                    text = perfil.estado,
                                    containerColor = CobaemWineDark,
                                    contentColor = CobaemOnWine,
                                    borderColor = CobaemBorderStrong
                                )
                            }
                            if (isGuest) {
                                CobaemStatusPill(
                                    text = "Invitado",
                                    containerColor = CobaemCharcoalDark,
                                    contentColor = CobaemGold,
                                    borderColor = CobaemGradeYellowBorder
                                )
                            }
                        }
                    }
                    if (!isGuest && perfil.matricula.isNotBlank()) {
                        IconButton(
                            onClick = { showEditDialog = true },
                            modifier = Modifier
                                .size(CobaemSpacing.TouchTarget)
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
                        .padding(CobaemSpacing.Sm),
                    verticalArrangement = Arrangement.spacedBy(CobaemSpacing.Sm)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(CobaemSpacing.Sm)
                    ) {
                        ProfileStat("Semestre", perfil.semestre.ifBlank { "—" }, Modifier.weight(1f))
                        ProfileStat("Grupo", perfil.grupoActual.ifBlank { "—" }, Modifier.weight(1.2f))
                        ProfileStat("Inscrito", perfil.inscrito.ifBlank { "—" }, Modifier.weight(0.9f))
                    }
                    HorizontalDivider(color = CobaemDivider, thickness = 1.dp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(CobaemSpacing.Sm)
                    ) {
                        ProfileStat("Plantel", perfil.plantel.ifBlank { "—" }, Modifier.weight(1f))
                        ProfileStat("Capacitación", perfil.capacitacion.ifBlank { "—" }, Modifier.weight(1.4f))
                    }
                }

                HorizontalDivider(color = CobaemDivider, thickness = 1.dp)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CobaemSurfaceSubtle)
                        .padding(horizontal = CobaemSpacing.Sm, vertical = CobaemSpacing.Xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(CobaemSpacing.Xs)
                ) {
                    if (bgSyncing || syncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = CobaemGold
                        )
                    } else {
                        Icon(
                            imageVector = when {
                                syncNoticeIsError -> Icons.Rounded.WifiOff
                                isGuest -> Icons.Rounded.PersonOutline
                                else -> Icons.Rounded.OfflinePin
                            },
                            contentDescription = null,
                            tint = if (syncNoticeIsError) CobaemGradeYellow else CobaemGold,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = bgStatus ?: syncNotice ?: lastSyncLabel,
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = if (syncNoticeIsError) CobaemGradeYellow else CobaemTextSecondary
                    )
                }
            }

            Spacer(Modifier.height(CobaemSpacing.Xs))
            CobaemSectionHeader(title = "Consulta académica")

            CobaemFeaturedActionCard(
                title = "Calificaciones",
                subtitle = "Parciales, promedios por semestre y recuperaciones.",
                icon = Icons.Rounded.Assessment,
                onClick = { onNavigate("academic/calificaciones") }
            )

            CobaemCard {
                academicTiles.forEachIndexed { idx, tile ->
                    if (idx > 0) {
                        HorizontalDivider(color = CobaemDivider, thickness = 1.dp)
                    }
                    CobaemDirectoryRow(
                        title = tile.title,
                        subtitle = tile.subtitle,
                        icon = tile.icon,
                        onClick = { onNavigate(tile.route) }
                    )
                }
            }

            Spacer(Modifier.height(CobaemSpacing.Xs))
            CobaemSectionHeader(title = "Trámites escolares")

            CobaemCard {
                tramiteTiles.forEachIndexed { idx, tile ->
                    if (idx > 0) {
                        HorizontalDivider(color = CobaemDivider, thickness = 1.dp)
                    }
                    CobaemDirectoryRow(
                        title = tile.title,
                        subtitle = tile.subtitle,
                        icon = tile.icon,
                        onClick = { onNavigate(tile.route) }
                    )
                }
            }
        }
    }

    if (showAccountDialog && !isGuest) {
        Dialog(onDismissRequest = { showAccountDialog = false }) {
            CobaemDialogSurface {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(CobaemSpacing.Md),
                    verticalArrangement = Arrangement.spacedBy(CobaemSpacing.Sm)
                ) {
                    Text(
                        text = "Opciones de cuenta",
                        style = MaterialTheme.typography.titleLarge,
                        color = CobaemTextPrimary
                    )
                    Text(
                        text = "Puedes cambiar a Modo Invitado conservando tu cuenta titular offline, o borrar tus credenciales y caché local.",
                        style = MaterialTheme.typography.bodySmall,
                        color = CobaemTextSecondary
                    )
                    Button(
                        onClick = {
                            showAccountDialog = false
                            onLoggedOut()
                        },
                        shape = MaterialTheme.shapes.medium,
                        colors = cobaemPrimaryButtonColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(CobaemSpacing.TouchTarget)
                    ) {
                        Icon(Icons.Rounded.SwitchAccount, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(CobaemSpacing.Xs))
                        Text("Cambiar / Modo Invitado")
                    }
                    OutlinedButton(
                        onClick = {
                            showAccountDialog = false
                            scope.launch {
                                repo.forgetOwnerAccount()
                                onLoggedOut()
                            }
                        },
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, CobaemGradeFailBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = CobaemGradeFailSoft,
                            contentColor = CobaemGradeFail
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(CobaemSpacing.TouchTarget)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(CobaemSpacing.Xs))
                        Text("Olvidar mi cuenta")
                    }
                    TextButton(
                        onClick = { showAccountDialog = false },
                        colors = ButtonDefaults.textButtonColors(contentColor = CobaemTextSecondary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = CobaemSpacing.TouchTarget)
                    ) {
                        Text("Cancelar")
                    }
                }
            }
        }
    }

    if (showEditDialog && !isGuest) {
        EditProfileDialog(
            perfil = perfil,
            officialBitmap = officialBitmap,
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
                        syncNoticeIsError = false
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
        CobaemDialogSurface {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(CobaemSpacing.Md),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(CobaemSpacing.Sm)
            ) {
                Text(
                    text = "Editar Perfil",
                    style = MaterialTheme.typography.titleLarge,
                    color = CobaemTextPrimary,
                    modifier = Modifier.fillMaxWidth()
                )

                if (previewBitmap != null) {
                    Image(
                        bitmap = previewBitmap,
                        contentDescription = "Vista previa de foto de perfil",
                        modifier = Modifier
                            .size(96.dp)
                            .clip(CircleShape)
                            .border(2.dp, CobaemGold, CircleShape),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .clip(CircleShape)
                            .background(CobaemSurface)
                            .border(2.dp, CobaemGold, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = CobaemGold,
                            modifier = Modifier.size(48.dp)
                        )
                    }
                }

                OutlinedButton(
                    onClick = { photoPicker.launch("image/*") },
                    enabled = !saving,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, CobaemGold),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = CobaemSurface,
                        contentColor = CobaemGold
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(CobaemSpacing.TouchTarget)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(CobaemSpacing.Xs))
                    Text("Elegir foto de galería")
                }

                if (hasCustomPhoto && !restoreOfficialPhoto) {
                    TextButton(
                        onClick = {
                            pendingPhotoUri = null
                            restoreOfficialPhoto = true
                        },
                        enabled = !saving,
                        colors = ButtonDefaults.textButtonColors(contentColor = CobaemTextSecondary),
                        modifier = Modifier.heightIn(min = CobaemSpacing.TouchTarget)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Restore,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(CobaemSpacing.Xs))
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
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = if (perfil.nombreCompleto.isNotBlank()) {
                        "Nombre oficial SIADES: ${perfil.nombreCompleto}. Déjalo vacío para usar el oficial; la búsqueda por matrícula no se altera."
                    } else {
                        "Tu nombre y foto se guardan aparte y no se sobrescriben al sincronizar."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = CobaemTextMuted,
                    modifier = Modifier.fillMaxWidth()
                )

                if (!errorMsg.isNullOrBlank()) {
                    CobaemNoticeBanner(text = errorMsg!!, isError = true)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(CobaemSpacing.Xs)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !saving,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, CobaemBorderStrong),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = CobaemSurface,
                            contentColor = CobaemTextPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(CobaemSpacing.TouchTarget)
                    ) {
                        Text("Cancelar")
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
                        shape = MaterialTheme.shapes.medium,
                        colors = cobaemPrimaryButtonColors(),
                        modifier = Modifier
                            .weight(1f)
                            .height(CobaemSpacing.TouchTarget)
                    ) {
                        if (saving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = CobaemOnWine
                            )
                        } else {
                            Text("Guardar")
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
            color = CobaemTextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
