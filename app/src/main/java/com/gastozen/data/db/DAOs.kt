package com.gastozen.data.db

import androidx.room.*
import com.gastozen.data.model.*
import com.gastozen.data.model.StatusCategorizacao
import kotlinx.coroutines.flow.Flow

// ── ContaDao ───────────────────────────────────────────────────────────────────
@Dao
interface ContaDao {
    @Query("SELECT * FROM contas ORDER BY nome ASC")
    fun getAll(): Flow<List<Conta>>

    @Query("SELECT * FROM contas WHERE id = :id")
    suspend fun getById(id: Long): Conta?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(conta: Conta): Long

    @Update
    suspend fun update(conta: Conta)

    @Delete
    suspend fun delete(conta: Conta)
}

// ── CategoriaDao ───────────────────────────────────────────────────────────────
@Dao
interface CategoriaDao {
    @Query("SELECT * FROM categorias ORDER BY nome ASC")
    fun getAll(): Flow<List<Categoria>>

    @Query("SELECT * FROM categorias WHERE id = :id")
    suspend fun getById(id: Long): Categoria?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(categoria: Categoria): Long

    @Update
    suspend fun update(categoria: Categoria)

    @Delete
    suspend fun delete(categoria: Categoria)

    @Query("SELECT COUNT(*) FROM lancamentos WHERE categoriaId = :id")
    suspend fun countLancamentos(id: Long): Int
}

// ── LancamentoDao ──────────────────────────────────────────────────────────────
@Dao
interface LancamentoDao {

    @Query("""
        SELECT l.*, c.nome as contaNome, cat.nome as categoriaNome,
               cat.icone as categoriaIcone, cat.corHex as categoriaCorHex
        FROM lancamentos l
        LEFT JOIN contas c ON l.contaId = c.id
        LEFT JOIN categorias cat ON l.categoriaId = cat.id
        WHERE l.data BETWEEN :dataInicio AND :dataFim
        ORDER BY l.data DESC
    """)
    fun getLancamentosComDetalhes(dataInicio: Long, dataFim: Long): Flow<List<LancamentoComDetalhes>>

    @Query("""
        SELECT l.*, c.nome as contaNome, cat.nome as categoriaNome,
               cat.icone as categoriaIcone, cat.corHex as categoriaCorHex
        FROM lancamentos l
        LEFT JOIN contas c ON l.contaId = c.id
        LEFT JOIN categorias cat ON l.categoriaId = cat.id
        WHERE (l.descricao LIKE '%' || :query || '%'
               OR cat.nome LIKE '%' || :query || '%')
        ORDER BY l.data DESC
        LIMIT 100
    """)
    fun buscar(query: String): Flow<List<LancamentoComDetalhes>>

    @Query("""
        SELECT l.*, c.nome as contaNome, cat.nome as categoriaNome,
               cat.icone as categoriaIcone, cat.corHex as categoriaCorHex
        FROM lancamentos l
        LEFT JOIN contas c ON l.contaId = c.id
        LEFT JOIN categorias cat ON l.categoriaId = cat.id
        ORDER BY l.data DESC
        LIMIT 10
    """)
    fun getUltimos10(): Flow<List<LancamentoComDetalhes>>

    /**
     * Gastos por categoria no período.
     * Exclui TRANSFERENCIA para não inflar os totais com movimentações internas.
     */
    @Query("""
        SELECT cat.id as categoriaId, cat.nome as categoriaNome,
               cat.corHex as categoriaCorHex, cat.icone as categoriaIcone,
               SUM(gasto) as total
        FROM (
            SELECT l.categoriaId AS cid, l.valor AS gasto
            FROM lancamentos l
            WHERE l.categoriaId IS NOT NULL
              AND l.data BETWEEN :dataInicio AND :dataFim
              AND l.tipo IN ('DEBITO', 'CREDITO')
              AND l.natureza != 'TRANSFERENCIA'
              AND l.nfeCnpj IS NULL
            UNION ALL
            SELECT pc.categoriaId AS cid, pc.valorTotal AS gasto
            FROM produtos_comprados pc
            WHERE pc.categoriaId IS NOT NULL
              AND pc.data BETWEEN :dataInicio AND :dataFim
        ) gastos
        INNER JOIN categorias cat ON gastos.cid = cat.id
        GROUP BY cat.id
        ORDER BY total DESC
    """)
    fun getGastosPorCategoria(dataInicio: Long, dataFim: Long): Flow<List<GastoPorCategoria>>

