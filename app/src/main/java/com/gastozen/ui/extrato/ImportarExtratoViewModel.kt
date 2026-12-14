package com.gastozen.ui.extrato

import android.content.Context
import androidx.hilt.android.qualifiers.ApplicationContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gastozen.data.model.Lancamento
import com.gastozen.data.model.StatusCategorizacao
import com.gastozen.data.model.TipoLancamento
import com.gastozen.data.model.TipoPagamento
import com.gastozen.data.repository.LancamentoRepository
import com.gastozen.util.CSVExtratoParser
import com.gastozen.util.FaturaPdfParser
import com.gastozen.util.OFXParser
import com.gastozen.util.PdfTextExtractor
import com.gastozen.util.TransacaoOFX
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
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

@HiltViewModel(assistedFactory = ImportarExtratoViewModel.Factory::class)
class ImportarExtratoViewModel @AssistedInject constructor(
    @ApplicationContext private val context: Context,
    private val lancamentoRepo: LancamentoRepository,
    @Assisted private val uriString: String?
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(uriString: String?): ImportarExtratoViewModel
    }

    private val _uiState = MutableStateFlow<ExtratoUiState>(ExtratoUiState.Carregando)
    val uiState: StateFlow<ExtratoUiState> = _uiState.asStateFlow()

    private val _transacoes = MutableStateFlow<List<TransacaoItem>>(emptyList())
    val transacoes: StateFlow<List<TransacaoItem>> = _transacoes.asStateFlow()

    init { carregarExtrato() }

    private fun carregarExtrato() {
        viewModelScope.launch {
            _uiState.value = ExtratoUiState.Carregando
            try {
                val uri = uriString?.let { android.net.Uri.parse(it) } ?: run {
                    _uiState.value = ExtratoUiState.Vazio
                    return@launch
                }

                val lista = if (isPdf(uri)) {
                    val pdfText = PdfTextExtractor.extract(context, uri)
                    FaturaPdfParser.parse(pdfText)
                } else {
                    val content = lerArquivo(uri)
                    parseExtrato(content)
                }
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
                            tipoPagamento = TipoPagamento.OUTROS,
                            // Débitos ficam pendentes de categorização; receitas já estão ok
                            statusCategorizacao = if (t.tipo == TipoLancamento.RECEITA)
                                StatusCategorizacao.CATEGORIZADO else StatusCategorizacao.PENDENTE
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

    // ── Detecção de PDF ───────────────────────────────────────────────────────

    private fun isPdf(uri: android.net.Uri): Boolean {
        val mime = context.contentResolver.getType(uri)
        if (mime == "application/pdf") return true
        val name = try {
            val cursor = context.contentResolver.query(uri, null, null, null, null)
            cursor?.use {
                val idx = it.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (it.moveToFirst() && idx >= 0) it.getString(idx) else null
            }
        } catch (_: Exception) { null } ?: uri.lastPathSegment ?: ""
        return name.lowercase().endsWith(".pdf")
    }

    // ── Leitura de arquivo com detecção de encoding ───────────────────────────

    private fun lerArquivo(uri: android.net.Uri): String {
        val bytes = context.contentResolver.openInputStream(uri)?.readBytes() ?: return ""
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
