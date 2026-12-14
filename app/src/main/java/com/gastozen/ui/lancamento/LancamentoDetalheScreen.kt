package com.gastozen.ui.lancamento

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gastozen.data.model.LancamentoComDetalhes
import com.gastozen.data.model.NaturezaLancamento
import com.gastozen.data.model.ProdutoCompradoComDetalhes
import com.gastozen.data.model.TipoLancamento
import com.gastozen.data.model.TipoPagamento
import com.gastozen.util.CurrencyUtils
import com.gastozen.util.DateUtils
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LancamentoDetalheScreen(
    viewModel: LancamentoDetalheViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detalhe do Lançamento") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, "Voltar")
                    }
                }
            )
        },
        modifier = modifier
    ) { padding ->
        when (val state = uiState) {
            is LancamentoDetalheUiState.Loading -> {
                Box(
                    Modifier.fillMaxSize().padding(padding),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator() }
            }
            is LancamentoDetalheUiState.Error -> {
                Box(
                    Modifier.fillMaxSize().padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(state.message, color = MaterialTheme.colorScheme.error)
                        Button(onClick = viewModel::carregar) { Text("Tentar novamente") }
                    }
                }
            }
            is LancamentoDetalheUiState.Success -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // ── Card principal — valor e descrição ────────────────────
                    item { HeaderCard(state.lancamento) }

                    // ── Informações do lançamento ─────────────────────────────
                    item { InfoCard(state.lancamento, state.cartaoNome) }

                    // ── Observação ────────────────────────────────────────────
                    if (state.lancamento.observacao.isNotBlank()) {
                        item { ObservacaoCard(state.lancamento.observacao) }
                    }

                    // ── Produtos NF-e (a LIGAÇÃO entre Parte 1 e Parte 2) ─────
                    if (state.temProdutos) {
                        item {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                Icon(Icons.Default.Receipt, null,
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    "Produtos da NF-e (${state.produtos.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        items(state.produtos, key = { it.id }) { produto ->
                            ProdutoCard(produto)
                        }
                        item { TotalProdutosCard(state.produtos) }
                    }
                }
            }
        }
    }
}

// ── Card de cabeçalho ──────────────────────────────────────────────────────────

@Composable
private fun HeaderCard(lanc: LancamentoComDetalhes) {
    val entrada = lanc.tipo == TipoLancamento.RECEITA ||
                  lanc.natureza == NaturezaLancamento.EMPRESTIMO_RECEBIDO
    val cor = if (entrada) MaterialTheme.colorScheme.primaryContainer
              else MaterialTheme.colorScheme.errorContainer

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = cor)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                (if (entrada) "+" else "-") + CurrencyUtils.format(lanc.valor),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = if (entrada) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.error
            )
            Text(
                lanc.descricao,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium
            )
            Text(
                DateUtils.format(lanc.data),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Badges: tipo + natureza
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TipoBadge(lanc.tipo)
                if (lanc.natureza != NaturezaLancamento.NORMAL) {
                    NaturezaBadge(lanc.natureza)
                }
                if (lanc.totalParcelas > 1) {
                    InfoBadge("${lanc.parcelaAtual}/${lanc.totalParcelas} parcelas")
                }
            }
        }
    }
}

// ── Card de informações ────────────────────────────────────────────────────────

