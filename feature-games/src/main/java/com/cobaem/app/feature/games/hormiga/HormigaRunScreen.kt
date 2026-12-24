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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cobaem.app.core.designsystem.CobaemTopBar
import com.cobaem.app.core.designsystem.R as DesignR
import com.cobaem.app.core.native.NativeBridge
import com.cobaem.app.feature.games.R as GamesR

/**
 * Port fiel de HormigaRun original con física, colisiones y récords 100% en C++17.
 */
@Composable
fun HormigaRunScreen(onBack: () -> Unit) {
    var playing by remember { mutableStateOf(false) }
    var gameOver by remember { mutableStateOf(false) }
    var score by remember { mutableIntStateOf(0) }
    var bestScore by remember { mutableIntStateOf(NativeBridge.getHighScore("hormiga_run")) }
    var antHeight by remember { mutableFloatStateOf(0f) }
    var obstacleX by remember { mutableFloatStateOf(900f) }
    var gameRunId by remember { mutableIntStateOf(0) }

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

    fun restartGame() {
        NativeBridge.hormigaReset()
        score = 0
        antHeight = 0f
        obstacleX = 900f
        gameOver = false
        playing = true
        gameRunId++
    }

    LaunchedEffect(Unit) {
        restartGame()
    }

    // Loop de simulación sincronizado con VSync, delegando el paso físico a C++17.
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
        0.0f to Color(0xFFFFF5F5),
        0.76f to Color.White,
        0.76f to Color(0xFFF3ECEA),
        1.0f to Color(0xFFF3ECEA)
    )

    Scaffold(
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
                .pointerInput(gameOver, playing) {
                    detectTapGestures(
                        onPress = {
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
                .padding(horizontal = 12.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = DesignR.drawable.logo_cobaem),
                            contentDescription = "COBAEM",
                            modifier = Modifier.height(40.dp),
                            contentScale = ContentScale.Fit
                        )
                        Text(
                            text = "Easter egg - SAESC",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Image(
                            painter = painterResource(id = DesignR.drawable.logo_edomex),
                            contentDescription = "EDOMEX",
                            modifier = Modifier.height(40.dp),
                            contentScale = ContentScale.Fit
                        )
                    }
                    Text(
                        text = "Toca la pantalla para saltar. Mantén presionado para un salto más alto.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                shadowElevation = 4.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Cabecera del marcador
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "HORMIGA RUN",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Puntos: $score  |  Récord: $bestScore",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

                    // Área del juego
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(250.dp)
                            .background(gameBg)
                            .clip(RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp))
                    ) {
                        // Línea de suelo
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .offset(y = (-48).dp)
                                .fillMaxWidth()
                                .height(3.dp)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.65f))
                        )

                        // Obstáculo (cactus)
                        Canvas(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .offset(x = obstacleX.dp, y = (-51).dp)
                                .size(width = 35.dp, height = 55.dp)
                        ) {
                            val obsBrush = Brush.horizontalGradient(
                                listOf(Color(0xFF1F4E3D), Color(0xFF2E6F4E), Color(0xFF163A2D))
                            )
                            drawRoundRect(
                                brush = obsBrush,
                                size = size,
                                cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                            )
                            drawCircle(
                                color = Color(0xFF1F4E3D),
                                radius = 9.dp.toPx(),
                                center = Offset(-4.dp.toPx(), 19.dp.toPx())
                            )
                            drawCircle(
                                color = Color(0xFF1F4E3D),
                                radius = 9.dp.toPx(),
                                center = Offset(size.width + 4.dp.toPx(), 34.dp.toPx())
                            )
                        }

                        // Mascota Hormiga
                        val antY = -51f - antHeight + if (!jumping) runningY else 0f
                        val antRot = if (!jumping) runningRotation else 0f
                        Image(
                            painter = painterResource(id = GamesR.drawable.hormiga_mascot),
                            contentDescription = "Hormiga",
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .offset(x = 32.dp, y = antY.dp)
                                .width(78.dp)
                                .rotate(antRot),
                            contentScale = ContentScale.Fit
                        )

                        if (gameOver) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color(0xE8FFFFFF)),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(16.dp)
                                ) {
                                    Text(
                                        text = "Juego terminado",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Puntuación: $score · Récord: $bestScore",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Button(onClick = { restartGame() }) {
                                        Text("Reintentar")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = onBack,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                ) { Text("Volver") }
                Button(
                    onClick = { restartGame() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                ) { Text("Reiniciar") }
            }
        }
    }
}
