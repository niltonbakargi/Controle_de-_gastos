package com.gastozen.domain.usecase

import com.gastozen.data.model.*
import com.gastozen.data.repository.*
import com.gastozen.util.DateUtils
import java.util.UUID

class CriarLancamentoUseCase(
    private val lancamentoRepo: LancamentoRepository,
    private val produtoRepo: ProdutoCompradoRepository? = null
) {
    /** Salva um lançamento simples (sem produtos NF-e). */
    suspend fun executar(lancamento: Lancamento): Long {
        return if (lancamento.totalParcelas > 1 && lancamento.tipo == TipoLancamento.CREDITO) {
            val grupoId = UUID.randomUUID().toString()
            val parcelas = (1..lancamento.totalParcelas).map { i ->
                lancamento.copy(
                    id = 0,
                    parcelaAtual = i,
                    grupoParcela = grupoId,
                    descricao = "${lancamento.descricao} ($i/${lancamento.totalParcelas})"
                )
            }
            lancamentoRepo.insertAll(parcelas)
            -1L
        } else {
            lancamentoRepo.insert(lancamento)
        }
    }

    /**
     * Salva um lançamento de nota fiscal: cria UM único Lancamento com o valor
     * total e armazena cada produto em ProdutoComprado.
     * Retorna o id do Lancamento criado.
     */
    suspend fun executarNfe(
        lancamento: Lancamento,
        produtos: List<ProdutoComprado>
    ): Long {
        val lancamentoId = lancamentoRepo.insert(lancamento)
        if (produtos.isNotEmpty()) {
            produtoRepo?.insertAll(produtos.map { it.copy(lancamentoId = lancamentoId) })
        }
        return lancamentoId
    }
}

class ExcluirLancamentoUseCase(
    private val lancamentoRepo: LancamentoRepository
) {
    /**
     * Exclui um lançamento. Se for TRANSFERENCIA, remove também o par vinculado
     * pelo mesmo grupoParcela para evitar distorção de saldo.
     */
    suspend fun executar(id: Long) {
        val lancamento = lancamentoRepo.getById(id) ?: return
        if (lancamento.natureza == NaturezaLancamento.TRANSFERENCIA &&
            lancamento.grupoParcela != null
        ) {
            lancamentoRepo.getByGrupoParcela(lancamento.grupoParcela)
                .forEach { lancamentoRepo.deleteById(it.id) }
        } else {
            lancamentoRepo.deleteById(id)
        }
    }
}

class SalvarRegraCategoriaUseCase(
    private val regraRepo: RegraCategoriaRepository
) {
    suspend fun executar(palavraChave: String?, ncm: String?, categoriaId: Long) {
        regraRepo.insert(
            RegraCategoria(
                palavraChave = palavraChave,
                ncm = ncm?.takeIf { it.isNotBlank() },
                categoriaId = categoriaId
            )
        )
    }

    suspend fun findCategoria(produto: String, ncm: String): Long? {
        regraRepo.findByNcm(ncm)?.let { return it.categoriaId }
        produto.split(" ").forEach { palavra ->
            if (palavra.length >= 3) {
                regraRepo.findByKeyword(palavra)?.let { return it.categoriaId }
            }
        }
        return null
    }
}

class ClassificarProdutoUseCase(
    private val produtoRepo: ProdutoCompradoRepository,
    private val regraUseCase: SalvarRegraCategoriaUseCase
) {
    /**
     * Atribui categoria a um produto comprado e salva a regra para uso futuro.
     */
    suspend fun executar(produto: ProdutoCompradoComDetalhes, categoriaId: Long) {
        produtoRepo.updateCategoria(produto.id, categoriaId)
        regraUseCase.executar(
            palavraChave = produto.nome.split(" ").firstOrNull { it.length >= 3 },
            ncm = produto.ncm.takeIf { it.isNotBlank() },
            categoriaId = categoriaId
        )
    }
}

class MarcarPagamentoDespesaFixaUseCase(
    private val lancamentoRepo: LancamentoRepository,
    private val pagamentoRepo: PagamentoDespesaFixaRepository
) {
    /**
     * Registra o pagamento de uma despesa fixa: cria o lançamento de saída e
     * vincula ao registro de pagamento do mês, mantendo a lógica fora da UI.
     */
    suspend fun executar(
        despesa: DespesaFixa,
        mes: Int,
        ano: Int,
        valorPago: Double,
        dataPagamento: Long,
        comprovantePath: String? = null
    ) {
        val lancamentoId = lancamentoRepo.insert(
            Lancamento(
                descricao     = despesa.nome,
                valor         = valorPago,
                data          = dataPagamento,
                tipo          = TipoLancamento.DEBITO,
                tipoPagamento = TipoPagamento.OUTROS,
                categoriaId   = despesa.categoriaId
            )
        )
        pagamentoRepo.insert(
            PagamentoDespesaFixa(
                despesaFixaId   = despesa.id,
                mes             = mes,
                ano             = ano,
                valorPago       = valorPago,
                dataPagamento   = dataPagamento,
                pago            = true,
                comprovantePath = comprovantePath,
                lancamentoId    = lancamentoId
            )
        )
    }
}
