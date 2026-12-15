package com.gastozen.data.db

import androidx.room.TypeConverter
import com.gastozen.data.model.FrequenciaCusto
import com.gastozen.data.model.NaturezaLancamento
import com.gastozen.data.model.QuadranteAtividade
import com.gastozen.data.model.StatusCategorizacao
import com.gastozen.data.model.TipoConta
import com.gastozen.data.model.TipoLancamento
import com.gastozen.data.model.TipoPagamento

class Converters {
    @TypeConverter fun fromTipoConta(value: TipoConta): String = value.name
    @TypeConverter fun toTipoConta(value: String): TipoConta = TipoConta.valueOf(value)

    @TypeConverter fun fromTipoLancamento(value: TipoLancamento): String = value.name
    @TypeConverter fun toTipoLancamento(value: String): TipoLancamento = TipoLancamento.valueOf(value)

    @TypeConverter fun fromTipoPagamento(value: TipoPagamento): String = value.name
    @TypeConverter fun toTipoPagamento(value: String): TipoPagamento = TipoPagamento.valueOf(value)

    @TypeConverter fun fromNaturezaLancamento(value: NaturezaLancamento): String = value.name
    @TypeConverter fun toNaturezaLancamento(value: String): NaturezaLancamento = NaturezaLancamento.valueOf(value)

    @TypeConverter fun fromStatusCategorizacao(value: StatusCategorizacao): String = value.name
    @TypeConverter fun toStatusCategorizacao(value: String): StatusCategorizacao = StatusCategorizacao.valueOf(value)

    @TypeConverter fun fromQuadranteAtividade(value: QuadranteAtividade): String = value.name
    @TypeConverter fun toQuadranteAtividade(value: String): QuadranteAtividade = QuadranteAtividade.valueOf(value)

    @TypeConverter fun fromFrequenciaCusto(value: FrequenciaCusto): String = value.name
    @TypeConverter fun toFrequenciaCusto(value: String): FrequenciaCusto = FrequenciaCusto.valueOf(value)
}
