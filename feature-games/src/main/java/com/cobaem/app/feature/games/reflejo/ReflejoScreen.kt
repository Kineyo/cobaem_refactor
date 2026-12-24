package com.cobaem.app.feature.games.reflejo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.cobaem.app.core.native.NativeBridge
import kotlinx.coroutines.delay
import kotlin.random.Random

private data class RoundChallenge(
    val prompt: String,
    val options: List<String>,
    val correct: String
)

private fun newChallenge(seed: Int, difficulty: Int): RoundChallenge {
    val pair = NativeBridge.generateMathPair(seed, difficulty)
    val a = pair[0]
    val b = pair[1]
    val op = if (pair[2] == 0) "+" else "-"
    val correct = pair[3]
    val wrong = correct + if (seed % 2 == 0) 2 else -1
    val options = listOf(correct.toString(), wrong.toString()).shuffled(Random(seed))
    return RoundChallenge("$a $op $b = ?", options, correct.toString())
}

@Composable
fun ReflejoScreen(onBack: () -> Unit) {
    var seed by remember { mutableIntStateOf(Random.nextInt(1, 100000)) }
    var p1Score by remember { mutableIntStateOf(0) }
    var p2Score by remember { mutableIntStateOf(0) }
    var p1Locked by remember { mutableStateOf(false) }
    var p2Locked by remember { mutableStateOf(false) }

    val challenge = remember(seed) { newChallenge(seed, maxOf(p1Score, p2Score)) }
    val winner = when {
        p1Score >= 10 -> "Jugador 1"
        p2Score >= 10 -> "Jugador 2"
        else -> null
    }

    LaunchedEffect(p1Locked) {
        if (p1Locked) { delay(1000); p1Locked = false }
    }
    LaunchedEffect(p2Locked) {
        if (p2Locked) { delay(1000); p2Locked = false }
    }

    fun answer(player: Int, value: String) {
        if (winner != null) return
        if (player == 1 && p1Locked) return
        if (player == 2 && p2Locked) return
        if (value == challenge.correct) {
            if (player == 1) p1Score++ else p2Score++
            seed = Random.nextInt(1, 100000)
        } else {
            if (player == 1) { p1Score = (p1Score - 1).coerceAtLeast(0); p1Locked = true }
            else { p2Score = (p2Score - 1).coerceAtLeast(0); p2Locked = true }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PlayerHalf(
            label = "Jugador 2",
            score = p2Score,
            locked = p2Locked,
            winner = winner,
            challenge = challenge,
            bgColor = Color(0xFF1F3B4D),
            rotated = true,
            onAnswer = { answer(2, it) },
            onReset = { p1Score = 0; p2Score = 0; seed = Random.nextInt(1, 100000) },
            modifier = Modifier.weight(1f)
        )
        HorizontalDivider(thickness = 2.dp, color = Color.White)
        PlayerHalf(
            label = "Jugador 1",
            score = p1Score,
            locked = p1Locked,
            winner = winner,
            challenge = challenge,
            bgColor = Color(0xFF6B1D2F),
            rotated = false,
            onAnswer = { answer(1, it) },
            onReset = { p1Score = 0; p2Score = 0; seed = Random.nextInt(1, 100000) },
            onBack = onBack,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun PlayerHalf(
    label: String,
    score: Int,
    locked: Boolean,
    winner: String?,
    challenge: RoundChallenge,
    bgColor: Color,
    rotated: Boolean,
    onAnswer: (String) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(if (locked) Color.DarkGray else bgColor)
            .graphicsLayer { rotationZ = if (rotated) 180f else 0f }
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("$label: $score / 10", color = Color.White, style = MaterialTheme.typography.titleMedium)
            if (winner != null) {
                Text("Ganó: $winner", color = Color.White, style = MaterialTheme.typography.headlineMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onClick = onReset) { Text("Reiniciar") }
                    if (onBack != null) OutlinedButton(onClick = onBack) { Text("Salir") }
                }
            } else {
                Text(
                    if (locked) "Bloqueado 1s" else challenge.prompt,
                    color = Color.White,
                    style = MaterialTheme.typography.headlineLarge
                )
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    challenge.options.forEach { opt ->
                        Button(onClick = { onAnswer(opt) }, enabled = !locked) {
                            Text(opt, style = MaterialTheme.typography.titleLarge)
                        }
                    }
                }
            }
        }
    }
}
