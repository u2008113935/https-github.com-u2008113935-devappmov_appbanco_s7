package com.example.appbanco_s7.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.appbanco_s7.ui.viewmodel.AuthUiState
import com.example.appbanco_s7.ui.viewmodel.AuthViewModel

private val NavyDark    = Color(0xFF0D1F3C)
private val NavyPrimary = Color(0xFF1A3A6B)
private val GoldAccent  = Color(0xFFC8983A)

@Composable
fun LoginScreen(
    onLoginSuccess: (token: String, email: String) -> Unit,
    viewModel: AuthViewModel = viewModel()
) {
    var email    by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    // Observar el estado del ViewModel
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Navegar cuando el login es exitoso
    LaunchedEffect(uiState) {
        if (uiState is AuthUiState.Success) {
            val s = uiState as AuthUiState.Success
            onLoginSuccess(s.token, s.email)
            viewModel.resetState()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(NavyDark, NavyPrimary))),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier  = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp),
            shape     = RoundedCornerShape(20.dp),
            elevation = CardDefaults.cardElevation(12.dp)
        ) {
            Column(
                modifier            = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    "Mi Banco",
                    fontSize   = 28.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color      = NavyPrimary
                )
                Text(
                    "Portal Financiero",
                    fontSize = 14.sp,
                    color    = GoldAccent
                )
                Spacer(Modifier.height(8.dp))

                // Campo email
                OutlinedTextField(
                    value         = email,
                    onValueChange = { email = it },
                    label         = { Text("Correo electrónico") },
                    leadingIcon   = {
                        Icon(Icons.Default.Email, null, tint = NavyPrimary)
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction    = ImeAction.Next
                    ),
                    singleLine = true,
                    modifier   = Modifier.fillMaxWidth(),
                    enabled    = uiState !is AuthUiState.Loading
                )

                // Campo password
                OutlinedTextField(
                    value                = password,
                    onValueChange        = { password = it },
                    label                = { Text("Contraseña") },
                    leadingIcon          = {
                        Icon(Icons.Default.Lock, null, tint = NavyPrimary)
                    },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction    = ImeAction.Done
                    ),
                    singleLine = true,
                    modifier   = Modifier.fillMaxWidth(),
                    enabled    = uiState !is AuthUiState.Loading
                )

                // Mensaje de error
                if (uiState is AuthUiState.Error) {
                    Text(
                        text     = (uiState as AuthUiState.Error).mensaje,
                        color    = MaterialTheme.colorScheme.error,
                        fontSize = 13.sp
                    )
                }

                // Botón Ingresar
                Button(
                    onClick  = { viewModel.login(email, password) },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    enabled  = uiState !is AuthUiState.Loading,
                    colors   = ButtonDefaults.buttonColors(
                        containerColor = NavyPrimary
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    if (uiState is AuthUiState.Loading) {
                        CircularProgressIndicator(
                            modifier    = Modifier.size(20.dp),
                            color       = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            "Ingresar",
                            fontSize   = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Hint para clase — usuarios de prueba
                Text(
                    text     = "Prueba: cliente01@bbva.com",
                    fontSize = 11.sp,
                    color    = Color.Gray
                )
            }
        }
    }
}