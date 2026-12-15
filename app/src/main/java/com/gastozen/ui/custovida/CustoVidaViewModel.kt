package com.gastozen.ui.custovida

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import com.gastozen.data.model.DespesaFixa
import com.gastozen.data.model.FrequenciaCusto
import com.gastozen.data.model.ItemCustoVida
import com.gastozen.data.model.ResumoCustoVida
import com.gastozen.data.repository.CustoVidaRepository
import com.gastozen.data.repository.DespesaFixaRepository
import com.gastozen.data.repository.LancamentoRepository
import com.gastozen.util.DateUtils
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Calendar

@HiltViewModel
class CustoVidaViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repo: CustoVidaRepository,
    private val lancamentoRepo: LancamentoRepository,
    private val despesaFixaRepo: DespesaFixaRepository
) : ViewModel() {

    private val prefs = context.getSharedPreferences("custo_vida_prefs", Context.MODE_PRIVATE)

    private val _rendaAtual = MutableStateFlow(prefs.getFloat("renda_atual", 0f).toDouble())
    val rendaAtual: StateFlow<Double> = _rendaAtual.asStateFlow()

    fun setRendaAtual(valor: Double) {
        _rendaAtual.value = valor
        prefs.edit().putFloat("renda_atual", valor.toFloat()).apply()
    }

    val itens: StateFlow<List<ItemCustoVida>> = repo.observarTodos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val fixas: StateFlow<List<DespesaFixa>> = despesaFixaRepo.getAllAtivas()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _percentPoupanca = MutableStateFlow(20f)
    val percentPoupanca: StateFlow<Float> = _percentPoupanca.asStateFlow()

    private val gastoRealMes: StateFlow<Double> = run {
        val cal = Calendar.getInstance()
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val inicio = DateUtils.startOfMonth(year, month)
        val fim    = DateUtils.endOfMonth(year, month)
        lancamentoRepo.getResumoMensal(inicio, fim, System.currentTimeMillis())
            .map { it.totalDespesas + it.totalImpostos }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)
    }

    val resumo: StateFlow<ResumoCustoVida> = combine(
        combine(itens, fixas, _percentPoupanca) { a, b, c -> Triple(a, b, c) },
        combine(gastoRealMes, _rendaAtual) { a, b -> Pair(a, b) }
    ) { (items, despesasFixas, pct), (gastoReal, rendaAtual) ->
        val totalFixas     = despesasFixas.sumOf { it.valor }
        val totalEssencial = items.filter {  it.essencial }.sumOf { it.valorMensal } + totalFixas
        val totalConforto  = items.filter { !it.essencial }.sumOf { it.valorMensal }
        val total = totalEssencial + totalConforto
        val rendaMinima = if (pct < 100f) total / (1.0 - pct / 100.0) else total
        ResumoCustoVida(totalEssencial, totalConforto, total, rendaMinima, pct, gastoReal, rendaAtual)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ResumoCustoVida())

    fun setPercentPoupanca(pct: Float) {
        _percentPoupanca.value = pct.coerceIn(0f, 90f)
    }

    fun adicionar(nome: String, valor: Double, frequencia: FrequenciaCusto, essencial: Boolean) {
        if (nome.isBlank() || valor <= 0) return
        viewModelScope.launch {
            repo.inserir(
                ItemCustoVida(
                    nome           = nome.trim(),
                    valorEstimado  = valor,
                    frequencia     = frequencia,
                    essencial      = essencial
                )
            )
        }
    }

    fun atualizar(item: ItemCustoVida, nome: String, valor: Double, frequencia: FrequenciaCusto, essencial: Boolean) {
        if (nome.isBlank() || valor <= 0) return
        viewModelScope.launch {
            repo.atualizar(
                item.copy(
                    nome          = nome.trim(),
                    valorEstimado = valor,
                    frequencia    = frequencia,
                    essencial     = essencial
                )
            )
        }
    }

    fun deletar(item: ItemCustoVida) {
        viewModelScope.launch { repo.deletar(item) }
    }
}
