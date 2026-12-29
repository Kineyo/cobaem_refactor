package com.cobaem.app.feature.academic

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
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

private fun gradeSemanticColor(value: String): Color {
    val num = value.trim().toDoubleOrNull() ?: return CobaemTextMuted
    return when {
        num >= 8.0 -> CobaemGradePass
        num >= 6.0 -> CobaemGradeYellow
        else -> CobaemGradeFail
    }
}

private fun gradePillColors(value: String): Triple<Color, Color, Color> {
    val num = value.trim().toDoubleOrNull() ?: return Triple(CobaemSurfaceSubtle, CobaemTextMuted, CobaemBorder)
    return when {
        num >= 8.0 -> Triple(CobaemGradePassSoft, CobaemGradePass, CobaemGradePassBorder)
        num >= 6.0 -> Triple(CobaemGradeYellowSoft, CobaemGradeYellow, CobaemGradeYellowBorder)
        else -> Triple(CobaemGradeFailSoft, CobaemGradeFail, CobaemGradeFailBorder)
    }
}

private val EmptyPayload = CalificacionesPayload(
    summary = GradesSummaryDto(0, 0, 0, 0, 0, 0, 0.0, emptyList()),
    items = emptyList()
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalificacionesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { CobaemRepository.getInstance(context) }
    val syncRev by repo.syncRevision.collectAsState()

    var allPayload by remember { mutableStateOf(EmptyPayload) }
    var selectedSem by remember { mutableIntStateOf(0) }
    var payload by remember { mutableStateOf(EmptyPayload) }
    var initialized by remember { mutableStateOf(false) }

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

    val p1Avg = remember(payload.items) {
        val vals = payload.items.mapNotNull { it.p1 }
        if (vals.isEmpty()) null else vals.average()
    }
    val p2Avg = remember(payload.items) {
        val vals = payload.items.mapNotNull { it.p2 }
        if (vals.isEmpty()) null else vals.average()
    }
    val mainAvg = remember(payload) {
        when {
            payload.summary.conCalificacion > 0 -> payload.summary.promedioGeneral
            else -> {
                val vals = payload.items.mapNotNull { it.promedioParcial ?: it.finalCalculado }
                if (vals.isEmpty()) null else vals.average()
            }
        }
    }

    val avgText = fmtOneDecimal(mainAvg)
    val summaryTitle = if (selectedSem > 0) "Promedio Semestre $selectedSem" else "Promedio General"

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CobaemTopBar(
                title = "Calificaciones",
                subtitle = if (selectedSem > 0) "Semestre $selectedSem" else "Todos los semestres",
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
            if (semestresDesc.isNotEmpty()) {
                item(key = "semester_selector") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(CobaemSpacing.Xs),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(semestresDesc, key = { it }) { sem ->
                            val selected = selectedSem == sem
                            FilterChip(
                                selected = selected,
                                onClick = { selectedSem = sem },
                                label = {
                                    Text(
                                        text = "Semestre $sem",
                                        style = MaterialTheme.typography.labelLarge.tabular()
                                    )
                                },
                                shape = MaterialTheme.shapes.medium,
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = CobaemSurface,
                                    labelColor = CobaemTextSecondary,
                                    selectedContainerColor = CobaemWine,
                                    selectedLabelColor = CobaemOnWine
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = CobaemBorder,
                                    selectedBorderColor = CobaemGold,
                                    borderWidth = 1.dp,
                                    selectedBorderWidth = 1.dp
                                ),
                                modifier = Modifier.heightIn(min = CobaemSpacing.TouchTarget)
                            )
                        }
                        item(key = "sem_all") {
                            val selected = selectedSem == 0
                            FilterChip(
                                selected = selected,
                                onClick = { selectedSem = 0 },
                                label = {
                                    Text(
                                        text = "Todos",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                },
                                shape = MaterialTheme.shapes.medium,
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = CobaemSurface,
                                    labelColor = CobaemTextSecondary,
                                    selectedContainerColor = CobaemWine,
                                    selectedLabelColor = CobaemOnWine
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = CobaemBorder,
                                    selectedBorderColor = CobaemGold,
                                    borderWidth = 1.dp,
                                    selectedBorderWidth = 1.dp
                                ),
                                modifier = Modifier.heightIn(min = CobaemSpacing.TouchTarget)
                            )
                        }
                    }
                }
            }

            if (payload.items.isNotEmpty() || semestresDesc.isNotEmpty()) {
                item(key = "kpi_summary") {
                    CobaemElevatedCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(CobaemSpacing.Sm),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(CobaemSpacing.Micro)
                            ) {
                                Text(
                                    text = summaryTitle,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CobaemTextSecondary
                                )
                                Text(
                                    text = avgText,
                                    style = MaterialTheme.typography.displayMedium.tabular(),
                                    color = if (mainAvg != null) gradeSemanticColor(avgText) else CobaemTextMuted
                                )
                                Text(
                                    text = "${payload.summary.aprobadas} de ${payload.summary.conCalificacion} aprobadas",
                                    style = MaterialTheme.typography.bodySmall.tabular(),
                                    color = CobaemTextSecondary
                                )
                            }
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(CobaemSpacing.Xs)
                            ) {
                                SummaryMetricColumn(
                                    label = "Parcial 1",
                                    value = fmtOneDecimal(p1Avg)
                                )
                                SummaryMetricColumn(
                                    label = "Parcial 2",
                                    value = fmtOneDecimal(p2Avg)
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
                        title = "Sin calificaciones guardadas",
                        subtitle = "Inicia sesión y sincroniza para consultar tu historial académico."
                    )
                }
            } else {
                items(
                    items = payload.items,
                    key = { "${it.semestre}-${it.materiaId}-${it.materia}-${it.periodo}" }
                ) { item ->
                    CalificacionCard(item)
                }
            }
        }
    }
}

