package com.gastozen.ui.extrato

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gastozen.data.model.Lancamento
import com.gastozen.data.model.TipoPagamento
import com.gastozen.data.repository.LancamentoRepository
import com.gastozen.util.CSVExtratoParser
import com.gastozen.util.OFXParser
import com.gastozen.util.PendingOFX
import com.gastozen.util.TransacaoOFX
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TransacaoItem(
    val transacao: TransacaoOFX,
    val selecionada: Boolean = true
)

sealed class ExtratoUiState {
    object Carregando : ExtratoUiState()
    object Pronto     : ExtratoUiState()
    object Salvando   : ExtratoUiState()
    object Sucesso    : ExtratoUiState()
    object Vazio      : ExtratoUiState()
    data class Erro(val msg: String) : ExtratoUiState()
}

class ImportarExtratoViewModel(
    private val application: Application,
    private val lancamentoRepo: LancamentoRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<ExtratoUiState>(ExtratoUiState.Carregando)
    val uiState: StateFlow<ExtratoUiState> = _uiState.asStateFlow()

    private val _transacoes = MutableStateFlow<List<TransacaoItem>>(emptyList())
    val transacoes: StateFlow<List<TransacaoItem>> = _transacoes.asStateFlow()

    init { carregarExtrato() }

    private fun carregarExtrato() {
        viewModelScope.launch {
            _uiState.value = ExtratoUiState.Carregando
            try {
                val uri = PendingOFX.consume() ?: run {
                    _uiState.value = ExtratoUiState.Vazio
                    return@launch
                }
                val content = lerArquivo(uri)

                val lista = parseExtrato(content)
                if (lista.isEmpty()) {
                    _uiState.value = ExtratoUiState.Vazio
                } else {
                    _transacoes.value = lista.map { TransacaoItem(it) }
                    _uiState.value = ExtratoUiState.Pronto
                }
            } catch (e: Exception) {
                _uiState.value = ExtratoUiState.Erro(e.message ?: "Erro ao ler extrato")
            }
        }
    }

    fun toggle(fitId: String) {
        _transacoes.update { lista ->
            lista.map { if (it.transacao.fitId == fitId) it.copy(selecionada = !it.selecionada) else it }
        }
    }

    fun selecionarTodas(marcar: Boolean) {
        _transacoes.update { lista -> lista.map { it.copy(selecionada = marcar) } }
    }

    fun importar() {
        viewModelScope.launch {
            val selecionadas = _transacoes.value.filter { it.selecionada }
            if (selecionadas.isEmpty()) {
                _uiState.value = ExtratoUiState.Erro("Selecione ao menos uma transação")
                return@launch
            }
            _uiState.value = ExtratoUiState.Salvando
            try {
                lancamentoRepo.insertAll(
                    selecionadas.map { item ->
                        val t = item.transacao
                        Lancamento(
                            descricao    = t.memo,
                            valor        = t.valor,
                            data         = t.data,
                            tipo         = t.tipo,
                            tipoPagamento = TipoPagamento.OUTROS
                        )
                    }
                )
                _uiState.value = ExtratoUiState.Sucesso
            } catch (e: Exception) {
                _uiState.value = ExtratoUiState.Erro(e.message ?: "Erro ao salvar")
            }
        }
    }

    fun resetErro() { _uiState.value = ExtratoUiState.Pronto }

    // ── Leitura de arquivo com detecção de encoding ───────────────────────────

    private fun lerArquivo(uri: android.net.Uri): String {
        val bytes = application.contentResolver.openInputStream(uri)?.readBytes() ?: return ""
        val utf8 = String(bytes, Charsets.UTF_8)
        return if (utf8.contains('\uFFFD')) String(bytes, Charsets.ISO_8859_1) else utf8
    }

    // ── Detecta formato e parseia ─────────────────────────────────────────────

    private fun parseExtrato(content: String): List<TransacaoOFX> {
        val trimmed = content.trimStart()
        val isOfx = trimmed.startsWith("OFXHEADER") ||
                trimmed.startsWith("<OFX") ||
                trimmed.startsWith("<?OFX")
        return if (isOfx) OFXParser.parse(content) else CSVExtratoParser.parse(content)
    }
}
