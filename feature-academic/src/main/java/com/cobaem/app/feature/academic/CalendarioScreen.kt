package com.cobaem.app.feature.academic

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ZoomOutMap
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.cobaem.app.core.designsystem.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun CalendarioScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var renderer by remember { mutableStateOf<PdfRenderer?>(null) }
    var pfd by remember { mutableStateOf<ParcelFileDescriptor?>(null) }
    var pageCount by remember { mutableIntStateOf(0) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { renderer?.close() }
            runCatching { pfd?.close() }
        }
    }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            runCatching {
                val legacyFile = File(context.cacheDir, "calendario_cobaem.pdf")
                if (legacyFile.exists()) {
                    legacyFile.delete()
                }
                val outFile = File(context.cacheDir, "calendario_cobaem_26_27.pdf")
                if (!outFile.exists() || outFile.length() == 0L) {
                    context.assets.open("calendario.pdf").use { input ->
                        outFile.outputStream().use { output -> input.copyTo(output) }
                    }
                }
                val fd = ParcelFileDescriptor.open(outFile, ParcelFileDescriptor.MODE_READ_ONLY)
                val r = PdfRenderer(fd)
                pfd = fd
                renderer = r
                pageCount = r.pageCount
            }.onFailure {
                errorMsg = it.message ?: "No se pudo abrir calendario.pdf"
            }
        }
    }

    Scaffold(
        containerColor = CobaemCanvas,
        topBar = {
            CobaemTopBar(
                title = "Calendario Escolar",
                subtitle = if (pageCount > 0) "$pageCount página(s) · Pellizca para zoom" else "Cargando PDF...",
                onBack = onBack,
                actions = {
                    if (scale > 1f) {
                        IconButton(
                            onClick = {
                                scale = 1f
                                offset = Offset.Zero
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ZoomOutMap,
                                contentDescription = "Restablecer zoom",
                                tint = CobaemOnWine
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CobaemCanvas)
                .padding(padding)
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val nextScale = (scale * zoom).coerceIn(1f, 3.5f)
                        scale = nextScale
                        offset = if (nextScale > 1f) {
                            Offset(
                                x = (offset.x + pan.x).coerceIn(-600f, 600f),
                                y = (offset.y + pan.y).coerceIn(-600f, 600f)
                            )
                        } else {
                            Offset.Zero
                        }
                    }
                }
        ) {
            val activeRenderer = renderer
            when {
                errorMsg != null -> {
                    CobaemEmptyState(
                        icon = Icons.Rounded.CalendarMonth,
                        title = "No se pudo cargar el calendario",
                        subtitle = errorMsg!!,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(16.dp)
                    )
                }
                activeRenderer == null -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = CobaemWine
                    )
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offset.x
                                translationY = offset.y
                            },
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(pageCount) { index ->
                            PdfPageItem(renderer = activeRenderer, index = index, total = pageCount)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PdfPageItem(renderer: PdfRenderer, index: Int, total: Int) {
    var bitmap by remember(index) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(renderer, index) {
        withContext(Dispatchers.IO) {
            val bmp = synchronized(renderer) {
                renderer.openPage(index).use { page ->
                    val targetWidth = 1400
                    val targetHeight = (page.height.toFloat() / page.width.toFloat() * targetWidth)
                        .toInt()
                        .coerceAtLeast(1)
                    val out = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
                    out.eraseColor(android.graphics.Color.WHITE)
                    page.render(out, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    out
                }
            }
            bitmap = bmp
        }
    }

    CobaemCard(
        shape = RoundedCornerShape(10.dp),
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CobaemSurfaceSubtle)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Calendario Escolar 2026–2027",
                style = MaterialTheme.typography.labelSmall,
                color = CobaemTextSecondary
            )
            Text(
                text = "Página ${index + 1} de $total",
                style = MaterialTheme.typography.labelSmall,
                color = CobaemWine
            )
        }
        HorizontalDivider(color = CobaemDivider, thickness = 1.dp)
        val b = bitmap
        if (b != null) {
            Image(
                bitmap = b.asImageBitmap(),
                contentDescription = "Página ${index + 1} del calendario",
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White),
                contentScale = ContentScale.FillWidth
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .background(CobaemSurface),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = CobaemWine)
            }
        }
    }
}
