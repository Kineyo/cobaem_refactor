package com.cobaem.app.feature.academic

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cobaem.app.core.data.CalificacionDto
import com.cobaem.app.core.data.CalificacionesPayload
import com.cobaem.app.core.data.CobaemRepository
import com.cobaem.app.core.data.GradesSummaryDto
import com.cobaem.app.core.designsystem.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

private fun fmtOneDecimal(v: Double?): String {
    if (v == null) return "-"
    return String.format(Locale.US, "%.1f", v)
}

private fun fmtSubjectScore(v: Double?): String {
    if (v == null) return "-"
    val s = String.format(Locale.US, "%.1f", v)
    return if (s.endsWith(".0")) s.dropLast(2) else s
}

/**
 * Mantiene la suma actual (P1 + P2) / 2 + Trabajo Final (ya acotado a 10.0 en C++17).
 * Respalda con finalOficial si no hay parciales capturados.
 */
private fun effectiveGradeValue(item: CalificacionDto): Double? = when {
    item.finalCalculado != null -> item.finalCalculado
    item.promedioParcial != null -> item.promedioParcial
    else -> item.finalOficial.trim().toDoubleOrNull()
}

private enum class GradeSection {
    APROBADA,
    FINAL,
    EXTRAORDINARIO,
    SIN_CALIFICACION
}

private fun classifyGrade(item: CalificacionDto): GradeSection {
    val score = effectiveGradeValue(item) ?: return GradeSection.SIN_CALIFICACION
    return when {
        score >= 8.0 -> GradeSection.APROBADA
        score >= 6.0 -> GradeSection.FINAL
        else -> GradeSection.EXTRAORDINARIO
    }
}

private fun scoreColor(score: Double?): Color = when {
    score == null -> CobaemTextMuted
    score >= 8.0 -> CobaemGradePass
    score >= 6.0 -> CobaemGradeYellow
    else -> CobaemGradeFail
}

private val EmptyPayload = CalificacionesPayload(
    summary = GradesSummaryDto(0, 0, 0, 0, 0, 0, 0.0, emptyList()),
    items = emptyList()
)

