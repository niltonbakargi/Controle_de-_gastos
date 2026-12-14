package com.gastozen.ui.produtos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import com.gastozen.data.model.ProdutoComLoja
import com.gastozen.data.repository.ProdutoCompradoRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import java.time.LocalDate
import java.time.ZoneId

// ── Modos de visualização ──────────────────────────────────────────────────────

enum class ModoVisualizacao { LISTA, LOJA, RANKING }

// ── Dados derivados ────────────────────────────────────────────────────────────

data class GrupoEstabelecimento(
    val cnpj: String?,                   // null = registro manual sem NF-e
    val nomeExibicao: String,            // descricao do lancamento ou "Registros manuais"
    val produtos: List<ProdutoComLoja>,
    val totalGasto: Double,
    val quantidadeItens: Int = produtos.size
)

data class ItemRanking(
    val nome: String,
    val totalGasto: Double,
    val quantidadeCompras: Int,          // em quantas NF-es apareceu
    val totalQuantidade: Double          // soma das quantidades compradas
)

data class ProdutosDashboardState(
    val produtos: List<ProdutoComLoja>,
    val modo: ModoVisualizacao
) {
    val totalGasto: Double = produtos.sumOf { it.valorTotal }
    val quantidadeItens: Int = produtos.size

    // Agrupado por estabelecimento (CNPJ), ordenado por maior gasto
    val porEstabelecimento: List<GrupoEstabelecimento> by lazy {
        produtos
            .groupBy { it.nfeCnpj }
            .map { (cnpj, prods) ->
                GrupoEstabelecimento(
                    cnpj = cnpj,
                    nomeExibicao = if (cnpj != null)
                        prods.first().lojaDescricao ?: cnpj
                    else
                        "Registros manuais",
                    produtos = prods.sortedBy { it.nome },
                    totalGasto = prods.sumOf { it.valorTotal }
                )
            }
            .sortedByDescending { it.totalGasto }
    }

    // Ranking de produtos por total gasto, agrupados pelo nome (case-insensitive)
    val ranking: List<ItemRanking> by lazy {
        produtos
            .groupBy { it.nome.trim().uppercase() }
            .map { (_, prods) ->
                ItemRanking(
                    nome = prods.first().nome,
                    totalGasto = prods.sumOf { it.valorTotal },
                    quantidadeCompras = prods.size,
                    totalQuantidade = prods.sumOf { it.quantidade }
                )
            }
            .sortedByDescending { it.totalGasto }
    }
}

// ── ViewModel ─────────────────────────────────────────────────────────────────

@HiltViewModel
class ProdutosCompradosViewModel @Inject constructor(
    private val produtoRepo: ProdutoCompradoRepository
) : ViewModel() {

    private val _mes = MutableStateFlow(LocalDate.now().withDayOfMonth(1))
    val mes: StateFlow<LocalDate> = _mes.asStateFlow()

    private val _modo = MutableStateFlow(ModoVisualizacao.LISTA)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val _produtos: StateFlow<List<ProdutoComLoja>> = _mes.flatMapLatest { inicio ->
        val fim = inicio.plusMonths(1).minusDays(1)
        val inicioMs = inicio.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val fimMs = fim.atTime(23, 59, 59).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        produtoRepo.getByPeriodoComLoja(inicioMs, fimMs)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dashboardState: StateFlow<ProdutosDashboardState> = combine(_produtos, _modo) { prods, modo ->
        ProdutosDashboardState(prods, modo)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        ProdutosDashboardState(emptyList(), ModoVisualizacao.LISTA)
    )

    fun mesAnterior() = _mes.update { it.minusMonths(1) }
    fun proximoMes()  = _mes.update { it.plusMonths(1) }
    fun setModo(modo: ModoVisualizacao) = _modo.update { modo }
}
