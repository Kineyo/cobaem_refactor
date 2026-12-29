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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.cobaem.app.core.data.CobaemRepository
import com.cobaem.app.core.data.DocenteDto
import com.cobaem.app.core.data.MateriaDto
import com.cobaem.app.core.data.PagoDto
import com.cobaem.app.core.data.SeccionEstadoDto
import com.cobaem.app.core.data.SiadesEndpoints
import com.cobaem.app.core.designsystem.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun normalizeSiadesUrl(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isBlank()) return ""
    if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) return trimmed
    return if (trimmed.startsWith("/")) {
        SiadesEndpoints.BASE_URL + trimmed
    } else {
        SiadesEndpoints.BASE_URL + "/" + trimmed
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MateriasScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { CobaemRepository.getInstance(context) }
    val syncRev by repo.syncRevision.collectAsState()
    var materias by remember { mutableStateOf<List<MateriaDto>>(emptyList()) }

    LaunchedEffect(syncRev) {
        materias = withContext(Dispatchers.IO) { repo.loadMaterias() }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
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
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(
                top = padding.calculateTopPadding() + CobaemSpacing.Sm,
                bottom = padding.calculateBottomPadding() + CobaemSpacing.Md,
                start = CobaemSpacing.Sm,
                end = CobaemSpacing.Sm
            ),
            verticalArrangement = Arrangement.spacedBy(CobaemSpacing.Xs)
        ) {
            if (materias.isEmpty()) {
                item(key = "empty") {
                    CobaemEmptyState(
                        icon = Icons.AutoMirrored.Rounded.MenuBook,
                        title = "Aún no hay materias guardadas",
                        subtitle = "Abre tu panel y toca Sincronizar para descargar tu horario actual."
                    )
                }
            } else {
                item(key = "materias_list") {
                    CobaemCard {
                        materias.forEachIndexed { idx, m ->
                            if (idx > 0) {
                                HorizontalDivider(color = CobaemDivider, thickness = 1.dp)
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(CobaemSpacing.Sm),
                                verticalArrangement = Arrangement.spacedBy(CobaemSpacing.Xs)
                            ) {
                                Text(
                                    text = m.nombre,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = CobaemTextPrimary
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(CobaemSpacing.Xs),
                                    verticalArrangement = Arrangement.spacedBy(CobaemSpacing.Micro)
                                ) {
                                    CobaemStatusPill(
                                        text = "Semestre ${m.semestre}",
                                        containerColor = CobaemGoldSoft,
                                        contentColor = CobaemGold,
                                        borderColor = CobaemGradeYellowBorder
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
                                    style = MaterialTheme.typography.labelSmall.tabular(),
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
    var pagos by remember { mutableStateOf<List<PagoDto>>(emptyList()) }

    LaunchedEffect(syncRev) {
        pagos = withContext(Dispatchers.IO) { repo.loadPagos() }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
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
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(
                top = padding.calculateTopPadding() + CobaemSpacing.Sm,
                bottom = padding.calculateBottomPadding() + CobaemSpacing.Md,
                start = CobaemSpacing.Sm,
                end = CobaemSpacing.Sm
            ),
            verticalArrangement = Arrangement.spacedBy(CobaemSpacing.Sm)
        ) {
            if (pagos.isEmpty()) {
                item(key = "empty") {
                    CobaemEmptyState(
                        icon = Icons.Rounded.Payments,
                        title = "Sin pagos registrados",
                        subtitle = "No se encontraron referencias de pago en el caché offline."
                    )
                }
            } else {
                items(
                    items = pagos.withIndex().toList(),
                    key = { "${it.index}-${it.value.referencia}-${it.value.concepto}" }
                ) { (_, p) ->
                    CobaemBandedCard(
                        headerTitle = p.concepto.ifBlank { "Concepto escolar" },
                        uppercaseHeader = false,
                        headerTrailing = {
                            CobaemStatusPill(
                                text = p.total.ifBlank { "—" },
                                containerColor = CobaemGoldSoft,
                                contentColor = CobaemGold,
                                borderColor = CobaemGradeYellowBorder
                            )
                        }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(CobaemSpacing.Sm),
                            verticalArrangement = Arrangement.spacedBy(CobaemSpacing.Xs)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(CobaemSpacing.Sm)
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
                            val url = normalizeSiadesUrl(p.detalleLink)
                            if (url.isNotBlank()) {
                                Spacer(Modifier.height(CobaemSpacing.Micro))
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                        }
                                    },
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
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(CobaemSpacing.Xs))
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
private fun InfoKeyValue(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = CobaemTextMuted
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.tabular(),
            color = CobaemTextPrimary
        )
    }
}

@Composable
fun DocentesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { CobaemRepository.getInstance(context) }
    val syncRev by repo.syncRevision.collectAsState()
    var docentes by remember { mutableStateOf<List<DocenteDto>>(emptyList()) }

    LaunchedEffect(syncRev) {
        docentes = withContext(Dispatchers.IO) { repo.loadDocentes() }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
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
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(
                top = padding.calculateTopPadding() + CobaemSpacing.Sm,
                bottom = padding.calculateBottomPadding() + CobaemSpacing.Md,
                start = CobaemSpacing.Sm,
                end = CobaemSpacing.Sm
            ),
            verticalArrangement = Arrangement.spacedBy(CobaemSpacing.Xs)
        ) {
            if (docentes.isEmpty()) {
                item(key = "empty") {
                    CobaemEmptyState(
                        icon = Icons.Rounded.Groups,
                        title = "Aún no hay docentes guardados",
                        subtitle = "Toca Sincronizar en tu panel para ver a tus profesores."
                    )
                }
            } else {
                item(key = "docentes_list") {
                    CobaemCard {
                        docentes.forEachIndexed { idx, d ->
                            if (idx > 0) {
                                HorizontalDivider(color = CobaemDivider, thickness = 1.dp)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(CobaemSpacing.Sm),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(CobaemSpacing.Sm)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(CobaemWine),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Person,
                                        contentDescription = null,
                                        tint = CobaemOnWine,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(CobaemSpacing.Micro)
                                ) {
                                    Text(
                                        text = d.docente.ifBlank { "Sin asignar" },
                                        style = MaterialTheme.typography.titleSmall,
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
                                        text = "Semestre ${d.semestre}",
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
}

@Composable
fun EvaluacionDocenteScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { CobaemRepository.getInstance(context) }
    val syncRev by repo.syncRevision.collectAsState()
    var estado by remember {
        mutableStateOf(SeccionEstadoDto(false, "", "", "", "", 0L, emptyList()))
    }

    LaunchedEffect(syncRev) {
        estado = withContext(Dispatchers.IO) { repo.loadSeccionEstado("evaluacion_docente") }
    }

    val pendingCount = remember(estado.items) { estado.items.count { it.pendiente } }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CobaemTopBar(
                title = "Evaluación Docente",
                subtitle = if (estado.items.isNotEmpty()) "$pendingCount pendiente(s) de ${estado.items.size}" else null,
                onBack = onBack
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(
                top = padding.calculateTopPadding() + CobaemSpacing.Sm,
                bottom = padding.calculateBottomPadding() + CobaemSpacing.Md,
                start = CobaemSpacing.Sm,
                end = CobaemSpacing.Sm
            ),
            verticalArrangement = Arrangement.spacedBy(CobaemSpacing.Sm)
        ) {
            item(key = "eval_summary") {
                CobaemBandedCard(
                    headerTitle = estado.titulo.ifBlank { "Evaluación Docente" },
                    headerTrailing = if (estado.items.isNotEmpty()) {
                        {
                            CobaemStatusPill(
                                text = if (pendingCount > 0) "$pendingCount pendientes" else "Completa",
                                containerColor = if (pendingCount > 0) CobaemGradeYellowSoft else CobaemGradePassSoft,
                                contentColor = if (pendingCount > 0) CobaemGradeYellow else CobaemGradePass,
                                borderColor = if (pendingCount > 0) CobaemGradeYellowBorder else CobaemGradePassBorder
                            )
                        }
                    } else null
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(CobaemSpacing.Sm),
                        verticalArrangement = Arrangement.spacedBy(CobaemSpacing.Sm)
                    ) {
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
                            shape = MaterialTheme.shapes.medium,
                            colors = cobaemPrimaryButtonColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(CobaemSpacing.TouchTarget)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(CobaemSpacing.Xs))
                            Text(if (pendingCount > 0) "Evaluar en SIADES" else "Abrir en SIADES")
                        }
                    }
                }
            }

            if (estado.items.isNotEmpty()) {
                item(key = "eval_header") {
                    CobaemSectionHeader(title = "Docentes (${estado.items.size})")
                }
                item(key = "eval_list") {
                    CobaemCard {
                        estado.items.forEachIndexed { idx, item ->
                            if (idx > 0) {
                                HorizontalDivider(color = CobaemDivider, thickness = 1.dp)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(CobaemSpacing.Sm),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(CobaemSpacing.Sm)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(if (item.pendiente) CobaemGradeYellowSoft else CobaemGradePassSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (item.pendiente) Icons.Rounded.RateReview else Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = if (item.pendiente) CobaemGradeYellow else CobaemGradePass,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(CobaemSpacing.Micro)
                                ) {
                                    Text(
                                        text = item.docente.ifBlank { "Docente" },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = CobaemTextPrimary
                                    )
                                    if (item.materia.isNotBlank()) {
                                        Text(
                                            text = item.materia,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CobaemTextSecondary
                                        )
                                    }
                                }
                                CobaemStatusPill(
                                    text = if (item.pendiente) "Pendiente" else "Evaluado",
                                    containerColor = if (item.pendiente) CobaemGradeYellowSoft else CobaemGradePassSoft,
                                    contentColor = if (item.pendiente) CobaemGradeYellow else CobaemGradePass,
                                    borderColor = if (item.pendiente) CobaemGradeYellowBorder else CobaemGradePassBorder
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
fun SolicitudesScreen(tipo: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { CobaemRepository.getInstance(context) }
    val scope = rememberCoroutineScope()

    val isConstancia = tipo == "constancia"
    val seccionKey = "solicitud_$tipo"
    val syncRev by repo.syncRevision.collectAsState()
    var estado by remember(seccionKey) {
        mutableStateOf(SeccionEstadoDto(false, "", "", "", "", 0L, emptyList()))
    }
    LaunchedEffect(seccionKey, syncRev) {
        estado = withContext(Dispatchers.IO) { repo.loadSeccionEstado(seccionKey) }
    }
    var sending by remember(seccionKey) { mutableStateOf(false) }
    var feedback by remember(seccionKey) { mutableStateOf<String?>(null) }
    var feedbackIsError by remember(seccionKey) { mutableStateOf(false) }

    val title = if (isConstancia) "Constancia de Estudios" else "Credencial Escolar"
    val portalUrl = SiadesEndpoints.BASE_URL + if (isConstancia) {
        SiadesEndpoints.SOLICITUD_CONSTANCIA
    } else {
        SiadesEndpoints.SOLICITUD_CREDENCIAL
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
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
                .padding(CobaemSpacing.Sm),
            verticalArrangement = Arrangement.spacedBy(CobaemSpacing.Sm)
        ) {
            CobaemBandedCard(headerTitle = estado.titulo.ifBlank { title }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(CobaemSpacing.Sm),
                    verticalArrangement = Arrangement.spacedBy(CobaemSpacing.Sm)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(CobaemSpacing.Sm)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(MaterialTheme.shapes.medium)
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
                                    estado = withContext(Dispatchers.IO) { repo.loadSeccionEstado(seccionKey) }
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
                        shape = MaterialTheme.shapes.medium,
                        colors = cobaemPrimaryButtonColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(CobaemSpacing.TouchTarget)
                    ) {
                        if (sending) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = CobaemOnWine
                            )
                            Spacer(Modifier.width(CobaemSpacing.Xs))
                            Text("Enviando solicitud...")
                        } else {
                            Icon(Icons.Rounded.AddTask, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(CobaemSpacing.Xs))
                            Text("Nueva Solicitud")
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(portalUrl)))
                            }
                        },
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
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(CobaemSpacing.Xs))
                        Text("Abrir trámite en SIADES")
                    }

                    val manualUrl = normalizeSiadesUrl(estado.manualUrl)
                    if (manualUrl.isNotBlank()) {
                        TextButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(manualUrl)))
                                }
                            },
                            colors = ButtonDefaults.textButtonColors(contentColor = CobaemGold),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = CobaemSpacing.TouchTarget)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(CobaemSpacing.Xs))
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
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CobaemTopBar(title = "Panel de Docentes", subtitle = "Acceso rápido SIADES", onBack = onBack)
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
            CobaemBandedCard(headerTitle = "Acceso Docente") {
                Text(
                    text = "Utiliza los enlaces oficiales para ingresar al portal docente de SIADES o validar tu sesión web.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CobaemTextSecondary,
                    modifier = Modifier.padding(CobaemSpacing.Sm)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CobaemSpacing.Sm)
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
