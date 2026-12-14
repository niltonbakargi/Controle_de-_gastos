package com.gastozen.ui.produtos

import android.graphics.Color as AndroidColor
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gastozen.data.model.ProdutoComLoja
import com.gastozen.util.CurrencyUtils
import com.gastozen.util.DateUtils
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProdutosCompradosScreen(
    viewModel: ProdutosCompradosViewModel,
    onBack: () -> Unit,
    onVerLancamento: (Long) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val mes by viewModel.mes.collectAsStateWithLifecycle()
    val state by viewModel.dashboardState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Produtos Comprados") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, "Voltar")
                    }
                }
            )
        },
        modifier = modifier
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // ── Seletor de mês ────────────────────────────────────────────────
            MesSelectorRow(
                mes = mes,
                onAnterior = viewModel::mesAnterior,
                onProximo = viewModel::proximoMes
            )

            // ── Seletor de modo ───────────────────────────────────────────────
            ModoSelectorRow(
                modoAtual = state.modo,
                onSelect = viewModel::setModo
            )

            HorizontalDivider()

            if (state.quantidadeItens == 0) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        "Nenhum produto registrado neste mês.\nEscaneie um QR Code de NF-e para começar.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // ── Resumo do mês ─────────────────────────────────────────
                    item { ResumoBannerCard(state) }

                    when (state.modo) {
                        // ── Modo Lista ────────────────────────────────────────
                        ModoVisualizacao.LISTA -> {
                            items(state.produtos, key = { "l_${it.id}" }) { produto ->
                                ProdutoListaCard(
                                    produto = produto,
                                    onClick = { onVerLancamento(produto.lancamentoId) }
                                )
                            }
                        }

                        // ── Modo Por Loja ─────────────────────────────────────
                        ModoVisualizacao.LOJA -> {
                            state.porEstabelecimento.forEach { grupo ->
                                item(key = "loja_${grupo.cnpj ?: "manual"}") {
                                    EstabelecimentoHeader(grupo)
                                }
                                items(grupo.produtos, key = { "p_${it.id}" }) { produto ->
                                    ProdutoCompactCard(
                                        produto = produto,
                                        onClick = { onVerLancamento(produto.lancamentoId) }
                                    )
                                }
                                item { Spacer(Modifier.height(4.dp)) }
                            }
                        }

                        // ── Modo Ranking ──────────────────────────────────────
                        ModoVisualizacao.RANKING -> {
                            item {
                                Text(
                                    "Produtos mais gastos no mês",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            items(
                                items = state.ranking.take(30),
                                key = { "r_${it.nome}" }
                            ) { item ->
                                RankingCard(
                                    item = item,
                                    posicao = state.ranking.indexOf(item) + 1,
                                    totalGastoMes = state.totalGasto
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── Seletor de mês ─────────────────────────────────────────────────────────────

@Composable
private fun MesSelectorRow(mes: LocalDate, onAnterior: () -> Unit, onProximo: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onAnterior) {
            Icon(Icons.Default.ChevronLeft, "Mês anterior")
        }
        Text(
            "${mes.month.getDisplayName(TextStyle.FULL, Locale("pt", "BR")).replaceFirstChar { it.uppercase() }} ${mes.year}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        IconButton(
            onClick = onProximo,
            enabled = mes.isBefore(LocalDate.now().withDayOfMonth(1))
        ) {
            Icon(Icons.Default.ChevronRight, "Próximo mês")
        }
    }
}

// ── Seletor de modo ────────────────────────────────────────────────────────────

@Composable
private fun ModoSelectorRow(modoAtual: ModoVisualizacao, onSelect: (ModoVisualizacao) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ModoChip(
            label = "Lista",
            icon = Icons.Default.List,
            selected = modoAtual == ModoVisualizacao.LISTA,
            onClick = { onSelect(ModoVisualizacao.LISTA) }
        )
        ModoChip(
            label = "Por Loja",
            icon = Icons.Default.Store,
            selected = modoAtual == ModoVisualizacao.LOJA,
            onClick = { onSelect(ModoVisualizacao.LOJA) }
        )
        ModoChip(
            label = "Ranking",
            icon = Icons.Default.Leaderboard,
            selected = modoAtual == ModoVisualizacao.RANKING,
            onClick = { onSelect(ModoVisualizacao.RANKING) }
        )
    }
}

@Composable
private fun ModoChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        leadingIcon = { Icon(icon, null, modifier = Modifier.size(16.dp)) }
    )
}

// ── Banner de resumo ───────────────────────────────────────────────────────────

@Composable
private fun ResumoBannerCard(state: ProdutosDashboardState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    "${state.quantidadeItens} produto${if (state.quantidadeItens != 1) "s" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                when (state.modo) {
                    ModoVisualizacao.LOJA -> Text(
                        "${state.porEstabelecimento.size} estabelecimento${if (state.porEstabelecimento.size != 1) "s" else ""}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    ModoVisualizacao.RANKING -> Text(
                        "${state.ranking.size} produto${if (state.ranking.size != 1) "s" else ""} distintos",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    else -> Unit
                }
            }
            Text(
                CurrencyUtils.format(state.totalGasto),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

// ── Modo Lista — card completo ─────────────────────────────────────────────────

@Composable
private fun ProdutoListaCard(produto: ProdutoComLoja, onClick: () -> Unit) {
    val cor = corCategoria(produto.categoriaCorHex)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(cor))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(produto.nome,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (!produto.categoriaNome.isNullOrBlank()) {
                        CategoriaBadge(produto.categoriaNome, cor)
                    }
                    produto.lojaDescricao?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Text(
                    DateUtils.format(produto.data),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    CurrencyUtils.format(produto.valorTotal),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error
                )
                if (produto.quantidade != 1.0 || produto.valorUnitario > 0) {
                    Text(
                        "${qtdFmt(produto.quantidade)} × ${CurrencyUtils.format(produto.valorUnitario)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

// ── Modo Por Loja — header do grupo ───────────────────────────────────────────

@Composable
private fun EstabelecimentoHeader(grupo: GrupoEstabelecimento) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        if (grupo.cnpj != null) Icons.Default.Store else Icons.Default.EditNote,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        grupo.nomeExibicao,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (grupo.cnpj != null) {
                    Text(
                        "CNPJ: ${cnpjFormatado(grupo.cnpj)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    "${grupo.quantidadeItens} item${if (grupo.quantidadeItens != 1) "ns" else ""}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                CurrencyUtils.format(grupo.totalGasto),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

// ── Modo Por Loja — card compacto de produto ──────────────────────────────────

@Composable
private fun ProdutoCompactCard(produto: ProdutoComLoja, onClick: () -> Unit) {
    val cor = corCategoria(produto.categoriaCorHex)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(cor))
            Text(
                produto.nome,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (produto.quantidade != 1.0) {
                Text(
                    "${qtdFmt(produto.quantidade)}×",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                CurrencyUtils.format(produto.valorTotal),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

// ── Modo Ranking ───────────────────────────────────────────────────────────────

@Composable
private fun RankingCard(item: ItemRanking, posicao: Int, totalGastoMes: Double) {
    val pct = if (totalGastoMes > 0) (item.totalGasto / totalGastoMes).toFloat() else 0f
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    // Posição com cor diferente para top 3
                    val posCorFundo = when (posicao) {
                        1 -> Color(0xFFFFD700) // ouro
                        2 -> Color(0xFFC0C0C0) // prata
                        3 -> Color(0xFFCD7F32) // bronze
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }
                    Surface(
                        shape = CircleShape,
                        color = posCorFundo,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                "$posicao",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (posicao <= 3) Color.Black
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        item.nome,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    CurrencyUtils.format(item.totalGasto),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error
                )
            }
            // Barra de progresso relativa ao total do mês
            LinearProgressIndicator(
                progress = { pct.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = MaterialTheme.colorScheme.error,
                trackColor = MaterialTheme.colorScheme.errorContainer
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LabelValor(
                    "Compras",
                    "${item.quantidadeCompras}×"
                )
                if (item.totalQuantidade != item.quantidadeCompras.toDouble()) {
                    LabelValor(
                        "Qtd total",
                        qtdFmt(item.totalQuantidade)
                    )
                }
                LabelValor(
                    "% do mês",
                    "${(pct * 100).toInt()}%"
                )
            }
        }
    }
}

@Composable
private fun LabelValor(label: String, valor: String) {
    Column {
        Text(label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(valor,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold)
    }
}

// ── Badge de categoria ─────────────────────────────────────────────────────────

@Composable
private fun CategoriaBadge(nome: String, cor: Color) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = cor.copy(alpha = 0.15f)
    ) {
        Text(
            nome,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
            style = MaterialTheme.typography.labelSmall,
            color = cor,
            maxLines = 1
        )
    }
}

// ── Helpers ────────────────────────────────────────────────────────────────────

private fun corCategoria(hex: String?): Color =
    hex?.let { runCatching { Color(AndroidColor.parseColor(it)) }.getOrNull() }
        ?: Color(0xFF9E9E9E.toInt())

private fun qtdFmt(qtd: Double): String =
    if (qtd == qtd.toLong().toDouble()) qtd.toLong().toString()
    else "%.3f".format(qtd).trimEnd('0').trimEnd(',')

private fun cnpjFormatado(cnpj: String): String =
    if (cnpj.length == 14)
        "${cnpj.substring(0,2)}.${cnpj.substring(2,5)}.${cnpj.substring(5,8)}/${cnpj.substring(8,12)}-${cnpj.substring(12)}"
    else cnpj
