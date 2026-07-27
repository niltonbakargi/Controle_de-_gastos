package com.gastozen.ui.atividades

import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.gastozen.data.model.Atividade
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
    onBack: () -> Unit
) {
    val projetos   by viewModel.projetos.collectAsState()
    val paraHoje   by viewModel.paraHoje.collectAsState()
    val fantasmas  by viewModel.fantasmas.collectAsState()
    val importantes by viewModel.importantes.collectAsState()

    var dialogQuadrante by remember { mutableStateOf<QuadranteAtividade?>(null) }
    var dialogParaAmanha by remember { mutableStateOf(false) }
    var editandoAtividade by remember { mutableStateOf<Atividade?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Controle de Atividades") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, "Voltar")
                    }
                },
                actions = {
                    IconButton(onClick = onCalendario) {
                        Icon(Icons.Default.CalendarMonth, "Calendario")
                    }
                }
            )
        },
        bottomBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { dialogParaAmanha = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.WbSunny, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Para Amanha")
                }
                Button(
                    onClick = onAvaliacao,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Star, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Avaliacao do Dia")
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
                    modifier = Modifier.weight(1f),
                    onAdicionar = { dialogQuadrante = QuadranteAtividade.PROJETOS },
                    onConcluir = { viewModel.concluir(it) },
                    onDeletar = { viewModel.deletar(it) },
                    onEditar = { editandoAtividade = it }
                )
                QuadranteCard(
                    titulo = "Para Hoje",
                    itens = paraHoje,
                    cor = CorParaHoje,
                    modifier = Modifier.weight(1f),
                    onAdicionar = { dialogQuadrante = QuadranteAtividade.PARA_HOJE },
                    onConcluir = { viewModel.concluir(it) },
                    onDeletar = { viewModel.deletar(it) },
                    onEditar = { editandoAtividade = it }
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
                    modifier = Modifier.weight(1f),
                    onAdicionar = { dialogQuadrante = QuadranteAtividade.FANTASMAS },
                    onConcluir = { viewModel.concluir(it) },
                    onDeletar = { viewModel.deletar(it) },
                    onEditar = { editandoAtividade = it }
                )
                QuadranteCard(
                    titulo = "Importantes",
                    itens = importantes,
                    cor = CorImportantes,
                    modifier = Modifier.weight(1f),
                    onAdicionar = { dialogQuadrante = QuadranteAtividade.IMPORTANTES },
                    onConcluir = { viewModel.concluir(it) },
                    onDeletar = { viewModel.deletar(it) },
                    onEditar = { editandoAtividade = it }
                )
            }
        }
    }

    // Dialog: adicionar em quadrante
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

    // Dialog: Para Amanha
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
private fun QuadranteCard(
    titulo: String,
    itens: List<Atividade>,
    cor: Color,
    modifier: Modifier = Modifier,
    onAdicionar: () -> Unit,
    onConcluir: (Atividade) -> Unit,
    onDeletar: (Atividade) -> Unit,
    onEditar: (Atividade) -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(12.dp))
            .background(cor)
            .padding(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF37474F)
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
            items(itens, key = { it.id }) { atividade ->
                AtividadeItem(
                    atividade = atividade,
                    onConcluir = { onConcluir(atividade) },
                    onDeletar = { onDeletar(atividade) },
                    onEditar = { onEditar(atividade) }
                )
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun AtividadeItem(
    atividade: Atividade,
    onConcluir: () -> Unit,
    onDeletar: () -> Unit,
    onEditar: () -> Unit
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

@Composable
fun TextoDialog(
    titulo: String,
    textoInicial: String = "",
    placeholder: String = "Digite aqui...",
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
                Text("Adicionar")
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
