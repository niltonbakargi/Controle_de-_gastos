package com.gastozen.ui.dashboard

import android.graphics.Color as AndroidColor
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gastozen.data.model.GastoPorCategoria
import com.gastozen.data.model.LancamentoComDetalhes
import com.gastozen.data.model.NaturezaLancamento
import com.gastozen.data.model.SaldoConta
import com.gastozen.data.model.TipoConta
import com.gastozen.data.model.TipoLancamento
import com.gastozen.util.CurrencyUtils
import com.gastozen.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onNovoLancamento: () -> Unit,
    onVerLancamento: (Long) -> Unit,
    onQrCode: () -> Unit,
    onProdutosComprados: () -> Unit = {},
    onCategoria: (categoriaId: Long, year: Int, month: Int) -> Unit = { _, _, _ -> },
    onImportarExtrato: () -> Unit = {},
    onConfiguracoes: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val filtro by viewModel.filtro.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("GastoZen") },
                actions = {
                    IconButton(onClick = onImportarExtrato) {
                        Icon(Icons.Default.FileDownload, contentDescription = "Importar extrato")
                    }
                    IconButton(onClick = onProdutosComprados) {
                        Icon(Icons.Default.ShoppingCart, contentDescription = "Produtos Comprados")
                    }
                    IconButton(onClick = onQrCode) {
                        Icon(Icons.Default.QrCodeScanner, contentDescription = "Ler QR Code")
                    }
                    IconButton(onClick = onConfiguracoes) {
                        Icon(Icons.Default.Settings, contentDescription = "Configurações")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onNovoLancamento) {
                Icon(Icons.Default.Add, contentDescription = "Novo lançamento")
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            MesSelectorRow(
                filtro = filtro,
                onAnterior = viewModel::mesAnterior,
                onSeguinte = viewModel::mesSeguinte
            )

            when (val state = uiState) {
                is DashboardUiState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is DashboardUiState.Error -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(state.message, color = MaterialTheme.colorScheme.error)
                    }
                }
                is DashboardUiState.Success -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // ── Saldo acumulado ───────────────────────────────────
                        item { SaldoAcumuladoCard(state, filtro) }

                        // ── Entradas e Saídas do mês ─────────────────────────
                        item { ResumoMensalCards(state.resumo) }

                        // ── Detalhamento por natureza (impostos/empréstimos) ──
                        val temDetalhamento = state.resumo.totalImpostos > 0 ||
                            state.resumo.totalEmprestimosPagos > 0 ||
                            state.resumo.totalEmprestimosRecebidos > 0
                        if (temDetalhamento) {
                            item { DetalhamentoNaturezaCard(state.resumo) }
                        }

                        // ── A vencer ──────────────────────────────────────────
                        if (state.resumo.totalAVencer > 0) {
                            item { AVencerCard(state.resumo.totalAVencer) }
                        }

                        // ── Saldos por conta ──────────────────────────────────
                        if (state.saldosPorConta.isNotEmpty()) {
                            item { SaldosContaSection(state.saldosPorConta) }
                        }

                        // ── Gastos por categoria ──────────────────────────────
                        if (state.gastosPorCategoria.isNotEmpty()) {
                            item {
                                val totalCategorias = state.gastosPorCategoria.sumOf { it.total }
                                DashboardCategorias(
                                    gastos = state.gastosPorCategoria,
                                    totalDespesas = totalCategorias,
                                    onCategoria = { catId ->
                                        onCategoria(catId, filtro.year, filtro.month)
                                    }
                                )
                            }
                        }

                        // ── Últimos lançamentos ───────────────────────────────
                        item {
                            Text(
                                "Últimos lançamentos",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        items(state.ultimos10, key = { it.id }) { lancamento ->
                            LancamentoCard(
                                lancamento = lancamento,
                                onDelete = { viewModel.deleteLancamento(lancamento.id) },
                                onClick = { onVerLancamento(lancamento.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

// ── Saldo Acumulado ────────────────────────────────────────────────────────────

@Composable
private fun SaldoAcumuladoCard(state: DashboardUiState.Success, filtro: FiltroMes) {
    val positivo = state.saldoAtual >= 0
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (positivo)
                MaterialTheme.colorScheme.primaryContainer
            else
                MaterialTheme.colorScheme.errorContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                "Saldo em ${DateUtils.formatMonth(filtro.inicio)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                CurrencyUtils.format(state.saldoAtual),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = if (positivo)
                    MaterialTheme.colorScheme.primary
                else
                    MaterialTheme.colorScheme.error
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LabelValorSmall(
                    label = "Saldo anterior",
                    valor = state.saldoAnterior,
                    corPositivo = true
                )
                LabelValorSmall(
                    label = "Variação do mês",
                    valor = state.resumo.saldo,
                    corPositivo = state.resumo.saldo >= 0
                )
            }
        }
    }
}

@Composable
private fun LabelValorSmall(label: String, valor: Double, corPositivo: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            CurrencyUtils.format(valor),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (corPositivo) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.error
        )
    }
}

// ── Entradas e Saídas ──────────────────────────────────────────────────────────

@Composable
private fun ResumoMensalCards(resumo: com.gastozen.data.model.ResumoMensal) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Card(
            modifier = Modifier.weight(1f),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer
            )
        ) {
            Column(
                Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Default.TrendingUp, contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary)
                    Text("Entradas", style = MaterialTheme.typography.bodySmall)
                }
                Text(
                    CurrencyUtils.format(resumo.totalEntradas),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                if (resumo.totalEmprestimosRecebidos > 0) {
                    Text(
                        "incl. empréstimos",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Card(
            modifier = Modifier.weight(1f),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.errorContainer
            )
        ) {
            Column(
                Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Default.TrendingDown, contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.error)
                    Text("Saídas", style = MaterialTheme.typography.bodySmall)
                }
                Text(
                    CurrencyUtils.format(resumo.totalSaidas),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error
                )
                val extras = buildList {
                    if (resumo.totalImpostos > 0) add("impostos")
                    if (resumo.totalEmprestimosPagos > 0) add("empréstimos")
                }
                if (extras.isNotEmpty()) {
                    Text(
                        "incl. ${extras.joinToString(" e ")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

// ── Detalhamento por Natureza ──────────────────────────────────────────────────

@Composable
private fun DetalhamentoNaturezaCard(resumo: com.gastozen.data.model.ResumoMensal) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Detalhamento do mês",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            LinhaDetalhe("Receitas normais", resumo.totalReceitas,
                Icons.Default.WorkspacePremium, MaterialTheme.colorScheme.primary)
            if (resumo.totalEmprestimosRecebidos > 0)
                LinhaDetalhe("Empréstimos recebidos", resumo.totalEmprestimosRecebidos,
                    Icons.Default.AccountBalance, MaterialTheme.colorScheme.tertiary)
            HorizontalDivider()
            LinhaDetalhe("Despesas normais", resumo.totalDespesas,
                Icons.Default.ShoppingBag, MaterialTheme.colorScheme.error)
            if (resumo.totalImpostos > 0)
                LinhaDetalhe("Impostos", resumo.totalImpostos,
                    Icons.Default.Receipt, Color(0xFFE65100))
            if (resumo.totalEmprestimosPagos > 0)
                LinhaDetalhe("Parcelas de empréstimo", resumo.totalEmprestimosPagos,
                    Icons.Default.AccountBalance, Color(0xFF6A1B9A))
        }
    }
}

@Composable
private fun LinhaDetalhe(
    label: String,
    valor: Double,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    cor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, contentDescription = null,
                modifier = Modifier.size(16.dp), tint = cor)
            Text(label, style = MaterialTheme.typography.bodySmall)
        }
        Text(
            CurrencyUtils.format(valor),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = cor
        )
    }
}

