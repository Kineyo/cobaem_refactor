package com.cobaem.app.feature.games.hormiga

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.cobaem.app.core.designsystem.*
import com.cobaem.app.core.designsystem.R as DesignR
import com.cobaem.app.core.native.NativeBridge
import com.cobaem.app.feature.games.R as GamesR
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Hormiga Run con física, colisiones y récords 100% en C++17.
 * Canvas ampliado a 288dp para nunca recortar el salto y pantalla "Toca para iniciar".
 */
@Composable
fun HormigaRunScreen(onBack: () -> Unit) {
    var started by remember { mutableStateOf(false) }
    var playing by remember { mutableStateOf(false) }
    var gameOver by remember { mutableStateOf(false) }
    var score by remember { mutableIntStateOf(0) }
    var bestScore by remember { mutableIntStateOf(0) }
    var antHeight by remember { mutableFloatStateOf(0f) }
    var obstacleX by remember { mutableFloatStateOf(900f) }
    var gameRunId by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        bestScore = withContext(Dispatchers.IO) { NativeBridge.getHighScore("hormiga_run") }
    }

    val jumping = antHeight > 0f
    val infiniteTransition = rememberInfiniteTransition(label = "antRun")
    val runningY by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = -3f,
        animationSpec = infiniteRepeatable(
            animation = tween(180, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "runY"
    )
    val runningRotation by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(180, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "runRot"
    )

    fun startOrRestartGame() {
        NativeBridge.hormigaReset()
        score = 0
        antHeight = 0f
        obstacleX = 900f
        gameOver = false
        started = true
        playing = true
        gameRunId++
    }

    LaunchedEffect(playing, gameRunId) {
        if (!playing) return@LaunchedEffect
        var lastMs = withFrameMillis { it }
        while (playing) {
            val nowMs = withFrameMillis { it }
            val dtMs = (nowMs - lastMs).coerceIn(0L, 50L).toFloat()
            lastMs = nowMs

            val state = NativeBridge.hormigaStep(dtMs)
            antHeight = state[0]
            obstacleX = state[1]
            score = state[3].toInt()
            playing = state[4] > 0.5f
            val nowGameOver = state[5] > 0.5f
            if (nowGameOver) {
                gameOver = true
                bestScore = NativeBridge.getHighScore("hormiga_run")
            }
        }
    }

    val gameBg = Brush.verticalGradient(
        0.0f to CobaemGameSky,
        0.82f to CobaemSurface,
        0.82f to CobaemGameGround,
        1.0f to CobaemGameGround
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CobaemTopBar(
                title = "Hormiga Run",
                subtitle = "Récord: $bestScore pts",
                onBack = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .pointerInput(started, gameOver, playing) {
                    detectTapGestures(
                        onPress = {
                            if (!started && !gameOver) {
                                startOrRestartGame()
                                return@detectTapGestures
                            }
                            if (!gameOver && playing) {
                                NativeBridge.hormigaJumpPress()
                            }
                            tryAwaitRelease()
                            if (playing) {
                                NativeBridge.hormigaJumpRelease()
                            }
                        }
                    )
                }
                .padding(CobaemSpacing.Sm),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(CobaemSpacing.Sm)
        ) {
            CobaemElevatedCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CobaemLogoPlate)
                        .padding(horizontal = CobaemSpacing.Sm, vertical = CobaemSpacing.Xs),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = DesignR.drawable.logo_cobaem),
                        contentDescription = "COBAEM",
                        modifier = Modifier.height(24.dp),
                        contentScale = ContentScale.Fit
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(CobaemSpacing.Xs)) {
                        CobaemStatusPill(
                            text = "Puntos: $score",
                            containerColor = CobaemWineDark,
                            contentColor = CobaemOnWine,
                            borderColor = CobaemWine
                        )
                        CobaemStatusPill(
                            text = "Récord: $bestScore",
                            containerColor = CobaemGoldSoft,
                            contentColor = CobaemGold,
                            borderColor = CobaemGradeYellowBorder
                        )
                    }
                    Image(
                        painter = painterResource(id = DesignR.drawable.logo_edomex),
                        contentDescription = "EDOMEX",
                        modifier = Modifier.height(24.dp),
                        contentScale = ContentScale.Fit
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(288.dp)
                        .background(gameBg)
                        .clip(RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp))
                ) {
                    // Línea de suelo sólida
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .offset(y = (-48).dp)
                            .fillMaxWidth()
                            .height(4.dp)
                            .background(CobaemGold)
                    )

                    // Obstáculo (cactus)
                    Canvas(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .offset(x = obstacleX.dp, y = (-52).dp)
                            .size(width = 36.dp, height = 56.dp)
                    ) {
                        val obsBrush = Brush.horizontalGradient(
                            listOf(CobaemCactusEdge, CobaemCactusMid, CobaemCactusDark)
                        )
                        drawRoundRect(
                            brush = obsBrush,
                            size = size,
                            cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                        )
                        drawCircle(
                            color = CobaemCactusEdge,
                            radius = 8.dp.toPx(),
                            center = Offset(-4.dp.toPx(), 20.dp.toPx())
                        )
                        drawCircle(
                            color = CobaemCactusEdge,
                            radius = 8.dp.toPx(),
                            center = Offset(size.width + 4.dp.toPx(), 34.dp.toPx())
                        )
                    }

                    // Mascota Hormiga (cabe íntegra incluso en el punto más alto del salto)
                    val antY = -52f - antHeight + if (!jumping && playing) runningY else 0f
                    val antRot = if (!jumping && playing) runningRotation else 0f
                    Image(
                        painter = painterResource(id = GamesR.drawable.hormiga_mascot),
                        contentDescription = "Hormiga",
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .offset(x = 32.dp, y = antY.dp)
                            .width(64.dp)
                            .rotate(antRot),
                        contentScale = ContentScale.Fit
                    )

                    if (!started && !gameOver) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(CobaemSpacing.Sm),
                            contentAlignment = Alignment.Center
                        ) {
                            CobaemDialogSurface(
                                modifier = Modifier.widthIn(max = 280.dp)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(CobaemSpacing.Xs),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(CobaemSpacing.Md)
                                ) {
                                    Text(
                                        text = "Toca para iniciar",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = CobaemGold,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "Mantén presionado para saltar más alto.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CobaemTextSecondary,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(Modifier.height(CobaemSpacing.Micro))
                                    Button(
                                        onClick = { startOrRestartGame() },
                                        shape = MaterialTheme.shapes.medium,
                                        colors = cobaemAccentButtonColors(),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(CobaemSpacing.TouchTarget)
                                    ) {
                                        Text("Comenzar")
                                    }
                                }
                            }
                        }
                    }

                    if (gameOver) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(CobaemSpacing.Sm),
                            contentAlignment = Alignment.Center
                        ) {
                            CobaemDialogSurface(
                                modifier = Modifier.widthIn(max = 280.dp)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(CobaemSpacing.Xs),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(CobaemSpacing.Md)
                                ) {
                                    Text(
                                        text = "Juego terminado",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = CobaemTextPrimary
                                    )
                                    Text(
                                        text = "Puntuación: $score · Récord: $bestScore",
                                        style = MaterialTheme.typography.bodyMedium.tabular(),
                                        color = CobaemGold
                                    )
                                    Spacer(Modifier.height(CobaemSpacing.Micro))
                                    Button(
                                        onClick = { startOrRestartGame() },
                                        shape = MaterialTheme.shapes.medium,
                                        colors = cobaemPrimaryButtonColors(),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(CobaemSpacing.TouchTarget)
                                    ) {
                                        Text("Reintentar")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Text(
                text = "Toca la pantalla para saltar. Mantén presionado para un salto más alto.",
                style = MaterialTheme.typography.bodySmall,
                color = CobaemTextSecondary,
                textAlign = TextAlign.Center
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CobaemSpacing.Sm)
            ) {
                OutlinedButton(
                    onClick = onBack,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, CobaemBorderStrong),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = CobaemSurface,
                        contentColor = CobaemTextPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(CobaemSpacing.TouchTarget)
                ) {
                    Text("Volver")
                }
                Button(
                    onClick = { startOrRestartGame() },
                    shape = MaterialTheme.shapes.medium,
                    colors = cobaemPrimaryButtonColors(),
                    modifier = Modifier
                        .weight(1f)
                        .height(CobaemSpacing.TouchTarget)
                ) {
                    Text(if (started) "Reiniciar" else "Iniciar")
                }
            }
        }
    }
}
