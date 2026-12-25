package com.cobaem.app.feature.academic

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cobaem.app.core.data.CalificacionDto
import com.cobaem.app.core.data.CobaemRepository
import com.cobaem.app.core.designsystem.*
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

@Composable
fun CalificacionesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { CobaemRepository.getInstance(context) }
    val syncRev by repo.syncRevision.collectAsState()

    val allPayload = remember(syncRev) { repo.loadCalificaciones(semestreFilter = 0) }
    val semestresDesc = remember(allPayload) {
        val fromSummary = allPayload.summary.porSemestre.map { it.semestre }
        val source = if (fromSummary.isNotEmpty()) fromSummary else allPayload.items.map { it.semestre }
        source
            .filter { it > 0 }
            .distinct()
            .sortedDescending()
    }
    var selectedSem by remember(semestresDesc) {
        mutableIntStateOf(semestresDesc.firstOrNull() ?: 0)
    }
    var menuExpanded by remember { mutableStateOf(false) }

    val payload = remember(selectedSem, allPayload) {
        if (selectedSem == 0) allPayload else repo.loadCalificaciones(semestreFilter = selectedSem)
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
    val summaryTitle = if (selectedSem > 0) "Promedio Semestre $selectedSem" else "Promedio"

    Scaffold(
        containerColor = CobaemCanvas,
        topBar = {
            CobaemTopBar(
                title = "Calificaciones",
                navigationIcon = {
                    Box {
                        IconButton(onClick = { if (semestresDesc.isNotEmpty()) menuExpanded = true }) {
                            Icon(
                                imageVector = Icons.Rounded.Menu,
                                contentDescription = "Cambiar semestre",
                                tint = CobaemOnWine
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            shape = RoundedCornerShape(12.dp),
                            containerColor = CobaemSurface,
                            modifier = Modifier.width(172.dp)
                        ) {
                            semestresDesc.forEach { sem ->
                                val isSelected = selectedSem == sem
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "Semestre $sem",
                                            fontSize = 15.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) CobaemWine else CobaemTextPrimary
                                        )
                                    },
                                    onClick = {
                                        selectedSem = sem
                                        menuExpanded = false
                                    },
                                    modifier = Modifier.background(
                                        if (isSelected) CobaemSurfaceSubtle else CobaemSurface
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
                .background(CobaemCanvas)
                .padding(padding),
            contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (payload.items.isNotEmpty() || semestresDesc.isNotEmpty()) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = CobaemSurface,
                        border = BorderStroke(1.dp, CobaemBorder),
                        shadowElevation = 4.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = summaryTitle,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                                color = CobaemTextSecondary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = avgText,
                                style = MaterialTheme.typography.displaySmall,
                                color = CobaemWine,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(14.dp))
                            HorizontalDivider(
                                color = CobaemDivider,
                                thickness = 1.dp
                            )
                            Spacer(Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                SummaryMetricColumn(
                                    label = "Parcial 1",
                                    value = fmtOneDecimal(p1Avg),
                                    modifier = Modifier.weight(1f)
                                )
                                SummaryMetricColumn(
                                    label = "Parcial 2",
                                    value = fmtOneDecimal(p2Avg),
                                    modifier = Modifier.weight(1f)
                                )
                                SummaryMetricColumn(
                                    label = "Promedio",
                                    value = avgText,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            if (payload.items.isEmpty()) {
                item {
                    CobaemEmptyState(
                        icon = Icons.Rounded.Assessment,
                        title = "Sin calificaciones guardadas",
                        subtitle = "Inicia sesión y sincroniza para consultar tu historial académico.",
                        modifier = Modifier.padding(horizontal = 16.dp)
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
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = CobaemTextPrimary,
            textAlign = TextAlign.Center
        )
        Text(
            text = value,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = CobaemWine,
            textAlign = TextAlign.Center
        )
    }
}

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
    val showFooter = hasTf || item.enRecuperacion || officialDiffers

    CobaemBandedCard(
        headerTitle = item.materia,
        shape = RectangleShape,
        shadowElevation = 3.dp,
        uppercaseHeader = true,
        headerColor = CobaemWine
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CobaemSurface)
                .padding(horizontal = 16.dp, vertical = 18.dp),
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
                label = "Promedio",
                grade = promedioText,
                modifier = Modifier.weight(1f)
            )
        }

        if (showFooter) {
            HorizontalDivider(color = CobaemDivider, thickness = 1.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CobaemSurfaceSubtle)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (hasTf) {
                    CobaemStatusPill(
                        text = "Trabajo F.: ${fmtSubjectScore(item.trabajoFinal)}",
                        containerColor = CobaemSurface,
                        contentColor = CobaemTextPrimary
                    )
                }
                if (officialDiffers) {
                    CobaemStatusPill(
                        text = "Final Oficial: ${item.finalOficial.trim()}",
                        containerColor = CobaemWine,
                        contentColor = CobaemOnWine
                    )
                }
                if (item.enRecuperacion) {
                    val recText = listOfNotNull(
                        item.r1.takeIf { it.isNotBlank() }?.let { "R1: $it" },
                        item.r2.takeIf { it.isNotBlank() }?.let { "R2: $it" },
                        item.r3.takeIf { it.isNotBlank() }?.let { "R3: $it" }
                    ).joinToString(" · ")
                    if (recText.isNotBlank()) {
                        CobaemStatusPill(
                            text = recText,
                            containerColor = CobaemGradeYellowSoft,
                            contentColor = CobaemGradeYellow
                        )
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
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = CobaemTextMuted,
            textAlign = TextAlign.Center
        )
        Text(
            text = shown,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            textAlign = TextAlign.Center
        )
    }
}
