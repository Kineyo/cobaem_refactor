package com.cobaem.app.feature.academic

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cobaem.app.core.data.CobaemRepository
import com.cobaem.app.core.designsystem.CobaemTopBar
import com.cobaem.app.core.designsystem.SectionTileCard
import kotlinx.coroutines.launch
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

@Composable
fun EstudianteDashboardScreen(
    onNavigate: (String) -> Unit,
    onLoggedOut: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val repo = remember { CobaemRepository.getInstance(context) }
    val scope = rememberCoroutineScope()

    var perfil by remember { mutableStateOf(repo.loadDashboard()) }
    var lastSync by remember { mutableLongStateOf(repo.lastGlobalSyncEpoch()) }
    var syncing by remember { mutableStateOf(false) }
    var syncNotice by remember { mutableStateOf<String?>(null) }

    // Sincronización silenciosa solo si expiraron las 24h
    LaunchedEffect(Unit) {
        if (repo.hasSavedSession()) {
            val res = repo.syncAll(force = false)
            if (res.isSuccess && (res.getOrNull() ?: 0) > 0) {
                perfil = repo.loadDashboard()
                lastSync = repo.lastGlobalSyncEpoch()
            }
        }
    }

    val avatarBitmap = remember(perfil.fotoLocalPath) {
        if (perfil.fotoLocalPath.isNotBlank()) {
            val f = File(perfil.fotoLocalPath)
            if (f.exists()) BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap() else null
        } else null
    }

    val lastSyncLabel = remember(lastSync) {
        if (lastSync <= 0L) "Sin sincronizar"
        else {
            val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
            "Actualizado: ${sdf.format(Date(lastSync * 1000L))}"
        }
    }

    // Módulos aprobados: SIN Prefectura, SIN QR escolar, SIN Historial HTTP 500
    val tiles = listOf(
        StudentMenuTile("Calificaciones", "Parciales y Trabajo F.", Icons.Rounded.Assessment, "academic/calificaciones"),
        StudentMenuTile("Materias", "Carga académica actual", Icons.Rounded.MenuBook, "academic/materias"),
        StudentMenuTile("Pagos", "Referencias y vigencias", Icons.Rounded.Payments, "academic/pagos"),
        StudentMenuTile("Docentes", "Profesores asignados", Icons.Rounded.Groups, "academic/docentes"),
        StudentMenuTile("Evaluación Docente", "Estatus de encuestas", Icons.Rounded.RateReview, "academic/evaluacion"),
        StudentMenuTile("Constancias", "Solicitar constancia", Icons.Rounded.Description, "academic/solicitud/constancia"),
        StudentMenuTile("Credencial", "Solicitar credencial", Icons.Rounded.ContactPage, "academic/solicitud/credencial")
    )

    Scaffold(
        topBar = {
            CobaemTopBar(
                title = "Panel de Estudiante",
                subtitle = perfil.matricula.ifBlank { "Modo offline" },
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
                                    syncNotice = res.exceptionOrNull()?.message ?: "Sin conexión (mostrando datos offline)."
                                }
                            }
                        }
                    ) {
                        if (syncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(Icons.Rounded.Sync, contentDescription = "Sincronizar")
                        }
                    }
                    IconButton(
                        onClick = {
                            scope.launch {
                                repo.logout()
                                onLoggedOut()
                            }
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Cerrar sesión")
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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Tarjeta de perfil escolar (sin QR)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (avatarBitmap != null) {
                            Image(
                                bitmap = avatarBitmap,
                                contentDescription = "Foto del estudiante",
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = perfil.nombreCompleto.ifBlank { "Estudiante COBAEM" },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Matrícula: ${perfil.matricula.ifBlank { "—" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (perfil.plantel.isNotBlank()) {
                                Text(
                                    text = "Plantel: ${perfil.plantel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ProfileStat("Semestre", perfil.semestre.ifBlank { "—" }, Modifier.weight(1f))
                        ProfileStat("Grupo", perfil.grupoActual.ifBlank { "—" }, Modifier.weight(1.4f))
                        ProfileStat("Estado", perfil.estado.ifBlank { "—" }, Modifier.weight(0.8f))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ProfileStat("Inscrito", perfil.inscrito.ifBlank { "—" }, Modifier.weight(1f))
                        ProfileStat("Capacitación", perfil.capacitacion.ifBlank { "—" }, Modifier.weight(2.2f))
                    }
                }
            }

            // Barra de estado de sincronización diaria
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OfflinePin,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = syncNotice ?: lastSyncLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Cuadrícula de secciones
            tiles.chunked(2).forEach { row ->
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
                    if (row.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
