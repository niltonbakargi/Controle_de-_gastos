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
import androidx.compose.ui.unit.sp
import com.gastozen.data.model.Atividade
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val ISO = DateTimeFormatter.ISO_LOCAL_DATE
private val DIAS_SEMANA = listOf("Dom", "Seg", "Ter", "Qua", "Qui", "Sex", "Sab")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarioAtividadesScreen(
    viewModel: AtividadesViewModel,
    onBack: () -> Unit
) {
    val datasComAtividade by viewModel.datasComAtividade.collectAsState()
    var mesAtual by remember { mutableStateOf(YearMonth.now()) }
    var diaSelecionado by remember { mutableStateOf<LocalDate?>(null) }
    val hoje = LocalDate.now()

    // Itens do dia selecionado — remember(diaSelecionado) garante novo flow quando o dia muda
    val itensDoDia by remember(diaSelecionado) {
        diaSelecionado?.let { dia -> viewModel.observarAtividadesDoDia(dia) }
            ?: kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsState(initial = emptyList())

    var dialogAdicionarDia by remember { mutableStateOf(false) }
    var editandoAtividade by remember { mutableStateOf<Atividade?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Agenda") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, "Voltar")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Navegacao de mes
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { mesAtual = mesAtual.minusMonths(1) }) {
                    Icon(Icons.Default.ChevronLeft, "Mes anterior")
                }
                Text(
                    text = mesAtual.month.getDisplayName(TextStyle.FULL, Locale("pt", "BR"))
                        .replaceFirstChar { it.uppercase() } + " ${mesAtual.year}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = { mesAtual = mesAtual.plusMonths(1) }) {
                    Icon(Icons.Default.ChevronRight, "Proximo mes")
                }
            }

            // Cabecalho dias da semana
            Row(modifier = Modifier.fillMaxWidth()) {
                DIAS_SEMANA.forEach { dia ->
                    Text(
                        text = dia,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Grade de dias
            val primeiroDia = mesAtual.atDay(1)
            val offsetInicio = primeiroDia.dayOfWeek.let { dow ->
                // Domingo = 0 offset
                if (dow == DayOfWeek.SUNDAY) 0 else dow.value
            }
            val totalDias = mesAtual.lengthOfMonth()
            val celulas = offsetInicio + totalDias
            val semanas = (celulas + 6) / 7

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (semana in 0 until semanas) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        for (col in 0 until 7) {
                            val diaIndex = semana * 7 + col - offsetInicio + 1
                            if (diaIndex < 1 || diaIndex > totalDias) {
                                Spacer(modifier = Modifier.weight(1f))
                            } else {
                                val data = mesAtual.atDay(diaIndex)
                                val temAtividade = datasComAtividade.contains(data.format(ISO))
                                val eHoje = data == hoje
                                val eSelecionado = data == diaSelecionado

                                DiaCell(
                                    dia = diaIndex,
                                    eHoje = eHoje,
                                    eSelecionado = eSelecionado,
                                    temAtividade = temAtividade,
                                    modifier = Modifier.weight(1f),
                                    onClick = { diaSelecionado = if (eSelecionado) null else data }
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider()

            // Detalhes do dia selecionado
            diaSelecionado?.let { dia ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = dia.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    FilledTonalIconButton(onClick = { dialogAdicionarDia = true }) {
                        Icon(Icons.Default.Add, "Adicionar")
                    }
                }

                if (itensDoDia.isEmpty()) {
                    Text(
                        text = "Nenhuma atividade neste dia.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(itensDoDia, key = { it.id }) { atividade ->
                            AtividadeDiaItem(
                                atividade = atividade,
                                onEditar = { editandoAtividade = it },
                                onDeletar = { viewModel.deletar(it) },
                                onConcluir = { viewModel.concluir(it) }
                            )
                        }
                    }
                }
            } ?: run {
                Text(
                    text = "Toque em um dia para ver ou adicionar atividades.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            }
        }
    }

    // Dialog: adicionar atividade no dia selecionado
    if (dialogAdicionarDia) {
        diaSelecionado?.let { dia ->
            TextoDialog(
                titulo = "Adicionar em ${dia.format(DateTimeFormatter.ofPattern("dd/MM"))}",
                onConfirmar = { texto ->
                    viewModel.adicionarAgendada(texto, dia)
                    dialogAdicionarDia = false
                },
                onDismiss = { dialogAdicionarDia = false }
            )
        }
    }

    // Dialog: editar atividade
    editandoAtividade?.let { atividade ->
        TextoDialog(
            titulo = "Editar",
            textoInicial = atividade.texto,
            onConfirmar = { novoTexto ->
                viewModel.editar(atividade, novoTexto)
                editandoAtividade = null
            },
            onDismiss = { editandoAtividade = null }
        )
    }
}

@Composable
private fun DiaCell(
    dia: Int,
    eHoje: Boolean,
    eSelecionado: Boolean,
    temAtividade: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bgColor = when {
        eSelecionado -> MaterialTheme.colorScheme.primary
        eHoje        -> MaterialTheme.colorScheme.primaryContainer
        else         -> Color.Transparent
    }
    val textColor = when {
        eSelecionado -> MaterialTheme.colorScheme.onPrimary
        eHoje        -> MaterialTheme.colorScheme.onPrimaryContainer
        else         -> MaterialTheme.colorScheme.onSurface
    }

    Column(
        modifier = modifier
            .aspectRatio(1f)
            .clip(CircleShape)
            .background(bgColor)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = dia.toString(),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (eHoje) FontWeight.Bold else FontWeight.Normal,
            color = textColor,
            textAlign = TextAlign.Center
        )
        if (temAtividade) {
            Box(
                modifier = Modifier
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(if (eSelecionado) Color.White else MaterialTheme.colorScheme.primary)
            )
        }
    }
}

@Composable
private fun AtividadeDiaItem(
    atividade: Atividade,
    onEditar: (Atividade) -> Unit,
    onDeletar: (Atividade) -> Unit,
    onConcluir: (Atividade) -> Unit
) {
    var menuAberto by remember { mutableStateOf(false) }

    Box {
        ListItem(
            headlineContent = { Text(atividade.texto) },
            trailingContent = {
                IconButton(onClick = { menuAberto = true }) {
                    Icon(Icons.Default.MoreVert, "Opcoes")
                }
            },
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
        )
        DropdownMenu(expanded = menuAberto, onDismissRequest = { menuAberto = false }) {
            DropdownMenuItem(
                text = { Text("Editar") },
                leadingIcon = { Icon(Icons.Default.Edit, null) },
                onClick = { menuAberto = false; onEditar(atividade) }
            )
            DropdownMenuItem(
                text = { Text("Concluir") },
                leadingIcon = { Icon(Icons.Default.Check, null) },
                onClick = { menuAberto = false; onConcluir(atividade) }
            )
            DropdownMenuItem(
                text = { Text("Excluir") },
                leadingIcon = { Icon(Icons.Default.Delete, null) },
                onClick = { menuAberto = false; onDeletar(atividade) }
            )
        }
    }
}
