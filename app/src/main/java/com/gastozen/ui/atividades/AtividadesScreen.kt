package com.gastozen.ui.atividades

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gastozen.data.model.Atividade
import com.gastozen.data.model.DespesaFixa
import com.gastozen.data.model.QuadranteAtividade

private val CorProjetos    = Color(0xFFE3F2FD)
private val CorParaHoje    = Color(0xFFE8F5E9)
private val CorFantasmas   = Color(0xFFFCE4EC)
private val CorImportantes = Color(0xFFFFF8E1)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AtividadesScreen(
    viewModel: AtividadesViewModel,
    onCalendario: () -> Unit,
    onAvaliacao: () -> Unit,
    onGastos: () -> Unit,
    onGraficoAvaliacao: () -> Unit
) {
    val projetos      by viewModel.projetos.collectAsState()
    val paraHoje      by viewModel.paraHoje.collectAsState()
    val fantasmas     by viewModel.fantasmas.collectAsState()
    val importantes   by viewModel.importantes.collectAsState()
    val subAtividades by viewModel.subAtividades.collectAsState()
    val contasHoje    by viewModel.contasVencendoHoje.collectAsState()

    var dialogQuadrante    by remember { mutableStateOf<QuadranteAtividade?>(null) }
    var dialogParaAmanha   by remember { mutableStateOf(false) }
    var editandoAtividade  by remember { mutableStateOf<Atividade?>(null) }
    var adicionandoFilhoA  by remember { mutableStateOf<Atividade?>(null) }
    var quadranteExpandido by remember { mutableStateOf<QuadranteAtividade?>(null) }

    if (quadranteExpandido != null) {
        val q = quadranteExpandido!!
        val itens = when (q) {
            QuadranteAtividade.PROJETOS    -> projetos
            QuadranteAtividade.PARA_HOJE   -> paraHoje
            QuadranteAtividade.FANTASMAS   -> fantasmas
            QuadranteAtividade.IMPORTANTES -> importantes
            else                           -> emptyList()
        }
        val cor = when (q) {
            QuadranteAtividade.PROJETOS    -> CorProjetos
            QuadranteAtividade.PARA_HOJE   -> CorParaHoje
            QuadranteAtividade.FANTASMAS   -> CorFantasmas
            QuadranteAtividade.IMPORTANTES -> CorImportantes
            else                           -> Color.White
        }

        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(q.label()) },
                    navigationIcon = {
                        IconButton(onClick = { quadranteExpandido = null }) {
                            Icon(Icons.Default.ArrowBack, "Voltar")
                        }
                    },
                    actions = {
                        IconButton(onClick = { dialogQuadrante = q }) {
                            Icon(Icons.Default.Add, "Adicionar")
                        }
                    }
                )
            }
        ) { padding ->
            QuadranteListaExpandida(
                itens = itens,
                subAtividades = subAtividades,
                contasHoje = if (q == QuadranteAtividade.PARA_HOJE) contasHoje else emptyList(),
                cor = cor,
                modifier = Modifier.padding(padding),
                onConcluir = { viewModel.concluir(it) },
                onDeletar  = { viewModel.deletar(it) },
                onEditar   = { editandoAtividade = it },
                onAdicionarFilho = { adicionandoFilhoA = it }
            )
        }
    } else {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Controle de Atividades") },
                    actions = {
                        IconButton(onClick = onCalendario) {
                            Icon(Icons.Default.CalendarMonth, "Calendario")
                        }
                    }
                )
            },
            bottomBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { dialogParaAmanha = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.WbSunny, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Para Amanha", maxLines = 1)
                        }
                        Button(
                            onClick = onAvaliacao,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Star, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Avaliacao", maxLines = 1)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onGastos,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.AccountBalance, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Gastos", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onGraficoAvaliacao,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.BarChart, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Grafico", maxLines = 1)
                        }
                    }
                }
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuadranteCard(
                        titulo = "Projetos",
                        itens = projetos,
                        cor = CorProjetos,
                        subAtividades = subAtividades,
                        modifier = Modifier.weight(1f),
                        onAdicionar = { dialogQuadrante = QuadranteAtividade.PROJETOS },
                        onExpandir  = { quadranteExpandido = QuadranteAtividade.PROJETOS },
                        onConcluir  = { viewModel.concluir(it) },
                        onDeletar   = { viewModel.deletar(it) },
                        onEditar    = { editandoAtividade = it },
                        onAdicionarFilho = { adicionandoFilhoA = it }
                    )
                    QuadranteCard(
                        titulo = "Para Hoje",
                        itens = paraHoje,
                        cor = CorParaHoje,
                        subAtividades = subAtividades,
                        contasHoje = contasHoje,
                        modifier = Modifier.weight(1f),
                        onAdicionar = { dialogQuadrante = QuadranteAtividade.PARA_HOJE },
                        onExpandir  = { quadranteExpandido = QuadranteAtividade.PARA_HOJE },
                        onConcluir  = { viewModel.concluir(it) },
                        onDeletar   = { viewModel.deletar(it) },
                        onEditar    = { editandoAtividade = it },
                        onAdicionarFilho = { adicionandoFilhoA = it }
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuadranteCard(
                        titulo = "Fantasmas",
                        itens = fantasmas,
                        cor = CorFantasmas,
                        subAtividades = subAtividades,
                        modifier = Modifier.weight(1f),
                        onAdicionar = { dialogQuadrante = QuadranteAtividade.FANTASMAS },
                        onExpandir  = { quadranteExpandido = QuadranteAtividade.FANTASMAS },
                        onConcluir  = { viewModel.concluir(it) },
                        onDeletar   = { viewModel.deletar(it) },
                        onEditar    = { editandoAtividade = it },
                        onAdicionarFilho = { adicionandoFilhoA = it }
                    )
                    QuadranteCard(
                        titulo = "Importantes",
                        itens = importantes,
                        cor = CorImportantes,
                        subAtividades = subAtividades,
                        modifier = Modifier.weight(1f),
                        onAdicionar = { dialogQuadrante = QuadranteAtividade.IMPORTANTES },
                        onExpandir  = { quadranteExpandido = QuadranteAtividade.IMPORTANTES },
                        onConcluir  = { viewModel.concluir(it) },
                        onDeletar   = { viewModel.deletar(it) },
                        onEditar    = { editandoAtividade = it },
                        onAdicionarFilho = { adicionandoFilhoA = it }
                    )
                }
            }
        }
    }

    // ── Dialogs ────────────────────────────────────────────────────────────────

    dialogQuadrante?.let { quadrante ->
        TextoDialog(
            titulo = "Adicionar em ${quadrante.label()}",
            onConfirmar = { texto ->
                viewModel.adicionar(quadrante, texto)
                dialogQuadrante = null
            },
            onDismiss = { dialogQuadrante = null }
        )
    }

    if (dialogParaAmanha) {
        TextoDialog(
            titulo = "Adicionar para amanha",
            placeholder = "O que voce vai fazer amanha?",
            onConfirmar = { texto ->
                viewModel.adicionarParaAmanha(texto)
                dialogParaAmanha = false
            },
            onDismiss = { dialogParaAmanha = false }
        )
    }

    editandoAtividade?.let { atividade ->
        TextoDialog(
            titulo = "Editar",
            textoInicial = atividade.texto,
            confirmLabel = "Salvar",
            onConfirmar = { novoTexto ->
                viewModel.editar(atividade, novoTexto)
                editandoAtividade = null
            },
            onDismiss = { editandoAtividade = null }
        )
    }

    adicionandoFilhoA?.let { pai ->
        TextoDialog(
            titulo = "Sub-tarefa de: ${pai.texto.take(30)}",
            placeholder = "Descricao da sub-tarefa...",
            confirmLabel = "Adicionar",
            onConfirmar = { texto ->
                viewModel.adicionarFilho(pai, texto)
                adicionandoFilhoA = null
            },
            onDismiss = { adicionandoFilhoA = null }
        )
    }
}

