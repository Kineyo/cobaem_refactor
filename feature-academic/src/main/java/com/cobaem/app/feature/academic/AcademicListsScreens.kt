package com.cobaem.app.feature.academic

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cobaem.app.core.data.CobaemRepository
import com.cobaem.app.core.data.SiadesEndpoints
import com.cobaem.app.core.designsystem.*
import kotlinx.coroutines.launch

@Composable
fun MateriasScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { CobaemRepository.getInstance(context) }
    val syncRev by repo.syncRevision.collectAsState()
    val materias = remember(syncRev) { repo.loadMaterias() }

    Scaffold(
        containerColor = CobaemCanvas,
        topBar = {
            CobaemTopBar(
                title = "Materias",
                subtitle = "${materias.size} registradas",
                onBack = onBack
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(CobaemCanvas)
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (materias.isEmpty()) {
                item {
                    CobaemEmptyState(
                        icon = Icons.Rounded.MenuBook,
                        title = "Sin materias cacheadas",
                        subtitle = "Sincroniza desde el panel del estudiante para consultar tu carga actual."
                    )
                }
            } else {
                items(materias, key = { "${it.numero}-${it.materiaId}" }) { m ->
                    CobaemCard(
                        shape = RoundedCornerShape(12.dp),
                        shadowElevation = 2.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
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
                                Text(
                                    text = m.numero.toString(),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = CobaemOnWine
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = m.nombre,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = CobaemTextPrimary
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CobaemStatusPill(
                                        text = "Sem ${m.semestre}",
                                        containerColor = CobaemSurfaceSubtle,
                                        contentColor = CobaemWine
                                    )
                                    if (m.clave.isNotBlank()) {
                                        CobaemStatusPill(
                                            text = "Clave ${m.clave}",
                                            containerColor = CobaemSurfaceSubtle,
                                            contentColor = CobaemTextSecondary
                                        )
                                    }
                                    if (m.tipo.isNotBlank()) {
                                        CobaemStatusPill(
                                            text = m.tipo,
                                            containerColor = CobaemSurfaceSubtle,
                                            contentColor = CobaemTextSecondary
                                        )
                                    }
                                }
                                Text(
                                    text = "ID de materia: ${m.materiaId}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CobaemTextMuted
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
fun PagosScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { CobaemRepository.getInstance(context) }
    val syncRev by repo.syncRevision.collectAsState()
    val pagos = remember(syncRev) { repo.loadPagos() }

    Scaffold(
        containerColor = CobaemCanvas,
        topBar = {
            CobaemTopBar(
                title = "Pagos",
                subtitle = "${pagos.size} registros",
                onBack = onBack
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(CobaemCanvas)
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (pagos.isEmpty()) {
                item {
                    CobaemEmptyState(
                        icon = Icons.Rounded.Payments,
                        title = "Sin pagos registrados",
                        subtitle = "No se encontraron referencias de pago en el caché offline."
                    )
                }
            } else {
                items(pagos) { p ->
                    CobaemBandedCard(
                        headerTitle = p.concepto.ifBlank { "Concepto escolar" },
                        shape = RoundedCornerShape(14.dp),
                        shadowElevation = 2.dp,
                        uppercaseHeader = false,
                        headerTrailing = {
                            CobaemStatusPill(
                                text = p.total.ifBlank { "—" },
                                containerColor = CobaemSurface,
                                contentColor = CobaemWine
                            )
                        }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(CobaemSurface)
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                InfoKeyValue("Vigencia", p.fechaVigencia.ifBlank { "—" }, Modifier.weight(1f))
                                InfoKeyValue("Periodo", p.periodo.ifBlank { "—" }, Modifier.weight(1f))
                            }
                            if (p.referencia.isNotBlank()) {
                                HorizontalDivider(color = CobaemDivider, thickness = 1.dp)
                                InfoKeyValue("Referencia bancaria", p.referencia)
                            }
                            if (p.materia.isNotBlank() && p.materia != "-") {
                                HorizontalDivider(color = CobaemDivider, thickness = 1.dp)
                                InfoKeyValue("Materia", p.materia)
                            }
                            if (p.detalleLink.isNotBlank()) {
                                Spacer(Modifier.height(2.dp))
                                OutlinedButton(
                                    onClick = {
                                        val url = if (p.detalleLink.startsWith("http")) p.detalleLink
                                        else SiadesEndpoints.BASE_URL + p.detalleLink
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, CobaemWine),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = CobaemSurface,
                                        contentColor = CobaemWine
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(p.detalle.ifBlank { "Ver detalle / recibo" }, fontWeight = FontWeight.SemiBold)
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
private fun InfoKeyValue(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = CobaemTextMuted
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = CobaemTextPrimary
        )
    }
}

@Composable
fun DocentesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { CobaemRepository.getInstance(context) }
    val syncRev by repo.syncRevision.collectAsState()
    val docentes = remember(syncRev) { repo.loadDocentes() }

    Scaffold(
        containerColor = CobaemCanvas,
        topBar = {
            CobaemTopBar(
                title = "Docentes",
                subtitle = "${docentes.size} asignados",
                onBack = onBack
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(CobaemCanvas)
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (docentes.isEmpty()) {
                item {
                    CobaemEmptyState(
                        icon = Icons.Rounded.Groups,
                        title = "Sin docentes cacheados",
                        subtitle = "Sincroniza desde tu panel para ver tu plantilla docente actual."
                    )
                }
            } else {
                items(docentes, key = { "${it.numero}-${it.materia}" }) { d ->
                    CobaemCard(
                        shape = RoundedCornerShape(12.dp),
                        shadowElevation = 2.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(CobaemWine),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = CobaemOnWine,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = d.docente.ifBlank { "Sin asignar" },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = CobaemTextPrimary
                                )
                                Text(
                                    text = d.materia,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CobaemTextSecondary
                                )
                            }
                            if (d.semestre.isNotBlank()) {
                                CobaemStatusPill(
                                    text = "Sem ${d.semestre}",
                                    containerColor = CobaemSurfaceSubtle,
                                    contentColor = CobaemTextSecondary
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
    val syncRev by repo.syncRevision.collectAsState()
    val estado = remember(syncRev) { repo.loadSeccionEstado("evaluacion_docente") }

    Scaffold(
        containerColor = CobaemCanvas,
        topBar = {
            CobaemTopBar(title = "Evaluación Docente", onBack = onBack)
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(CobaemCanvas)
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CobaemBandedCard(
                headerTitle = estado.titulo.ifBlank { "Evaluación Docente" },
                shape = RoundedCornerShape(14.dp),
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CobaemSurface)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(CobaemWine),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RateReview,
                                contentDescription = null,
                                tint = CobaemOnWine,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Text(
                            text = "Estado de encuestas SIADES",
                            style = MaterialTheme.typography.titleMedium,
                            color = CobaemTextPrimary
                        )
                    }
                    Text(
                        text = estado.mensaje.ifBlank {
                            "Sincroniza tu sesión para consultar el estatus de evaluación docente en SIADES."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = CobaemTextSecondary
                    )
                    Button(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse(SiadesEndpoints.BASE_URL + SiadesEndpoints.EVALUACION_DOCENTE)
                                    )
                                )
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CobaemWine,
                            contentColor = CobaemOnWine
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Abrir en SIADES", fontWeight = FontWeight.SemiBold)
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
    val syncRev by repo.syncRevision.collectAsState()
    var estado by remember { mutableStateOf(repo.loadSeccionEstado(seccionKey)) }
    LaunchedEffect(syncRev) {
        estado = repo.loadSeccionEstado(seccionKey)
    }
    var sending by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var feedbackIsError by remember { mutableStateOf(false) }

    val title = if (isConstancia) "Constancia de Estudios" else "Credencial Escolar"
    val portalUrl = SiadesEndpoints.BASE_URL + if (isConstancia) {
        SiadesEndpoints.SOLICITUD_CONSTANCIA
    } else {
        SiadesEndpoints.SOLICITUD_CREDENCIAL
    }

    Scaffold(
        containerColor = CobaemCanvas,
        topBar = {
            CobaemTopBar(title = title, subtitle = "Trámites SIADES", onBack = onBack)
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(CobaemCanvas)
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CobaemBandedCard(
                headerTitle = estado.titulo.ifBlank { title },
                shape = RoundedCornerShape(14.dp),
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CobaemSurface)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(CobaemWine),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isConstancia) Icons.Rounded.Description else Icons.Rounded.ContactPage,
                                contentDescription = null,
                                tint = CobaemOnWine,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Text(
                            text = if (isConstancia) "Trámite de constancia" else "Trámite de credencial",
                            style = MaterialTheme.typography.titleMedium,
                            color = CobaemTextPrimary
                        )
                    }
                    Text(
                        text = estado.mensaje.ifBlank {
                            "Consulta el estado o inicia tu nueva solicitud de $tipo directamente conectado con SIADES."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = CobaemTextSecondary
                    )

                    if (!feedback.isNullOrBlank()) {
                        CobaemNoticeBanner(
                            text = feedback!!,
                            isError = feedbackIsError,
                            isSuccess = !feedbackIsError
                        )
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
                                    feedbackIsError = false
                                    feedback = res.getOrNull()
                                } else {
                                    feedbackIsError = true
                                    feedback = res.exceptionOrNull()?.message
                                        ?: "No se pudo enviar la solicitud."
                                }
                            }
                        },
                        enabled = !sending,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CobaemWine,
                            contentColor = CobaemOnWine,
                            disabledContainerColor = CobaemSurfaceSubtle,
                            disabledContentColor = CobaemTextMuted
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        if (sending) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = CobaemOnWine
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Enviando solicitud...")
                        } else {
                            Icon(Icons.Rounded.AddTask, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Nueva Solicitud", fontWeight = FontWeight.SemiBold)
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(portalUrl)))
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CobaemWine),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = CobaemSurface,
                            contentColor = CobaemWine
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Abrir trámite en SIADES", fontWeight = FontWeight.SemiBold)
                    }

                    if (estado.manualUrl.isNotBlank()) {
                        TextButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(estado.manualUrl))
                                    )
                                }
                            },
                            colors = ButtonDefaults.textButtonColors(contentColor = CobaemWine),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Ver Manual del Alumno (PDF)", fontWeight = FontWeight.SemiBold)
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
        containerColor = CobaemCanvas,
        topBar = {
            CobaemTopBar(title = "Panel de Docentes", subtitle = "Acceso rápido SIADES", onBack = onBack)
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(CobaemCanvas)
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CobaemBandedCard(
                headerTitle = "Acceso Docente",
                shape = RoundedCornerShape(14.dp),
                shadowElevation = 2.dp
            ) {
                Text(
                    text = "Utiliza los enlaces oficiales para ingresar al portal docente de SIADES o validar tu sesión web.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CobaemTextSecondary,
                    modifier = Modifier.padding(16.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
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
