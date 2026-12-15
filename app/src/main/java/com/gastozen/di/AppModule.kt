package com.gastozen.di

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import com.gastozen.data.db.AppDatabase
import com.gastozen.data.repository.*
import com.gastozen.domain.usecase.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase =
        AppDatabase.getInstance(context)

    // ── Repositories ─────────────────────────────────────────────────────────

    @Provides @Singleton
    fun provideContaRepository(db: AppDatabase) =
        ContaRepository(db.contaDao())

    @Provides @Singleton
    fun provideCategoriaRepository(db: AppDatabase) =
        CategoriaRepository(db.categoriaDao())

    @Provides @Singleton
    fun provideLancamentoRepository(db: AppDatabase) =
        LancamentoRepository(db.lancamentoDao())

    @Provides @Singleton
    fun provideProdutoCompradoRepository(db: AppDatabase) =
        ProdutoCompradoRepository(db.produtoCompradoDao())

    @Provides @Singleton
    fun provideRegraCategoriaRepository(db: AppDatabase) =
        RegraCategoriaRepository(db.regraCategoriaDao())

    @Provides @Singleton
    fun provideDespesaFixaRepository(db: AppDatabase) =
        DespesaFixaRepository(db.despesaFixaDao())

    @Provides @Singleton
    fun providePagamentoDespesaFixaRepository(db: AppDatabase) =
        PagamentoDespesaFixaRepository(db.pagamentoDespesaFixaDao())

    @Provides @Singleton
    fun provideCartaoCreditoRepository(db: AppDatabase) =
        CartaoCreditoRepository(db.cartaoCreditoDao())

    @Provides @Singleton
    fun providePagamentoFaturaRepository(db: AppDatabase) =
        PagamentoFaturaRepository(db.pagamentoFaturaDao())

    @Provides @Singleton
    fun provideAtividadeRepository(db: AppDatabase) =
        AtividadeRepository(db.atividadeDao())

    @Provides @Singleton
    fun provideAvaliacaoDiaRepository(db: AppDatabase) =
        AvaliacaoDiaRepository(db.avaliacaoDiaDao())

    @Provides @Singleton
    fun provideEmprestimoRepository(db: AppDatabase) =
        EmprestimoRepository(db.emprestimoDao())

    @Provides @Singleton
    fun provideCustoVidaRepository(db: AppDatabase) =
        CustoVidaRepository(db.itemCustoVidaDao())

    // ── Use Cases ─────────────────────────────────────────────────────────────

    @Provides @Singleton
    fun provideCriarLancamentoUseCase(
        lancamentoRepo: LancamentoRepository,
        produtoRepo: ProdutoCompradoRepository
    ) = CriarLancamentoUseCase(lancamentoRepo, produtoRepo)

    @Provides @Singleton
    fun provideExcluirLancamentoUseCase(lancamentoRepo: LancamentoRepository) =
        ExcluirLancamentoUseCase(lancamentoRepo)

    @Provides @Singleton
    fun provideSalvarRegraCategoriaUseCase(regraRepo: RegraCategoriaRepository) =
        SalvarRegraCategoriaUseCase(regraRepo)

    @Provides @Singleton
    fun provideClassificarProdutoUseCase(
        produtoRepo: ProdutoCompradoRepository,
        regraUseCase: SalvarRegraCategoriaUseCase
    ) = ClassificarProdutoUseCase(produtoRepo, regraUseCase)

    @Provides @Singleton
    fun provideMarcarPagamentoDespesaFixaUseCase(
        lancamentoRepo: LancamentoRepository,
        pagamentoRepo: PagamentoDespesaFixaRepository
    ) = MarcarPagamentoDespesaFixaUseCase(lancamentoRepo, pagamentoRepo)
}
