package com.example.appbanco_s7.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.appbanco_s7.data.model.Cuenta
import com.example.appbanco_s7.data.model.Transaccion
import com.example.appbanco_s7.ui.viewmodel.DashboardViewModel
import com.example.appbanco_s7.ui.viewmodel.DataUiState

private val NavyPrimary   = Color(0xFF1A3A6B)
private val NavyDark      = Color(0xFF0D1F3C)
private val GoldAccent    = Color(0xFFC8983A)
private val GreenPositive = Color(0xFF2E7D32)
private val RedNegative   = Color(0xFFC62828)
private val GrayMedium    = Color(0xFF9E9E9E)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    token:     String,
    email:     String,
    onLogout:  () -> Unit,
    viewModel: DashboardViewModel = viewModel()
) {
    val cuentasState       by viewModel.cuentas.collectAsStateWithLifecycle()
    val transaccionesState by viewModel.transacciones.collectAsStateWithLifecycle()

    // Cargar datos al entrar a la pantalla
    LaunchedEffect(token) {
        viewModel.cargarDatos(token)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            "Mi Banco",
                            color      = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            email,
                            color    = Color.White.copy(alpha = 0.7f),
                            fontSize = 11.sp
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = NavyPrimary
                ),
                actions = {
                    IconButton(onClick = { viewModel.cargarDatos(token) }) {
                        Icon(Icons.Default.Refresh, "Actualizar", tint = Color.White)
                    }
                    IconButton(onClick = onLogout) {
                        Icon(Icons.Default.Logout, "Salir", tint = Color.White)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            // ── Sección: Cuentas ─────────────────────────────────────
            Text(
                "Mis Cuentas",
                fontWeight = FontWeight.Bold,
                color      = NavyDark,
                fontSize   = 16.sp
            )

            when (val state = cuentasState) {
                is DataUiState.Loading -> {
                    Box(
                        modifier         = Modifier.fillMaxWidth().height(120.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = NavyPrimary)
                    }
                }
                is DataUiState.Success -> {
                    state.data.forEach { cuenta ->
                        TarjetaCuenta(cuenta)
                    }
                }
                is DataUiState.Error -> {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xFFFFEBEE)
                        )
                    ) {
                        Row(
                            modifier          = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Warning, null, tint = RedNegative)
                            Spacer(Modifier.width(8.dp))
                            Text(state.mensaje, color = RedNegative, fontSize = 13.sp)
                        }
                    }
                }
            }

            // ── Sección: Últimos movimientos ─────────────────────────
            Text(
                "Últimos Movimientos",
                fontWeight = FontWeight.Bold,
                color      = NavyDark,
                fontSize   = 16.sp
            )

            when (val state = transaccionesState) {
                is DataUiState.Loading -> {
                    repeat(3) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                        ) {
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth(),
                                color    = NavyPrimary
                            )
                        }
                    }
                }
                is DataUiState.Success -> {
                    Card(
                        shape  = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            state.data.forEach { tx ->
                                FilaTransaccion(tx)
                                HorizontalDivider(color = Color(0xFFEEEEEE))
                            }
                        }
                    }
                }
                is DataUiState.Error -> {
                    Text(
                        "No se pudieron cargar los movimientos",
                        color = GrayMedium
                    )
                }
            }
        }
    }
}

// ── Componentes locales ───────────────────────────────────────────────

@Composable
private fun TarjetaCuenta(cuenta: Cuenta) {
    Card(
        modifier  = Modifier.fillMaxWidth(),
        shape     = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(4.dp),
        colors    = CardDefaults.cardColors(containerColor = NavyPrimary)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                cuenta.tipo.replaceFirstChar { it.uppercase() },
                color    = GoldAccent,
                fontSize = 13.sp
            )
            Text(
                cuenta.numeroCuenta,
                color         = Color.White.copy(alpha = 0.7f),
                fontSize      = 13.sp,
                letterSpacing = 2.sp
            )
            Spacer(Modifier.height(12.dp))
            Text(
                "Saldo disponible",
                color    = Color.White.copy(alpha = 0.7f),
                fontSize = 12.sp
            )
            Text(
                "S/ %,.2f".format(cuenta.saldo),
                color      = Color.White,
                fontSize   = 26.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun FilaTransaccion(tx: Transaccion) {
    Row(
        modifier          = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector        = if (tx.esDebito()) Icons.Default.ArrowUpward
            else Icons.Default.ArrowDownward,
            contentDescription = null,
            tint     = if (tx.esDebito()) RedNegative else GreenPositive,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                tx.descripcion,
                fontWeight = FontWeight.Medium,
                fontSize   = 14.sp,
                color      = NavyDark
            )
            Text(
                tx.fecha.take(10),
                fontSize = 12.sp,
                color    = GrayMedium
            )
        }
        Text(
            text       = (if (tx.esDebito()) "−" else "+") + tx.montoFormateado(),
            color      = if (tx.esDebito()) RedNegative else GreenPositive,
            fontWeight = FontWeight.Bold,
            fontSize   = 14.sp
        )
    }
}