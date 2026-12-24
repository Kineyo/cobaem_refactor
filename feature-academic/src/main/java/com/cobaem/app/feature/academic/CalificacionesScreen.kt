package com.cobaem.app.feature.academic

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Assessment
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

private fun fmtScore(v: Double?): String {
    if (v == null) return "-"
    val s = String.format(Locale.US, "%.1f", v)
    return if (s.endsWith(".0")) s.dropLast(2) else s
}

private fun gradeColor(value: String, defaultColor: Color): Color {
    val num = value.trim().toDoubleOrNull() ?: return defaultColor
    return when {
        num < 6.0 -> CobaemRedGrade
        num >= 8.0 -> CobaemGreen
        else -> CobaemAmber
    }
}

@Composable
fun CalificacionesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { CobaemRepository.getInstance(context) }

    val allPayload = remember { repo.loadCalificaciones(semestreFilter = 0) }
    // Priorizar siempre el último semestre disponible (ej. 6 o 5 primero)
    val semestresDesc = remember(allPayload) {
        allPayload.summary.porSemestre
            .map { it.semestre }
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

    val selectorLabel = if (selectedSem == 0) "Todos los semestres" else "Semestre $selectedSem"

    Scaffold(
        topBar = {
            CobaemTopBar(
                title = "Calificaciones",
                onBack = onBack
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding),
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            // Un solo bloque beige de borde a borde: selector desplegable + resumen
            if (semestresDesc.isNotEmpty() || payload.items.isNotEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RectangleShape,
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            if (semestresDesc.isNotEmpty()) {
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { menuExpanded = true }
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = selectorLabel,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowDropDown,
                                            contentDescription = "Cambiar semestre",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }

                                    DropdownMenu(
                                        expanded = menuExpanded,
                                        onDismissRequest = { menuExpanded = false },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(MaterialTheme.colorScheme.surface)
                                    ) {
                                        semestresDesc.forEach { sem ->
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = "Semestre $sem",
                                                        fontWeight = if (selectedSem == sem) FontWeight.Bold else FontWeight.Normal,
                                                        color = if (selectedSem == sem) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                    )
                                                },
                                                onClick = {
                                                    selectedSem = sem
                                                    menuExpanded = false
                                                }
                                            )
                                        }
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = "Todos los semestres",
                                                    fontWeight = if (selectedSem == 0) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (selectedSem == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                )
                                            },
                                            onClick = {
                                                selectedSem = 0
                                                menuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            if (payload.items.isNotEmpty()) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
                                val avgText = if (payload.summary.conCalificacion > 0) {
                                    String.format(Locale.US, "%.1f", payload.summary.promedioGeneral)
                                } else {
                                    "-"
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    GradeText(
                                        label = "Parcial 1",
                                        grade = fmtScore(p1Avg),
                                        modifier = Modifier.weight(1f)
                                    )
                                    GradeText(
                                        label = "Parcial 2",
                                        grade = fmtScore(p2Avg),
                                        modifier = Modifier.weight(1f)
                                    )
                                    GradeText(
                                        label = "Promedio",
                                        grade = avgText,
                                        modifier = Modifier.weight(1f),
                                        highlight = true
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (payload.items.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Assessment,
                        title = "Sin calificaciones guardadas",
                        subtitle = "Inicia sesión y sincroniza para ver tu historial."
                    )
                }
            } else {
                items(payload.items, key = { "${it.semestre}-${it.materiaId}-${it.periodo}" }) { item ->
                    CalificacionRow(item)
                }
            }
        }
    }
}

@Composable
private fun CalificacionRow(item: CalificacionDto) {
    val hasTf = item.trabajoFinal != null && item.trabajoFinal!! > 0.0
    val finalText = when {
        item.finalOficial.isNotBlank() -> item.finalOficial
        item.finalRedondeado != null -> item.finalRedondeado.toString()
        item.finalCalculado != null -> fmtScore(item.finalCalculado)
        else -> "-"
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RectangleShape,
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = item.materia,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                GradeText(
                    label = "Parcial 1",
                    grade = fmtScore(item.p1),
                    modifier = Modifier.weight(1f)
                )
                GradeText(
                    label = "Parcial 2",
                    grade = fmtScore(item.p2),
                    modifier = Modifier.weight(1f)
                )
                if (hasTf || item.requiereTf) {
                    GradeText(
                        label = "Trabajo F.",
                        grade = if (hasTf) fmtScore(item.trabajoFinal) else "",
                        modifier = Modifier.weight(1f)
                    )
                }
                GradeText(
                    label = "Final",
                    grade = finalText,
                    modifier = Modifier.weight(1f),
                    highlight = true
                )
            }

            if (item.enRecuperacion) {
                val recText = listOfNotNull(
                    item.r1.takeIf { it.isNotBlank() }?.let { "R1: $it" },
                    item.r2.takeIf { it.isNotBlank() }?.let { "R2: $it" },
                    item.r3.takeIf { it.isNotBlank() }?.let { "R3: $it" }
                ).joinToString("   ")
                Text(
                    text = recText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun GradeText(
    label: String,
    grade: String,
    modifier: Modifier = Modifier,
    highlight: Boolean = false
) {
    val shown = if (grade.isBlank()) "-" else grade
    val color = if (shown == "-") {
        MaterialTheme.colorScheme.onSurfaceVariant
    } else if (highlight) {
        gradeColor(shown, MaterialTheme.colorScheme.primary)
    } else {
        gradeColor(shown, MaterialTheme.colorScheme.onSurface)
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Text(
            text = shown,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            textAlign = TextAlign.Center
        )
    }
}