// ─── Quadrante expandido (tela cheia) ────────────────────────────────────────

@Composable
private fun QuadranteListaExpandida(
    itens: List<Atividade>,
    subAtividades: Map<Long, List<Atividade>>,
    contasHoje: List<DespesaFixa> = emptyList(),
    cor: Color,
    modifier: Modifier = Modifier,
    onConcluir: (Atividade) -> Unit,
    onDeletar: (Atividade) -> Unit,
    onEditar: (Atividade) -> Unit,
    onAdicionarFilho: (Atividade) -> Unit
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(cor)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (contasHoje.isNotEmpty()) {
            item { ContasHojeSecao(contas = contasHoje) }
        }

        if (itens.isEmpty() && contasHoje.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillParentMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Nenhuma atividade ainda.",
                        color = Color(0xFF607D8B),
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        } else {
            items(itens, key = { it.id }) { atividade ->
                val filhos = subAtividades[atividade.id] ?: emptyList()
                AtividadeComFilhos(
                    atividade = atividade,
                    filhos = filhos,
                    subAtividades = subAtividades,
                    onConcluir = onConcluir,
                    onDeletar = onDeletar,
                    onEditar = onEditar,
                    onAdicionarFilho = onAdicionarFilho
                )
            }
        }
    }
}

// ─── Quadrante Card (grade 2x2) ──────────────────────────────────────────────

