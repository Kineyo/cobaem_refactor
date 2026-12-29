package com.cobaem.app.feature.academic

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.cobaem.app.core.designsystem.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

private val ZOOM_STEPS = listOf(1.0f, 1.5f, 2.0f, 2.5f)

@Composable
fun CalendarioScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val renderLock = remember { Any() }
    val isClosed = remember { AtomicBoolean(false) }

    var renderer by remember { mutableStateOf<PdfRenderer?>(null) }
    var pfd by remember { mutableStateOf<ParcelFileDescriptor?>(null) }
    var pageCount by remember { mutableIntStateOf(0) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var zoomIndex by remember { mutableIntStateOf(0) }

    val zoom = ZOOM_STEPS[zoomIndex]
    val screenWidthDp = LocalConfiguration.current.screenWidthDp.dp
    val hScroll = rememberScrollState()

    DisposableEffect(Unit) {
        onDispose {
            synchronized(renderLock) {
                isClosed.set(true)
                runCatching { renderer?.close() }
                runCatching { pfd?.close() }
                renderer = null
                pfd = null
            }
        }
    }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            runCatching {
                val legacyFile = File(context.cacheDir, "calendario_cobaem.pdf")
                if (legacyFile.exists()) legacyFile.delete()
                val outFile = File(context.cacheDir, "calendario_cobaem_26_27.pdf")
                if (!outFile.exists() || outFile.length() == 0L) {
                    context.assets.open("calendario.pdf").use { input ->
                        outFile.outputStream().use { output -> input.copyTo(output) }
                    }
                }
                val fd = ParcelFileDescriptor.open(outFile, ParcelFileDescriptor.MODE_READ_ONLY)
                val r = PdfRenderer(fd)
                synchronized(renderLock) {
                    if (isClosed.get()) {
                        r.close()
                        fd.close()
                    } else {
                        pfd = fd
                        renderer = r
                        pageCount = r.pageCount
                    }
                }
            }.onFailure {
                errorMsg = it.message ?: "No se pudo abrir calendario.pdf"
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CobaemTopBar(
                title = "Calendario Escolar",
                subtitle = if (pageCount > 0) "$pageCount páginas" else "Cargando PDF...",
                onBack = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(top = padding.calculateTopPadding())
        ) {
            if (pageCount > 0 && errorMsg == null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CobaemSurfaceElevated)
                        .padding(horizontal = CobaemSpacing.Sm, vertical = CobaemSpacing.Xs),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Zoom",
                        style = MaterialTheme.typography.labelLarge,
                        color = CobaemTextSecondary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(CobaemSpacing.Xs)
                    ) {
                        IconButton(
                            onClick = { if (zoomIndex > 0) zoomIndex-- },
                            enabled = zoomIndex > 0,
                            modifier = Modifier.size(CobaemSpacing.TouchTarget)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Remove,
                                contentDescription = "Alejar",
                                tint = if (zoomIndex > 0) CobaemTextPrimary else CobaemTextMuted
                            )
                        }
                        TextButton(
                            onClick = { zoomIndex = 0 },
                            colors = ButtonDefaults.textButtonColors(contentColor = CobaemGold),
                            modifier = Modifier.heightIn(min = CobaemSpacing.TouchTarget)
                        ) {
                            Text(
                                text = "${(zoom * 100).toInt()}%",
                                style = MaterialTheme.typography.labelLarge.tabular()
                            )
                        }
                        IconButton(
                            onClick = { if (zoomIndex < ZOOM_STEPS.lastIndex) zoomIndex++ },
                            enabled = zoomIndex < ZOOM_STEPS.lastIndex,
                            modifier = Modifier.size(CobaemSpacing.TouchTarget)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Acercar",
                                tint = if (zoomIndex < ZOOM_STEPS.lastIndex) CobaemTextPrimary else CobaemTextMuted
                            )
                        }
                    }
                }
                HorizontalDivider(color = CobaemDivider, thickness = 1.dp)
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = {
                                zoomIndex = if (zoomIndex == 0) 1 else 0
                            }
                        )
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
                                .padding(CobaemSpacing.Sm)
                        )
                    }
                    activeRenderer == null -> {
                        CircularProgressIndicator(
                            modifier = Modifier.align(Alignment.Center),
                            color = CobaemGold
                        )
                    }
                    else -> {
                        val contentWidth = (screenWidthDp - CobaemSpacing.Sm * 2) * zoom
                        val outerScroll = if (zoom > 1f) Modifier.horizontalScroll(hScroll) else Modifier
                        val listWidth = if (zoom > 1f) contentWidth + CobaemSpacing.Sm * 2 else screenWidthDp
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .then(outerScroll)
                        ) {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .width(listWidth),
                                contentPadding = PaddingValues(
                                    top = CobaemSpacing.Sm,
                                    bottom = padding.calculateBottomPadding() + CobaemSpacing.Md,
                                    start = CobaemSpacing.Sm,
                                    end = CobaemSpacing.Sm
                                ),
                                verticalArrangement = Arrangement.spacedBy(CobaemSpacing.Sm)
                            ) {
                                items(pageCount, key = { it }) { index ->
                                    Box(modifier = Modifier.width(contentWidth)) {
                                        PdfPageItem(
                                            renderer = activeRenderer,
                                            renderLock = renderLock,
                                            isClosed = isClosed,
                                            index = index,
                                            total = pageCount
                                        )
                                    }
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
private fun PdfPageItem(
    renderer: PdfRenderer,
    renderLock: Any,
    isClosed: AtomicBoolean,
    index: Int,
    total: Int
) {
    var bitmap by remember(renderer, index) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(renderer, index) {
        val rendered = withContext(Dispatchers.IO) {
            synchronized(renderLock) {
                if (isClosed.get()) return@synchronized null
                runCatching {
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
                }.getOrNull()
            }
        }
        bitmap = rendered
    }

    CobaemCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CobaemSurfaceSubtle)
                .padding(horizontal = CobaemSpacing.Sm, vertical = CobaemSpacing.Xs),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Calendario Escolar",
                style = MaterialTheme.typography.labelSmall,
                color = CobaemTextSecondary
            )
            Text(
                text = "Página ${index + 1} de $total",
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = CobaemGold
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
                    .height(224.dp)
                    .background(CobaemSurface),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = CobaemGold)
            }
        }
    }
}