    /**
     * Resumo financeiro mensal com separação por natureza.
     * Transferências são excluídas (cancelam-se no saldo total).
     */
    @Query("""
        SELECT
            COALESCE(SUM(CASE WHEN tipo = 'RECEITA'
                              AND natureza = 'NORMAL'
                              THEN valor ELSE 0 END), 0) as totalReceitas,
            COALESCE(SUM(CASE WHEN tipo IN ('DEBITO','CREDITO')
                              AND natureza = 'NORMAL'
                              THEN valor ELSE 0 END), 0) as totalDespesas,
            COALESCE(SUM(CASE WHEN natureza = 'IMPOSTO'
                              THEN valor ELSE 0 END), 0) as totalImpostos,
            COALESCE(SUM(CASE WHEN natureza = 'EMPRESTIMO_PAGO'
                              THEN valor ELSE 0 END), 0) as totalEmprestimosPagos,
            COALESCE(SUM(CASE WHEN natureza = 'EMPRESTIMO_RECEBIDO'
                              THEN valor ELSE 0 END), 0) as totalEmprestimosRecebidos,
            COALESCE(SUM(CASE WHEN dataVencimento > :agora
                              AND tipo = 'CREDITO'
                              AND natureza = 'NORMAL'
                              THEN valor ELSE 0 END), 0) as totalAVencer
        FROM lancamentos
        WHERE data BETWEEN :dataInicio AND :dataFim
          AND natureza != 'TRANSFERENCIA'
    """)
    fun getResumoMensal(dataInicio: Long, dataFim: Long, agora: Long): Flow<ResumoMensal>

    @Query("""
        SELECT COALESCE(SUM(valor), 0)
        FROM lancamentos
        WHERE categoriaId = :categoriaId
          AND data BETWEEN :dataInicio AND :dataFim
          AND tipo IN ('DEBITO', 'CREDITO')
          AND natureza != 'TRANSFERENCIA'
    """)
    fun getGastoCategoriaMes(categoriaId: Long, dataInicio: Long, dataFim: Long): Flow<Double>

    @Query("""
        SELECT l.*, c.nome as contaNome, cat.nome as categoriaNome,
               cat.icone as categoriaIcone, cat.corHex as categoriaCorHex
        FROM lancamentos l
        LEFT JOIN contas c ON l.contaId = c.id
        LEFT JOIN categorias cat ON l.categoriaId = cat.id
        WHERE l.cartaoId = :cartaoId AND l.faturaAno = :faturaAno AND l.faturaMes = :faturaMes
        ORDER BY l.data ASC
    """)
    fun getLancamentosFatura(cartaoId: Long, faturaAno: Int, faturaMes: Int): Flow<List<LancamentoComDetalhes>>

    @Query("SELECT COALESCE(SUM(valor), 0) FROM lancamentos WHERE cartaoId = :cartaoId AND faturaAno = :ano AND faturaMes = :mes")
    fun getTotalFatura(cartaoId: Long, ano: Int, mes: Int): Flow<Double>

    /**
     * Saldo acumulado de todas as contas até a data [ate] (inclusive).
     * Transferências são naturalmente canceladas (DEBITO de A + RECEITA de B = zero líquido).
     * Usa FROM contas para garantir retorno mesmo sem lançamentos.
     */
    @Query("""
        SELECT COALESCE(SUM(c.saldoInicial), 0.0) +
               COALESCE(
                   (SELECT SUM(CASE WHEN tipo = 'RECEITA' THEN valor ELSE -valor END)
                    FROM lancamentos WHERE data <= :ate),
                   0.0)
        FROM contas c
    """)
    fun getSaldoAcumuladoTotal(ate: Long): Flow<Double>

