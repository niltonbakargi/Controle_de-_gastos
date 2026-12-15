package com.gastozen.ui.custovida

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gastozen.data.model.DespesaFixa
import com.gastozen.data.model.FrequenciaCusto
import com.gastozen.data.model.ItemCustoVida
import com.gastozen.data.model.ResumoCustoVida

private fun Double.fmt() = "R$ %,.2f".format(this).replace(',', 'X').replace('.', ',').replace('X', '.')

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun CustoVidaScreen(viewModel: CustoVidaViewModel) {
    val itens      by viewModel.itens.collectAsState()
    val fixas      by viewModel.fixas.collectAsState()
    val resumo     by viewModel.resumo.collectAsState()
    val poupanca   by viewModel.percentPoupanca.collectAsState()
    val rendaAtual by viewModel.rendaAtual.collectAsState()

    var showDialog     by remember { mutableStateOf(false) }
    var editando       by remember { mutableStateOf<ItemCustoVida?>(null) }
    var menuItem       by remember { mutableStateOf<ItemCustoVida?>(null) }

    val essenciais = itens.filter {  it.essencial }
    val conforto   = itens.filter { !it.essencial }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Custo de Vida") })
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { editando = null; showDialog = true }) {
                Icon(Icons.Default.Add, "Adicionar")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            // ── Card resumo ───────────────────────────────────────────────────
            item {
                ResumoCard(
                    resumo = resumo,
                    poupanca = poupanca,
                    rendaAtual = rendaAtual,
                    onPoupancaChange = viewModel::setPercentPoupanca,
                    onRendaAtualChange = viewModel::setRendaAtual
                )
            }

            // ── Despesas Fixas (auto) ─────────────────────────────────────────
            item {
                SecaoHeader(
                    titulo = "Despesas Fixas",
                    total  = fixas.sumOf { it.valor },
                    cor    = MaterialTheme.colorScheme.tertiary
                )
            }
            if (fixas.isEmpty()) {
                item { TextoVazio("Nenhuma despesa fixa cadastrada") }
            } else {
                items(fixas, key = { "fixa_${it.id}" }) { fixa ->
                    FixaCard(fixa = fixa)
                }
            }

            // ── Essenciais ────────────────────────────────────────────────────
            item {
                SecaoHeader(
                    titulo = "Essenciais",
                    total  = resumo.totalEssencial - fixas.sumOf { it.valor },
                    cor    = MaterialTheme.colorScheme.primary
                )
            }
            if (essenciais.isEmpty()) {
                item { TextoVazio("Nenhum item essencial ainda") }
            } else {
                items(essenciais, key = { it.id }) { item ->
                    ItemCard(
                        item = item,
                        onLongClick = { menuItem = item }
                    )
                }
            }

            // ── Conforto ──────────────────────────────────────────────────────
            item {
                SecaoHeader(
                    titulo = "Conforto",
                    total  = resumo.totalConforto,
                    cor    = MaterialTheme.colorScheme.secondary
                )
            }
            if (conforto.isEmpty()) {
                item { TextoVazio("Nenhum item de conforto ainda") }
            } else {
                items(conforto, key = { it.id }) { item ->
                    ItemCard(
                        item = item,
                        onLongClick = { menuItem = item }
                    )
                }
            }

            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    // ── Menu contextual (editar / excluir) ────────────────────────────────────
    menuItem?.let { item ->
        AlertDialog(
            onDismissRequest = { menuItem = null },
            title = { Text(item.nome) },
            text  = { Text("O que deseja fazer?") },
            confirmButton = {
                TextButton(onClick = { editando = item; showDialog = true; menuItem = null }) {
                    Text("Editar")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.deletar(item); menuItem = null }) {
                    Text("Excluir", color = MaterialTheme.colorScheme.error)
                }
            }
        )
    }

    // ── Dialog adicionar / editar ─────────────────────────────────────────────
    if (showDialog) {
        ItemDialog(
            inicial = editando,
            onSalvar = { nome, valor, freq, ess ->
                if (editando != null) viewModel.atualizar(editando!!, nome, valor, freq, ess)
                else viewModel.adicionar(nome, valor, freq, ess)
                showDialog = false
            },
            onDismiss = { showDialog = false }
        )
    }
}

// ── Resumo ─────────────────────────────────────────────────────────────────────

