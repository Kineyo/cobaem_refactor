package com.cobaem.app.feature.academic

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cobaem.app.core.data.AlumnoPerfil
import com.cobaem.app.core.data.CobaemRepository
import com.cobaem.app.core.data.DateInputValidator
import com.cobaem.app.core.designsystem.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun AutoLoginScreen(
    onGoDashboard: () -> Unit,
    onGoLogin: () -> Unit
) {
    val context = LocalContext.current
    val repo = remember { CobaemRepository.getInstance(context) }

    LaunchedEffect(Unit) {
        val shouldEnterDashboard = withContext(Dispatchers.IO) {
            repo.isGuestSessionActive() || repo.hasSavedSession() || repo.hasOfflineData()
        }
        if (shouldEnterDashboard) {
            onGoDashboard()
        } else {
            onGoLogin()
        }
    }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(CobaemSpacing.Sm)
            ) {
                CircularProgressIndicator(color = CobaemGold)
                Text(
                    text = "Abriendo portal del estudiante...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CobaemTextSecondary
                )
            }
        }
    }
}

@Composable
fun LoginEstudianteScreen(
    onLoginSuccess: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val repo = remember { CobaemRepository.getInstance(context) }
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    val diaFocus = remember { FocusRequester() }
    val mesFocus = remember { FocusRequester() }
    val anioFocus = remember { FocusRequester() }

    var hasSavedAccount by remember { mutableStateOf(false) }
    var savedMatricula by remember { mutableStateOf("") }
    var ownerPerfil by remember { mutableStateOf<AlumnoPerfil?>(null) }
    var ownerAvatarBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var showForgetDialog by remember { mutableStateOf(false) }

    var matricula by remember { mutableStateOf("") }
    var dia by remember { mutableStateOf("") }
    var mes by remember { mutableStateOf("") }
    var anio by remember { mutableStateOf("") }
    var loadingMode by remember { mutableStateOf<String?>(null) } // "owner" | "guest" | null
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val loading = loadingMode != null
    val fieldColors = cobaemOutlinedTextFieldColors()

    LaunchedEffect(Unit) {
        val loaded = withContext(Dispatchers.IO) {
            val saved = repo.hasSavedSession() || repo.hasOfflineData()
            val mat = repo.getSavedMatricula().orEmpty()
            val perfil = if (saved) repo.loadOwnerDashboard() else null
            val bmp = perfil?.fotoEfectivaPath?.takeIf { it.isNotBlank() }?.let { p ->
                val f = File(p)
                if (f.exists()) BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap() else null
            }
            Triple(saved, mat, Pair(perfil, bmp))
        }
        hasSavedAccount = loaded.first
        savedMatricula = loaded.second
        ownerPerfil = loaded.third.first
        ownerAvatarBitmap = loaded.third.second
    }

    fun validateForm(): Boolean {
        if (matricula.isBlank()) {
            errorMsg = "Ingresa tu matrícula o número de cuenta."
            return false
        }
        val dateErr = DateInputValidator.validateBirthDate(dia, mes, anio)
        if (dateErr != null) {
            errorMsg = dateErr
            return false
        }
        return true
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CobaemTopBar(
                title = "Acceso Estudiante",
                subtitle = if (hasSavedAccount) "Cuenta guardada o Modo Invitado" else "Inicio de sesión SIADES",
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
                .padding(CobaemSpacing.Sm),
            verticalArrangement = Arrangement.spacedBy(CobaemSpacing.Sm)
        ) {
            InstitutionalHeader(showBanner = false)

            if (hasSavedAccount) {
                val perfil = ownerPerfil
                CobaemBandedCard(headerTitle = "Cuenta Guardada") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(CobaemSpacing.Sm),
                        verticalArrangement = Arrangement.spacedBy(CobaemSpacing.Sm)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(CobaemSpacing.Sm)
                        ) {
                            val bmp = ownerAvatarBitmap
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp,
                                    contentDescription = "Foto de cuenta guardada",
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .border(2.dp, CobaemGold, CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(CobaemWine),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Person,
                                        contentDescription = null,
                                        tint = CobaemOnWine,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(CobaemSpacing.Micro)
                            ) {
                                Text(
                                    text = perfil?.nombreMostrado?.ifBlank { "Estudiante COBAEM" } ?: "Estudiante COBAEM",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CobaemTextPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Matrícula: ${perfil?.matricula?.ifBlank { savedMatricula }.orEmpty()}",
                                    style = MaterialTheme.typography.bodySmall.tabular(),
                                    color = CobaemTextSecondary
                                )
                                if (perfil != null && (perfil.semestre.isNotBlank() || perfil.grupoActual.isNotBlank())) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(CobaemSpacing.Xs)) {
                                        if (perfil.semestre.isNotBlank()) {
                                            CobaemStatusPill(
                                                text = "Sem ${perfil.semestre}",
                                                containerColor = CobaemGoldSoft,
                                                contentColor = CobaemGold,
                                                borderColor = CobaemGradeYellowBorder
                                            )
                                        }
                                        if (perfil.grupoActual.isNotBlank()) {
                                            CobaemStatusPill(
                                                text = perfil.grupoActual,
                                                containerColor = CobaemSurface,
                                                contentColor = CobaemTextSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                if (loading) return@Button
                                loadingMode = "resume"
                                scope.launch {
                                    repo.resumeOwnerSession()
                                    loadingMode = null
                                    onLoginSuccess()
                                }
                            },
                            enabled = !loading,
                            shape = MaterialTheme.shapes.medium,
                            colors = cobaemPrimaryButtonColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(CobaemSpacing.TouchTarget)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Login, contentDescription = null)
                            Spacer(Modifier.width(CobaemSpacing.Xs))
                            Text("Entrar a esta cuenta")
                        }

                        OutlinedButton(
                            onClick = { showForgetDialog = true },
                            enabled = !loading,
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, CobaemGradeFailBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = CobaemGradeFailSoft,
                                contentColor = CobaemGradeFail
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(CobaemSpacing.TouchTarget)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(CobaemSpacing.Xs))
                            Text("Olvidar cuenta guardada")
                        }
                    }
                }
            }

            CobaemBandedCard(
                headerTitle = if (hasSavedAccount) "Modo Invitado" else "Acceso SIADES",
                headerColor = if (hasSavedAccount) CobaemCharcoal else CobaemWine
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(CobaemSpacing.Sm),
                    verticalArrangement = Arrangement.spacedBy(CobaemSpacing.Sm)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(CobaemSpacing.Micro)) {
                        Text(
                            text = if (hasSavedAccount) {
                                "Consultar otra cuenta sin guardarla"
                            } else {
                                "Ingresa con tus datos escolares"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = CobaemTextPrimary
                        )
                        Text(
                            text = if (hasSavedAccount) {
                                "Usa una base temporal en memoria. No se guardan credenciales ni se modifica la cuenta titular."
                            } else {
                                "Tus credenciales y sesión se cifran localmente con Android Keystore para consultar tus datos offline, o usa Modo Invitado."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = CobaemTextSecondary
                        )
                    }

                    OutlinedTextField(
                        value = matricula,
                        onValueChange = { matricula = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Matrícula / No. de Cuenta") },
                        leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { diaFocus.requestFocus() }
                        ),
                        colors = fieldColors,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(CobaemSpacing.Xs)) {
                        Text(
                            text = "Fecha de nacimiento (contraseña SIADES)",
                            style = MaterialTheme.typography.labelMedium,
                            color = CobaemTextSecondary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(CobaemSpacing.Xs)
                        ) {
                            OutlinedTextField(
                                value = dia,
                                onValueChange = {
                                    val digits = it.filter { ch -> ch.isDigit() }
                                    if (digits.length <= 2) {
                                        dia = digits
                                        if (digits.length == 2) mesFocus.requestFocus()
                                    }
                                },
                                label = { Text("DD") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Next
                                ),
                                keyboardActions = KeyboardActions(
                                    onNext = { mesFocus.requestFocus() }
                                ),
                                colors = fieldColors,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .weight(1f)
                                    .focusRequester(diaFocus)
                            )
                            OutlinedTextField(
                                value = mes,
                                onValueChange = {
                                    val digits = it.filter { ch -> ch.isDigit() }
                                    if (digits.length <= 2) {
                                        mes = digits
                                        if (digits.length == 2) anioFocus.requestFocus()
                                    }
                                },
                                label = { Text("MM") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Next
                                ),
                                keyboardActions = KeyboardActions(
                                    onNext = { anioFocus.requestFocus() }
                                ),
                                colors = fieldColors,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .weight(1f)
                                    .focusRequester(mesFocus)
                            )
                            OutlinedTextField(
                                value = anio,
                                onValueChange = {
                                    val digits = it.filter { ch -> ch.isDigit() }
                                    if (digits.length <= 4) anio = digits
                                },
                                label = { Text("AAAA") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = { focusManager.clearFocus() }
                                ),
                                colors = fieldColors,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .weight(1.3f)
                                    .focusRequester(anioFocus)
                            )
                        }
                    }

                    if (!errorMsg.isNullOrBlank()) {
                        CobaemNoticeBanner(
                            text = errorMsg!!,
                            isError = true
                        )
                    }

                    if (!hasSavedAccount) {
                        Button(
                            onClick = {
                                focusManager.clearFocus()
                                if (!validateForm()) return@Button
                                errorMsg = null
                                loadingMode = "owner"
                                scope.launch {
                                    val res = repo.loginAndSync(matricula, dia, mes, anio)
                                    loadingMode = null
                                    if (res.isSuccess) {
                                        onLoginSuccess()
                                    } else {
                                        errorMsg = res.exceptionOrNull()?.message ?: "No se pudo iniciar sesión."
                                    }
                                }
                            },
                            enabled = !loading,
                            shape = MaterialTheme.shapes.medium,
                            colors = cobaemPrimaryButtonColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(CobaemSpacing.TouchTarget)
                        ) {
                            if (loadingMode == "owner") {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = CobaemOnWine
                                )
                                Spacer(Modifier.width(CobaemSpacing.Xs))
                                Text("Validando perfil SIADES...")
                            } else {
                                Icon(Icons.AutoMirrored.Rounded.Login, contentDescription = null)
                                Spacer(Modifier.width(CobaemSpacing.Xs))
                                Text("Iniciar Sesión")
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                focusManager.clearFocus()
                                if (!validateForm()) return@OutlinedButton
                                errorMsg = null
                                loadingMode = "guest"
                                scope.launch {
                                    val res = repo.loginAsGuest(matricula, dia, mes, anio)
                                    loadingMode = null
                                    if (res.isSuccess) {
                                        onLoginSuccess()
                                    } else {
                                        errorMsg = res.exceptionOrNull()?.message
                                            ?: "No se pudo abrir el Modo Invitado."
                                    }
                                }
                            },
                            enabled = !loading,
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, CobaemBorderStrong),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = CobaemSurface,
                                contentColor = CobaemTextPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(CobaemSpacing.TouchTarget)
                        ) {
                            if (loadingMode == "guest") {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = CobaemGold
                                )
                                Spacer(Modifier.width(CobaemSpacing.Xs))
                                Text("Consultando invitado...")
                            } else {
                                Icon(Icons.Rounded.PersonOutline, contentDescription = null)
                                Spacer(Modifier.width(CobaemSpacing.Xs))
                                Text("Modo Invitado (sin guardar)")
                            }
                        }
                    } else {
                        Button(
                            onClick = {
                                focusManager.clearFocus()
                                if (!validateForm()) return@Button
                                errorMsg = null
                                loadingMode = "guest"
                                scope.launch {
                                    val res = repo.loginAsGuest(matricula, dia, mes, anio)
                                    loadingMode = null
                                    if (res.isSuccess) {
                                        onLoginSuccess()
                                    } else {
                                        errorMsg = res.exceptionOrNull()?.message
                                            ?: "No se pudo abrir el Modo Invitado."
                                    }
                                }
                            },
                            enabled = !loading,
                            shape = MaterialTheme.shapes.medium,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CobaemCharcoal,
                                contentColor = CobaemOnWine,
                                disabledContainerColor = CobaemSurfaceSubtle,
                                disabledContentColor = CobaemTextMuted
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(CobaemSpacing.TouchTarget)
                        ) {
                            if (loadingMode == "guest") {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = CobaemOnWine
                                )
                                Spacer(Modifier.width(CobaemSpacing.Xs))
                                Text("Consultando datos temporales...")
                            } else {
                                Icon(Icons.Rounded.PersonOutline, contentDescription = null)
                                Spacer(Modifier.width(CobaemSpacing.Xs))
                                Text("Entrar en Modo Invitado")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForgetDialog) {
        AlertDialog(
            onDismissRequest = { showForgetDialog = false },
            containerColor = CobaemSurfaceOverlay,
            titleContentColor = CobaemTextPrimary,
            textContentColor = CobaemTextSecondary,
            shape = MaterialTheme.shapes.extraLarge,
            title = { Text("Olvidar cuenta guardada", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    "Se eliminarán las credenciales cifradas, la personalización y el caché offline de la cuenta titular en este dispositivo.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showForgetDialog = false
                        scope.launch {
                            repo.forgetOwnerAccount()
                            hasSavedAccount = false
                            ownerPerfil = null
                            ownerAvatarBitmap = null
                            savedMatricula = ""
                            errorMsg = null
                        }
                    },
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CobaemGradeFailSoft,
                        contentColor = CobaemGradeFail
                    ),
                    border = BorderStroke(1.dp, CobaemGradeFailBorder),
                    modifier = Modifier.heightIn(min = CobaemSpacing.TouchTarget)
                ) {
                    Text("Olvidar cuenta")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showForgetDialog = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = CobaemTextPrimary),
                    modifier = Modifier.heightIn(min = CobaemSpacing.TouchTarget)
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}
