package com.gastozen.ui.categorizar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gastozen.data.model.Categoria
import com.gastozen.data.model.Lancamento
import com.gastozen.data.repository.CategoriaRepository
import com.gastozen.data.repository.LancamentoRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CategorizarState(
    val atual: Lancamento? = null,
    val indexAtual: Int = 0,
    val total: Int = 0,
    val carregando: Boolean = true,
    val concluido: Boolean = false
)

@HiltViewModel
class CategorizarPendentesViewModel @Inject constructor(
    private val lancamentoRepo: LancamentoRepository,
    private val categoriaRepo: CategoriaRepository
) : ViewModel() {

    private val pendentes = mutableListOf<Lancamento>()

    private val _state = MutableStateFlow(CategorizarState())
    val state: StateFlow<CategorizarState> = _state.asStateFlow()

    val categorias: StateFlow<List<Categoria>> = categoriaRepo.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            val lista = lancamentoRepo.getPendentes()
            pendentes.addAll(lista)
            _state.value = CategorizarState(
                atual = lista.firstOrNull(),
                indexAtual = 0,
                total = lista.size,
                carregando = false,
                concluido = lista.isEmpty()
            )
        }
    }

    fun categorizar(categoriaId: Long) {
        val lancamento = pendentes.getOrNull(_state.value.indexAtual) ?: return
        viewModelScope.launch {
            lancamentoRepo.categorizar(lancamento.id, categoriaId)
            avancar()
        }
    }

    fun adicionarItensManual(texto: String) {
        val lancamento = pendentes.getOrNull(_state.value.indexAtual) ?: return
        viewModelScope.launch {
            lancamentoRepo.categorizarComObservacao(lancamento.id, texto)
            avancar()
        }
    }

    fun marcarDesconhecido() {
        val lancamento = pendentes.getOrNull(_state.value.indexAtual) ?: return
        viewModelScope.launch {
            lancamentoRepo.marcarDesconhecido(lancamento.id)
            avancar()
        }
    }

    fun pular() { avancar() }

    private fun avancar() {
        val novoIdx = _state.value.indexAtual + 1
        val concluido = novoIdx >= pendentes.size
        _state.value = _state.value.copy(
            indexAtual = novoIdx,
            atual = if (concluido) null else pendentes.getOrNull(novoIdx),
            concluido = concluido
        )
    }
}
