package com.cobaem.app.feature.academic

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cobaem.app.core.data.CobaemRepository
import com.cobaem.app.core.designsystem.*
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun AutoLoginScreen(
    onGoDashboard: () -> Unit,
    onGoLogin: () -> Unit
) {
    val context = LocalContext.current
    val repo = remember { CobaemRepository.getInstance(context) }

    LaunchedEffect(Unit) {
        if (repo.isGuestSessionActive() || repo.hasSavedSession() || repo.hasOfflineData()) {
            onGoDashboard()
        } else {
            onGoLogin()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CobaemCanvas),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            CircularProgressIndicator(color = CobaemWine)
            Text(
                text = "Abriendo portal del estudiante...",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = CobaemTextSecondary
            )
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

    var hasSavedAccount by remember { mutableStateOf(repo.hasSavedSession() || repo.hasOfflineData()) }
    var ownerPerfil by remember { mutableStateOf(repo.loadOwnerDashboard()) }
    var showForgetDialog by remember { mutableStateOf(false) }

    var matricula by remember { mutableStateOf("") }
    var dia by remember { mutableStateOf("") }
    var mes by remember { mutableStateOf("") }
    var anio by remember { mutableStateOf("") }
    var loadingMode by remember { mutableStateOf<String?>(null) } // "owner" | "guest" | null
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val loading = loadingMode != null
    val fieldColors = cobaemOutlinedTextFieldColors()

    val ownerAvatarBitmap = remember(ownerPerfil.fotoEfectivaPath) {
        val path = ownerPerfil.fotoEfectivaPath
        if (path.isNotBlank()) {
            val f = File(path)
            if (f.exists()) BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap() else null
        } else null
    }

    fun validateForm(): Boolean {
        if (matricula.isBlank() || dia.isBlank() || mes.isBlank() || anio.length != 4) {
            errorMsg = "Completa tu matrícula y fecha de nacimiento (DD-MM-AAAA)."
            return false
        }
        return true
    }

    Scaffold(
        containerColor = CobaemCanvas,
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
                .background(CobaemCanvas)
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            InstitutionalHeader(showBanner = false)

            if (hasSavedAccount) {
                // Tarjeta de cuenta titular guardada
                CobaemBandedCard(
                    headerTitle = "Cuenta Guardada",
                    shape = RoundedCornerShape(14.dp),
                    shadowElevation = 3.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CobaemSurface)
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (ownerAvatarBitmap != null) {
                                Image(
                                    bitmap = ownerAvatarBitmap,
                                    contentDescription = "Foto de cuenta guardada",
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(CircleShape)
                                        .border(2.dp, CobaemWine, CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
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
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = ownerPerfil.nombreMostrado.ifBlank { "Estudiante COBAEM" },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = CobaemTextPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Matrícula: ${ownerPerfil.matricula.ifBlank { repo.getSavedMatricula().orEmpty() }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CobaemTextSecondary
                                )
                                if (ownerPerfil.semestre.isNotBlank() || ownerPerfil.grupoActual.isNotBlank()) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (ownerPerfil.semestre.isNotBlank()) {
                                            CobaemStatusPill(text = "Sem ${ownerPerfil.semestre}")
                                        }
                                        if (ownerPerfil.grupoActual.isNotBlank()) {
                                            CobaemStatusPill(
                                                text = ownerPerfil.grupoActual,
                                                containerColor = CobaemSurfaceSubtle,
                                                contentColor = CobaemTextSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                repo.resumeOwnerSession()
                                onLoginSuccess()
                            },
                            enabled = !loading,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CobaemWine,
                                contentColor = CobaemOnWine,
                                disabledContainerColor = CobaemSurfaceSubtle,
                                disabledContentColor = CobaemTextMuted
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Login, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Volver a iniciar sesión en esta cuenta", fontWeight = FontWeight.SemiBold)
                        }

                        OutlinedButton(
                            onClick = { showForgetDialog = true },
                            enabled = !loading,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CobaemBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = CobaemSurface,
                                contentColor = CobaemGradeFail
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Olvidar cuenta guardada", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // Formulario de inicio de sesión o Modo Invitado
            CobaemBandedCard(
                headerTitle = if (hasSavedAccount) "Modo Invitado" else "Acceso SIADES",
                headerColor = if (hasSavedAccount) CobaemCharcoal else CobaemWine,
                shape = RoundedCornerShape(14.dp),
                shadowElevation = 3.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CobaemSurface)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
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
                            "Entra con los datos de otro alumno usando una base temporal en memoria. No se guardan credenciales ni se modifica la cuenta titular."
                        } else {
                            "Tus credenciales y sesión se cifran localmente con Android Keystore para consultar tus datos offline, o usa Modo Invitado para una consulta temporal."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = CobaemTextSecondary
                    )

                    OutlinedTextField(
                        value = matricula,
                        onValueChange = { matricula = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Matrícula / No. de Cuenta") },
                        leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = fieldColors,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = "Fecha de nacimiento (contraseña SIADES)",
                        style = MaterialTheme.typography.labelMedium,
                        color = CobaemTextSecondary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = dia,
                            onValueChange = { if (it.length <= 2) dia = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Día") },
                            placeholder = { Text("DD") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = fieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = mes,
                            onValueChange = { if (it.length <= 2) mes = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Mes") },
                            placeholder = { Text("MM") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = fieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = anio,
                            onValueChange = { if (it.length <= 4) anio = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Año") },
                            placeholder = { Text("AAAA") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = fieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1.3f)
                        )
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
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CobaemWine,
                                contentColor = CobaemOnWine,
                                disabledContainerColor = CobaemSurfaceSubtle,
                                disabledContentColor = CobaemTextMuted
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            if (loadingMode == "owner") {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = CobaemOnWine
                                )
                                Spacer(Modifier.width(10.dp))
                                Text("Sincronizando base de datos...")
                            } else {
                                Icon(Icons.Rounded.Login, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Iniciar Sesión", fontWeight = FontWeight.SemiBold)
                            }
                        }

                        OutlinedButton(
                            onClick = {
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
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CobaemCharcoal),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = CobaemSurface,
                                contentColor = CobaemCharcoal
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            if (loadingMode == "guest") {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = CobaemCharcoal
                                )
                                Spacer(Modifier.width(10.dp))
                                Text("Consultando invitado...")
                            } else {
                                Icon(Icons.Rounded.PersonOutline, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Entrar en Modo Invitado (sin guardar)", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    } else {
                        Button(
                            onClick = {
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
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CobaemCharcoal,
                                contentColor = CobaemOnWine,
                                disabledContainerColor = CobaemSurfaceSubtle,
                                disabledContentColor = CobaemTextMuted
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            if (loadingMode == "guest") {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = CobaemOnWine
                                )
                                Spacer(Modifier.width(10.dp))
                                Text("Consultando datos temporales...")
                            } else {
                                Icon(Icons.Rounded.PersonOutline, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Entrar en Modo Invitado", fontWeight = FontWeight.SemiBold)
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
            containerColor = CobaemSurface,
            titleContentColor = CobaemTextPrimary,
            textContentColor = CobaemTextSecondary,
            title = { Text("Olvidar cuenta guardada", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Se eliminarán las credenciales cifradas y el caché offline de la cuenta titular en este dispositivo. Tendrás que ingresar matrícula y fecha de nacimiento para volver a entrar."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showForgetDialog = false
                        scope.launch {
                            repo.forgetOwnerAccount()
                            hasSavedAccount = false
                            ownerPerfil = repo.loadOwnerDashboard()
                            errorMsg = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CobaemGradeFail,
                        contentColor = CobaemOnWine
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Olvidar cuenta", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showForgetDialog = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = CobaemTextPrimary)
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}
