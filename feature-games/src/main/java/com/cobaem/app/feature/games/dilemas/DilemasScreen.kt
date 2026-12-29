package com.cobaem.app.feature.games.dilemas

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.cobaem.app.core.designsystem.*
import com.cobaem.app.core.native.NativeBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray

private data class Dilema(
    val texto: String,
    val izq: String,
    val der: String,
    val ei: Int,
    val ji: Int,
    val bi: Int,
    val ed: Int,
    val jd: Int,
    val bd: Int
)

@Composable
fun DilemasScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var dilemas by remember { mutableStateOf<List<Dilema>>(emptyList()) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var loaded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            runCatching {
                val raw = context.assets.open("dilemas.json").bufferedReader().use { it.readText() }
                val arr = JSONArray(raw)
                List(arr.length()) { i ->
                    val o = arr.getJSONObject(i)
                    Dilema(
                        texto = o.getString("texto"),
                        izq = o.getString("izq"),
                        der = o.getString("der"),
                        ei = o.getInt("ei"), ji = o.getInt("ji"), bi = o.getInt("bi"),
                        ed = o.getInt("ed"), jd = o.getInt("jd"), bd = o.getInt("bd")
                    )
                }
            }.onSuccess { list ->
                dilemas = list
                loaded = true
            }.onFailure { err ->
                loadError = err.message ?: "No se pudieron cargar los dilemas."
                loaded = true
            }
        }
    }

    var index by remember { mutableIntStateOf(0) }
    var empatia by remember { mutableIntStateOf(50) }
    var justicia by remember { mutableIntStateOf(50) }
    var bienestar by remember { mutableIntStateOf(50) }
    var timerEnabled by remember { mutableStateOf(false) }
    var secondsLeft by remember { mutableIntStateOf(10) }
    var recorded by remember { mutableStateOf(false) }

    val finished = loaded && loadError == null && dilemas.isNotEmpty() && index >= dilemas.size

    fun choose(right: Boolean) {
        if (!loaded || dilemas.isEmpty() || finished) return
        val d = dilemas[index]
        val next = if (right) {
            NativeBridge.applyDilemaChoice(empatia, justicia, bienestar, d.ed, d.jd, d.bd)
        } else {
            NativeBridge.applyDilemaChoice(empatia, justicia, bienestar, d.ei, d.ji, d.bi)
        }
        empatia = next[0]
        justicia = next[1]
        bienestar = next[2]
        index++
        secondsLeft = 10
    }

    LaunchedEffect(finished) {
        if (finished && !recorded) {
            recorded = true
            withContext(Dispatchers.IO) {
                val plays = NativeBridge.getHighScore("dilemas") + 1
                val style = NativeBridge.evaluateDilemaStyle(empatia, justicia, bienestar)
                NativeBridge.submitScore("dilemas", plays, "{\"lastStyle\":\"$style\"}")
            }
        }
    }

    LaunchedEffect(index, timerEnabled, finished, loaded) {
        if (timerEnabled && loaded && dilemas.isNotEmpty() && !finished) {
            secondsLeft = 10
            while (secondsLeft > 0) {
                delay(1000)
                secondsLeft--
            }
            choose(right = false)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CobaemTopBar(
                title = "Dilemas en 10s",
                subtitle = "Valores y toma de decisiones",
                onBack = onBack,
                actions = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(end = CobaemSpacing.Xs)
                    ) {
                        Text(
                            text = "10s",
                            style = MaterialTheme.typography.labelMedium.tabular(),
                            color = CobaemOnWine
                        )
                        Spacer(Modifier.width(CobaemSpacing.Micro))
                        Switch(
                            checked = timerEnabled,
                            onCheckedChange = { timerEnabled = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = CobaemWine,
                                checkedTrackColor = CobaemOnWine,
                                checkedBorderColor = CobaemOnWine,
                                uncheckedThumbColor = CobaemOnWineMuted,
                                uncheckedTrackColor = CobaemWineDark,
                                uncheckedBorderColor = CobaemOnWineMuted
                            )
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
            if (!loaded) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = CobaemGold)
                }
            } else if (loadError != null || dilemas.isEmpty()) {
                CobaemEmptyState(
                    icon = Icons.Rounded.Balance,
                    title = "No se pudieron cargar los dilemas",
                    subtitle = loadError ?: "El archivo dilemas.json está vacío."
                )
            } else {
                CobaemCard {
                    Column(
                        modifier = Modifier.padding(CobaemSpacing.Sm),
                        verticalArrangement = Arrangement.spacedBy(CobaemSpacing.Sm)
                    ) {
                        StatBar("Empatía", empatia)
                        StatBar("Justicia", justicia)
                        StatBar("Bienestar", bienestar)
                    }
                }

                if (timerEnabled && !finished) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        CobaemStatusPill(
                            text = "Tiempo restante: ${secondsLeft}s",
                            containerColor = if (secondsLeft <= 3) CobaemGradeFailSoft else CobaemGoldSoft,
                            contentColor = if (secondsLeft <= 3) CobaemGradeFail else CobaemGold,
                            borderColor = if (secondsLeft <= 3) CobaemGradeFailBorder else CobaemGradeYellowBorder
                        )
                    }
                }

                if (finished) {
                    val style = remember(empatia, justicia, bienestar) {
                        NativeBridge.evaluateDilemaStyle(empatia, justicia, bienestar)
                    }
                    val desc = remember(style) {
                        NativeBridge.evaluateDilemaDescription(style)
                    }
                    CobaemBandedCard(headerTitle = "Resultado Final") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(CobaemSpacing.Md),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(CobaemSpacing.Sm)
                        ) {
                            Text(
                                text = "Tu estilo de decisión fue:",
                                style = MaterialTheme.typography.titleMedium,
                                color = CobaemTextSecondary
                            )
                            Text(
                                text = style,
                                style = MaterialTheme.typography.headlineMedium,
                                color = CobaemGold
                            )
                            if (desc.isNotBlank()) {
                                Text(
                                    text = desc,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CobaemTextPrimary
                                )
                            }
                            Spacer(Modifier.height(CobaemSpacing.Micro))
                            Button(
                                onClick = {
                                    index = 0
                                    empatia = 50
                                    justicia = 50
                                    bienestar = 50
                                    recorded = false
                                },
                                shape = MaterialTheme.shapes.medium,
                                colors = cobaemPrimaryButtonColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(CobaemSpacing.TouchTarget)
                            ) {
                                Text("Jugar otra vez")
                            }
                        }
                    }
                } else {
                    val d = dilemas[index]
                    CobaemBandedCard(
                        headerTitle = "Dilema ${index + 1} de ${dilemas.size}",
                        headerTrailing = {
                            CobaemStatusPill(
                                text = "Desliza o elige",
                                containerColor = CobaemWineDark,
                                contentColor = CobaemOnWine,
                                borderColor = CobaemBorderStrong
                            )
                        },
                        modifier = Modifier.pointerInput(index) {
                            var totalDrag = 0f
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    if (totalDrag > 90f) choose(right = true)
                                    else if (totalDrag < -90f) choose(right = false)
                                    totalDrag = 0f
                                },
                                onHorizontalDrag = { _, dragAmount -> totalDrag += dragAmount }
                            )
                        }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(CobaemSpacing.Md),
                            verticalArrangement = Arrangement.spacedBy(CobaemSpacing.Md)
                        ) {
                            Text(
                                text = d.texto,
                                style = MaterialTheme.typography.titleLarge,
                                color = CobaemTextPrimary
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Max),
                                horizontalArrangement = Arrangement.spacedBy(CobaemSpacing.Sm)
                            ) {
                                OutlinedButton(
                                    onClick = { choose(right = false) },
                                    shape = MaterialTheme.shapes.medium,
                                    border = BorderStroke(1.dp, CobaemGold),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = CobaemSurface,
                                        contentColor = CobaemGold
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .heightIn(min = CobaemSpacing.TouchTarget)
                                ) {
                                    Text(d.izq)
                                }
                                Button(
                                    onClick = { choose(right = true) },
                                    shape = MaterialTheme.shapes.medium,
                                    colors = cobaemPrimaryButtonColors(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .heightIn(min = CobaemSpacing.TouchTarget)
                                ) {
                                    Text(d.der)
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
private fun StatBar(label: String, value: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(CobaemSpacing.Micro)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = CobaemTextPrimary
            )
            Text(
                text = "$value%",
                style = MaterialTheme.typography.labelMedium.tabular(),
                color = CobaemGold
            )
        }
        LinearProgressIndicator(
            progress = { value / 100f },
            color = CobaemGold,
            trackColor = CobaemSurfaceSubtle,
            modifier = Modifier
                .fillMaxWidth()
                .height(CobaemSpacing.Xs)
                .clip(MaterialTheme.shapes.small)
        )
    }
}
