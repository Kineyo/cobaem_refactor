package com.cobaem.app.feature.academic

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cobaem.app.core.data.CobaemRepository
import com.cobaem.app.core.data.SiadesEndpoints
import com.cobaem.app.core.designsystem.CobaemTopBar
import com.cobaem.app.core.designsystem.SectionTileCard
import kotlinx.coroutines.launch

@Composable
internal fun EmptyStateCard(icon: ImageVector, title: String, subtitle: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun MateriasScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { CobaemRepository.getInstance(context) }
    val materias = remember { repo.loadMaterias() }

    Scaffold(
        topBar = {
            CobaemTopBar(title = "Materias", subtitle = "${materias.size} registradas", onBack = onBack)
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (materias.isEmpty()) {
                item {
                    EmptyStateCard(
                        Icons.Rounded.MenuBook,
                        "Sin materias cacheadas",
                        "Sincroniza desde el panel del estudiante para consultar tu carga actual."
                    )
                }
            } else {
                items(materias, key = { "${it.numero}-${it.materiaId}" }) { m ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = m.numero.toString(),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(m.nombre, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = "Sem ${m.semestre} · Clave ${m.clave.ifBlank { "—" }} · ID ${m.materiaId}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (m.tipo.isNotBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = m.tipo,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PagosScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { CobaemRepository.getInstance(context) }
    val pagos = remember { repo.loadPagos() }

    Scaffold(
        topBar = {
            CobaemTopBar(title = "Pagos", subtitle = "${pagos.size} registros", onBack = onBack)
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (pagos.isEmpty()) {
                item {
                    EmptyStateCard(
                        Icons.Rounded.Payments,
                        "Sin pagos registrados",
                        "No se encontraron referencias de pago en el caché offline."
                    )
                }
            } else {
                items(pagos) { p ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(p.concepto.ifBlank { "Concepto escolar" }, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                Text(
                                    p.total.ifBlank { "—" },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "Vigencia: ${p.fechaVigencia.ifBlank { "—" }} · Periodo: ${p.periodo.ifBlank { "—" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (p.referencia.isNotBlank()) {
                                Text("Referencia: ${p.referencia}", style = MaterialTheme.typography.bodySmall)
                            }
                            if (p.materia.isNotBlank() && p.materia != "-") {
                                Text("Materia: ${p.materia}", style = MaterialTheme.typography.bodySmall)
                            }
                            if (p.detalleLink.isNotBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        val url = if (p.detalleLink.startsWith("http")) p.detalleLink
                                        else SiadesEndpoints.BASE_URL + p.detalleLink
                                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                                    }
                                ) {
                                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(p.detalle.ifBlank { "Ver detalle / recibo" })
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DocentesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { CobaemRepository.getInstance(context) }
    val docentes = remember { repo.loadDocentes() }

    Scaffold(
        topBar = {
            CobaemTopBar(title = "Docentes", subtitle = "${docentes.size} asignados", onBack = onBack)
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (docentes.isEmpty()) {
                item {
                    EmptyStateCard(
                        Icons.Rounded.Groups,
                        "Sin docentes cacheados",
                        "Sincroniza desde tu panel para ver tu plantilla docente actual."
                    )
                }
            } else {
                items(docentes, key = { "${it.numero}-${it.materia}" }) { d ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(d.docente.ifBlank { "Sin asignar" }, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${d.materia} · Sem ${d.semestre.ifBlank { "—" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EvaluacionDocenteScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { CobaemRepository.getInstance(context) }
    val estado = remember { repo.loadSeccionEstado("evaluacion_docente") }

    Scaffold(
        topBar = {
            CobaemTopBar(title = "Evaluación Docente", onBack = onBack)
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.RateReview, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                    Text(estado.titulo.ifBlank { "Evaluación Docente" }, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = estado.mensaje.ifBlank { "Sincroniza tu sesión para consultar el estatus de evaluación docente en SIADES." },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(SiadesEndpoints.BASE_URL + SiadesEndpoints.EVALUACION_DOCENTE))
                                )
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Abrir en SIADES")
                    }
                }
            }
        }
    }
}

@Composable
fun SolicitudesScreen(tipo: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { CobaemRepository.getInstance(context) }
    val scope = rememberCoroutineScope()

    val isConstancia = tipo == "constancia"
    val seccionKey = "solicitud_$tipo"
    var estado by remember { mutableStateOf(repo.loadSeccionEstado(seccionKey)) }
    var sending by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }

    val title = if (isConstancia) "Constancia de Estudios" else "Credencial Escolar"
    val portalUrl = SiadesEndpoints.BASE_URL + if (isConstancia) {
        SiadesEndpoints.SOLICITUD_CONSTANCIA
    } else {
        SiadesEndpoints.SOLICITUD_CREDENCIAL
    }

    Scaffold(
        topBar = {
            CobaemTopBar(title = title, subtitle = "Trámites SIADES", onBack = onBack)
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
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (isConstancia) Icons.Rounded.Description else Icons.Rounded.ContactPage,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(30.dp)
                        )
                        Text(estado.titulo.ifBlank { title }, style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = estado.mensaje.ifBlank {
                            "Consulta el estado o inicia tu nueva solicitud de $tipo directamente conectado con SIADES."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (!feedback.isNullOrBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = feedback!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (sending) return@Button
                            sending = true
                            feedback = null
                            scope.launch {
                                val res = repo.requestSolicitud(tipo)
                                sending = false
                                if (res.isSuccess) {
                                    estado = repo.loadSeccionEstado(seccionKey)
                                    feedback = res.getOrNull()
                                } else {
                                    feedback = res.exceptionOrNull()?.message ?: "No se pudo enviar la solicitud."
                                }
                            }
                        },
                        enabled = !sending,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (sending) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Enviando solicitud...")
                        } else {
                            Icon(Icons.Rounded.AddTask, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Nueva Solicitud")
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(portalUrl))) }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Abrir trámite en SIADES")
                    }

                    if (estado.manualUrl.isNotBlank()) {
                        TextButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(estado.manualUrl)))
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Ver Manual del Alumno (PDF)")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DocenteDashboardScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    fun openUrl(url: String) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    }

    Scaffold(
        topBar = {
            CobaemTopBar(title = "Panel de Docentes", subtitle = "Acceso rápido SIADES", onBack = onBack)
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionTileCard(
                    title = "Portal Web Docentes",
                    subtitle = "Inicio de sesión SIADES",
                    icon = Icons.Rounded.Language,
                    onClick = { openUrl(SiadesEndpoints.PORTAL_DOCENTES_URL) },
                    modifier = Modifier.weight(1f)
                )
                SectionTileCard(
                    title = "Validar Sesión Web",
                    subtitle = "Verificar acceso",
                    icon = Icons.Rounded.VerifiedUser,
                    onClick = { openUrl(SiadesEndpoints.BASE_URL + SiadesEndpoints.LOGIN_VALIDAR) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