// ── A Vencer ───────────────────────────────────────────────────────────────────

@Composable
private fun AVencerCard(totalAVencer: Double) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer
        )
    ) {
        Row(
            Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(20.dp))
            Column(Modifier.weight(1f)) {
                Text("A vencer", style = MaterialTheme.typography.bodySmall)
                Text(CurrencyUtils.format(totalAVencer),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ── Saldos por Conta ───────────────────────────────────────────────────────────

@Composable
private fun SaldosContaSection(saldos: List<SaldoConta>) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                "Saldo das contas",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            saldos.forEach { conta ->
                SaldoContaRow(conta)
                if (conta != saldos.last()) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                }
            }
        }
    }
}

@Composable
private fun SaldoContaRow(conta: SaldoConta) {
    val icone = when (conta.tipo) {
        TipoConta.CARTEIRA  -> Icons.Default.Wallet
        TipoConta.CORRENTE  -> Icons.Default.AccountBalance
        TipoConta.CARTAO    -> Icons.Default.CreditCard
    }
    val positivo = conta.saldoAtual >= 0

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icone, contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.primary)
        Column(Modifier.weight(1f)) {
            Text(conta.contaNome, style = MaterialTheme.typography.bodyMedium)
            Text(
                buildString {
                    append("↑ ${CurrencyUtils.format(conta.totalEntradas)}")
                    append("  ↓ ${CurrencyUtils.format(conta.totalSaidas)}")
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            CurrencyUtils.format(conta.saldoAtual),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = if (positivo) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.error
        )
    }
}

// ── Dashboard de Categorias ────────────────────────────────────────────────────

