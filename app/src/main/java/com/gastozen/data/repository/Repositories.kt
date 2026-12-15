package com.gastozen.data.repository

import com.gastozen.data.db.*
import com.gastozen.data.model.*
import com.gastozen.data.model.StatusCategorizacao
import kotlinx.coroutines.flow.Flow

class ContaRepository(private val dao: ContaDao) {
    fun getAll(): Flow<List<Conta>> = dao.getAll()
    suspend fun getById(id: Long) = dao.getById(id)
    suspend fun insert(conta: Conta) = dao.insert(conta)
    suspend fun update(conta: Conta) = dao.update(conta)
    suspend fun delete(conta: Conta) = dao.delete(conta)
}

class CategoriaRepository(private val dao: CategoriaDao) {
    fun getAll(): Flow<List<Categoria>> = dao.getAll()
    suspend fun getById(id: Long) = dao.getById(id)
    suspend fun insert(categoria: Categoria) = dao.insert(categoria)
    suspend fun update(categoria: Categoria) = dao.update(categoria)
    suspend fun delete(categoria: Categoria) = dao.delete(categoria)
    suspend fun countLancamentos(id: Long) = dao.countLancamentos(id)
}

class LancamentoRepository(private val dao: LancamentoDao) {
    fun getLancamentosComDetalhes(inicio: Long, fim: Long) =
        dao.getLancamentosComDetalhes(inicio, fim)

    fun getLancamentosPorCategoria(categoriaId: Long, inicio: Long, fim: Long) =
        dao.getLancamentosPorCategoria(categoriaId, inicio, fim)

    fun buscar(query: String) = dao.buscar(query)
    fun getUltimos10() = dao.getUltimos10()
    fun getGastosPorCategoria(inicio: Long, fim: Long) = dao.getGastosPorCategoria(inicio, fim)
    fun getResumoMensal(inicio: Long, fim: Long, agora: Long) =
        dao.getResumoMensal(inicio, fim, agora)
    fun getGastoCategoriaMes(categoriaId: Long, inicio: Long, fim: Long) =
        dao.getGastoCategoriaMes(categoriaId, inicio, fim)
    fun getLancamentosFatura(cartaoId: Long, faturaAno: Int, faturaMes: Int) =
        dao.getLancamentosFatura(cartaoId, faturaAno, faturaMes)
    fun getTotalFatura(cartaoId: Long, ano: Int, mes: Int) = dao.getTotalFatura(cartaoId, ano, mes)

    // Saldo acumulado total de todas as contas até a data informada
    fun getSaldoAcumuladoTotal(ate: Long): Flow<Double> = dao.getSaldoAcumuladoTotal(ate)

    // Saldo individual por conta até a data informada
    fun getSaldosPorConta(ate: Long): Flow<List<SaldoConta>> = dao.getSaldosPorConta(ate)

    suspend fun insert(lancamento: Lancamento) = dao.insert(lancamento)
    suspend fun insertAll(lancamentos: List<Lancamento>) = dao.insertAll(lancamentos)
    suspend fun update(lancamento: Lancamento) = dao.update(lancamento)
    suspend fun delete(lancamento: Lancamento) = dao.delete(lancamento)
    suspend fun deleteById(id: Long) = dao.deleteById(id)
    suspend fun deletePorPeriodo(inicio: Long, fim: Long) = dao.deletePorPeriodo(inicio, fim)
    /** Apaga TODOS os lançamentos. Operação destrutiva — use somente via tela de reset confirmado. */
    suspend fun limparParaReset() = dao.deleteAll()
    suspend fun getById(id: Long) = dao.getById(id)
    suspend fun getByGrupoParcela(grupoParcela: String) = dao.getByGrupoParcela(grupoParcela)
    suspend fun getComDetalhesById(id: Long) = dao.getComDetalhesById(id)
    suspend fun getPendentes() = dao.getPendentes()
    fun countPendentes() = dao.countPendentes()
    /** Categoriza o lançamento e marca como revisado. */
    suspend fun categorizar(id: Long, categoriaId: Long?) =
        dao.updateCategorizacao(id, categoriaId, StatusCategorizacao.CATEGORIZADO, "")

    /** Categoriza com observação manual (sem categoria). */
    suspend fun categorizarComObservacao(id: Long, obs: String) =
        dao.updateCategorizacao(id, null, StatusCategorizacao.CATEGORIZADO, obs)

    /** Marca o lançamento como desconhecido pelo usuário. */
    suspend fun marcarDesconhecido(id: Long) =
        dao.updateCategorizacao(id, null, StatusCategorizacao.DESCONHECIDO, "")
}

class ProdutoCompradoRepository(private val dao: ProdutoCompradoDao) {
    suspend fun insertAll(produtos: List<ProdutoComprado>) = dao.insertAll(produtos)
    suspend fun getByLancamento(lancamentoId: Long) = dao.getByLancamento(lancamentoId)
    suspend fun getSemCategoria(lancamentoId: Long) = dao.getSemCategoria(lancamentoId)
    fun getByPeriodo(inicio: Long, fim: Long) = dao.getByPeriodo(inicio, fim)
    fun getByPeriodoComLoja(inicio: Long, fim: Long) = dao.getByPeriodoComLoja(inicio, fim)
    fun getPorCategoria(categoriaId: Long, inicio: Long, fim: Long) = dao.getPorCategoria(categoriaId, inicio, fim)
    suspend fun updateCategoria(id: Long, categoriaId: Long) = dao.updateCategoria(id, categoriaId)
}

