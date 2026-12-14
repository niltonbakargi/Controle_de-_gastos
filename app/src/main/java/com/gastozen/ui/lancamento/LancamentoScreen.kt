package com.gastozen.ui.lancamento

import android.app.DatePickerDialog
import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gastozen.data.model.Categoria
import com.gastozen.data.model.CartaoCredito
import com.gastozen.data.model.Conta
import com.gastozen.data.model.NaturezaLancamento
import com.gastozen.data.model.TipoLancamento
import com.gastozen.data.model.TipoPagamento
import com.gastozen.util.DateUtils
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LancamentoScreen(
    viewModel: LancamentoViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val form by viewModel.form.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val contas by viewModel.contas.collectAsStateWithLifecycle()
    val categorias by viewModel.categorias.collectAsStateWithLifecycle()
    val cartoes by viewModel.cartoes.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(uiState) {
        when (uiState) {
            is LancamentoUiState.Success -> onBack()
            is LancamentoUiState.Error -> {
                snackbarHostState.showSnackbar((uiState as LancamentoUiState.Error).message)
                viewModel.resetState()
            }
            else -> {}
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Novo Lançamento") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, "Voltar")
                    }
                },
                actions = {
                    TextButton(
                        onClick = viewModel::salvar,
                        enabled = uiState !is LancamentoUiState.Saving
                    ) {
                        Text("Salvar")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Banner PIX compartilhado
            if (form.tipoPagamento == TipoPagamento.PIX && form.descricao.isNotBlank()) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Payment, null,
                            modifier = Modifier.size(20.dp))
                        Text(
                            "Comprovante PIX lido automaticamente. Confirme a categoria e salve.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            // Tipo
            TipoSelector(selected = form.tipo, onSelect = viewModel::updateTipo)

            // Classificação (natureza)
            NaturezaSelector(
                tipo = form.tipo,
                selected = form.natureza,
                onSelect = viewModel::updateNatureza
            )

            val isTransferencia = form.natureza == NaturezaLancamento.TRANSFERENCIA

            // Forma de pagamento (oculto em transferência)
            if (!isTransferencia) {
                TipoPagamentoSelector(
                    selected = form.tipoPagamento,
                    onSelect = viewModel::updateTipoPagamento
                )
            }

            // Cartão de crédito (apenas quando pagamento em cartão de crédito)
            if (!isTransferencia && form.tipoPagamento == TipoPagamento.CARTAO_CREDITO && cartoes.isNotEmpty()) {
                CartaoDropdown(
                    cartoes = cartoes,
                    selectedId = form.cartaoId,
                    onSelect = viewModel::updateCartao
                )
            }

            // Descrição
            OutlinedTextField(
                value = form.descricao,
                onValueChange = viewModel::updateDescricao,
                label = { Text("Descrição") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                leadingIcon = { Icon(Icons.Default.Description, null) }
            )

            // Valor
            OutlinedTextField(
                value = form.valor,
                onValueChange = viewModel::updateValor,
                label = { Text("Valor (R$)") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                leadingIcon = { Icon(Icons.Default.AttachMoney, null) }
            )

            // Data
            DateField(
                label = "Data",
                millis = form.data,
                context = context,
                onDateSelected = viewModel::updateData
            )

            // Categoria (oculto em transferência)
            if (!isTransferencia) {
                CategoriaDropdown(
                    categorias = categorias,
                    selectedId = form.categoriaId,
                    onSelect = { viewModel.updateCategoria(it) }
                )
            }

            // Conta origem
            ContaDropdown(
                contas = contas,
                selectedId = form.contaId,
                onSelect = { viewModel.updateConta(it) },
                label = if (isTransferencia) "Conta de origem" else "Conta",
                allowNone = !isTransferencia
            )

            // Conta destino (apenas transferência)
            if (isTransferencia) {
                ContaDropdown(
                    contas = contas.filter { it.id != form.contaId },
                    selectedId = form.contaDestinoId,
                    onSelect = { viewModel.updateContaDestino(it) },
                    label = "Conta de destino",
                    allowNone = false
                )
            }

            // Parcelas (apenas crédito, não transferência)
            if (!isTransferencia && form.tipo == TipoLancamento.CREDITO) {
                OutlinedTextField(
                    value = form.totalParcelas.toString(),
                    onValueChange = { v -> v.toIntOrNull()?.let { viewModel.updateParcelas(it) } },
                    label = { Text("Número de parcelas") },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )

                DateField(
                    label = "Data de vencimento",
                    millis = form.dataVencimento ?: System.currentTimeMillis(),
                    context = context,
                    onDateSelected = { viewModel.updateVencimento(it) }
                )
            }

            // Observação
            OutlinedTextField(
                value = form.observacao,
                onValueChange = viewModel::updateObservacao,
                label = { Text("Observação") },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 3
            )

            if (uiState is LancamentoUiState.Saving) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
fun TipoSelector(selected: TipoLancamento, onSelect: (TipoLancamento) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TipoLancamento.values().forEach { tipo ->
            FilterChip(
                selected = selected == tipo,
                onClick = { onSelect(tipo) },
                label = {
                    Text(when (tipo) {
                        TipoLancamento.DEBITO -> "Débito"
                        TipoLancamento.CREDITO -> "Crédito"
                        TipoLancamento.RECEITA -> "Receita"
                    })
                }
            )
        }
    }
}

@Composable
fun TipoPagamentoSelector(selected: TipoPagamento, onSelect: (TipoPagamento) -> Unit) {
    Column {
        Text("Forma de pagamento", style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TipoPagamento.values().forEach { tp ->
                FilterChip(
                    selected = selected == tp,
                    onClick = { onSelect(tp) },
                    label = {
                        Text(when (tp) {
                            TipoPagamento.DINHEIRO       -> "Dinheiro"
                            TipoPagamento.CARTAO_DEBITO  -> "Débito"
                            TipoPagamento.CARTAO_CREDITO -> "Crédito"
                            TipoPagamento.PIX            -> "PIX"
                            TipoPagamento.OUTROS         -> "Outros"
                        })
                    }
                )
            }
        }
    }
}

@Composable
fun DateField(label: String, millis: Long, context: Context, onDateSelected: (Long) -> Unit) {
    val cal = Calendar.getInstance().apply { timeInMillis = millis }
    OutlinedTextField(
        value = DateUtils.format(millis),
        onValueChange = {},
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        readOnly = true,
        trailingIcon = {
            IconButton(onClick = {
                DatePickerDialog(
                    context,
                    { _, year, month, day ->
                        val selected = Calendar.getInstance().apply {
                            set(year, month, day, 0, 0, 0)
                            set(Calendar.MILLISECOND, 0)
                        }.timeInMillis
                        onDateSelected(selected)
                    },
                    cal.get(Calendar.YEAR),
                    cal.get(Calendar.MONTH),
                    cal.get(Calendar.DAY_OF_MONTH)
                ).show()
            }) {
                Icon(Icons.Default.CalendarMonth, "Selecionar data")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoriaDropdown(
    categorias: List<Categoria>,
    selectedId: Long?,
    onSelect: (Long?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selected = categorias.find { it.id == selectedId }

    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = selected?.nome ?: "Categoria",
            onValueChange = {},
            label = { Text("Categoria") },
            modifier = Modifier.fillMaxWidth().menuAnchor(),
            readOnly = true,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) }
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(text = { Text("Nenhuma") }, onClick = { onSelect(null); expanded = false })
            categorias.forEach { cat ->
                DropdownMenuItem(text = { Text(cat.nome) }, onClick = { onSelect(cat.id); expanded = false })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartaoDropdown(
    cartoes: List<CartaoCredito>,
    selectedId: Long?,
    onSelect: (Long?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selected = cartoes.find { it.id == selectedId }

    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = selected?.nome ?: "Selecionar cartão",
            onValueChange = {},
            label = { Text("Cartão de crédito") },
            modifier = Modifier.fillMaxWidth().menuAnchor(),
            readOnly = true,
            leadingIcon = { Icon(Icons.Default.CreditCard, null) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) }
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(text = { Text("Nenhum") }, onClick = { onSelect(null); expanded = false })
            cartoes.forEach { c ->
                DropdownMenuItem(
                    text = { Text("${c.nome} · Fecha dia ${c.diaFechamento}") },
                    onClick = { onSelect(c.id); expanded = false }
                )
            }
        }
    }
}

@Composable
fun NaturezaSelector(
    tipo: TipoLancamento,
    selected: NaturezaLancamento,
    onSelect: (NaturezaLancamento) -> Unit
) {
    // Opções filtradas pela direção do lançamento
    val opcoes = if (tipo == TipoLancamento.RECEITA) {
        listOf(
            NaturezaLancamento.NORMAL            to "Normal",
            NaturezaLancamento.EMPRESTIMO_RECEBIDO to "Empréstimo recebido",
            NaturezaLancamento.TRANSFERENCIA     to "Transferência"
        )
    } else {
        listOf(
            NaturezaLancamento.NORMAL            to "Normal",
            NaturezaLancamento.IMPOSTO           to "Imposto",
            NaturezaLancamento.EMPRESTIMO_PAGO   to "Parcela empréstimo",
            NaturezaLancamento.TRANSFERENCIA     to "Transferência"
        )
    }
    // Só mostra o seletor quando há opções além de "Normal"
    Column {
        Text(
            "Classificar como",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            opcoes.forEach { (natureza, label) ->
                FilterChip(
                    selected = selected == natureza,
                    onClick = { onSelect(natureza) },
                    label = { Text(label) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContaDropdown(
    contas: List<Conta>,
    selectedId: Long?,
    onSelect: (Long?) -> Unit,
    label: String = "Conta",
    allowNone: Boolean = true
) {
    var expanded by remember { mutableStateOf(false) }
    val selected = contas.find { it.id == selectedId }

    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = selected?.nome ?: label,
            onValueChange = {},
            label = { Text(label) },
            modifier = Modifier.fillMaxWidth().menuAnchor(),
            readOnly = true,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) }
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            if (allowNone) {
                DropdownMenuItem(text = { Text("Nenhuma") }, onClick = { onSelect(null); expanded = false })
            }
            contas.forEach { conta ->
                DropdownMenuItem(text = { Text(conta.nome) }, onClick = { onSelect(conta.id); expanded = false })
            }
        }
    }
}