@Composable
private fun DashboardCategorias(
    gastos: List<GastoPorCategoria>,
    totalDespesas: Double,
    onCategoria: (Long) -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Gastos por Categoria",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "${gastos.size} categorias",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (totalDespesas > 0) {
                Spacer(Modifier.height(8.dp))
                BarraEmpilhada(gastos, totalDespesas)
                Spacer(Modifier.height(8.dp))
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            gastos.forEach { gasto ->
                CategoriaRow(
                    gasto = gasto,
                    totalDespesas = totalDespesas,
                    onClick = { onCategoria(gasto.categoriaId) }
                )
            }
        }
    }
}

@Composable
private fun BarraEmpilhada(gastos: List<GastoPorCategoria>, total: Double) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(RoundedCornerShape(5.dp))
    ) {
        gastos.forEach { gasto ->
            val pct = if (total > 0) (gasto.total / total).toFloat() else 0f
            val cor = try { Color(AndroidColor.parseColor(gasto.categoriaCorHex)) }
                      catch (_: Exception) { Color.Gray }
            Box(
                modifier = Modifier
                    .weight(pct.coerceAtLeast(0.001f))
                    .fillMaxHeight()
                    .background(cor)
            )
        }
    }
}

@Composable
private fun CategoriaRow(
    gasto: GastoPorCategoria,
    totalDespesas: Double,
    onClick: () -> Unit
) {
    val pct = if (totalDespesas > 0) (gasto.total / totalDespesas).toFloat() else 0f
    val animPct by animateFloatAsState(targetValue = pct, label = "cat_prog")
    val cor = try { Color(AndroidColor.parseColor(gasto.categoriaCorHex)) }
              catch (_: Exception) { MaterialTheme.colorScheme.primary }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(Modifier.size(12.dp).clip(CircleShape).background(cor))

        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(gasto.categoriaNome, style = MaterialTheme.typography.bodyMedium)
                Text(
                    "${(pct * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            LinearProgressIndicator(
                progress = { animPct },
                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                color = cor,
                trackColor = cor.copy(alpha = 0.15f)
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                CurrencyUtils.format(gasto.total),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Icon(Icons.Default.ChevronRight, contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// ── Seletor de Mês ─────────────────────────────────────────────────────────────

@Composable
private fun MesSelectorRow(filtro: FiltroMes, onAnterior: () -> Unit, onSeguinte: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onAnterior) {
            Icon(Icons.Default.ChevronLeft, contentDescription = "Mês anterior")
        }
        Text(
            text = DateUtils.formatMonth(DateUtils.startOfMonth(filtro.year, filtro.month)),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        IconButton(onClick = onSeguinte) {
            Icon(Icons.Default.ChevronRight, contentDescription = "Mês seguinte")
        }
    }
}

// ── Card de Lançamento ─────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LancamentoCard(
    lancamento: LancamentoComDetalhes,
    onDelete: () -> Unit,
    onClick: () -> Unit
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) { onDelete(); true } else false
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.errorContainer)
                    .padding(end = 16.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Icon(Icons.Default.Delete, contentDescription = "Excluir",
                    tint = MaterialTheme.colorScheme.onErrorContainer)
            }
        }
    ) {
        Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            lancamento.descricao,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        NaturezaBadge(lancamento.natureza)
                    }
                    Text(
                        buildString {
                            lancamento.categoriaNome?.let { append(it) }
                            append(" • ")
                            append(DateUtils.format(lancamento.data))
                            lancamento.contaNome?.let { append(" • $it") }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    buildString {
                        if (lancamento.tipo == TipoLancamento.RECEITA ||
                            lancamento.natureza == NaturezaLancamento.EMPRESTIMO_RECEBIDO)
                            append("+") else append("-")
                        append(CurrencyUtils.format(lancamento.valor))
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (lancamento.tipo == TipoLancamento.RECEITA)
                        MaterialTheme.colorScheme.primary
                    else
                        MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

// ── Badge de Natureza ──────────────────────────────────────────────────────────

@Composable
private fun NaturezaBadge(natureza: NaturezaLancamento) {
    val (label, cor) = when (natureza) {
        NaturezaLancamento.IMPOSTO              -> "Imposto" to Color(0xFFE65100)
        NaturezaLancamento.EMPRESTIMO_PAGO      -> "Empréstimo" to Color(0xFF6A1B9A)
        NaturezaLancamento.EMPRESTIMO_RECEBIDO  -> "Empréstimo" to Color(0xFF1565C0)
        NaturezaLancamento.TRANSFERENCIA        -> "Transferência" to Color(0xFF00695C)
        NaturezaLancamento.NORMAL               -> return  // sem badge
    }
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = cor.copy(alpha = 0.15f)
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
            style = MaterialTheme.typography.labelSmall,
            color = cor
        )
    }
}
