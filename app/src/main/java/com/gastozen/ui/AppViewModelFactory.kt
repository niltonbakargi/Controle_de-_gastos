package com.gastozen.ui

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.gastozen.data.db.AppDatabase
import com.gastozen.data.repository.*
import com.gastozen.domain.usecase.*
import com.gastozen.ui.atividades.AtividadesViewModel
import com.gastozen.ui.extrato.ImportarExtratoViewModel
import com.gastozen.ui.categorias.CategoriasViewModel
import com.gastozen.ui.comprovante.ReceberComprovanteViewModel
import com.gastozen.ui.despesasfixas.DespesasFixasViewModel
import com.gastozen.ui.configuracoes.ConfiguracoesViewModel
import com.gastozen.ui.configuracoes.RecorrentesViewModel
import com.gastozen.ui.dashboard.DashboardViewModel
import com.gastozen.ui.dashboard.GastosCategoriaViewModel
import com.gastozen.ui.historico.HistoricoViewModel
import com.gastozen.ui.cartoes.CartoesViewModel
import com.gastozen.ui.cartoes.FaturaViewModel
import com.gastozen.ui.categorizar.CategorizarPendentesViewModel
import com.gastozen.ui.lancamento.ClassificarProdutosViewModel
import com.gastozen.ui.lancamento.LancamentoViewModel
import com.gastozen.ui.lancamento.QrCodeViewModel
import com.gastozen.ui.metas.MetasViewModel
import com.gastozen.ui.produtos.ProdutosCompradosViewModel

class AppViewModelFactory(
    private val db: AppDatabase,
    private val application: Application
) : ViewModelProvider.Factory {

    private val contaRepo      by lazy { ContaRepository(db.contaDao()) }
    private val categoriaRepo  by lazy { CategoriaRepository(db.categoriaDao()) }
    private val lancamentoRepo by lazy { LancamentoRepository(db.lancamentoDao()) }
    private val produtoRepo    by lazy { ProdutoCompradoRepository(db.produtoCompradoDao()) }
    private val regraRepo      by lazy { RegraCategoriaRepository(db.regraCategoriaDao()) }
    private val recorrenteRepo by lazy { RecorrenteRepository(db.recorrenteDao()) }
    private val despesaFixaRepo by lazy { DespesaFixaRepository(db.despesaFixaDao()) }
    private val pagamentoDespesaRepo by lazy { PagamentoDespesaFixaRepository(db.pagamentoDespesaFixaDao()) }
    private val cartaoRepo by lazy { CartaoCreditoRepository(db.cartaoCreditoDao()) }
    private val pagamentoFaturaRepo by lazy { PagamentoFaturaRepository(db.pagamentoFaturaDao()) }
    private val atividadeRepo by lazy { AtividadeRepository(db.atividadeDao()) }
    private val avaliacaoRepo by lazy { AvaliacaoDiaRepository(db.avaliacaoDiaDao()) }

    private val criarUseCase  by lazy { CriarLancamentoUseCase(lancamentoRepo, produtoRepo) }
    private val regraUseCase  by lazy { SalvarRegraCategoriaUseCase(regraRepo) }
    private val classificarUseCase by lazy { ClassificarProdutoUseCase(produtoRepo, regraUseCase) }

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(DashboardViewModel::class.java) ->
                DashboardViewModel(lancamentoRepo) as T

            modelClass.isAssignableFrom(LancamentoViewModel::class.java) ->
                LancamentoViewModel(criarUseCase, contaRepo, categoriaRepo, recorrenteRepo, cartaoRepo) as T

            modelClass.isAssignableFrom(QrCodeViewModel::class.java) ->
                QrCodeViewModel(categoriaRepo, regraRepo, produtoRepo, criarUseCase, regraUseCase, cartaoRepo) as T

            modelClass.isAssignableFrom(CategoriasViewModel::class.java) ->
                CategoriasViewModel(categoriaRepo) as T

            modelClass.isAssignableFrom(MetasViewModel::class.java) ->
                MetasViewModel(categoriaRepo, lancamentoRepo) as T

            modelClass.isAssignableFrom(HistoricoViewModel::class.java) ->
                HistoricoViewModel(lancamentoRepo) as T

            modelClass.isAssignableFrom(ConfiguracoesViewModel::class.java) ->
                ConfiguracoesViewModel(lancamentoRepo) as T

            modelClass.isAssignableFrom(RecorrentesViewModel::class.java) ->
                RecorrentesViewModel(recorrenteRepo) as T

            modelClass.isAssignableFrom(ProdutosCompradosViewModel::class.java) ->
                ProdutosCompradosViewModel(produtoRepo) as T

            modelClass.isAssignableFrom(ReceberComprovanteViewModel::class.java) ->
                ReceberComprovanteViewModel(
                    application, categoriaRepo, criarUseCase,
                    despesaFixaRepo, pagamentoDespesaRepo
                ) as T

            modelClass.isAssignableFrom(DespesasFixasViewModel::class.java) ->
                DespesasFixasViewModel(
                    despesaFixaRepo, pagamentoDespesaRepo, categoriaRepo, lancamentoRepo
                ) as T

            modelClass.isAssignableFrom(CartoesViewModel::class.java) ->
                CartoesViewModel(cartaoRepo, lancamentoRepo, pagamentoFaturaRepo) as T

            modelClass.isAssignableFrom(AtividadesViewModel::class.java) ->
                AtividadesViewModel(atividadeRepo, avaliacaoRepo, despesaFixaRepo, pagamentoDespesaRepo) as T

            modelClass.isAssignableFrom(ImportarExtratoViewModel::class.java) ->
                ImportarExtratoViewModel(application, lancamentoRepo) as T

            modelClass.isAssignableFrom(CategorizarPendentesViewModel::class.java) ->
                CategorizarPendentesViewModel(lancamentoRepo, categoriaRepo) as T

            else -> throw IllegalArgumentException("Unknown ViewModel: ${modelClass.name}")
        }
    }

    /** ClassificarProdutosViewModel precisa de lancamentoId — criado fora do ciclo padrão */
    fun criarClassificarProdutosViewModel(lancamentoId: Long): ClassificarProdutosViewModel =
        ClassificarProdutosViewModel(lancamentoId, produtoRepo, categoriaRepo, classificarUseCase)

    /** GastosCategoriaViewModel precisa de categoriaId + período */
    fun criarGastosCategoriaViewModel(categoriaId: Long, year: Int, month: Int): GastosCategoriaViewModel =
        GastosCategoriaViewModel(categoriaId, year, month, lancamentoRepo, produtoRepo, categoriaRepo)

    fun criarFaturaViewModel(cartaoId: Long): FaturaViewModel =
        FaturaViewModel(cartaoId, cartaoRepo, lancamentoRepo, pagamentoFaturaRepo)
}
