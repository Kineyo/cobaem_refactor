package com.cobaem.app.feature.games.dilemas

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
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

@OptIn(ExperimentalMaterial3Api::class)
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

    val finished = index >= dilemas.size

    fun choose(right: Boolean) {
        if (finished) return
        val d = dilemas[index]
        if (right) {
            empatia = (empatia + d.ed).coerceIn(0, 100)
            justicia = (justicia + d.jd).coerceIn(0, 100)
            bienestar = (bienestar + d.bd).coerceIn(0, 100)
        } else {
            empatia = (empatia + d.ei).coerceIn(0, 100)
            justicia = (justicia + d.ji).coerceIn(0, 100)
            bienestar = (bienestar + d.bi).coerceIn(0, 100)
        }
        index++
        secondsLeft = 10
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
            TopAppBar(
                title = { Text("Dilemas en 10s") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Atrás") } },
                actions = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("10s", style = MaterialTheme.typography.labelMedium)
                        Switch(checked = timerEnabled, onCheckedChange = { timerEnabled = it })
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatBar("Empatía", empatia)
            StatBar("Justicia", justicia)
            StatBar("Bienestar", bienestar)

            if (timerEnabled && !finished) {
                Text("Tiempo: ${secondsLeft}s", style = MaterialTheme.typography.labelLarge)
            }

            Spacer(Modifier.height(8.dp))

            if (finished) {
                val style = NativeBridge.evaluateDilemaStyle(empatia, justicia, bienestar)
                ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Tu estilo de decisión fue:", style = MaterialTheme.typography.titleMedium)
                        Text(style, style = MaterialTheme.typography.headlineMedium)
                        Button(onClick = {
                            index = 0
                            empatia = 50
                            justicia = 50
                            bienestar = 50
                        }) { Text("Jugar otra vez") }
                    }
                }
            } else {
                val d = dilemas[index]
                ElevatedCard(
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
                        }
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text("${index + 1}/${dilemas.size}", style = MaterialTheme.typography.labelMedium)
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