@Composable
private fun InfoCard(lanc: LancamentoComDetalhes, cartaoNome: String?) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Informações", style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold)

            lanc.categoriaNome?.let {
                val cor = runCatching {
                    Color(AndroidColor.parseColor(lanc.categoriaCorHex ?: "#9E9E9E"))
                }.getOrDefault(MaterialTheme.colorScheme.primary)
                InfoLinha(Icons.Default.Label, "Categoria") {
                    Row(verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.size(10.dp).clip(CircleShape).background(cor))
                        Text(it, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            lanc.contaNome?.let {
                InfoLinha(Icons.Default.AccountBalance, "Conta") {
                    Text(it, style = MaterialTheme.typography.bodyMedium)
                }
            }

            InfoLinha(Icons.Default.Payment, "Forma de pagamento") {
                Text(lanc.tipoPagamento.label(), style = MaterialTheme.typography.bodyMedium)
            }

            if (cartaoNome != null && lanc.faturaAno != null && lanc.faturaMes != null) {
                InfoLinha(Icons.Default.CreditCard, "Cartão / Fatura") {
                    Column {
                        Text(cartaoNome, style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium)
                        Text(
                            DateUtils.formatMonth(
                                DateUtils.startOfMonth(lanc.faturaAno, lanc.faturaMes - 1)
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (lanc.dataVencimento != null) {
                InfoLinha(Icons.Default.Schedule, "Vencimento") {
                    Text(DateUtils.format(lanc.dataVencimento),
                        style = MaterialTheme.typography.bodyMedium)
                }
            }

            if (lanc.nfeCnpj != null) {
                InfoLinha(Icons.Default.Store, "Estabelecimento (CNPJ)") {
                    Text(lanc.nfeCnpj, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            if (lanc.desconto > 0) {
                InfoLinha(Icons.Default.LocalOffer, "Desconto") {
                    Text(CurrencyUtils.format(lanc.desconto),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun InfoLinha(
    icon: ImageVector,
    label: String,
    content: @Composable () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(icon, contentDescription = null,
            modifier = Modifier.size(18.dp).padding(top = 2.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            content()
        }
    }
}

// ── Observação ─────────────────────────────────────────────────────────────────

@Composable
private fun ObservacaoCard(observacao: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(Icons.Default.Notes, null,
                modifier = Modifier.size(18.dp).padding(top = 2.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(observacao, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

// ── Produto NF-e ───────────────────────────────────────────────────────────────

@Composable
private fun ProdutoCard(produto: ProdutoCompradoComDetalhes) {
    val cor = produto.categoriaCorHex?.let {
        runCatching { Color(AndroidColor.parseColor(it)) }.getOrNull()
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Indicador de categoria (bolinha colorida)
            Box(
                Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(cor ?: MaterialTheme.colorScheme.outlineVariant)
            )

            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(produto.nome,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2)

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (produto.quantidade != 1.0 || produto.valorUnitario > 0) {
                        Text(
                            "${qtdFormatada(produto.quantidade)} × ${CurrencyUtils.format(produto.valorUnitario)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (produto.categoriaNome != null) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = (cor ?: MaterialTheme.colorScheme.primary).copy(alpha = 0.15f)
                        ) {
                            Text(
                                produto.categoriaNome,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = cor ?: MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            Text(
                CurrencyUtils.format(produto.valorTotal),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun TotalProdutosCard(produtos: List<ProdutoCompradoComDetalhes>) {
    val total = produtos.sumOf { it.valorTotal }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        )
    ) {
        Row(
            Modifier.padding(12.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Total dos produtos",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold)
            Text(CurrencyUtils.format(total),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.error)
        }
    }
}

// ── Badges ─────────────────────────────────────────────────────────────────────

@Composable
private fun TipoBadge(tipo: TipoLancamento) {
    val (label, cor) = when (tipo) {
        TipoLancamento.RECEITA -> "Receita"  to MaterialTheme.colorScheme.primary
        TipoLancamento.DEBITO  -> "Débito"   to MaterialTheme.colorScheme.error
        TipoLancamento.CREDITO -> "Crédito"  to MaterialTheme.colorScheme.tertiary
    }
    Surface(shape = RoundedCornerShape(4.dp), color = cor.copy(alpha = 0.15f)) {
        Text(label,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            color = cor, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun NaturezaBadge(natureza: NaturezaLancamento) {
    val (label, cor) = when (natureza) {
        NaturezaLancamento.IMPOSTO              -> "Imposto"             to Color(0xFFE65100)
        NaturezaLancamento.EMPRESTIMO_PAGO      -> "Parcela empréstimo"  to Color(0xFF6A1B9A)
        NaturezaLancamento.EMPRESTIMO_RECEBIDO  -> "Empréstimo recebido" to Color(0xFF1565C0)
        NaturezaLancamento.TRANSFERENCIA        -> "Transferência"       to Color(0xFF00695C)
        NaturezaLancamento.NORMAL               -> return
    }
    Surface(shape = RoundedCornerShape(4.dp), color = cor.copy(alpha = 0.15f)) {
        Text(label,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            color = cor, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun InfoBadge(label: String) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Text(label,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// ── Helpers ────────────────────────────────────────────────────────────────────

private fun qtdFormatada(qtd: Double): String =
    if (qtd == qtd.toLong().toDouble()) qtd.toLong().toString()
    else "%.3f".format(qtd).trimEnd('0').trimEnd(',')

private fun TipoPagamento.label() = when (this) {
    TipoPagamento.DINHEIRO       -> "Dinheiro"
    TipoPagamento.CARTAO_DEBITO  -> "Cartão de débito"
    TipoPagamento.CARTAO_CREDITO -> "Cartão de crédito"
    TipoPagamento.PIX            -> "PIX"
    TipoPagamento.OUTROS         -> "Outros"
}
