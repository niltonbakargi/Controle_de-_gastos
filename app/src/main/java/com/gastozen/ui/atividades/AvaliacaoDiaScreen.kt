package com.gastozen.ui.atividades

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import com.gastozen.data.model.AvaliacaoDia
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val FORMATTER_EXIBICAO = DateTimeFormatter.ofPattern("dd/MM/yyyy")
private val ISO = DateTimeFormatter.ISO_LOCAL_DATE

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AvaliacaoDiaScreen(
    viewModel: AtividadesViewModel,
    onBack: () -> Unit
) {
    val avaliacaoHoje      by viewModel.avaliacaoHoje.collectAsState()
    val historico          by viewModel.historicoAvaliacoes.collectAsState()
    val diasSemAvaliacao   by viewModel.diasSemAvaliacao.collectAsState()

    val hoje = remember { LocalDate.now() }
    val diasPassados = remember(diasSemAvaliacao) {
        diasSemAvaliacao.filter { it.isBefore(hoje) }
    }

    var mostrarHistorico     by remember { mutableStateOf(false) }
    var dataSelecionada      by remember { mutableStateOf<LocalDate?>(null) }
    var avaliacaoSelecionada by remember { mutableStateOf<AvaliacaoDia?>(null) }

    // Carrega avaliacao do dia selecionado (apenas para datas passadas)
    LaunchedEffect(dataSelecionada) {
        val data = dataSelecionada
        if (data != null && !data.isEqual(hoje)) {
            avaliacaoSelecionada = viewModel.buscarAvaliacaoPorData(data.format(ISO))
        } else {
            avaliacaoSelecionada = null
        }
    }

    val titulo = when {
        mostrarHistorico   -> "Historico de Avaliacoes"
        dataSelecionada != null -> {
            val d = dataSelecionada!!
            if (d.isEqual(hoje)) "Avaliacao de Hoje"
            else "Avaliacao de ${d.format(FORMATTER_EXIBICAO)}"
        }
        diasPassados.isNotEmpty() -> "Dias sem avaliacao"
        else -> "Avaliacao do Dia"
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(titulo) },
                navigationIcon = {
                    IconButton(onClick = {
                        when {
                            mostrarHistorico -> mostrarHistorico = false
                            dataSelecionada != null -> {
                                if (diasPassados.isNotEmpty()) dataSelecionada = null
                                else onBack()
                            }
                            else -> onBack()
                        }
                    }) {
                        Icon(Icons.Default.ArrowBack, "Voltar")
                    }
                },
                actions = {
                    if (!mostrarHistorico && dataSelecionada == null) {
                        TextButton(onClick = { mostrarHistorico = true }) {
                            Text("Historico")
                        }
                    }
                }
            )
        }
    ) { padding ->
        when {
            mostrarHistorico -> {
                HistoricoContent(
                    historico = historico,
                    onDeletar = { viewModel.deletarAvaliacao(it) },
                    modifier = Modifier.padding(padding)
                )
            }

            dataSelecionada != null -> {
                val data = dataSelecionada!!
                val isHoje = data.isEqual(hoje)
                val avaliacao = if (isHoje) avaliacaoHoje else avaliacaoSelecionada

                AvaliacaoContent(
                    dataLabel = if (isHoje) "Hoje" else data.format(FORMATTER_EXIBICAO),
                    avaliacaoHoje = avaliacao,
                    onSalvar = { nota, just ->
                        viewModel.salvarAvaliacaoParaData(data.format(ISO), nota, just)
                        if (!isHoje) {
                            // Atualiza estado local e volta ao seletor
                            avaliacaoSelecionada = AvaliacaoDia(
                                data = data.format(ISO),
                                nota = nota,
                                justificativa = just.takeIf { it.isNotBlank() }
                            )
                            dataSelecionada = null
                        }
                    },
                    onDeletar = { av ->
                        viewModel.deletarAvaliacao(av)
                        if (!isHoje) avaliacaoSelecionada = null
                    },
                    modifier = Modifier.padding(padding)
                )
            }

            diasPassados.isNotEmpty() -> {
                // Mostra seletor com todos os dias pendentes (passados + hoje se pendente)
                SeletorDiaContent(
                    dias = diasSemAvaliacao,
                    hoje = hoje,
                    onSelecionarDia = { dataSelecionada = it },
                    modifier = Modifier.padding(padding)
                )
            }

            else -> {
                // Apenas hoje pendente — vai direto para o formulario
                AvaliacaoContent(
                    dataLabel = "Hoje",
                    avaliacaoHoje = avaliacaoHoje,
                    onSalvar = { nota, just -> viewModel.salvarAvaliacao(nota, just) },
                    onDeletar = { viewModel.deletarAvaliacao(it) },
                    modifier = Modifier.padding(padding)
                )
            }
        }
    }
}

// ─── Seletor de dias pendentes ────────────────────────────────────────────────