    /**
     * Saldo individual de cada conta até a data [ate].
     * Retorna uma linha por conta, incluindo contas sem lançamentos (LEFT JOIN).
     */
    @Query("""
        SELECT
            c.id      as contaId,
            c.nome    as contaNome,
            c.tipo    as tipo,
            c.saldoInicial as saldoInicial,
            COALESCE(SUM(CASE WHEN l.tipo = 'RECEITA'            THEN l.valor ELSE 0 END), 0) as totalEntradas,
            COALESCE(SUM(CASE WHEN l.tipo IN ('DEBITO','CREDITO') THEN l.valor ELSE 0 END), 0) as totalSaidas
        FROM contas c
        LEFT JOIN lancamentos l ON l.contaId = c.id AND l.data <= :ate
        GROUP BY c.id
        ORDER BY c.nome ASC
    """)
    fun getSaldosPorConta(ate: Long): Flow<List<SaldoConta>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(lancamento: Lancamento): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(lancamentos: List<Lancamento>)

    @Update
    suspend fun update(lancamento: Lancamento)

    @Delete
    suspend fun delete(lancamento: Lancamento)

    @Query("DELETE FROM lancamentos WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM lancamentos WHERE data BETWEEN :dataInicio AND :dataFim")
    suspend fun deletePorPeriodo(dataInicio: Long, dataFim: Long)

    @Query("DELETE FROM lancamentos")
    suspend fun deleteAll()

    @Query("""
        SELECT l.*, c.nome as contaNome, cat.nome as categoriaNome,
               cat.icone as categoriaIcone, cat.corHex as categoriaCorHex
        FROM lancamentos l
        LEFT JOIN contas c ON l.contaId = c.id
        LEFT JOIN categorias cat ON l.categoriaId = cat.id
        WHERE l.categoriaId = :categoriaId
          AND l.data BETWEEN :dataInicio AND :dataFim
        ORDER BY l.data DESC
    """)
    fun getLancamentosPorCategoria(
        categoriaId: Long, dataInicio: Long, dataFim: Long
    ): Flow<List<LancamentoComDetalhes>>

    @Query("SELECT * FROM lancamentos WHERE id = :id")
    suspend fun getById(id: Long): Lancamento?

    @Query("SELECT * FROM lancamentos WHERE grupoParcela = :grupoParcela")
    suspend fun getByGrupoParcela(grupoParcela: String): List<Lancamento>

    @Query("SELECT * FROM lancamentos WHERE statusCategorizacao = 'PENDENTE' ORDER BY data DESC")
    suspend fun getPendentes(): List<Lancamento>

    @Query("SELECT COUNT(*) FROM lancamentos WHERE statusCategorizacao = 'PENDENTE'")
    fun countPendentes(): Flow<Int>

    @Query("""
        UPDATE lancamentos
        SET categoriaId = :categoriaId, statusCategorizacao = :status, observacao = :obs
        WHERE id = :id
    """)
    suspend fun updateCategorizacao(id: Long, categoriaId: Long?, status: StatusCategorizacao, obs: String)

    @Query("""
        SELECT l.*, c.nome as contaNome, cat.nome as categoriaNome,
               cat.icone as categoriaIcone, cat.corHex as categoriaCorHex
        FROM lancamentos l
        LEFT JOIN contas c ON l.contaId = c.id
        LEFT JOIN categorias cat ON l.categoriaId = cat.id
        WHERE l.id = :id
    """)
    suspend fun getComDetalhesById(id: Long): LancamentoComDetalhes?
}

