package com.gastozen.data.db

import androidx.room.*
import com.gastozen.data.model.Atividade
import com.gastozen.data.model.AvaliacaoDia
import com.gastozen.data.model.QuadranteAtividade
import kotlinx.coroutines.flow.Flow

@Dao
interface AtividadeDao {

    @Query("""
        SELECT * FROM atividades
        WHERE quadrante = :quadrante AND concluida = 0 AND parentId IS NULL
        ORDER BY criadoEm ASC
    """)
    fun observarPorQuadrante(quadrante: QuadranteAtividade): Flow<List<Atividade>>

    @Query("""
        SELECT * FROM atividades
        WHERE (quadrante = 'PARA_HOJE'
               OR (quadrante = 'AGENDADA' AND dataAgendada <= :hoje))
          AND concluida = 0 AND parentId IS NULL
        ORDER BY dataAgendada ASC, criadoEm ASC
    """)
    fun observarParaHoje(hoje: String): Flow<List<Atividade>>

    @Query("""
        SELECT * FROM atividades
        WHERE dataAgendada = :data AND concluida = 0
        ORDER BY criadoEm ASC
    """)
    fun observarPorData(data: String): Flow<List<Atividade>>

    @Query("""
        SELECT DISTINCT dataAgendada FROM atividades
        WHERE dataAgendada IS NOT NULL AND concluida = 0
    """)
    fun observarDatasComAtividade(): Flow<List<String>>

    @Query("""
        SELECT * FROM atividades
        WHERE parentId IS NOT NULL AND concluida = 0
        ORDER BY parentId ASC, criadoEm ASC
    """)
    fun observarTodosFilhos(): Flow<List<Atividade>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun inserir(atividade: Atividade): Long

    @Update
    suspend fun atualizar(atividade: Atividade)

    @Delete
    suspend fun deletar(atividade: Atividade)
}

@Dao
interface AvaliacaoDiaDao {

    @Query("SELECT * FROM avaliacoes_dia WHERE data = :data LIMIT 1")
    suspend fun buscarPorData(data: String): AvaliacaoDia?

    @Query("SELECT * FROM avaliacoes_dia ORDER BY data DESC")
    fun observarHistorico(): Flow<List<AvaliacaoDia>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun salvar(avaliacao: AvaliacaoDia)

    @Delete
    suspend fun deletar(avaliacao: AvaliacaoDia)
}
