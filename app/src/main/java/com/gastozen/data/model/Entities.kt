package com.gastozen.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate
import java.util.UUID

// ── Conta ──────────────────────────────────────────────────────────────────────
enum class TipoConta { CARTEIRA, CORRENTE, CARTAO }

@Entity(tableName = "contas")
data class Conta(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nome: String,
    val tipo: TipoConta = TipoConta.CARTEIRA,
    val saldoInicial: Double = 0.0
)

// ── Categoria ──────────────────────────────────────────────────────────────────
@Entity(tableName = "categorias")
data class Categoria(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nome: String,
    val icone: String = "category",
    val corHex: String = "#6200EE",
    val metaMensal: Double? = null
)

// ── Lançamento ─────────────────────────────────────────────────────────────────
enum class TipoLancamento { DEBITO, CREDITO, RECEITA }
enum class TipoPagamento  { DINHEIRO, CARTAO_DEBITO, CARTAO_CREDITO, PIX, OUTROS }

/**
 * Classifica a NATUREZA do lançamento, independente da direção (tipo).
 *
 * NORMAL            → gasto ou receita comum
 * IMPOSTO           → tributos (DAS, IRPF, IPTU, IPVA…)
 * EMPRESTIMO_RECEBIDO → dinheiro de empréstimo recebido (entrada, mas não é receita real)
 * EMPRESTIMO_PAGO   → parcela de empréstimo paga (saída, mas separada de gastos normais)
 * TRANSFERENCIA     → movimentação entre contas próprias (par de lançamentos vinculados
 *                     via grupoParcela; cancela-se no saldo total)
 */
enum class NaturezaLancamento {
    NORMAL,
    IMPOSTO,
    EMPRESTIMO_RECEBIDO,
    EMPRESTIMO_PAGO,
    TRANSFERENCIA
}

/** Status do fluxo de categorização de um lançamento importado. */
enum class StatusCategorizacao {
    /** Importado — aguarda revisão do usuário. */
    PENDENTE,
    /** Revisado e categorizado (fluxo normal ou pelo usuário). */
    CATEGORIZADO,
    /** Usuário marcou explicitamente como desconhecido. */
    DESCONHECIDO
}

