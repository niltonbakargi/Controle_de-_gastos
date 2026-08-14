package com.gastozen.util

import com.gastozen.data.model.TipoLancamento
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Parser de faturas de cartão de crédito.
 * O texto de entrada vem do OcrHelper (todas as páginas do PDF).
 *
 * Suporta:
 *  - Mercado Pago: linhas "DD/MM Descrição R$ X,XX"
 *  - Vuon:         linhas "DD/MM/YYYY Descrição [Titular] R$ X,XX+" ou "-"
 */
object FaturaPdfParser {

    /** Heurística rápida: o texto parece ser uma fatura de cartão? */
    fun isFatura(text: String): Boolean {
        val t = text.lowercase()
        return (t.contains("fatura") || t.contains("vencimento")) &&
                t.contains("r$") &&
                (t.contains("moviment") || t.contains("descri") || t.contains("valor"))
    }

    fun parse(text: String): List<TransacaoOFX> {
        val t = text.lowercase()
        return when {
            t.contains("mercado pago") || t.contains("movimentações na fatura") ||
                    t.contains("movimentacoes na fatura") || t.contains("movimenta") -> parseMercadoPago(text)
            t.contains("vuoncard") || t.contains("vuon") -> parseVuon(text)
            else -> parseGenerico(text)
        }
    }

    // ── Mercado Pago ─────────────────────────────────────────────────────────
    // Linha: "DD/MM Descrição R$ X.XXX,XX"   (sem ano, sem sinal)

    // Valor: pode ter ponto de milhar e vírgula decimal, ou só vírgula
    private val MP_LINE = Regex(
        """^(\d{2}/\d{2})\s+(.+?)\s+R\$\s*([\d.]+,\d{2})\s*$"""
    )

    private fun parseMercadoPago(text: String): List<TransacaoOFX> {
        val year = extrairAno(text) ?: Calendar.getInstance().get(Calendar.YEAR)
        val result = mutableListOf<TransacaoOFX>()
        var counter = 0

        for (rawLine in text.lines()) {
            val line = rawLine.trim()
            val m = MP_LINE.find(line) ?: continue
            val dateStr = m.groupValues[1]
            val desc    = m.groupValues[2].trim()
            val valorStr = m.groupValues[3]

            // Pula pagamentos, créditos e linhas de total/parcela
            val descLow = desc.lowercase()
            if (descLow.startsWith("pagamento") || descLow == "total" ||
                descLow.startsWith("total r") || descLow.startsWith("brl")) continue

            val data  = parseDate("$dateStr/$year", "dd/MM/yyyy") ?: continue
            val valor = parseValor(valorStr) ?: continue

            result.add(transacao("mp_${counter++}", TipoLancamento.DEBITO, data, valor, desc))
        }
        return result
    }

    // ── Vuon ─────────────────────────────────────────────────────────────────
    // Linha: "DD/MM/YYYY Descrição [Titular] R$ X.XXX,XX+" ou "-"

    private val VUON_LINE = Regex(
        """^(\d{2}/\d{2}/\d{4})\s+(.+?)\s+R\$\s*([\d.]+,\d{2})\s*([+\-])?\s*$"""
    )
    private val VUON_SKIP = listOf(
        "saldo fatura anterior", "pagamento em banco", "fatura anterior",
        "lancamento futuros", "lançamento futuros"
    )

    private fun parseVuon(text: String): List<TransacaoOFX> {
        val result = mutableListOf<TransacaoOFX>()
        var counter = 0

        for (rawLine in text.lines()) {
            val line = rawLine.trim()
            val m = VUON_LINE.find(line) ?: continue
            val dateStr  = m.groupValues[1]
            val rawDesc  = m.groupValues[2].trim()
            val valorStr = m.groupValues[3]
            val sinal    = m.groupValues[4]

            // "-" = pagamento ou crédito → pula
            if (sinal == "-") continue

            val descLow = rawDesc.lowercase()
            if (VUON_SKIP.any { descLow.contains(it) }) continue

            val data  = parseDate(dateStr, "dd/MM/yyyy") ?: continue
            val valor = parseValor(valorStr) ?: continue

            result.add(transacao("vuon_${counter++}", TipoLancamento.DEBITO, data, valor, rawDesc))
        }
        return result
    }

    // ── Genérico (tenta ambos os formatos) ───────────────────────────────────

    private fun parseGenerico(text: String): List<TransacaoOFX> {
        val vuon = parseVuon(text)
        if (vuon.isNotEmpty()) return vuon
        return parseMercadoPago(text)
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private fun transacao(id: String, tipo: TipoLancamento, data: Long, valor: Double, memo: String) =
        TransacaoOFX(fitId = "fatura_$id", tipo = tipo, data = data, valor = valor, memo = memo)

    /** Extrai o primeiro ano com 4 dígitos encontrado no texto. */
    private fun extrairAno(text: String): Int? =
        Regex("""\d{2}/\d{2}/(\d{4})""").find(text)?.groupValues?.get(1)?.toIntOrNull()

    private fun parseDate(str: String, fmt: String): Long? = try {
        SimpleDateFormat(fmt, Locale("pt", "BR")).parse(str)?.time
    } catch (_: Exception) { null }

    private fun parseValor(str: String): Double? {
        // Formato BR: 1.234,56 → remove pontos, troca vírgula por ponto
        val normalized = str.trim().replace(".", "").replace(",", ".")
        return normalized.toDoubleOrNull()?.takeIf { it > 0 }
    }
}
