package com.gastozen.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.gastozen.data.model.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        Conta::class,
        Categoria::class,
        Lancamento::class,
        ProdutoComprado::class,
        RegraCategoria::class,
        DespesaFixa::class,
        PagamentoDespesaFixa::class,
        CartaoCredito::class,
        PagamentoFatura::class,
        Emprestimo::class,
        com.gastozen.data.model.Atividade::class,
        com.gastozen.data.model.AvaliacaoDia::class,
        com.gastozen.data.model.ItemCustoVida::class
    ],
    version = 9,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun contaDao(): ContaDao
    abstract fun categoriaDao(): CategoriaDao
    abstract fun lancamentoDao(): LancamentoDao
    abstract fun produtoCompradoDao(): ProdutoCompradoDao
    abstract fun regraCategoriaDao(): RegraCategoriaDao
    abstract fun despesaFixaDao(): DespesaFixaDao
    abstract fun pagamentoDespesaFixaDao(): PagamentoDespesaFixaDao
    abstract fun cartaoCreditoDao(): CartaoCreditoDao
    abstract fun pagamentoFaturaDao(): PagamentoFaturaDao
    abstract fun atividadeDao(): AtividadeDao
    abstract fun avaliacaoDiaDao(): AvaliacaoDiaDao
    abstract fun emprestimoDao(): EmprestimoDao
    abstract fun itemCustoVidaDao(): ItemCustoVidaDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        // Migração 1→2: novos campos em lancamentos + tabela produtos_comprados + novas categorias
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Novos campos na tabela lancamentos
                db.execSQL("ALTER TABLE lancamentos ADD COLUMN tipoPagamento TEXT NOT NULL DEFAULT 'DINHEIRO'")
                db.execSQL("ALTER TABLE lancamentos ADD COLUMN desconto REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE lancamentos ADD COLUMN nfeCnpj TEXT")

                // Nova tabela produtos_comprados
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `produtos_comprados` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `lancamentoId` INTEGER NOT NULL,
                        `nome` TEXT NOT NULL,
                        `ncm` TEXT NOT NULL DEFAULT '',
                        `quantidade` REAL NOT NULL DEFAULT 1.0,
                        `valorUnitario` REAL NOT NULL DEFAULT 0.0,
                        `valorTotal` REAL NOT NULL,
                        `categoriaId` INTEGER,
                        `data` INTEGER NOT NULL,
                        FOREIGN KEY(`lancamentoId`) REFERENCES `lancamentos`(`id`) ON DELETE CASCADE,
                        FOREIGN KEY(`categoriaId`) REFERENCES `categorias`(`id`) ON DELETE SET NULL
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_produtos_comprados_lancamentoId` ON `produtos_comprados` (`lancamentoId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_produtos_comprados_categoriaId` ON `produtos_comprados` (`categoriaId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_produtos_comprados_data` ON `produtos_comprados` (`data`)")

                // Novas categorias padrão
                db.execSQL("INSERT INTO categorias (nome, icone, corHex) VALUES ('Higiene', 'soap', '#00ACC1')")
                db.execSQL("INSERT INTO categorias (nome, icone, corHex) VALUES ('Combustível', 'local_gas_station', '#FF9800')")
                db.execSQL("INSERT INTO categorias (nome, icone, corHex) VALUES ('Remédios', 'medication', '#E91E63')")
                db.execSQL("INSERT INTO categorias (nome, icone, corHex) VALUES ('Filhos', 'child_care', '#8BC34A')")
                db.execSQL("INSERT INTO categorias (nome, icone, corHex) VALUES ('Energia Elétrica', 'bolt', '#FFC107')")
                db.execSQL("INSERT INTO categorias (nome, icone, corHex) VALUES ('Internet', 'wifi', '#3F51B5')")
            }
        }

        // Migração 2→3: tabelas de despesas fixas e pagamentos
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `despesas_fixas` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `nome` TEXT NOT NULL,
                        `valor` REAL NOT NULL,
                        `diaVencimento` INTEGER NOT NULL,
                        `categoriaId` INTEGER,
                        `ativa` INTEGER NOT NULL DEFAULT 1,
                        `observacao` TEXT NOT NULL DEFAULT '',
                        FOREIGN KEY(`categoriaId`) REFERENCES `categorias`(`id`) ON DELETE SET NULL
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_despesas_fixas_categoriaId` ON `despesas_fixas` (`categoriaId`)")

                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `pagamentos_despesa_fixa` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `despesaFixaId` INTEGER NOT NULL,
                        `mes` INTEGER NOT NULL,
                        `ano` INTEGER NOT NULL,
                        `valorPago` REAL,
                        `dataPagamento` INTEGER,
                        `pago` INTEGER NOT NULL DEFAULT 0,
                        `comprovantePath` TEXT,
                        `lancamentoId` INTEGER,
                        FOREIGN KEY(`despesaFixaId`) REFERENCES `despesas_fixas`(`id`) ON DELETE CASCADE
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_pagamentos_despesa_fixa_despesaFixaId` ON `pagamentos_despesa_fixa` (`despesaFixaId`)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_pagamentos_unico` ON `pagamentos_despesa_fixa` (`despesaFixaId`, `mes`, `ano`)")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Novas colunas em lancamentos (nullable, sem FK constraint via ALTER TABLE)
                db.execSQL("ALTER TABLE lancamentos ADD COLUMN cartaoId INTEGER")
                db.execSQL("ALTER TABLE lancamentos ADD COLUMN faturaAno INTEGER")
                db.execSQL("ALTER TABLE lancamentos ADD COLUMN faturaMes INTEGER")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_lancamentos_cartaoId` ON `lancamentos` (`cartaoId`)")

                // Tabela de cartões de crédito
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `cartoes_credito` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `nome` TEXT NOT NULL,
                        `diaFechamento` INTEGER NOT NULL,
                        `diaVencimento` INTEGER NOT NULL,
                        `limite` REAL,
                        `corHex` TEXT NOT NULL DEFAULT '#6200EE'
                    )
                """.trimIndent())

                // Tabela de pagamentos de fatura
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `pagamentos_fatura` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `cartaoId` INTEGER NOT NULL,
                        `faturaAno` INTEGER NOT NULL,
                        `faturaMes` INTEGER NOT NULL,
                        `valorPago` REAL,
                        `dataPagamento` INTEGER,
                        `pago` INTEGER NOT NULL DEFAULT 0,
                        FOREIGN KEY(`cartaoId`) REFERENCES `cartoes_credito`(`id`) ON DELETE CASCADE
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_pagamentos_fatura_cartaoId` ON `pagamentos_fatura` (`cartaoId`)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_pagamentos_fatura_unico` ON `pagamentos_fatura` (`cartaoId`, `faturaAno`, `faturaMes`)")

                // Cartões padrão
                db.execSQL("INSERT INTO cartoes_credito (nome, diaFechamento, diaVencimento, corHex) VALUES ('Nubank', 3, 10, '#8A05BE')")
                db.execSQL("INSERT INTO cartoes_credito (nome, diaFechamento, diaVencimento, corHex) VALUES ('C6 Bank', 5, 12, '#222222')")
                db.execSQL("INSERT INTO cartoes_credito (nome, diaFechamento, diaVencimento, corHex) VALUES ('Mercado Pago', 7, 15, '#009EE3')")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `atividades` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `quadrante` TEXT NOT NULL,
                        `texto` TEXT NOT NULL,
                        `dataAgendada` TEXT,
                        `criadoEm` INTEGER NOT NULL,
                        `concluida` INTEGER NOT NULL DEFAULT 0
                    )
                """.trimIndent())

                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `avaliacoes_dia` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `data` TEXT NOT NULL,
                        `nota` INTEGER NOT NULL,
                        `justificativa` TEXT,
                        `criadoEm` INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_avaliacoes_dia_data` ON `avaliacoes_dia` (`data`)")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE atividades ADD COLUMN parentId INTEGER")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE lancamentos ADD COLUMN statusCategorizacao TEXT NOT NULL DEFAULT 'CATEGORIZADO'"
                )
            }
        }

        // Migração 8→9: tabela itens_custo_vida
        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `itens_custo_vida` (
                        `id`             INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `nome`           TEXT NOT NULL,
                        `valorEstimado`  REAL NOT NULL,
                        `frequencia`     TEXT NOT NULL DEFAULT 'MENSAL',
                        `essencial`      INTEGER NOT NULL DEFAULT 1,
                        `ordem`          INTEGER NOT NULL DEFAULT 0
                    )
                """.trimIndent())
            }
        }

        // Migração 7→8: campo natureza + emprestimoId em lancamentos + tabela emprestimos
        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Novo campo natureza: armazenado como TEXT, default NORMAL para todos os registros existentes
                db.execSQL(
                    "ALTER TABLE lancamentos ADD COLUMN natureza TEXT NOT NULL DEFAULT 'NORMAL'"
                )
                // Link opcional para o contrato de empréstimo
                db.execSQL(
                    "ALTER TABLE lancamentos ADD COLUMN emprestimoId INTEGER"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_lancamentos_emprestimoId` ON `lancamentos` (`emprestimoId`)"
                )

                // Tabela de contratos de empréstimo
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `emprestimos` (
                        `id`                INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `descricao`         TEXT NOT NULL,
                        `valorTotal`        REAL NOT NULL,
                        `taxaJurosMensal`   REAL NOT NULL DEFAULT 0.0,
                        `numeroParcelas`    INTEGER NOT NULL,
                        `parcelasPagas`     INTEGER NOT NULL DEFAULT 0,
                        `dataInicio`        INTEGER NOT NULL,
                        `contaId`           INTEGER,
                        `ativo`             INTEGER NOT NULL DEFAULT 1,
                        `observacao`        TEXT NOT NULL DEFAULT '',
                        FOREIGN KEY(`contaId`) REFERENCES `contas`(`id`) ON DELETE SET NULL
                    )
                """.trimIndent())
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_emprestimos_contaId` ON `emprestimos` (`contaId`)"
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): AppDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "gastozen.db"
            )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9)
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        CoroutineScope(Dispatchers.IO).launch {
                            INSTANCE?.let { populateInitialData(it) }
                        }
                    }
                })
                .build()
        }

        private suspend fun populateInitialData(db: AppDatabase) {
            db.contaDao().insert(
                Conta(nome = "Carteira", tipo = TipoConta.CARTEIRA, saldoInicial = 0.0)
            )

            val categorias = listOf(
                Categoria(nome = "Alimentação",     icone = "restaurant",        corHex = "#F44336"),
                Categoria(nome = "Higiene",          icone = "soap",              corHex = "#00ACC1"),
                Categoria(nome = "Lazer",            icone = "sports_esports",    corHex = "#9C27B0"),
                Categoria(nome = "Combustível",      icone = "local_gas_station", corHex = "#FF9800"),
                Categoria(nome = "Remédios",         icone = "medication",        corHex = "#E91E63"),
                Categoria(nome = "Filhos",           icone = "child_care",        corHex = "#8BC34A"),
                Categoria(nome = "Energia Elétrica", icone = "bolt",              corHex = "#FFC107"),
                Categoria(nome = "Internet",         icone = "wifi",              corHex = "#3F51B5"),
                Categoria(nome = "Limpeza",          icone = "cleaning_services", corHex = "#2196F3"),
                Categoria(nome = "Saúde",            icone = "health_and_safety", corHex = "#4CAF50"),
                Categoria(nome = "Moradia",          icone = "home",              corHex = "#607D8B"),
                Categoria(nome = "Transporte",       icone = "directions_bus",    corHex = "#00BCD4"),
                Categoria(nome = "Educação",         icone = "school",            corHex = "#3F51B5"),
                Categoria(nome = "Outros",           icone = "more_horiz",        corHex = "#9E9E9E")
            )
            categorias.forEach { db.categoriaDao().insert(it) }
        }
    }
}
