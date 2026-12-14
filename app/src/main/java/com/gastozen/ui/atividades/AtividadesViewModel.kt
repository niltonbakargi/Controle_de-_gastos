package com.gastozen.ui.atividades

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import com.gastozen.data.model.Atividade
import com.gastozen.data.model.AvaliacaoDia
import com.gastozen.data.model.DespesaFixa
import com.gastozen.data.model.QuadranteAtividade
import com.gastozen.data.repository.AtividadeRepository
import com.gastozen.data.repository.AvaliacaoDiaRepository
import com.gastozen.data.repository.DespesaFixaRepository
import com.gastozen.data.repository.PagamentoDespesaFixaRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val ISO = DateTimeFormatter.ISO_LOCAL_DATE

@HiltViewModel
class AtividadesViewModel @Inject constructor(
    private val atividadeRepo: AtividadeRepository,
    private val avaliacaoRepo: AvaliacaoDiaRepository,
    private val despesaFixaRepo: DespesaFixaRepository,
    private val pagamentoDespesaFixaRepo: PagamentoDespesaFixaRepository
) : ViewModel() {

    private val hoje get() = LocalDate.now().format(ISO)
    private val amanha get() = LocalDate.now().plusDays(1).format(ISO)

    val projetos: StateFlow<List<Atividade>> = atividadeRepo
        .observarPorQuadrante(QuadranteAtividade.PROJETOS)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val paraHoje: StateFlow<List<Atividade>> = atividadeRepo
        .observarParaHoje(hoje)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val fantasmas: StateFlow<List<Atividade>> = atividadeRepo
        .observarPorQuadrante(QuadranteAtividade.FANTASMAS)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val importantes: StateFlow<List<Atividade>> = atividadeRepo
        .observarPorQuadrante(QuadranteAtividade.IMPORTANTES)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val datasComAtividade: StateFlow<Set<String>> = atividadeRepo
        .observarDatasComAtividade()
        .map { it.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val subAtividades: StateFlow<Map<Long, List<Atividade>>> = atividadeRepo
        .observarTodosFilhos()
        .map { filhos -> filhos.groupBy { it.parentId ?: 0L } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val contasVencendoHoje: StateFlow<List<DespesaFixa>> = combine(
        despesaFixaRepo.getAllAtivas(),
        pagamentoDespesaFixaRepo.getDoMes(LocalDate.now().monthValue, LocalDate.now().year)
    ) { ativas, pagamentos ->
        val diaHoje = LocalDate.now().dayOfMonth
        val pagas = pagamentos.map { it.despesaFixaId }.toSet()
        ativas.filter { it.diaVencimento == diaHoje && it.id !in pagas }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ── Avaliacao ──────────────────────────────────────────────────────────────

    private val _avaliacaoHoje = MutableStateFlow<AvaliacaoDia?>(null)
    val avaliacaoHoje: StateFlow<AvaliacaoDia?> = _avaliacaoHoje.asStateFlow()

    val historicoAvaliacoes: StateFlow<List<AvaliacaoDia>> = avaliacaoRepo
        .observarHistorico()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Ultimos 7 dias (incluindo hoje) sem avaliacao registrada
    val diasSemAvaliacao: StateFlow<List<LocalDate>> = historicoAvaliacoes
        .map { historico ->
            val datasAvaliadas = historico.map { it.data }.toSet()
            val hoje = LocalDate.now()
            (0..6).mapNotNull { offset ->
                val data = hoje.minusDays(offset.toLong())
                if (data.format(ISO) !in datasAvaliadas) data else null
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        carregarAvaliacaoHoje()
    }

    private fun carregarAvaliacaoHoje() {
        viewModelScope.launch {
            _avaliacaoHoje.value = avaliacaoRepo.buscarPorData(hoje)
        }
    }

    // ── Atividades CRUD ────────────────────────────────────────────────────────

    fun adicionar(quadrante: QuadranteAtividade, texto: String) {
        if (texto.isBlank()) return
        viewModelScope.launch {
            atividadeRepo.inserir(Atividade(quadrante = quadrante, texto = texto.trim()))
        }
    }

    fun adicionarFilho(pai: Atividade, texto: String) {
        if (texto.isBlank()) return
        viewModelScope.launch {
            atividadeRepo.inserir(
                Atividade(
                    quadrante = pai.quadrante,
                    texto = texto.trim(),
                    parentId = pai.id
                )
            )
        }
    }

    fun adicionarParaAmanha(texto: String) {
        if (texto.isBlank()) return
        viewModelScope.launch {
            atividadeRepo.inserir(
                Atividade(
                    quadrante = QuadranteAtividade.AGENDADA,
                    texto = texto.trim(),
                    dataAgendada = amanha
                )
            )
        }
    }

    fun adicionarAgendada(texto: String, data: LocalDate) {
        if (texto.isBlank()) return
        viewModelScope.launch {
            atividadeRepo.inserir(
                Atividade(
                    quadrante = QuadranteAtividade.AGENDADA,
                    texto = texto.trim(),
                    dataAgendada = data.format(ISO)
                )
            )
        }
    }

    fun editar(atividade: Atividade, novoTexto: String) {
        if (novoTexto.isBlank()) return
        viewModelScope.launch {
            atividadeRepo.atualizar(atividade.copy(texto = novoTexto.trim()))
        }
    }

    fun concluir(atividade: Atividade) {
        viewModelScope.launch {
            atividadeRepo.atualizar(atividade.copy(concluida = true))
        }
    }

    fun deletar(atividade: Atividade) {
        viewModelScope.launch {
            atividadeRepo.deletar(atividade)
        }
    }

    // ── Avaliacao do dia ───────────────────────────────────────────────────────

    fun salvarAvaliacao(nota: Int, justificativa: String) {
        salvarAvaliacaoParaData(hoje, nota, justificativa)
    }

    fun salvarAvaliacaoParaData(data: String, nota: Int, justificativa: String) {
        viewModelScope.launch {
            val avaliacao = AvaliacaoDia(
                data = data,
                nota = nota,
                justificativa = justificativa.takeIf { it.isNotBlank() }
            )
            avaliacaoRepo.salvar(avaliacao)
            if (data == hoje) _avaliacaoHoje.value = avaliacao
        }
    }

    suspend fun buscarAvaliacaoPorData(data: String): AvaliacaoDia? =
        avaliacaoRepo.buscarPorData(data)

    fun deletarAvaliacao(avaliacao: AvaliacaoDia) {
        viewModelScope.launch {
            avaliacaoRepo.deletar(avaliacao)
            if (avaliacao.data == hoje) _avaliacaoHoje.value = null
        }
    }

    // ── Calendario: itens de um dia especifico ─────────────────────────────────

    fun observarAtividadesDoDia(data: LocalDate): Flow<List<Atividade>> =
        atividadeRepo.observarPorData(data.format(ISO))
}
