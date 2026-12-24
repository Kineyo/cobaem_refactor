package com.cobaem.app.feature.academic

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.cobaem.app.core.data.CobaemRepository
import com.cobaem.app.core.designsystem.CobaemTopBar
import com.cobaem.app.core.designsystem.InstitutionalHeader
import kotlinx.coroutines.launch

@Composable
fun AutoLoginScreen(
    onGoDashboard: () -> Unit,
    onGoLogin: () -> Unit
) {
    val context = LocalContext.current
    val repo = remember { CobaemRepository.getInstance(context) }

    LaunchedEffect(Unit) {
        if (repo.hasSavedSession() || repo.hasOfflineData()) {
            onGoDashboard()
        } else {
            onGoLogin()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.onBackground)
            Text(
                "Abriendo portal del estudiante...",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground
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

    var matricula by remember { mutableStateOf(repo.getSavedMatricula().orEmpty()) }
    var dia by remember { mutableStateOf("") }
    var mes by remember { mutableStateOf("") }
    var anio by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val hasOffline = remember { repo.hasOfflineData() }

    Scaffold(
        topBar = {
            CobaemTopBar(
                title = "Acceso Estudiante",
                subtitle = "Inicio de sesión SIADES",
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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            InstitutionalHeader(showBanner = false)

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Ingresa con tus datos escolares",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Tus credenciales y sesión se cifran localmente con Android Keystore para consultar tus datos offline.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = matricula,
                        onValueChange = { matricula = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Matrícula / No. de Cuenta") },
                        leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = "Fecha de nacimiento (contraseña SIADES)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = mes,
                            onValueChange = { if (it.length <= 2) mes = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Mes") },
                            placeholder = { Text("MM") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = anio,
                            onValueChange = { if (it.length <= 4) anio = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Año") },
                            placeholder = { Text("AAAA") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1.3f)
                        )
                    }

                    if (!errorMsg.isNullOrBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = errorMsg!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            if (matricula.isBlank() || dia.isBlank() || mes.isBlank() || anio.length != 4) {
                                errorMsg = "Completa tu matrícula y fecha de nacimiento (DD-MM-AAAA)."
                                return@Button
                            }
                            errorMsg = null
                            loading = true
                            scope.launch {
                                val res = repo.loginAndSync(matricula, dia, mes, anio)
                                loading = false
                                if (res.isSuccess) {
                                    onLoginSuccess()
                                } else {
                                    errorMsg = res.exceptionOrNull()?.message ?: "No se pudo iniciar sesión."
                                }
                            }
                        },
                        enabled = !loading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        if (loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("Sincronizando base de datos...")
                        } else {
                            Icon(Icons.Rounded.Login, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Iniciar Sesión")
                        }
                    }

                    if (hasOffline) {
                        OutlinedButton(
                            onClick = onLoginSuccess,
                            enabled = !loading,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.CloudOff, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Entrar en Modo Offline")
                        }
                    }
                }
            }
        }
    }
}