@Composable
private fun SummaryMetricColumn(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(CobaemSpacing.Xs),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = CobaemTextMuted
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.tabular(),
            color = CobaemTextPrimary
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CalificacionCard(item: CalificacionDto) {
    val hasTf = item.trabajoFinal != null && item.trabajoFinal!! > 0.0
    val promedioText = when {
        item.finalCalculado != null -> fmtSubjectScore(item.finalCalculado)
        item.promedioParcial != null -> fmtSubjectScore(item.promedioParcial)
        item.finalOficial.isNotBlank() -> item.finalOficial.trim()
        else -> "-"
    }
    val officialDiffers = item.finalOficial.isNotBlank() && item.finalOficial.trim() != promedioText
    val (pillBg, pillFg, pillBorder) = gradePillColors(
        item.finalOficial.ifBlank { promedioText }
    )
    val showFooter = hasTf || item.enRecuperacion || officialDiffers || item.requiereTf

    CobaemCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CobaemSpacing.Sm),
            verticalArrangement = Arrangement.spacedBy(CobaemSpacing.Sm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(CobaemSpacing.Micro)
                ) {
                    Text(
                        text = item.materia,
                        style = MaterialTheme.typography.titleMedium,
                        color = CobaemTextPrimary
                    )
                    Text(
                        text = "Semestre ${item.semestre}" + if (item.periodo.isNotBlank()) ", periodo ${item.periodo}" else "",
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = CobaemTextMuted
                    )
                }
                Spacer(Modifier.width(CobaemSpacing.Xs))
                CobaemStatusPill(
                    text = item.finalOficial.ifBlank { promedioText },
                    containerColor = pillBg,
                    contentColor = pillFg,
                    borderColor = pillBorder
                )
            }

            HorizontalDivider(color = CobaemDivider, thickness = 1.dp)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                SubjectGradeColumn(
                    label = "Parcial 1",
                    grade = fmtSubjectScore(item.p1),
                    modifier = Modifier.weight(1f)
                )
                SubjectGradeColumn(
                    label = "Parcial 2",
                    grade = fmtSubjectScore(item.p2),
                    modifier = Modifier.weight(1f)
                )
                SubjectGradeColumn(
                    label = "Final",
                    grade = promedioText,
                    modifier = Modifier.weight(1f)
                )
            }

            if (showFooter) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(CobaemSpacing.Xs),
                    verticalArrangement = Arrangement.spacedBy(CobaemSpacing.Xs)
                ) {
                    if (hasTf) {
                        CobaemStatusPill(
                            text = "Trabajo F.: +${fmtSubjectScore(item.trabajoFinal)}",
                            containerColor = CobaemGoldSoft,
                            contentColor = CobaemGold,
                            borderColor = CobaemGradeYellowBorder
                        )
                    } else if (item.requiereTf) {
                        CobaemStatusPill(
                            text = "Elegible a Trabajo Final",
                            containerColor = CobaemGradeYellowSoft,
                            contentColor = CobaemGradeYellow,
                            borderColor = CobaemGradeYellowBorder
                        )
                    }
                    if (officialDiffers) {
                        CobaemStatusPill(
                            text = "Final Oficial: ${item.finalOficial.trim()}",
                            containerColor = CobaemWineDark,
                            contentColor = CobaemOnWine,
                            borderColor = CobaemBorderStrong
                        )
                    }
                    if (item.enRecuperacion) {
                        val recText = listOfNotNull(
                            item.r1.takeIf { it.isNotBlank() }?.let { "R1: $it" },
                            item.r2.takeIf { it.isNotBlank() }?.let { "R2: $it" },
                            item.r3.takeIf { it.isNotBlank() }?.let { "R3: $it" }
                        ).joinToString(", ")
                        if (recText.isNotBlank()) {
                            CobaemStatusPill(
                                text = recText,
                                containerColor = CobaemGradeYellowSoft,
                                contentColor = CobaemGradeYellow,
                                borderColor = CobaemGradeYellowBorder
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SubjectGradeColumn(
    label: String,
    grade: String,
    modifier: Modifier = Modifier
) {
    val shown = if (grade.isBlank()) "-" else grade
    val color = gradeSemanticColor(shown)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(CobaemSpacing.Micro)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = CobaemTextMuted,
            textAlign = TextAlign.Center
        )
        Text(
            text = shown,
            style = MaterialTheme.typography.titleLarge.tabular(),
            color = color,
            textAlign = TextAlign.Center
        )
    }
}