@Composable
fun CalificacionesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { CobaemRepository.getInstance(context) }
    val syncRev by repo.syncRevision.collectAsState()

    var allPayload by remember { mutableStateOf(EmptyPayload) }
    var selectedSem by remember { mutableIntStateOf(0) }
    var payload by remember { mutableStateOf(EmptyPayload) }
    var initialized by remember { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(syncRev) {
        val full = withContext(Dispatchers.IO) { repo.loadCalificaciones(semestreFilter = 0) }
        allPayload = full
        val sems = full.summary.porSemestre.map { it.semestre }
            .ifEmpty { full.items.map { it.semestre } }
            .filter { it > 0 }
            .distinct()
            .sortedDescending()
        if (!initialized && sems.isNotEmpty()) {
            selectedSem = sems.first()
            initialized = true
        }
    }

    val semestresDesc = remember(allPayload) {
        val fromSummary = allPayload.summary.porSemestre.map { it.semestre }
        val source = if (fromSummary.isNotEmpty()) fromSummary else allPayload.items.map { it.semestre }
        source.filter { it > 0 }.distinct().sortedDescending()
    }

    LaunchedEffect(selectedSem, allPayload) {
        payload = if (selectedSem == 0) {
            allPayload
        } else {
            withContext(Dispatchers.IO) { repo.loadCalificaciones(semestreFilter = selectedSem) }
        }
    }

    val aprobadas = remember(payload.items) {
        payload.items.filter { classifyGrade(it) == GradeSection.APROBADA }
    }
    val finales = remember(payload.items) {
        payload.items.filter { classifyGrade(it) == GradeSection.FINAL }
    }
    val extraordinarios = remember(payload.items) {
        payload.items.filter { classifyGrade(it) == GradeSection.EXTRAORDINARIO }
    }
    val sinCalificacion = remember(payload.items) {
        payload.items.filter { classifyGrade(it) == GradeSection.SIN_CALIFICACION }
    }

    val p1Avg = remember(payload.items) {
        val vals = payload.items.mapNotNull { it.p1 }
        if (vals.isEmpty()) null else vals.average()
    }
    val p2Avg = remember(payload.items) {
        val vals = payload.items.mapNotNull { it.p2 }
        if (vals.isEmpty()) null else vals.average()
    }
    val mainAvg = remember(payload.items) {
        val vals = payload.items.mapNotNull { effectiveGradeValue(it) }
        if (vals.isEmpty()) null else vals.average()
    }

    val avgText = fmtOneDecimal(mainAvg)
    val summaryTitle = if (selectedSem > 0) "Promedio semestre $selectedSem" else "Promedio general"

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CobaemTopBar(
                title = "Calificaciones",
                subtitle = if (selectedSem > 0) "Semestre $selectedSem" else "Todos los semestres",
                onBack = onBack,
                actions = {
                    Box {
                        IconButton(
                            onClick = { if (semestresDesc.isNotEmpty()) menuExpanded = true },
                            modifier = Modifier.size(CobaemSpacing.TouchTarget)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Menu,
                                contentDescription = "Seleccionar semestre",
                                tint = CobaemWine
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            shape = MaterialTheme.shapes.medium,
                            containerColor = CobaemSurfaceOverlay,
                            border = BorderStroke(1.dp, CobaemBorderStrong),
                            modifier = Modifier.width(192.dp)
                        ) {
                            semestresDesc.forEach { sem ->
                                val isSelected = selectedSem == sem
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "Semestre $sem",
                                            style = MaterialTheme.typography.bodyMedium.tabular(),
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) CobaemWine else CobaemTextPrimary
                                        )
                                    },
                                    onClick = {
                                        selectedSem = sem
                                        menuExpanded = false
                                    },
                                    modifier = Modifier.background(
                                        if (isSelected) CobaemSurfaceSubtle else CobaemSurfaceOverlay
                                    )
                                )
                            }
                            if (semestresDesc.isNotEmpty()) {
                                HorizontalDivider(color = CobaemDivider, thickness = 1.dp)
                                val allSelected = selectedSem == 0
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "Todos los semestres",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (allSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (allSelected) CobaemWine else CobaemTextPrimary
                                        )
                                    },
                                    onClick = {
                                        selectedSem = 0
                                        menuExpanded = false
                                    },
                                    modifier = Modifier.background(
                                        if (allSelected) CobaemSurfaceSubtle else CobaemSurfaceOverlay
                                    )
                                )
                            }
                        }
                    }
                }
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
            if (payload.items.isNotEmpty() || semestresDesc.isNotEmpty()) {
                item(key = "kpi_summary") {
                    CobaemElevatedCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(CobaemSpacing.Sm),
                            verticalArrangement = Arrangement.spacedBy(CobaemSpacing.Sm)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = summaryTitle,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = CobaemTextSecondary
                                    )
                                    Text(
                                        text = avgText,
                                        style = MaterialTheme.typography.displayMedium.tabular(),
                                        color = CobaemWine
                                    )
                                }
                                Column(
                                    horizontalAlignment = Alignment.End,
                                    verticalArrangement = Arrangement.spacedBy(CobaemSpacing.Micro)
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(CobaemSpacing.Xs)) {
                                        Text(
                                            text = "P1",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = CobaemTextMuted
                                        )
                                        Text(
                                            text = fmtOneDecimal(p1Avg),
                                            style = MaterialTheme.typography.titleMedium.tabular(),
                                            color = CobaemTextPrimary
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(CobaemSpacing.Xs)) {
                                        Text(
                                            text = "P2",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = CobaemTextMuted
                                        )
                                        Text(
                                            text = fmtOneDecimal(p2Avg),
                                            style = MaterialTheme.typography.titleMedium.tabular(),
                                            color = CobaemTextPrimary
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = CobaemDivider, thickness = 1.dp)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(CobaemSpacing.Xs)
                            ) {
                                SummaryCountBox(
                                    label = "Aprobadas",
                                    range = "8.0–10",
                                    count = aprobadas.size,
                                    bgColor = CobaemGradePassSoft,
                                    fgColor = CobaemGradePass,
                                    borderColor = CobaemGradePassBorder,
                                    modifier = Modifier.weight(1f)
                                )
                                SummaryCountBox(
                                    label = "Finales",
                                    range = "6.0–7.9",
                                    count = finales.size,
                                    bgColor = CobaemGradeYellowSoft,
                                    fgColor = CobaemGradeYellow,
                                    borderColor = CobaemGradeYellowBorder,
                                    modifier = Modifier.weight(1f)
                                )
                                SummaryCountBox(
                                    label = "Extraord.",
                                    range = "≤ 5.9",
                                    count = extraordinarios.size,
                                    bgColor = CobaemGradeFailSoft,
                                    fgColor = CobaemGradeFail,
                                    borderColor = CobaemGradeFailBorder,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            if (payload.items.isEmpty()) {
                item(key = "empty") {
                    CobaemEmptyState(
                        icon = Icons.Rounded.Assessment,
                        title = "Aún no hay calificaciones guardadas",
                        subtitle = "Abre tu panel y toca Sincronizar para descargar tu historial académico."
                    )
                }
            } else {
                if (aprobadas.isNotEmpty()) {
                    item(key = "header_aprobadas") {
                        GradeSectionHeader(
                            title = "Aprobadas",
                            subtitle = "8.0 a 10.0",
                            count = aprobadas.size,
                            bgColor = CobaemGradePassSoft,
                            fgColor = CobaemGradePass,
                            borderColor = CobaemGradePassBorder
                        )
                    }
                    items(
                        items = aprobadas,
                        key = { "ap-${it.semestre}-${it.materiaId}-${it.materia}-${it.periodo}" }
                    ) { item ->
                        CalificacionTableCard(item)
                    }
                }

                if (finales.isNotEmpty()) {
                    item(key = "header_finales") {
                        GradeSectionHeader(
                            title = "Finales",
                            subtitle = "6.0 a 7.9",
                            count = finales.size,
                            bgColor = CobaemGradeYellowSoft,
                            fgColor = CobaemGradeYellow,
                            borderColor = CobaemGradeYellowBorder
                        )
                    }
                    items(
                        items = finales,
                        key = { "fi-${it.semestre}-${it.materiaId}-${it.materia}-${it.periodo}" }
                    ) { item ->
                        CalificacionTableCard(item)
                    }
                }

                if (extraordinarios.isNotEmpty()) {
                    item(key = "header_extra") {
                        GradeSectionHeader(
                            title = "Extraordinarios",
                            subtitle = "5.9 o menos",
                            count = extraordinarios.size,
                            bgColor = CobaemGradeFailSoft,
                            fgColor = CobaemGradeFail,
                            borderColor = CobaemGradeFailBorder
                        )
                    }
                    items(
                        items = extraordinarios,
                        key = { "ex-${it.semestre}-${it.materiaId}-${it.materia}-${it.periodo}" }
                    ) { item ->
                        CalificacionTableCard(item)
                    }
                }

                if (sinCalificacion.isNotEmpty()) {
                    item(key = "header_sin") {
                        GradeSectionHeader(
                            title = "Sin calificación",
                            subtitle = "Pendiente de captura",
                            count = sinCalificacion.size,
                            bgColor = CobaemSurfaceSubtle,
                            fgColor = CobaemTextSecondary,
                            borderColor = CobaemBorder
                        )
                    }
                    items(
                        items = sinCalificacion,
                        key = { "sc-${it.semestre}-${it.materiaId}-${it.materia}-${it.periodo}" }
                    ) { item ->
                        CalificacionTableCard(item)
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryCountBox(
    label: String,
    range: String,
    count: Int,
    bgColor: Color,
    fgColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CobaemSpacing.Xs, vertical = CobaemSpacing.Xs),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleLarge.tabular(),
                color = fgColor
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = range,
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = CobaemTextMuted,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun GradeSectionHeader(
    title: String,
    subtitle: String,
    count: Int,
    bgColor: Color,
    fgColor: Color,
    borderColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = CobaemSpacing.Xs),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = CobaemTextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.tabular(),
                color = CobaemTextMuted
            )
        }
        CobaemStatusPill(
            text = "$count",
            containerColor = bgColor,
            contentColor = fgColor,
            borderColor = borderColor
        )
    }
}

private data class GradeTableCol(
    val header: String,
    val value: String,
    val widthDp: Int,
    val valueColor: Color = CobaemTextPrimary,
    val isBold: Boolean = false
)

/**
 * Tarjeta inspirada en la tabla de SIADES/SIADES_materias.html:
 * cabecera vino de alto contraste + rejilla plana con todas las columnas al mismo nivel:
 * P1 | P2 | Trabajo F. | Final | R1 | R2 | R3 | Periodo
 */
@Composable
private fun CalificacionTableCard(item: CalificacionDto) {
    val effective = effectiveGradeValue(item)
    val finalText = when {
        effective != null -> fmtSubjectScore(effective)
        item.finalOficial.isNotBlank() -> item.finalOficial.trim()
        else -> "-"
    }
    val tfText = if (item.trabajoFinal != null && item.trabajoFinal!! > 0.0) {
        fmtSubjectScore(item.trabajoFinal)
    } else {
        "-"
    }

    val columns = listOf(
        GradeTableCol("P1", fmtSubjectScore(item.p1), 44, scoreColor(item.p1)),
        GradeTableCol("P2", fmtSubjectScore(item.p2), 44, scoreColor(item.p2)),
        GradeTableCol("Trabajo F.", tfText, 76, if (tfText != "-") CobaemGold else CobaemTextMuted),
        GradeTableCol("Final", finalText, 54, scoreColor(effective), isBold = true),
        GradeTableCol("R1", item.r1.trim().ifBlank { "-" }, 40, if (item.r1.isNotBlank()) CobaemGradeYellow else CobaemTextMuted),
        GradeTableCol("R2", item.r2.trim().ifBlank { "-" }, 40, if (item.r2.isNotBlank()) CobaemGradeYellow else CobaemTextMuted),
        GradeTableCol("R3", item.r3.trim().ifBlank { "-" }, 40, if (item.r3.isNotBlank()) CobaemGradeYellow else CobaemTextMuted),
        GradeTableCol("Periodo", item.periodo.trim().ifBlank { "-" }, 64, CobaemTextSecondary)
    )

    val hScroll = rememberScrollState()

    CobaemCard(
        shape = MaterialTheme.shapes.medium,
        borderColor = CobaemBorderStrong,
        containerColor = CobaemSurfaceElevated
    ) {
        // Cabecera vino con el nombre de la materia
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CobaemWine)
                .padding(horizontal = CobaemSpacing.Sm, vertical = CobaemSpacing.Xs),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = item.materia,
                style = MaterialTheme.typography.titleSmall,
                color = CobaemOnWine,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.width(CobaemSpacing.Xs))
            Text(
                text = "Sem ${item.semestre}",
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = CobaemOnWineMuted
            )
        }

        // Rejilla SIADES: todas las columnas al mismo nivel visual
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(hScroll)
        ) {
            // Fila de encabezados (estilo SIADES_materias.html)
            Row(
                modifier = Modifier
                    .height(IntrinsicSize.Min)
                    .background(CobaemSurfaceSubtle)
            ) {
                columns.forEachIndexed { idx, col ->
                    if (idx > 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .width(1.dp)
                                .background(CobaemBorder)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(col.widthDp.dp)
                            .padding(horizontal = 4.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = col.header,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = CobaemTextSecondary,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                }
            }

            HorizontalDivider(color = CobaemBorder, thickness = 1.dp)

            // Fila de valores (todas las calificaciones al mismo nivel)
            Row(
                modifier = Modifier
                    .height(IntrinsicSize.Min)
                    .background(CobaemSurfaceElevated)
            ) {
                columns.forEachIndexed { idx, col ->
                    if (idx > 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .width(1.dp)
                                .background(CobaemDivider)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(col.widthDp.dp)
                            .padding(horizontal = 4.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = col.value,
                            style = (if (col.isBold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium).tabular(),
                            fontWeight = if (col.isBold) FontWeight.Bold else FontWeight.Medium,
                            color = col.valueColor,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
