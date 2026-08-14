package com.gastozen.ui.extrato

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gastozen.data.model.TipoLancamento
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val FmtData = SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR"))

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportarExtratoScreen(
    viewModel: ImportarExtratoViewModel,
    onBack: () -> Unit,
    onSucesso: () -> Unit = onBack
) {
    val uiState    by viewModel.uiState.collectAsStateWithLifecycle()
    val transacoes by viewModel.transacoes.collectAsStateWithLifecycle()
    val snackbar   = remember { SnackbarHostState() }

    LaunchedEffect(uiState) {
        when (uiState) {
            is ExtratoUiState.Sucesso -> onSucesso()
            is ExtratoUiState.Erro -> {
                snackbar.showSnackbar((uiState as ExtratoUiState.Erro).msg)
                viewModel.resetErro()
            }
            else -> {}
        }
    }

    val todasMarcadas = transacoes.isNotEmpty() && transacoes.all { it.selecionada }
    val qtdSelecionadas = transacoes.count { it.selecionada }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Importar extrato") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar")
                    }
                },
                actions = {
                    if (transacoes.isNotEmpty()) {
                        TextButton(onClick = { viewModel.selecionarTodas(!todasMarcadas) }) {
                            Text(if (todasMarcadas) "Desmarcar todas" else "Marcar todas")
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (uiState is ExtratoUiState.Pronto && qtdSelecionadas > 0) {
                Surface(shadowElevation = 8.dp) {
                    Button(
                        onClick = viewModel::importar,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Icon(Icons.Default.FileDownload, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Importar $qtdSelecionadas lançamento${if (qtdSelecionadas > 1) "s" else ""}")
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->

        when (uiState) {
            is ExtratoUiState.Carregando -> {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        CircularProgressIndicator()
                        Text("Lendo arquivo…", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            is ExtratoUiState.Salvando -> {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        CircularProgressIndicator()
                        Text("Salvando lançamentos…", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            is ExtratoUiState.Vazio -> {
                Box(Modifier.fillMaxSize().padding(padding).padding(32.dp), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Default.FolderOpen,
                            null,
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "Nenhuma transação encontrada. Verifique se o arquivo é um extrato CSV ou OFX válido.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    item {
                        Text(
                            "${transacoes.size} transações encontradas",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                    items(transacoes, key = { it.transacao.fitId }) { item ->
                        TransacaoCard(
                            item = item,
                            onClick = { viewModel.toggle(item.transacao.fitId) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TransacaoCard(item: TransacaoItem, onClick: () -> Unit) {
    val t = item.transacao
    val isReceita = t.tipo == TipoLancamento.RECEITA
    val corValor = if (isReceita) Color(0xFF2E7D32) else Color(0xFFC62828)
    val corFundo = if (item.selecionada)
        if (isReceita) Color(0xFFE8F5E9) else Color(0xFFFFEBEE)
    else
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(corFundo)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Checkbox(
            checked = item.selecionada,
            onCheckedChange = { onClick() }
        )

        Icon(
            imageVector = if (isReceita) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
            contentDescription = null,
            tint = corValor,
            modifier = Modifier.size(18.dp)
        )

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = t.memo.ifBlank { "Sem descrição" },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 2
            )
            Text(
                text = FmtData.format(Date(t.data)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp
            )
        }

        Text(
            text = "R$ ${"%.2f".format(t.valor).replace('.', ',')}",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = corValor
        )
    }
}