class RegraCategoriaRepository(private val dao: RegraCategoriaDao) {
    fun getAll() = dao.getAll()
    suspend fun findByKeyword(keyword: String) = dao.findByKeyword(keyword)
    suspend fun findByNcm(ncm: String) = dao.findByNcm(ncm)
    suspend fun insert(regra: RegraCategoria) = dao.insert(regra)
    suspend fun delete(regra: RegraCategoria) = dao.delete(regra)
}

class DespesaFixaRepository(private val dao: DespesaFixaDao) {
    fun getAllAtivas(): Flow<List<DespesaFixa>> = dao.getAllAtivas()
    fun getAll(): Flow<List<DespesaFixa>> = dao.getAll()
    suspend fun insert(d: DespesaFixa) = dao.insert(d)
    suspend fun update(d: DespesaFixa) = dao.update(d)
    suspend fun delete(d: DespesaFixa) = dao.delete(d)
}

class PagamentoDespesaFixaRepository(private val dao: PagamentoDespesaFixaDao) {
    fun getDoMes(mes: Int, ano: Int): Flow<List<PagamentoDespesaFixa>> = dao.getDoMes(mes, ano)
    suspend fun find(despesaFixaId: Long, mes: Int, ano: Int) = dao.find(despesaFixaId, mes, ano)
    suspend fun insert(p: PagamentoDespesaFixa) = dao.insert(p)
    suspend fun update(p: PagamentoDespesaFixa) = dao.update(p)
    suspend fun deleteById(id: Long) = dao.deleteById(id)
}

class CartaoCreditoRepository(private val dao: CartaoCreditoDao) {
    fun getAll(): Flow<List<CartaoCredito>> = dao.getAll()
    suspend fun getById(id: Long) = dao.getById(id)
    suspend fun insert(c: CartaoCredito) = dao.insert(c)
    suspend fun update(c: CartaoCredito) = dao.update(c)
    suspend fun delete(c: CartaoCredito) = dao.delete(c)
}

class PagamentoFaturaRepository(private val dao: PagamentoFaturaDao) {
    suspend fun find(cartaoId: Long, ano: Int, mes: Int) = dao.find(cartaoId, ano, mes)
    suspend fun insert(p: PagamentoFatura) = dao.insert(p)
    suspend fun update(p: PagamentoFatura) = dao.update(p)
    suspend fun deleteById(id: Long) = dao.deleteById(id)
}

class EmprestimoRepository(private val dao: EmprestimoDao) {
    fun getAll(): Flow<List<Emprestimo>> = dao.getAll()
    fun getAtivos(): Flow<List<Emprestimo>> = dao.getAtivos()
    suspend fun getById(id: Long) = dao.getById(id)
    suspend fun insert(e: Emprestimo) = dao.insert(e)
    suspend fun update(e: Emprestimo) = dao.update(e)
    suspend fun incrementarParcelasPagas(id: Long) = dao.incrementarParcelasPagas(id)
    suspend fun delete(e: Emprestimo) = dao.delete(e)
}

class AtividadeRepository(private val dao: com.gastozen.data.db.AtividadeDao) {
    fun observarPorQuadrante(q: com.gastozen.data.model.QuadranteAtividade) = dao.observarPorQuadrante(q)
    fun observarParaHoje(hoje: String) = dao.observarParaHoje(hoje)
    fun observarPorData(data: String) = dao.observarPorData(data)
    fun observarDatasComAtividade() = dao.observarDatasComAtividade()
    fun observarTodosFilhos() = dao.observarTodosFilhos()
    suspend fun inserir(a: com.gastozen.data.model.Atividade) = dao.inserir(a)
    suspend fun atualizar(a: com.gastozen.data.model.Atividade) = dao.atualizar(a)
    suspend fun deletar(a: com.gastozen.data.model.Atividade) = dao.deletar(a)
}

class AvaliacaoDiaRepository(private val dao: com.gastozen.data.db.AvaliacaoDiaDao) {
    suspend fun buscarPorData(data: String) = dao.buscarPorData(data)
    fun observarHistorico() = dao.observarHistorico()
    suspend fun salvar(a: com.gastozen.data.model.AvaliacaoDia) = dao.salvar(a)
    suspend fun deletar(a: com.gastozen.data.model.AvaliacaoDia) = dao.deletar(a)
}

class CustoVidaRepository(private val dao: com.gastozen.data.db.ItemCustoVidaDao) {
    fun observarTodos() = dao.observarTodos()
    suspend fun inserir(item: com.gastozen.data.model.ItemCustoVida) = dao.inserir(item)
    suspend fun atualizar(item: com.gastozen.data.model.ItemCustoVida) = dao.atualizar(item)
    suspend fun deletar(item: com.gastozen.data.model.ItemCustoVida) = dao.deletar(item)
}
