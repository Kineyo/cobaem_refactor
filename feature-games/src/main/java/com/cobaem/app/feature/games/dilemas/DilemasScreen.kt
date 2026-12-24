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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.cobaem.app.core.designsystem.CobaemTopBar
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
                            "10s",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(Modifier.width(4.dp))
                        Switch(
                            checked = timerEnabled,
                            onCheckedChange = { timerEnabled = it }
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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatBar("Empatía", empatia)
                    StatBar("Justicia", justicia)
                    StatBar("Bienestar", bienestar)
                }
            }

            if (timerEnabled && !finished) {
                Text(
                    text = "Tiempo restante: ${secondsLeft}s",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            Spacer(Modifier.height(4.dp))

            if (finished) {
                val style = NativeBridge.evaluateDilemaStyle(empatia, justicia, bienestar)
                val desc = NativeBridge.evaluateDilemaDescription(style)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Tu estilo de decisión fue:", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = style,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (desc.isNotBlank()) {
                            Text(desc, style = MaterialTheme.typography.bodyMedium)
                        }
                        Spacer(Modifier.height(6.dp))
                        Button(onClick = {
                            index = 0
                            empatia = 50
                            justicia = 50
                            bienestar = 50
                            recorded = false
                        }) { Text("Jugar otra vez") }
                    }
                }
            } else {
                val d = dilemas[index]
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(index) {
                            var totalDrag = 0f
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    if (totalDrag > 90f) choose(right = true)
                                    else if (totalDrag < -90f) choose(right = false)
                                    totalDrag = 0f
                                },
                                onHorizontalDrag = { _, dragAmount -> totalDrag += dragAmount }
                            )
                        },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shadowElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "Dilema ${index + 1} de ${dilemas.size} · Desliza o elige",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(d.texto, style = MaterialTheme.typography.titleLarge)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = { choose(right = false) },
                                modifier = Modifier.weight(1f)
                            ) { Text(d.izq) }
                            Button(
                                onClick = { choose(right = true) },
                                modifier = Modifier.weight(1f)
                            ) { Text(d.der) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBar(label: String, value: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text("$value%", style = MaterialTheme.typography.labelMedium)
        }
        LinearProgressIndicator(
            progress = { value / 100f },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
        )
    }
}