@Entity(
    tableName = "lancamentos",
    foreignKeys = [
        ForeignKey(
            entity = Conta::class,
            parentColumns = ["id"],
            childColumns = ["contaId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = Categoria::class,
            parentColumns = ["id"],
            childColumns = ["categoriaId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index("contaId"),
        Index("categoriaId"),
        Index("data"),
        Index("grupoParcela"),
        Index("cartaoId"),
        Index("emprestimoId")
    ]
)
data class Lancamento(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val descricao: String,
    val valor: Double,
    val data: Long = System.currentTimeMillis(),
    val tipo: TipoLancamento = TipoLancamento.DEBITO,
    val tipoPagamento: TipoPagamento = TipoPagamento.DINHEIRO,
    val contaId: Long? = null,
    val categoriaId: Long? = null,
    val parcelaAtual: Int = 1,
    val totalParcelas: Int = 1,
    val dataVencimento: Long? = null,
    val recorrente: Boolean = false,
    val observacao: String = "",
    val fotoPath: String? = null,
    val grupoParcela: String? = null,
    val desconto: Double = 0.0,
    val nfeCnpj: String? = null,
    val cartaoId: Long? = null,
    val faturaAno: Int? = null,
    val faturaMes: Int? = null,
    val statusCategorizacao: StatusCategorizacao = StatusCategorizacao.CATEGORIZADO,
    // Natureza do lançamento — permite separar impostos, empréstimos e transferências
    val natureza: NaturezaLancamento = NaturezaLancamento.NORMAL,
    // Quando natureza = EMPRESTIMO_RECEBIDO ou EMPRESTIMO_PAGO, aponta para o Emprestimo
    val emprestimoId: Long? = null
)

// ── Empréstimo ─────────────────────────────────────────────────────────────────
// Contrato de empréstimo. Cada parcela paga gera um Lancamento com
// natureza = EMPRESTIMO_PAGO e emprestimoId apontando para este registro.
@Entity(
    tableName = "emprestimos",
    foreignKeys = [ForeignKey(
        entity = Conta::class,
        parentColumns = ["id"],
        childColumns = ["contaId"],
        onDelete = ForeignKey.SET_NULL
    )],
    indices = [Index("contaId")]
)
data class Emprestimo(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val descricao: String,                  // ex: "Empréstimo Caixa", "Crédito Consignado"
    val valorTotal: Double,                 // valor total emprestado
    val taxaJurosMensal: Double = 0.0,      // taxa de juros mensal em %
    val numeroParcelas: Int,                // quantidade total de parcelas
    val parcelasPagas: Int = 0,             // parcelas já pagas (atualizado a cada pagamento)
    val dataInicio: Long,                   // data do recebimento / primeiro pagamento
    val contaId: Long? = null,              // conta onde o dinheiro foi depositado
    val ativo: Boolean = true,
    val observacao: String = ""
)

// ── Produto Comprado ────────────────────────────────────────────────────────────
@Entity(
    tableName = "produtos_comprados",
    foreignKeys = [
        ForeignKey(
            entity = Lancamento::class,
            parentColumns = ["id"],
            childColumns = ["lancamentoId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Categoria::class,
            parentColumns = ["id"],
            childColumns = ["categoriaId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("lancamentoId"), Index("categoriaId"), Index("data")]
)
data class ProdutoComprado(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val lancamentoId: Long,
    val nome: String,
    val ncm: String = "",
    val quantidade: Double = 1.0,
    val valorUnitario: Double = 0.0,
    val valorTotal: Double,
    val categoriaId: Long? = null,
    val data: Long = System.currentTimeMillis()
)

// ── Despesa Fixa ───────────────────────────────────────────────────────────────
@Entity(
    tableName = "despesas_fixas",
    foreignKeys = [ForeignKey(
        entity = Categoria::class,
        parentColumns = ["id"],
        childColumns = ["categoriaId"],
        onDelete = ForeignKey.SET_NULL
    )],
    indices = [Index("categoriaId")]
)
data class DespesaFixa(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nome: String,
    val valor: Double,
    val diaVencimento: Int,
    val categoriaId: Long? = null,
    val ativa: Boolean = true,
    val observacao: String = ""
)

// ── Pagamento de Despesa Fixa ──────────────────────────────────────────────────
@Entity(
    tableName = "pagamentos_despesa_fixa",
    foreignKeys = [ForeignKey(
        entity = DespesaFixa::class,
        parentColumns = ["id"],
        childColumns = ["despesaFixaId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [
        Index("despesaFixaId"),
        Index(value = ["despesaFixaId", "mes", "ano"], unique = true)
    ]
)
data class PagamentoDespesaFixa(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val despesaFixaId: Long,
    val mes: Int,
    val ano: Int,
    val valorPago: Double? = null,
    val dataPagamento: Long? = null,
    val pago: Boolean = false,
    val comprovantePath: String? = null,
    val lancamentoId: Long? = null
)

// ── Cartão de Crédito ──────────────────────────────────────────────────────────
@Entity(tableName = "cartoes_credito")
data class CartaoCredito(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nome: String,
    val diaFechamento: Int,
    val diaVencimento: Int,
    val limite: Double? = null,
    val corHex: String = "#6200EE"
)

// ── Pagamento de Fatura ────────────────────────────────────────────────────────
@Entity(
    tableName = "pagamentos_fatura",
    foreignKeys = [ForeignKey(
        entity = CartaoCredito::class,
        parentColumns = ["id"],
        childColumns = ["cartaoId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [
        Index("cartaoId"),
        Index(value = ["cartaoId", "faturaAno", "faturaMes"], unique = true)
    ]
)
data class PagamentoFatura(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cartaoId: Long,
    val faturaAno: Int,
    val faturaMes: Int,
    val valorPago: Double? = null,
    val dataPagamento: Long? = null,
    val pago: Boolean = false
)

// ── Regra de Categoria ─────────────────────────────────────────────────────────
@Entity(
    tableName = "regras_categoria",
    foreignKeys = [
        ForeignKey(
            entity = Categoria::class,
            parentColumns = ["id"],
            childColumns = ["categoriaId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("categoriaId")]
)
data class RegraCategoria(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val palavraChave: String? = null,
    val ncm: String? = null,
    val categoriaId: Long
)

// ── Data classes para queries ──────────────────────────────────────────────────

data class GastoPorCategoria(
    val categoriaId: Long,
    val categoriaNome: String,
    val categoriaCorHex: String,
    val categoriaIcone: String,
    val total: Double
)

/**
 * Resumo financeiro mensal expandido.
 *
 * totalReceitas         → entradas reais (natureza=NORMAL, tipo=RECEITA)
 * totalDespesas         → saídas normais (natureza=NORMAL, tipo=DEBITO/CREDITO)
 * totalImpostos         → tributos pagos (natureza=IMPOSTO)
 * totalEmprestimosPagos → parcelas de empréstimos pagas (natureza=EMPRESTIMO_PAGO)
 * totalEmprestimosRecebidos → dinheiro de empréstimo recebido (natureza=EMPRESTIMO_RECEBIDO)
 * totalAVencer          → despesas com dataVencimento futura
 *
 * Transferências são excluídas do resumo pois se cancelam no total.
 */
data class ResumoMensal(
    val totalReceitas: Double,
    val totalDespesas: Double,
    val totalImpostos: Double,
    val totalEmprestimosPagos: Double,
    val totalEmprestimosRecebidos: Double,
    val totalAVencer: Double
) {
    val totalEntradas: Double get() = totalReceitas + totalEmprestimosRecebidos
    val totalSaidas: Double  get() = totalDespesas + totalImpostos + totalEmprestimosPagos
    val saldo: Double        get() = totalEntradas - totalSaidas
}

/**
 * Saldo atual de uma conta individual.
 * Calculado dinamicamente: saldoInicial + todas as entradas - todas as saídas.
 */
data class SaldoConta(
    val contaId: Long,
    val contaNome: String,
    val tipo: TipoConta,
    val saldoInicial: Double,
    val totalEntradas: Double,
    val totalSaidas: Double
) {
    val saldoAtual: Double get() = saldoInicial + totalEntradas - totalSaidas
}

/**
 * Produto comprado enriquecido com dados do estabelecimento (da tabela lancamentos).
 * Usado no dashboard de produtos para agrupamento por loja e ranking.
 */
data class ProdutoComLoja(
    val id: Long,
    val lancamentoId: Long,
    val nome: String,
    val ncm: String,
    val quantidade: Double,
    val valorUnitario: Double,
    val valorTotal: Double,
    val categoriaId: Long?,
    val data: Long,
    @androidx.room.ColumnInfo(name = "categoriaNome")   val categoriaNome: String?,
    @androidx.room.ColumnInfo(name = "categoriaCorHex") val categoriaCorHex: String?,
    @androidx.room.ColumnInfo(name = "categoriaIcone")  val categoriaIcone: String?,
    // do lancamento pai
    val nfeCnpj: String?,
    @androidx.room.ColumnInfo(name = "lojaDescricao")   val lojaDescricao: String?
)

data class ProdutoCompradoComDetalhes(
    val id: Long,
    val lancamentoId: Long,
    val nome: String,
    val ncm: String,
    val quantidade: Double,
    val valorUnitario: Double,
    val valorTotal: Double,
    val categoriaId: Long?,
    val data: Long,
    val categoriaNome: String?,
    val categoriaCorHex: String?,
    val categoriaIcone: String?
)

// ── Custo de Vida ──────────────────────────────────────────────────────────────

enum class FrequenciaCusto {
    MENSAL,
    QUINZENAL,
    SEMANAL;

    val multiplicadorMensal: Double get() = when (this) {
        MENSAL    -> 1.0
        QUINZENAL -> 2.0
        SEMANAL   -> 4.33
    }

    val label: String get() = when (this) {
        MENSAL    -> "Mensal"
        QUINZENAL -> "Quinzenal"
        SEMANAL   -> "Semanal"
    }
}

@Entity(tableName = "itens_custo_vida")
data class ItemCustoVida(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nome: String,
    val valorEstimado: Double,
    val frequencia: FrequenciaCusto = FrequenciaCusto.MENSAL,
    val essencial: Boolean = true,
    val ordem: Int = 0
) {
    val valorMensal: Double get() = valorEstimado * frequencia.multiplicadorMensal
}

data class ResumoCustoVida(
    val totalEssencial: Double = 0.0,
    val totalConforto: Double = 0.0,
    val totalMensal: Double = 0.0,
    val rendaMinima: Double = 0.0,
    val percentPoupanca: Float = 20f,
    val gastoRealMes: Double = 0.0,
    val rendaAtual: Double = 0.0
) {
    val sobra: Double get() = rendaAtual - rendaMinima
    val cobertura: Int get() = if (rendaMinima > 0) ((rendaAtual / rendaMinima) * 100).toInt() else 0
}
