package com.gastozen.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class QuadranteAtividade {
    PROJETOS, PARA_HOJE, FANTASMAS, IMPORTANTES, AGENDADA
}

@Entity(tableName = "atividades")
data class Atividade(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val quadrante: QuadranteAtividade,
    val texto: String,
    val dataAgendada: String? = null, // "yyyy-MM-dd" — null = sem agendamento
    val criadoEm: Long = System.currentTimeMillis(),
    val concluida: Boolean = false,
    val parentId: Long? = null       // null = item raiz; não-null = sub-atividade
)

@Entity(tableName = "avaliacoes_dia", indices = [Index(value = ["data"], unique = true)])
data class AvaliacaoDia(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val data: String,           // "yyyy-MM-dd"
    val nota: Int,              // 0–10
    val justificativa: String? = null,
    val criadoEm: Long = System.currentTimeMillis()
)