// ── ProdutoCompradoDao ─────────────────────────────────────────────────────────
@Dao
interface ProdutoCompradoDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(produtos: List<ProdutoComprado>)

    @Query("""
        SELECT pc.*, cat.nome as categoriaNome, cat.corHex as categoriaCorHex, cat.icone as categoriaIcone
        FROM produtos_comprados pc
        LEFT JOIN categorias cat ON pc.categoriaId = cat.id
        WHERE pc.lancamentoId = :lancamentoId
        ORDER BY pc.nome ASC
    """)
    suspend fun getByLancamento(lancamentoId: Long): List<ProdutoCompradoComDetalhes>

    @Query("""
        SELECT pc.*, cat.nome as categoriaNome, cat.corHex as categoriaCorHex, cat.icone as categoriaIcone
        FROM produtos_comprados pc
        LEFT JOIN categorias cat ON pc.categoriaId = cat.id
        WHERE pc.lancamentoId = :lancamentoId AND pc.categoriaId IS NULL
        ORDER BY pc.nome ASC
    """)
    suspend fun getSemCategoria(lancamentoId: Long): List<ProdutoCompradoComDetalhes>

    @Query("""
        SELECT pc.*, cat.nome as categoriaNome, cat.corHex as categoriaCorHex, cat.icone as categoriaIcone
        FROM produtos_comprados pc
        LEFT JOIN categorias cat ON pc.categoriaId = cat.id
        WHERE pc.data BETWEEN :dataInicio AND :dataFim
        ORDER BY pc.data DESC, pc.nome ASC
    """)
    fun getByPeriodo(dataInicio: Long, dataFim: Long): Flow<List<ProdutoCompradoComDetalhes>>

    @Query("""
        SELECT pc.*, cat.nome as categoriaNome, cat.corHex as categoriaCorHex, cat.icone as categoriaIcone
        FROM produtos_comprados pc
        LEFT JOIN categorias cat ON pc.categoriaId = cat.id
        WHERE pc.categoriaId = :categoriaId
          AND pc.data BETWEEN :dataInicio AND :dataFim
        ORDER BY pc.data DESC, pc.nome ASC
    """)
    fun getPorCategoria(
        categoriaId: Long, dataInicio: Long, dataFim: Long
    ): Flow<List<ProdutoCompradoComDetalhes>>

    /**
     * Produtos do período enriquecidos com nfeCnpj e descricao do lancamento pai.
     * Usado pelo dashboard de produtos (agrupamento por loja, ranking).
     */
    @Query("""
        SELECT
            pc.id, pc.lancamentoId, pc.nome, pc.ncm, pc.quantidade,
            pc.valorUnitario, pc.valorTotal, pc.categoriaId, pc.data,
            cat.nome   as categoriaNome,
            cat.corHex as categoriaCorHex,
            cat.icone  as categoriaIcone,
            l.nfeCnpj  as nfeCnpj,
            l.descricao as lojaDescricao
        FROM produtos_comprados pc
        LEFT JOIN categorias cat ON pc.categoriaId = cat.id
        LEFT JOIN lancamentos l  ON pc.lancamentoId = l.id
        WHERE pc.data BETWEEN :dataInicio AND :dataFim
        ORDER BY pc.data DESC, pc.nome ASC
    """)
    fun getByPeriodoComLoja(dataInicio: Long, dataFim: Long): Flow<List<ProdutoComLoja>>

    @Query("UPDATE produtos_comprados SET categoriaId = :categoriaId WHERE id = :id")
    suspend fun updateCategoria(id: Long, categoriaId: Long)

    @Query("DELETE FROM produtos_comprados WHERE lancamentoId = :lancamentoId")
    suspend fun deleteByLancamento(lancamentoId: Long)
}

// ── DespesaFixaDao ─────────────────────────────────────────────────────────────
@Dao
interface DespesaFixaDao {
    @Query("SELECT * FROM despesas_fixas WHERE ativa = 1 ORDER BY diaVencimento ASC")
    fun getAllAtivas(): Flow<List<DespesaFixa>>

    @Query("SELECT * FROM despesas_fixas ORDER BY diaVencimento ASC")
    fun getAll(): Flow<List<DespesaFixa>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(d: DespesaFixa): Long

    @Update
    suspend fun update(d: DespesaFixa)

    @Delete
    suspend fun delete(d: DespesaFixa)
}

// ── PagamentoDespesaFixaDao ────────────────────────────────────────────────────
@Dao
interface PagamentoDespesaFixaDao {
    @Query("SELECT * FROM pagamentos_despesa_fixa WHERE mes = :mes AND ano = :ano")
    fun getDoMes(mes: Int, ano: Int): Flow<List<PagamentoDespesaFixa>>