@Composable
private fun ResumoCard(
    resumo: ResumoCustoVida,
    poupanca: Float,
    rendaAtual: Double,
    onPoupancaChange: (Float) -> Unit,
    onRendaAtualChange: (Double) -> Unit
) {
    var showRendaDialog by remember { mutableStateOf(false) }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {

            // ── Renda atual (editável) ────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Renda atual", style = MaterialTheme.typography.labelMedium)
                    Text(
                        if (rendaAtual > 0) rendaAtual.fmt() else "Não informada",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (rendaAtual > 0) MaterialTheme.colorScheme.onSurface
                                else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { showRendaDialog = true }) {
                    Icon(Icons.Default.Edit, "Editar renda", tint = MaterialTheme.colorScheme.primary)
                }
            }

            // ── Painel de situação ────────────────────────────────────────────
            if (rendaAtual > 0 && resumo.rendaMinima > 0) {
                val sobra = resumo.sobra
                val cor   = if (sobra >= 0) Color(0xFF2E7D32) else MaterialTheme.colorScheme.error
                val icone = if (sobra >= 0) Icons.Default.TrendingUp else Icons.Default.TrendingDown
                val txt   = if (sobra >= 0) "Sobram ${sobra.fmt()} (${resumo.cobertura}% coberto)"
                            else "Faltam ${(-sobra).fmt()} para cobrir os custos (${resumo.cobertura}%)"
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = cor.copy(alpha = 0.1f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(icone, null, tint = cor, modifier = Modifier.size(20.dp))
                        Text(txt, style = MaterialTheme.typography.bodySmall, color = cor, fontWeight = FontWeight.Medium)
                    }
                }
            }

            HorizontalDivider()

            // ── Renda mínima necessária ───────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Renda mínima necessária", style = MaterialTheme.typography.labelMedium)
                    Text(
                        resumo.rendaMinima.fmt(),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Icon(Icons.Default.Savings, null, tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp))
            }

            HorizontalDivider()

            // Totais breakdown
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                LinhResumo("Total estimado",  resumo.totalMensal.fmt())
                LinhResumo("Gasto real/mês",  resumo.gastoRealMes.fmt())
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                LinhResumo("Essenciais",  resumo.totalEssencial.fmt())
                LinhResumo("Conforto",    resumo.totalConforto.fmt())
            }

            HorizontalDivider()

            // Slider poupança
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Meta de poupança", style = MaterialTheme.typography.labelMedium)
                    Text("${poupanca.toInt()}%", fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary)
                }
                Slider(
                    value = poupanca,
                    onValueChange = onPoupancaChange,
                    valueRange = 0f..90f,
                    steps = 17,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Comparativo real vs estimado
            if (resumo.gastoRealMes > 0) {
                val diff = resumo.gastoRealMes - resumo.totalMensal
                val cor  = if (diff > 0) MaterialTheme.colorScheme.error else Color(0xFF2E7D32)
                val txt  = if (diff > 0) "Acima do estimado em ${diff.fmt()}"
                           else "Dentro do orçamento (folga de ${(-diff).fmt()})"
                Text(txt, style = MaterialTheme.typography.bodySmall, color = cor)
            }
        }
    }

    if (showRendaDialog) {
        RendaAtualDialog(
            valorAtual = rendaAtual,
            onSalvar = { onRendaAtualChange(it); showRendaDialog = false },
            onDismiss = { showRendaDialog = false }
        )
    }
}

@Composable
private fun LinhResumo(label: String, valor: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(valor, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

// ── Seção ──────────────────────────────────────────────────────────────────────

@Composable
private fun SecaoHeader(titulo: String, total: Double, cor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(titulo, style = MaterialTheme.typography.titleSmall, color = cor, fontWeight = FontWeight.Bold)
        Text(total.fmt(), style = MaterialTheme.typography.bodySmall, color = cor)
    }
}

@Composable
private fun TextoVazio(msg: String) {
    Text(
        msg,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 8.dp, top = 2.dp, bottom = 4.dp)
    )
}

// ── Item ───────────────────────────────────────────────────────────────────────

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun ItemCard(item: ItemCustoVida, onLongClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .combinedClickable(onClick = {}, onLongClick = onLongClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(item.nome, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(
                buildString {
                    append(item.valorEstimado.fmt())
                    if (item.frequencia != FrequenciaCusto.MENSAL) append(" × ${item.frequencia.label} = ${item.valorMensal.fmt()}/mês")
                    else append("/mês")
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        // Badge de frequência
        if (item.frequencia != FrequenciaCusto.MENSAL) {
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.padding(start = 8.dp)
            ) {
                Text(
                    item.frequencia.label,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

// ── Fixa (read-only) ───────────────────────────────────────────────────────────

@Composable
private fun FixaCard(fixa: DespesaFixa) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(fixa.nome, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text("${fixa.valor.fmt()}/mês", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(
            Icons.Default.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.size(16.dp)
        )
    }
}

// ── Dialog renda atual ─────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RendaAtualDialog(
    valorAtual: Double,
    onSalvar: (Double) -> Unit,
    onDismiss: () -> Unit
) {
    var valorStr by remember {
        mutableStateOf(if (valorAtual > 0) "%.2f".format(valorAtual).replace('.', ',') else "")
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Renda mensal atual") },
        text = {
            OutlinedTextField(
                value = valorStr,
                onValueChange = { valorStr = it },
                label = { Text("Valor (R$)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(onClick = {
                val v = valorStr.replace(',', '.').toDoubleOrNull() ?: 0.0
                onSalvar(v)
            }) { Text("Salvar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

// ── Dialog adicionar / editar ──────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ItemDialog(
    inicial: ItemCustoVida?,
    onSalvar: (String, Double, FrequenciaCusto, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var nome       by remember { mutableStateOf(inicial?.nome ?: "") }
    var valorStr   by remember { mutableStateOf(inicial?.valorEstimado?.let { "%.2f".format(it).replace('.', ',') } ?: "") }
    var frequencia by remember { mutableStateOf(inicial?.frequencia ?: FrequenciaCusto.MENSAL) }
    var essencial  by remember { mutableStateOf(inicial?.essencial ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (inicial == null) "Novo item" else "Editar item") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = nome,
                    onValueChange = { nome = it },
                    label = { Text("Nome") },
                    placeholder = { Text("Ex: Combustível, Mercado...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = valorStr,
                    onValueChange = { valorStr = it },
                    label = { Text("Valor estimado (R$)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                // Frequência
                Text("Frequência", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FrequenciaCusto.entries.forEach { f ->
                        FilterChip(
                            selected = frequencia == f,
                            onClick  = { frequencia = f },
                            label    = { Text(f.label, fontSize = 12.sp) }
                        )
                    }
                }
                // Essencial toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Essencial")
                    Switch(checked = essencial, onCheckedChange = { essencial = it })
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val valor = valorStr.replace(',', '.').toDoubleOrNull() ?: 0.0
                onSalvar(nome, valor, frequencia, essencial)
            }) { Text("Salvar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