@Composable
private fun SeletorDiaContent(
    dias: List<LocalDate>,
    hoje: LocalDate,
    onSelecionarDia: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.errorContainer
            )
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer
                )
                Text(
                    text = "Voce tem ${dias.size} dia(s) sem avaliacao. Escolha qual avaliar:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(dias) { data ->
                val isHoje = data.isEqual(hoje)
                val label = if (isHoje) "Hoje — ${data.format(FORMATTER_EXIBICAO)}"
                            else data.format(FORMATTER_EXIBICAO)

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelecionarDia(data) },
                    colors = CardDefaults.cardColors(
                        containerColor = if (isHoje)
                            MaterialTheme.colorScheme.primaryContainer
                        else
                            MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                Icons.Default.Star,
                                contentDescription = null,
                                tint = if (isHoje) MaterialTheme.colorScheme.primary
                                       else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (isHoje) FontWeight.Bold else FontWeight.Normal,
                                color = if (isHoje) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Icon(
                            Icons.Default.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

// ─── Formulario / resultado da avaliacao ─────────────────────────────────────

@Composable
private fun AvaliacaoContent(
    dataLabel: String,
    avaliacaoHoje: AvaliacaoDia?,
    onSalvar: (Int, String) -> Unit,
    onDeletar: (AvaliacaoDia) -> Unit,
    modifier: Modifier = Modifier
) {
    if (avaliacaoHoje != null) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Text(
                text = "Avaliacao de $dataLabel",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            NotaDisplay(nota = avaliacaoHoje.nota)

            if (!avaliacaoHoje.justificativa.isNullOrBlank()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Text(
                        text = "\"${avaliacaoHoje.justificativa}\"",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(16.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }

            OutlinedButton(
                onClick = { onDeletar(avaliacaoHoje) },
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                )
            ) {
                Icon(Icons.Default.Delete, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Refazer avaliacao")
            }
        }
    } else {
        var notaSelecionada by remember { mutableStateOf(5) }
        var justificativa   by remember { mutableStateOf("") }

        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Text(
                text = "Como foi $dataLabel?",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Text(
                text = "Selecione uma nota de 0 a 10",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                ) {
                    for (n in 0..5) {
                        NotaButton(
                            nota = n,
                            selecionada = notaSelecionada == n,
                            onClick = { notaSelecionada = n }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                ) {
                    for (n in 6..10) {
                        NotaButton(
                            nota = n,
                            selecionada = notaSelecionada == n,
                            onClick = { notaSelecionada = n }
                        )
                    }
                }
            }

            Text(
                text = notaSelecionada.labelNota(),
                style = MaterialTheme.typography.titleMedium,
                color = notaSelecionada.corNota(),
                fontWeight = FontWeight.SemiBold
            )

            OutlinedTextField(
                value = justificativa,
                onValueChange = { justificativa = it },
                label = { Text("Justificativa (opcional)") },
                placeholder = { Text("Como foi seu dia? O que aconteceu?") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                maxLines = 5
            )

            Button(
                onClick = { onSalvar(notaSelecionada, justificativa) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Check, null)
                Spacer(Modifier.width(8.dp))
                Text("Salvar avaliacao")
            }
        }
    }
}

// ─── Historico ───────────────────────────────────────────────────────────────

@Composable
private fun HistoricoContent(
    historico: List<AvaliacaoDia>,
    onDeletar: (AvaliacaoDia) -> Unit,
    modifier: Modifier = Modifier
) {
    val media = if (historico.isEmpty()) null else historico.map { it.nota }.average()

    Column(modifier = modifier.fillMaxSize()) {
        if (media != null) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "Media geral", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "%.1f".format(media),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        if (historico.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Nenhuma avaliacao registrada ainda.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(historico, key = { it.id }) { avaliacao ->
                    AvaliacaoHistoricoItem(
                        avaliacao = avaliacao,
                        onDeletar = { onDeletar(avaliacao) }
                    )
                }
            }
        }
    }
}

@Composable
private fun AvaliacaoHistoricoItem(
    avaliacao: AvaliacaoDia,
    onDeletar: () -> Unit
) {
    val dataFormatada = try {
        LocalDate.parse(avaliacao.data, ISO).format(FORMATTER_EXIBICAO)
    } catch (e: Exception) {
        avaliacao.data
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(avaliacao.nota.corNota().copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = avaliacao.nota.toString(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = avaliacao.nota.corNota()
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = dataFormatada,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!avaliacao.justificativa.isNullOrBlank()) {
                    Text(
                        text = avaliacao.justificativa,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2
                    )
                }
            }

            IconButton(onClick = onDeletar) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Excluir",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

// ─── Widgets auxiliares ───────────────────────────────────────────────────────

@Composable
private fun NotaButton(nota: Int, selecionada: Boolean, onClick: () -> Unit) {
    val cor = nota.corNota()
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(if (selecionada) cor else cor.copy(alpha = 0.15f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = nota.toString(),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = if (selecionada) FontWeight.Bold else FontWeight.Normal,
            color = if (selecionada) Color.White else cor
        )
    }
}

@Composable
private fun NotaDisplay(nota: Int) {
    Box(
        modifier = Modifier
            .size(100.dp)
            .clip(CircleShape)
            .background(nota.corNota().copy(alpha = 0.15f))
            .border(3.dp, nota.corNota(), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = nota.toString(),
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.Bold,
            color = nota.corNota()
        )
    }
}

private fun Int.corNota(): Color = when {
    this <= 3  -> Color(0xFFE53935)
    this <= 5  -> Color(0xFFFF9800)
    this <= 7  -> Color(0xFFFDD835)
    this <= 9  -> Color(0xFF66BB6A)
    else       -> Color(0xFF1E88E5)
}

private fun Int.labelNota(): String = when {
    this <= 2  -> "Pessimo"
    this <= 4  -> "Ruim"
    this == 5  -> "Regular"
    this <= 7  -> "Bom"
    this <= 9  -> "Otimo"
    else       -> "Perfeito!"
}
