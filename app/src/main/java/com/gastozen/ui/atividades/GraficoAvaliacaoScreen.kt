package com.gastozen.ui.atividades

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gastozen.data.model.AvaliacaoDia
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val FORMATTER_MES = DateTimeFormatter.ofPattern("MMMM yyyy", Locale("pt", "BR"))
private val ISO_GRAFICO = DateTimeFormatter.ISO_LOCAL_DATE

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GraficoAvaliacaoScreen(
    viewModel: AtividadesViewModel,
    onBack: () -> Unit
) {
    val historico by viewModel.historicoAvaliacoes.collectAsState()
    var mesSelecionado by remember { mutableStateOf(YearMonth.now()) }

    val avaliacoesDoMes = remember(historico, mesSelecionado) {
        historico.filter { av ->
            try {
                YearMonth.from(LocalDate.parse(av.data, ISO_GRAFICO)) == mesSelecionado
            } catch (e: Exception) {
                false
            }
        }.sortedBy { it.data }
    }

    val media = if (avaliacoesDoMes.isEmpty()) null
                else avaliacoesDoMes.map { it.nota }.average()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Grafico de Avaliacao") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, "Voltar")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { mesSelecionado = mesSelecionado.minusMonths(1) }) {
                        Icon(Icons.Default.ChevronLeft, "Mes anterior")
                    }
                    Text(
                        text = mesSelecionado.format(FORMATTER_MES)
                            .replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = { mesSelecionado = mesSelecionado.plusMonths(1) }) {
                        Icon(Icons.Default.ChevronRight, "Mes seguinte")
                    }
                }
            }

            if (media != null) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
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
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    "Media do mes",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    "${avaliacoesDoMes.size} dia(s) avaliado(s)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "%.1f".format(media),
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Bold,
                                color = corNotaGrafico(media.toInt())
                            )
                        }
                    }
                }
            }

            item {
                if (avaliacoesDoMes.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Nenhuma avaliacao registrada neste mes",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    GraficoBarras(
                        avaliacoes = avaliacoesDoMes,
                        mes = mesSelecionado,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                    )
                }
            }

            if (avaliacoesDoMes.isNotEmpty()) {
                item {
                    Text(
                        "Detalhes do mes",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                items(avaliacoesDoMes, key = { it.id }) { avaliacao ->
                    AvaliacaoItemGrafico(avaliacao)
                }
            }
        }
    }
}

@Composable
private fun GraficoBarras(
    avaliacoes: List<AvaliacaoDia>,
    mes: YearMonth,
    modifier: Modifier = Modifier
) {
    val diasDoMes = mes.lengthOfMonth()
    val mapaNotas: Map<Int, Int> = buildMap {
        avaliacoes.forEach { av ->
            try {
                put(LocalDate.parse(av.data, ISO_GRAFICO).dayOfMonth, av.nota)
            } catch (e: Exception) {
                // ignora datas invalidas
            }
        }
    }
    val lineColor = Color(0xFFCAC4D0)

    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val barWidth = size.width / diasDoMes
            val topPadding = 12.dp.toPx()
            val chartHeight = size.height - topPadding

            // Linha de base
            drawLine(
                color = lineColor,
                start = Offset(0f, topPadding + chartHeight),
                end = Offset(size.width, topPadding + chartHeight),
                strokeWidth = 1.dp.toPx()
            )

            // Linha de meio (nota 5)
            drawLine(
                color = lineColor.copy(alpha = 0.4f),
                start = Offset(0f, topPadding + chartHeight * 0.5f),
                end = Offset(size.width, topPadding + chartHeight * 0.5f),
                strokeWidth = 0.5.dp.toPx()
            )

            for (dia in 1..diasDoMes) {
                val nota = mapaNotas[dia]
                if (nota != null) {
                    val barHeight = (nota / 10f) * chartHeight
                    val x = (dia - 1) * barWidth
                    drawRect(
                        color = corNotaGrafico(nota),
                        topLeft = Offset(x + barWidth * 0.12f, topPadding + chartHeight - barHeight),
                        size = Size(barWidth * 0.76f, barHeight)
                    )
                }
            }
        }

        // Legenda dos dias (a cada 5)
        Row(modifier = Modifier.fillMaxWidth()) {
            for (dia in 1..diasDoMes) {
                val show = dia == 1 || dia % 5 == 0 || dia == diasDoMes
                Box(modifier = Modifier.weight(1f)) {
                    if (show) {
                        Text(
                            text = dia.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                            modifier = Modifier.align(Alignment.Center),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AvaliacaoItemGrafico(avaliacao: AvaliacaoDia) {
    val dataFormatada = try {
        LocalDate.parse(avaliacao.data, ISO_GRAFICO)
            .format(DateTimeFormatter.ofPattern("dd/MM"))
    } catch (e: Exception) {
        avaliacao.data
    }
    val cor = corNotaGrafico(avaliacao.nota)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(cor.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = avaliacao.nota.toString(),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = cor
            )
        }
        Text(
            text = dataFormatada,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.width(36.dp)
        )
        if (!avaliacao.justificativa.isNullOrBlank()) {
            Text(
                text = avaliacao.justificativa,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
                maxLines = 2
            )
        }
    }
    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
}

private fun corNotaGrafico(nota: Int): Color = when {
    nota <= 3  -> Color(0xFFE53935)
    nota <= 5  -> Color(0xFFFF9800)
    nota <= 7  -> Color(0xFFFDD835)
    nota <= 9  -> Color(0xFF66BB6A)
    else       -> Color(0xFF1E88E5)
}
