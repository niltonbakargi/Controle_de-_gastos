package com.gastozen.ui.categorizar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gastozen.data.model.Categoria
import com.gastozen.data.model.Lancamento
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val FmtData = SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR"))

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategorizarPendentesScreen(
    viewModel: CategorizarPendentesViewModel,
    onConcluido: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val categorias by viewModel.categorias.collectAsStateWithLifecycle()

    var mostrarDialogItens by remember { mutableStateOf(false) }

    LaunchedEffect(state.concluido) {
        if (state.concluido) onConcluido()
    }

    if (mostrarDialogItens) {
        ItensManualDialog(
            onConfirmar = { texto ->
                mostrarDialogItens = false
                viewModel.adicionarItensManual(texto)
            },
            onDismiss = { mostrarDialogItens = false }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    if (!state.carregando && state.total > 0) {
                        Column {
                            Text("Categorizar compras", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${state.indexAtual + 1} de ${state.total}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Text("Categorizar compras")
                    }
                },
                actions = {
                    if (!state.concluido && !state.carregando) {
                        TextButton(onClick = viewModel::pular) { Text("Pular") }
                    }
                }
            )
        }
    ) { padding ->
        when {
            state.carregando -> {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            state.concluido -> {
                // Não deve aparecer — LaunchedEffect já navega
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    Text("Tudo categorizado!")
                }
            }

            else -> {
                val lancamento = state.atual ?: return@Scaffold
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Barra de progresso
                    LinearProgressIndicator(
                        progress = { (state.indexAtual.toFloat() / state.total.toFloat()).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Card da transação
                    TransacaoCard(lancamento)

                    // Pergunta
                    Text(
                        "O que foi esta compra?",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )

                    // Grade de categorias
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(categorias) { cat ->
                            CategoriaChip(categoria = cat, onClick = { viewModel.categorizar(cat.id) })
                        }
                    }

                    // Botões de ação
                    OutlinedButton(
                        onClick = { mostrarDialogItens = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Edit, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Descrever itens manualmente")
                    }

                    Button(
                        onClick = viewModel::marcarDesconhecido,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    ) {
                        Icon(Icons.Default.HelpOutline, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Não sei / Desconhecido")
                    }

                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun TransacaoCard(lancamento: Lancamento) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "R$ ${"%.2f".format(lancamento.valor).replace('.', ',')}",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = lancamento.descricao.ifBlank { "Sem descrição" },
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2
            )
            Text(
                text = FmtData.format(Date(lancamento.data)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CategoriaChip(categoria: Categoria, onClick: () -> Unit) {
    val corFundo = try {
        Color(android.graphics.Color.parseColor(categoria.corHex)).copy(alpha = 0.15f)
    } catch (_: Exception) { MaterialTheme.colorScheme.surfaceVariant }

    val corIcone = try {
        Color(android.graphics.Color.parseColor(categoria.corHex))
    } catch (_: Exception) { MaterialTheme.colorScheme.primary }

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(corFundo)
            .border(1.dp, corIcone.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(corIcone.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = iconForName(categoria.icone),
                contentDescription = null,
                tint = corIcone,
                modifier = Modifier.size(20.dp)
            )
        }
        Text(
            text = categoria.nome,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            textAlign = TextAlign.Center,
            maxLines = 2,
            lineHeight = 12.sp
        )
    }
}

@Composable
private fun ItensManualDialog(onConfirmar: (String) -> Unit, onDismiss: () -> Unit) {
    var texto by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Descrever itens") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Liste o que foi comprado (ex: arroz 5kg, feijão 2kg, leite 6un)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = texto,
                    onValueChange = { texto = it },
                    placeholder = { Text("arroz, feijão, carne...") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (texto.isNotBlank()) onConfirmar(texto) },
                enabled = texto.isNotBlank()
            ) { Text("Confirmar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

// Mapeamento de nome de ícone (string do banco) → ImageVector
private fun iconForName(name: String): ImageVector = when (name) {
    "restaurant"         -> Icons.Default.Restaurant
    "soap"               -> Icons.Default.Soap
    "sports_esports"     -> Icons.Default.SportsEsports
    "local_gas_station"  -> Icons.Default.LocalGasStation
    "medication"         -> Icons.Default.Medication
    "child_care"         -> Icons.Default.ChildCare
    "bolt"               -> Icons.Default.Bolt
    "wifi"               -> Icons.Default.Wifi
    "cleaning_services"  -> Icons.Default.CleaningServices
    "health_and_safety"  -> Icons.Default.HealthAndSafety
    "home"               -> Icons.Default.Home
    "directions_bus"     -> Icons.Default.DirectionsBus
    "school"             -> Icons.Default.School
    "more_horiz"         -> Icons.Default.MoreHoriz
    "credit_card"        -> Icons.Default.CreditCard
    "shopping_cart"      -> Icons.Default.ShoppingCart
    "local_hospital"     -> Icons.Default.LocalHospital
    "fitness_center"     -> Icons.Default.FitnessCenter
    "pets"               -> Icons.Default.Pets
    "phone"              -> Icons.Default.Phone
    else                 -> Icons.Default.Category
}