    @Query("SELECT * FROM pagamentos_despesa_fixa WHERE despesaFixaId = :id AND mes = :mes AND ano = :ano LIMIT 1")
    suspend fun find(id: Long, mes: Int, ano: Int): PagamentoDespesaFixa?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(p: PagamentoDespesaFixa): Long

    @Update
    suspend fun update(p: PagamentoDespesaFixa)

    @Query("DELETE FROM pagamentos_despesa_fixa WHERE id = :id")
    suspend fun deleteById(id: Long)
}

// ── CartaoCreditoDao ───────────────────────────────────────────────────────────
@Dao
interface CartaoCreditoDao {
    @Query("SELECT * FROM cartoes_credito ORDER BY nome ASC")
    fun getAll(): Flow<List<CartaoCredito>>

    @Query("SELECT * FROM cartoes_credito WHERE id = :id")
    suspend fun getById(id: Long): CartaoCredito?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(c: CartaoCredito): Long

    @Update
    suspend fun update(c: CartaoCredito)

    @Delete
    suspend fun delete(c: CartaoCredito)
}

// ── PagamentoFaturaDao ─────────────────────────────────────────────────────────
@Dao
interface PagamentoFaturaDao {
    @Query("SELECT * FROM pagamentos_fatura WHERE cartaoId = :cartaoId AND faturaAno = :ano AND faturaMes = :mes LIMIT 1")
    suspend fun find(cartaoId: Long, ano: Int, mes: Int): PagamentoFatura?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(p: PagamentoFatura): Long

    @Update
    suspend fun update(p: PagamentoFatura)

    @Query("DELETE FROM pagamentos_fatura WHERE id = :id")
    suspend fun deleteById(id: Long)
}

// ── EmprestimoDao ──────────────────────────────────────────────────────────────
@Dao
interface EmprestimoDao {
    @Query("SELECT * FROM emprestimos ORDER BY dataInicio DESC")
    fun getAll(): Flow<List<Emprestimo>>

    @Query("SELECT * FROM emprestimos WHERE ativo = 1 ORDER BY dataInicio DESC")
    fun getAtivos(): Flow<List<Emprestimo>>

    @Query("SELECT * FROM emprestimos WHERE id = :id")
    suspend fun getById(id: Long): Emprestimo?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(e: Emprestimo): Long

    @Update
    suspend fun update(e: Emprestimo)

    @Query("UPDATE emprestimos SET parcelasPagas = parcelasPagas + 1 WHERE id = :id")
    suspend fun incrementarParcelasPagas(id: Long)

    @Delete
    suspend fun delete(e: Emprestimo)
}

// ── RegraCategoriaDao ──────────────────────────────────────────────────────────
@Dao
interface RegraCategoriaDao {
    @Query("SELECT * FROM regras_categoria")
    fun getAll(): Flow<List<RegraCategoria>>

    @Query("SELECT * FROM regras_categoria WHERE palavraChave LIKE '%' || :keyword || '%' LIMIT 1")
    suspend fun findByKeyword(keyword: String): RegraCategoria?

    @Query("SELECT * FROM regras_categoria WHERE ncm = :ncm LIMIT 1")
    suspend fun findByNcm(ncm: String): RegraCategoria?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(regra: RegraCategoria): Long

    @Delete
    suspend fun delete(regra: RegraCategoria)

    @Query("DELETE FROM regras_categoria WHERE categoriaId = :categoriaId")
    suspend fun deleteByCategoriaId(categoriaId: Long)
}

// ── ItemCustoVidaDao ───────────────────────────────────────────────────────────
@Dao
interface ItemCustoVidaDao {
    @Query("SELECT * FROM itens_custo_vida ORDER BY essencial DESC, ordem ASC, id ASC")
    fun observarTodos(): Flow<List<ItemCustoVida>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun inserir(item: ItemCustoVida): Long

    @Update
    suspend fun atualizar(item: ItemCustoVida)

    @Delete
    suspend fun deletar(item: ItemCustoVida)
}