@Composable
private fun QuadranteCard(
    titulo: String,
    itens: List<Atividade>,
    cor: Color,
    subAtividades: Map<Long, List<Atividade>>,
    contasHoje: List<DespesaFixa> = emptyList(),
    modifier: Modifier = Modifier,
    onAdicionar: () -> Unit,
    onExpandir: () -> Unit,
    onConcluir: (Atividade) -> Unit,
    onDeletar: (Atividade) -> Unit,
    onEditar: (Atividade) -> Unit,
    onAdicionarFilho: (Atividade) -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(12.dp))
            .background(cor)
            .padding(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onExpandir() },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF37474F),
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 4.dp)
            )
            IconButton(
                onClick = onAdicionar,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    Icons.Default.Add,
                    contentDescription = "Adicionar",
                    tint = Color(0xFF37474F),
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        HorizontalDivider(
            color = Color(0xFF37474F).copy(alpha = 0.2f),
            modifier = Modifier.padding(vertical = 4.dp)
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (contasHoje.isNotEmpty()) {
                item { ContasHojeSecao(contas = contasHoje) }
            }
            items(itens, key = { it.id }) { atividade ->
                val filhos = subAtividades[atividade.id] ?: emptyList()
                AtividadeComFilhos(
                    atividade = atividade,
                    filhos = filhos,
                    subAtividades = subAtividades,
                    onConcluir = onConcluir,
                    onDeletar = onDeletar,
                    onEditar = onEditar,
                    onAdicionarFilho = onAdicionarFilho
                )
            }
        }
    }
}

// ─── Seção de contas vencendo hoje ───────────────────────────────────────────

@Composable
private fun ContasHojeSecao(contas: List<DespesaFixa>) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = "Contas hoje",
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFF795548),
            modifier = Modifier.padding(start = 2.dp, bottom = 1.dp)
        )
        contas.forEach { conta ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFFFF8F00).copy(alpha = 0.15f))
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.Receipt,
                    contentDescription = null,
                    modifier = Modifier.size(9.dp),
                    tint = Color(0xFF795548)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = conta.nome,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                    color = Color(0xFF4E342E),
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "R$ ${"%.2f".format(conta.valor).replace('.', ',')}",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color(0xFF795548)
                )
            }
        }
        HorizontalDivider(
            color = Color(0xFF795548).copy(alpha = 0.2f),
            modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
        )
    }
}

// ─── Item pai + filhos + netos inline ────────────────────────────────────────

