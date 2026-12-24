package com.cobaem.app.feature.games.dilemas

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cobaem.app.core.designsystem.*
import com.cobaem.app.core.native.NativeBridge
import kotlinx.coroutines.delay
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
    val dilemas = remember {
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
    }

    var index by remember { mutableIntStateOf(0) }
    var empatia by remember { mutableIntStateOf(50) }
    var justicia by remember { mutableIntStateOf(50) }
    var bienestar by remember { mutableIntStateOf(50) }
    var timerEnabled by remember { mutableStateOf(false) }
    var secondsLeft by remember { mutableIntStateOf(10) }
    var recorded by remember { mutableStateOf(false) }

    val finished = index >= dilemas.size

    fun choose(right: Boolean) {
        if (finished) return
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
            val plays = NativeBridge.getHighScore("dilemas") + 1
            val style = NativeBridge.evaluateDilemaStyle(empatia, justicia, bienestar)
            NativeBridge.submitScore("dilemas", plays, "{\"lastStyle\":\"$style\"}")
        }
    }

    LaunchedEffect(index, timerEnabled, finished) {
        if (timerEnabled && !finished) {
            secondsLeft = 10
            while (secondsLeft > 0) {
                delay(1000)
                secondsLeft--
            }
            choose(right = false)
        }
    }

    Scaffold(
        containerColor = CobaemCanvas,
        topBar = {
            CobaemTopBar(
                title = "Dilemas en 10s",
                subtitle = "Valores y toma de decisiones",
                onBack = onBack,
                actions = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text(
                            text = "10s",
                            style = MaterialTheme.typography.labelMedium,
                            color = CobaemOnWine
                        )
                        Spacer(Modifier.width(4.dp))
                        Switch(
                            checked = timerEnabled,
                            onCheckedChange = { timerEnabled = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = CobaemWine,
                                checkedTrackColor = CobaemOnWine,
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
                .background(CobaemCanvas)
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            CobaemCard(
                shape = RoundedCornerShape(14.dp),
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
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
                        containerColor = if (secondsLeft <= 3) CobaemGradeFailSoft else CobaemSurfaceSubtle,
                        contentColor = if (secondsLeft <= 3) CobaemGradeFail else CobaemWine
                    )
                }
            }

            if (finished) {
                val style = NativeBridge.evaluateDilemaStyle(empatia, justicia, bienestar)
                val desc = NativeBridge.evaluateDilemaDescription(style)
                CobaemBandedCard(
                    headerTitle = "Resultado Final",
                    shape = RoundedCornerShape(14.dp),
                    shadowElevation = 3.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CobaemSurface)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Tu estilo de decisión fue:",
                            style = MaterialTheme.typography.titleMedium,
                            color = CobaemTextSecondary
                        )
                        Text(
                            text = style,
                            style = MaterialTheme.typography.headlineSmall,
                            color = CobaemWine
                        )
                        if (desc.isNotBlank()) {
                            Text(
                                text = desc,
                                style = MaterialTheme.typography.bodyMedium,
                                color = CobaemTextPrimary
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = {
                                index = 0
                                empatia = 50
                                justicia = 50
                                bienestar = 50
                                recorded = false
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
                            Text("Jugar otra vez", fontWeight = FontWeight.SemiBold)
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
                            contentColor = CobaemOnWine
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    shadowElevation = 3.dp,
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
                            .background(CobaemSurface)
                            .padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Text(
                            text = d.texto,
                            style = MaterialTheme.typography.titleLarge,
                            color = CobaemTextPrimary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = { choose(right = false) },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, CobaemWine),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = CobaemSurface,
                                    contentColor = CobaemWine
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(d.izq, fontWeight = FontWeight.SemiBold)
                            }
                            Button(
                                onClick = { choose(right = true) },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CobaemWine,
                                    contentColor = CobaemOnWine
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(d.der, fontWeight = FontWeight.SemiBold)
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
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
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
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = CobaemWine
            )
        }
        LinearProgressIndicator(
            progress = { value / 100f },
            color = CobaemWine,
            trackColor = CobaemSurfaceSubtle,
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
        )
    }
}
