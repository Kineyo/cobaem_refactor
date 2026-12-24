package com.cobaem.app.feature.games.reflejo

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cobaem.app.core.designsystem.*
import com.cobaem.app.core.native.NativeBridge
import kotlinx.coroutines.delay
import org.json.JSONObject
import kotlin.random.Random

private data class RoundChallenge(
    val tipo: String,
    val prompt: String,
    val hint: String,
    val inkColor: Color,
    val options: List<String>,
    val correct: String
)

private fun newChallenge(seed: Int, difficulty: Int): RoundChallenge {
    val raw = NativeBridge.reflejoGenerateChallengeJson(seed, difficulty)
    return runCatching {
        val o = JSONObject(raw)
        val hex = o.optString("inkColor", "#FFFFFF")
        val ink = runCatching { Color(AndroidColor.parseColor(hex)) }.getOrDefault(CobaemOnWine)
        RoundChallenge(
            tipo = o.optString("tipo", "math"),
            prompt = o.optString("prompt", "1 + 1 = ?"),
            hint = o.optString("hint", ""),
            inkColor = ink,
            options = listOf(o.optString("opt1", "2"), o.optString("opt2", "3")),
            correct = o.optString("correct", "2")
        )
    }.getOrElse {
        RoundChallenge("math", "2 + 2 = ?", "", CobaemOnWine, listOf("4", "5"), "4")
    }
}

@Composable
fun ReflejoScreen(onBack: () -> Unit) {
    var seed by remember { mutableIntStateOf(Random.nextInt(1, 100000)) }
    var p1Score by remember { mutableIntStateOf(0) }
    var p2Score by remember { mutableIntStateOf(0) }
    var p1Locked by remember { mutableStateOf(false) }
    var p2Locked by remember { mutableStateOf(false) }
    var matchRecorded by remember { mutableStateOf(false) }

    val challenge = remember(seed) { newChallenge(seed, maxOf(p1Score, p2Score)) }
    val winner = when {
        p1Score >= 10 -> "Jugador 1"
        p2Score >= 10 -> "Jugador 2"
        else -> null
    }

    LaunchedEffect(winner) {
        if (winner != null && !matchRecorded) {
            matchRecorded = true
            val plays = NativeBridge.getHighScore("reflejo_2p") + 1
            NativeBridge.submitScore("reflejo_2p", plays, "{\"lastWinner\":\"$winner\"}")
        }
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

    fun reset() {
        p1Score = 0
        p2Score = 0
        p1Locked = false
        p2Locked = false
        matchRecorded = false
        seed = Random.nextInt(1, 100000)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PlayerHalf(
            label = "Jugador 2",
            score = p2Score,
            locked = p2Locked,
            winner = winner,
            challenge = challenge,
            bgColor = CobaemCharcoal,
            panelColor = CobaemCharcoalDark,
            mutedColor = CobaemCharcoalMuted,
            rotated = true,
            onAnswer = { answer(2, it) },
            onReset = ::reset,
            modifier = Modifier.weight(1f)
        )
        HorizontalDivider(thickness = 3.dp, color = CobaemSurface)
        PlayerHalf(
            label = "Jugador 1",
            score = p1Score,
            locked = p1Locked,
            winner = winner,
            challenge = challenge,
            bgColor = CobaemWine,
            panelColor = CobaemWineDark,
            mutedColor = CobaemOnWineMuted,
            rotated = false,
            onAnswer = { answer(1, it) },
            onReset = ::reset,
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
    panelColor: Color,
    mutedColor: Color,
    rotated: Boolean,
    onAnswer: (String) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null
) {
    val modeLabel = when (challenge.tipo) {
        "mayor" -> "COMPARACIÓN"
        "stroop" -> "STROOP"
        else -> "CÁLCULO"
    }
    val activeBg = if (locked) CobaemLockedSurface else bgColor

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(activeBg)
            .graphicsLayer { rotationZ = if (rotated) 180f else 0f }
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "$label · $score / 10",
                color = CobaemOnWine,
                style = MaterialTheme.typography.titleMedium
            )
            if (winner != null) {
                Text(
                    text = "Ganó: $winner",
                    color = CobaemOnWine,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = onReset,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CobaemSurface,
                            contentColor = bgColor
                        )
                    ) { Text("Reiniciar", fontWeight = FontWeight.Bold) }
                    if (onBack != null) {
                        OutlinedButton(
                            onClick = onBack,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CobaemOnWine),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = panelColor,
                                contentColor = CobaemOnWine
                            )
                        ) { Text("Salir", fontWeight = FontWeight.SemiBold) }
                    }
                }
            } else {
                Text(
                    text = modeLabel,
                    color = mutedColor,
                    style = MaterialTheme.typography.labelSmall
                )
                val promptBoxColor = when {
                    locked -> CobaemLockedSurface
                    challenge.tipo == "stroop" -> CobaemSurface
                    else -> panelColor
                }
                Surface(
                    color = promptBoxColor,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = if (locked) "Bloqueado 1s" else challenge.prompt,
                        color = if (locked) CobaemOnWine else challenge.inkColor,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                    )
                }
                if (challenge.hint.isNotBlank() && !locked) {
                    Text(
                        text = challenge.hint,
                        color = mutedColor,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    challenge.options.forEach { opt ->
                        Button(
                            onClick = { onAnswer(opt) },
                            enabled = !locked,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CobaemSurface,
                                contentColor = bgColor,
                                disabledContainerColor = CobaemSurfaceSubtle,
                                disabledContentColor = CobaemTextMuted
                            ),
                            modifier = Modifier
                                .widthIn(min = 112.dp)
                                .height(48.dp)
                        ) {
                            Text(
                                text = opt,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
