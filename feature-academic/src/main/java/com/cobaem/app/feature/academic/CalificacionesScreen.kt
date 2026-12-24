package com.cobaem.app.feature.academic

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.cobaem.app.core.data.CalificacionDto
import com.cobaem.app.core.data.CobaemRepository
import com.cobaem.app.core.designsystem.*
import java.util.Locale

private fun fmtScore(v: Double?): String =
    if (v == null) "—" else String.format(Locale.US, "%.1f", v)

@Composable
fun CalificacionesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { CobaemRepository.getInstance(context) }

    var selectedSem by remember { mutableIntStateOf(0) } // 0 = Todos
    val allPayload = remember { repo.loadCalificaciones(semestreFilter = 0) }
    val semestres = remember(allPayload) {
        allPayload.summary.porSemestre.map { it.semestre }.sorted()
    }
    val payload = remember(selectedSem, allPayload) {
        if (selectedSem == 0) allPayload else repo.loadCalificaciones(semestreFilter = selectedSem)
    }

    Scaffold(
        topBar = {
            CobaemTopBar(
                title = "Calificaciones",
                subtitle = "Fórmula: (P1 + P2) / 2 · TF si 6.0–7.9",
                onBack = onBack
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Tarjeta resumen calculada en C++
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        SummaryMetric(
                            label = "Promedio",
                            value = String.format(Locale.US, "%.2f", payload.summary.promedioGeneral),
                            highlight = true
                        )
                        SummaryMetric(label = "Materias", value = payload.summary.totalMaterias.toString())
                        SummaryMetric(label = "Aprobadas", value = payload.summary.aprobadas.toString())
                        SummaryMetric(label = "Con TF", value = payload.summary.conTf.toString())
                    }
                }
            }

            // Chips de filtro por semestre
            if (semestres.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedSem == 0,
                            onClick = { selectedSem = 0 },
                            label = { Text("Todos") }
                        )
                        semestres.forEach { sem ->
                            FilterChip(
                                selected = selectedSem == sem,
                                onClick = { selectedSem = sem },
                                label = { Text("Sem $sem") }
                            )
                        }
                    }
                }
            }

            if (payload.items.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Assessment,
                        title = "Sin calificaciones guardadas",
                        subtitle = "Inicia sesión y sincroniza para descargar tu historial desde SIADES."
                    )
                }
            } else {
                items(payload.items, key = { "${it.semestre}-${it.materiaId}-${it.periodo}" }) { item ->
                    CalificacionCard(item)
                }
            }
        }
    }
}

@Composable
private fun SummaryMetric(label: String, value: String, highlight: Boolean = false) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CalificacionCard(item: CalificacionDto) {
    val hasTf = item.trabajoFinal != null && item.trabajoFinal!! > 0.0
    val statusText = when {
        hasTf -> "TF +${fmtScore(item.trabajoFinal)}"
        item.requiereTf -> "Elegible TF"
        item.exento -> "Exento"
        item.promedioParcial != null && item.promedioParcial!! < 6.0 -> "No aprobatorio"
        else -> "En curso"
    }
    val statusBg = when {
        hasTf || item.requiereTf -> CobaemAmberContainer
        item.exento -> CobaemGreenContainer
        item.promedioParcial != null && item.promedioParcial!! < 6.0 -> CobaemRedContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val statusFg = when {
        hasTf || item.requiereTf -> CobaemAmber
        item.exento -> CobaemGreen
        item.promedioParcial != null && item.promedioParcial!! < 6.0 -> CobaemRedPrimary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = item.materia,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Sem ${item.semestre} · ID ${item.materiaId} · Periodo ${item.periodo.ifBlank { "—" }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(8.dp))
                Surface(color = statusBg, shape = RoundedCornerShape(6.dp)) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusFg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

            // Fila principal de notas: P1 | P2 | Prom | TF (vacío por defecto) | Calc | Oficial
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                GradeCell("P1", fmtScore(item.p1), Modifier.weight(1f))
                GradeCell("P2", fmtScore(item.p2), Modifier.weight(1f))
                GradeCell("Prom", fmtScore(item.promedioParcial), Modifier.weight(1f))
                // TF viene vacío por defecto; solo muestra número cuando existe valor capturado
                GradeCell(
                    label = "T. Final",
                    value = if (hasTf) "+${fmtScore(item.trabajoFinal)}" else "",
                    modifier = Modifier.weight(1.1f),
                    tint = if (hasTf) CobaemAmber else MaterialTheme.colorScheme.onSurfaceVariant
                )
                GradeCell(
                    label = "Calc.",
                    value = item.finalRedondeado?.toString() ?: "—",
                    modifier = Modifier.weight(1f)
                )
                GradeCell(
                    label = "Oficial",
                    value = item.finalOficial.ifBlank { "—" },
                    modifier = Modifier.weight(1f),
                    bold = true,
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            if (item.enRecuperacion) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Recuperación:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (item.r1.isNotBlank()) Text("R1: ${item.r1}", style = MaterialTheme.typography.labelSmall)
                    if (item.r2.isNotBlank()) Text("R2: ${item.r2}", style = MaterialTheme.typography.labelSmall)
                    if (item.r3.isNotBlank()) Text("R3: ${item.r3}", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun GradeCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    bold: Boolean = false,
    tint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            color = tint,
            textAlign = TextAlign.Center
        )
    }
}
