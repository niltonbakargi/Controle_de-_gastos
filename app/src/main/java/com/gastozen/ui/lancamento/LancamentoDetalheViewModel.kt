package com.gastozen.ui.lancamento

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gastozen.data.model.LancamentoComDetalhes
import com.gastozen.data.model.ProdutoCompradoComDetalhes
import com.gastozen.data.repository.CartaoCreditoRepository
import com.gastozen.data.repository.LancamentoRepository
import com.gastozen.data.repository.ProdutoCompradoRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class LancamentoDetalheUiState {
    object Loading : LancamentoDetalheUiState()
    data class Success(
        val lancamento: LancamentoComDetalhes,
        val produtos: List<ProdutoCompradoComDetalhes>,
        // Nome do cartão, preenchido quando lancamento.cartaoId != null
        val cartaoNome: String?
    ) : LancamentoDetalheUiState() {
        val temProdutos: Boolean get() = produtos.isNotEmpty()
        val temCartao: Boolean get() = lancamento.cartaoId != null
    }
    data class Error(val message: String) : LancamentoDetalheUiState()
}

@HiltViewModel(assistedFactory = LancamentoDetalheViewModel.Factory::class)
class LancamentoDetalheViewModel @AssistedInject constructor(
    @Assisted val lancamentoId: Long,
    private val lancamentoRepo: LancamentoRepository,
    private val produtoRepo: ProdutoCompradoRepository,
    private val cartaoRepo: CartaoCreditoRepository
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(lancamentoId: Long): LancamentoDetalheViewModel
    }

    private val _uiState = MutableStateFlow<LancamentoDetalheUiState>(LancamentoDetalheUiState.Loading)
    val uiState: StateFlow<LancamentoDetalheUiState> = _uiState.asStateFlow()

    init {
        carregar()
    }

    fun carregar() {
        viewModelScope.launch {
            _uiState.value = LancamentoDetalheUiState.Loading
            try {
                val lancamento = lancamentoRepo.getComDetalhesById(lancamentoId)
                if (lancamento == null) {
                    _uiState.value = LancamentoDetalheUiState.Error("Lançamento não encontrado")
                    return@launch
                }
                val produtos = produtoRepo.getByLancamento(lancamentoId)
                val cartaoNome = lancamento.cartaoId?.let { cartaoRepo.getById(it)?.nome }

                _uiState.value = LancamentoDetalheUiState.Success(
                    lancamento = lancamento,
                    produtos   = produtos,
                    cartaoNome = cartaoNome
                )
            } catch (e: Exception) {
                _uiState.value = LancamentoDetalheUiState.Error(e.message ?: "Erro ao carregar lançamento")
            }
        }
    }
}