@Composable
private fun AtividadeComFilhos(
    atividade: Atividade,
    filhos: List<Atividade>,
    subAtividades: Map<Long, List<Atividade>>,
    onConcluir: (Atividade) -> Unit,
    onDeletar: (Atividade) -> Unit,
    onEditar: (Atividade) -> Unit,
    onAdicionarFilho: (Atividade) -> Unit
) {
    Column {
        AtividadeItem(
            atividade = atividade,
            temFilhos = filhos.isNotEmpty(),
            onConcluir = { onConcluir(atividade) },
            onDeletar = { onDeletar(atividade) },
            onEditar = { onEditar(atividade) },
            onAdicionarFilho = { onAdicionarFilho(atividade) }
        )

        filhos.forEachIndexed { index, filho ->
            val isUltimoFilho = index == filhos.size - 1
            val netos = subAtividades[filho.id] ?: emptyList()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp),
                verticalAlignment = Alignment.Top
            ) {
                ConectorArvore(
                    isUltimo = isUltimoFilho,
                    modifier = Modifier
                        .width(16.dp)
                        .height(28.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    SubAtividadeItem(
                        atividade = filho,
                        temFilhos = netos.isNotEmpty(),
                        onConcluir = { onConcluir(filho) },
                        onDeletar = { onDeletar(filho) },
                        onAdicionarFilho = { onAdicionarFilho(filho) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    netos.forEachIndexed { ni, neto ->
                        val isUltimoNeto = ni == netos.size - 1
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ConectorArvore(
                                isUltimo = isUltimoNeto,
                                modifier = Modifier
                                    .width(14.dp)
                                    .height(24.dp)
                            )
                            SubSubAtividadeItem(
                                atividade = neto,
                                onConcluir = { onConcluir(neto) },
                                onDeletar = { onDeletar(neto) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

// ─── Conector visual (├── / └──) ─────────────────────────────────────────────

@Composable
private fun ConectorArvore(isUltimo: Boolean, modifier: Modifier = Modifier) {
    val lineColor = Color(0xFF607D8B).copy(alpha = 0.6f)
    Canvas(modifier = modifier) {
        val stroke = 1.2.dp.toPx()
        val midX = size.width * 0.35f
        val midY = size.height / 2f

        drawLine(
            color = lineColor,
            start = Offset(midX, 0f),
            end = Offset(midX, if (isUltimo) midY else size.height),
            strokeWidth = stroke
        )
        drawLine(
            color = lineColor,
            start = Offset(midX, midY),
            end = Offset(size.width, midY),
            strokeWidth = stroke
        )
    }
}

// ─── Item raiz (nível 0) ──────────────────────────────────────────────────────

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun AtividadeItem(
    atividade: Atividade,
    temFilhos: Boolean,
    onConcluir: () -> Unit,
    onDeletar: () -> Unit,
    onEditar: () -> Unit,
    onAdicionarFilho: () -> Unit
) {
    var menuAberto by remember { mutableStateOf(false) }

    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(6.dp))
                .background(Color.White.copy(alpha = 0.6f))
                .combinedClickable(
                    onClick = { menuAberto = true },
                    onLongClick = { onConcluir() }
                )
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (atividade.dataAgendada != null) {
                Icon(
                    Icons.Default.Schedule,
                    contentDescription = null,
                    modifier = Modifier.size(12.dp),
                    tint = Color(0xFF607D8B)
                )
            }
            if (temFilhos) {
                Icon(
                    Icons.Default.AccountTree,
                    contentDescription = null,
                    modifier = Modifier.size(10.dp),
                    tint = Color(0xFF607D8B).copy(alpha = 0.7f)
                )
            }
            Text(
                text = atividade.texto,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF263238),
                modifier = Modifier.weight(1f)
            )
        }

        DropdownMenu(expanded = menuAberto, onDismissRequest = { menuAberto = false }) {
            DropdownMenuItem(
                text = { Text("Editar") },
                leadingIcon = { Icon(Icons.Default.Edit, null) },
                onClick = { menuAberto = false; onEditar() }
            )
            DropdownMenuItem(
                text = { Text("Adicionar sub-tarefa") },
                leadingIcon = { Icon(Icons.Default.SubdirectoryArrowRight, null) },
                onClick = { menuAberto = false; onAdicionarFilho() }
            )
            DropdownMenuItem(
                text = { Text("Concluir") },
                leadingIcon = { Icon(Icons.Default.Check, null) },
                onClick = { menuAberto = false; onConcluir() }
            )
            DropdownMenuItem(
                text = { Text("Excluir") },
                leadingIcon = { Icon(Icons.Default.Delete, null) },
                onClick = { menuAberto = false; onDeletar() }
            )
        }
    }
}

// ─── Sub-item nível 1 ─────────────────────────────────────────────────────────

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun SubAtividadeItem(
    atividade: Atividade,
    temFilhos: Boolean = false,
    onConcluir: () -> Unit,
    onDeletar: () -> Unit,
    onAdicionarFilho: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuAberto by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(4.dp))
                .background(Color.White.copy(alpha = 0.45f))
                .combinedClickable(
                    onClick = { menuAberto = true },
                    onLongClick = { onConcluir() }
                )
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (temFilhos) {
                Icon(
                    Icons.Default.AccountTree,
                    contentDescription = null,
                    modifier = Modifier.size(8.dp),
                    tint = Color(0xFF607D8B).copy(alpha = 0.6f)
                )
            } else {
                Icon(
                    Icons.Default.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(9.dp),
                    tint = Color(0xFF607D8B).copy(alpha = 0.7f)
                )
            }
            Spacer(Modifier.width(3.dp))
            Text(
                text = atividade.texto,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                color = Color(0xFF37474F),
                modifier = Modifier.weight(1f)
            )
        }

        DropdownMenu(expanded = menuAberto, onDismissRequest = { menuAberto = false }) {
            DropdownMenuItem(
                text = { Text("Adicionar sub-tarefa") },
                leadingIcon = { Icon(Icons.Default.SubdirectoryArrowRight, null) },
                onClick = { menuAberto = false; onAdicionarFilho() }
            )
            DropdownMenuItem(
                text = { Text("Concluir") },
                leadingIcon = { Icon(Icons.Default.Check, null) },
                onClick = { menuAberto = false; onConcluir() }
            )
            DropdownMenuItem(
                text = { Text("Excluir") },
                leadingIcon = { Icon(Icons.Default.Delete, null) },
                onClick = { menuAberto = false; onDeletar() }
            )
        }
    }
}

// ─── Sub-item nível 2 ─────────────────────────────────────────────────────────

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun SubSubAtividadeItem(
    atividade: Atividade,
    onConcluir: () -> Unit,
    onDeletar: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuAberto by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(3.dp))
                .background(Color.White.copy(alpha = 0.3f))
                .combinedClickable(
                    onClick = { menuAberto = true },
                    onLongClick = { onConcluir() }
                )
                .padding(horizontal = 5.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                modifier = Modifier.size(8.dp),
                tint = Color(0xFF607D8B).copy(alpha = 0.5f)
            )
            Spacer(Modifier.width(2.dp))
            Text(
                text = atividade.texto,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 9.sp),
                color = Color(0xFF546E7A),
                modifier = Modifier.weight(1f)
            )
        }

        DropdownMenu(expanded = menuAberto, onDismissRequest = { menuAberto = false }) {
            DropdownMenuItem(
                text = { Text("Concluir") },
                leadingIcon = { Icon(Icons.Default.Check, null) },
                onClick = { menuAberto = false; onConcluir() }
            )
            DropdownMenuItem(
                text = { Text("Excluir") },
                leadingIcon = { Icon(Icons.Default.Delete, null) },
                onClick = { menuAberto = false; onDeletar() }
            )
        }
    }
}

// ─── Dialog genérico ─────────────────────────────────────────────────────────

@Composable
fun TextoDialog(
    titulo: String,
    textoInicial: String = "",
    placeholder: String = "Digite aqui...",
    confirmLabel: String = "Adicionar",
    onConfirmar: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var texto by remember { mutableStateOf(textoInicial) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(titulo) },
        text = {
            OutlinedTextField(
                value = texto,
                onValueChange = { texto = it },
                placeholder = { Text(placeholder) },
                singleLine = false,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirmar(texto) }) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

private fun QuadranteAtividade.label(): String = when (this) {
    QuadranteAtividade.PROJETOS    -> "Projetos"
    QuadranteAtividade.PARA_HOJE   -> "Para Hoje"
    QuadranteAtividade.FANTASMAS   -> "Fantasmas"
    QuadranteAtividade.IMPORTANTES -> "Importantes"
    QuadranteAtividade.AGENDADA    -> "Agenda"
}
