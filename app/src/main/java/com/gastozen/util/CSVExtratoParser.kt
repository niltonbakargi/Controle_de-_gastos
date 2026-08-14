package com.gastozen.util

import com.gastozen.data.model.TipoLancamento
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.abs

/**
 * Parser de extratos bancários em CSV (Bradesco, BB e outros bancos brasileiros).
 *
 * Suporta:
 *  - Separadores ponto-e-vírgula (;) ou vírgula (,)
 *  - Colunas Crédito/Débito separadas ou coluna Valor única com coluna Tipo
 *  - Valores no formato brasileiro (1.234,56) e americano (1234.56)
 *  - Linhas de cabeçalho com aspas ou sem
 */
object CSVExtratoParser {

    fun parse(content: String): List<TransacaoOFX> {
        val lines = content.lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }

        if (lines.isEmpty()) return emptyList()

        val sep = detectSeparator(lines.first())

        // Encontra a linha de cabeçalho (contém "data" ou "histórico" ou "valor")
        val headerIdx = lines.indexOfFirst { line ->
            val lower = normalizeHeader(line)
            lower.contains("data") || lower.contains("historico") || lower.contains("valor")
        }
        if (headerIdx < 0) return emptyList()

        val headers = splitLine(lines[headerIdx], sep).map { normalizeHeader(it) }

        // Mapeia colunas por nome
        val dateCol   = headers.indexOfFirst { it.contains("data") || it.contains("date") }
        val descCol   = findDescCol(headers)
        val creditCol = headers.indexOfFirst { it.contains("credit") || it == "entrada" || it.contains("credito") }
        val debitCol  = headers.indexOfFirst { it.contains("debit") || it == "saida" || it == "saída" || it.contains("debito") }
        val valorCol  = headers.indexOfFirst { it == "valor" || it.contains("amount") || it.contains("vlr") }
        val tipoCol   = headers.indexOfFirst { it == "tipo" || it == "type" || it == "d/c" || it == "natureza" }

        if (dateCol < 0) return emptyList()

        val result = mutableListOf<TransacaoOFX>()
        var counter = 0

        for (line in lines.drop(headerIdx + 1)) {
            val cols = splitLine(line, sep).map { it.trim('"', ' ', '\r') }
            if (cols.size <= dateCol) continue

            val dateStr = cols.getOrNull(dateCol)?.trim() ?: continue
            val data = parseDate(dateStr) ?: continue
            val desc = cols.getOrNull(descCol)?.trim() ?: ""

            // Ignora linhas que parecem totais/saldo
            if (desc.lowercase().let { it.contains("saldo") && it.length < 15 }) continue

            if (creditCol >= 0 || debitCol >= 0) {
                // ── Modelo Crédito | Débito em colunas separadas ─────────────
                val creditVal = cols.getOrNull(creditCol)?.let { parseValor(it) }?.takeIf { it > 0 }
                val debitVal  = cols.getOrNull(debitCol)?.let  { parseValor(it) }?.takeIf { it > 0 }

                creditVal?.let {
                    result.add(transacao(counter++, TipoLancamento.RECEITA, data, it, desc))
                }
                debitVal?.let {
                    result.add(transacao(counter++, TipoLancamento.DEBITO, data, it, desc))
                }
            } else if (valorCol >= 0) {
                // ── Modelo coluna Valor + coluna Tipo ────────────────────────
                val valorStr = cols.getOrNull(valorCol)?.trim() ?: continue
                val valor    = parseValor(valorStr) ?: continue
                val tipoStr  = cols.getOrNull(tipoCol)?.uppercase()?.trim()

                val tipo = when {
                    tipoStr == "C" || tipoStr == "CR" || tipoStr == "CRED"
                            || tipoStr == "CRÉDITO" || tipoStr == "CREDITO" -> TipoLancamento.RECEITA
                    tipoStr == "D" || tipoStr == "DB" || tipoStr == "DEB"
                            || tipoStr == "DÉBITO"  || tipoStr == "DEBITO"  -> TipoLancamento.DEBITO
                    valor > 0 -> TipoLancamento.RECEITA
                    else      -> TipoLancamento.DEBITO
                }
                result.add(transacao(counter++, tipo, data, abs(valor), desc))
            }
        }

        return result
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private fun transacao(id: Int, tipo: TipoLancamento, data: Long, valor: Double, memo: String) =
        TransacaoOFX(fitId = "csv_$id", tipo = tipo, data = data, valor = valor, memo = memo)

    private fun detectSeparator(line: String): Char {
        val semis  = line.count { it == ';' }
        val commas = line.count { it == ',' }
        return if (semis >= commas) ';' else ','
    }

    private fun splitLine(line: String, sep: Char): List<String> {
        val result  = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        for (c in line) {
            when {
                c == '"'         -> inQuotes = !inQuotes
                c == sep && !inQuotes -> { result.add(current.toString()); current.clear() }
                else             -> current.append(c)
            }
        }
        result.add(current.toString())
        return result
    }

    private fun normalizeHeader(s: String): String =
        s.trim('"', ' ')
            .lowercase(Locale("pt", "BR"))
            .replace(Regex("[áàâã]"), "a")
            .replace(Regex("[éê]"),   "e")
            .replace(Regex("[íî]"),   "i")
            .replace(Regex("[óôõ]"),  "o")
            .replace(Regex("[úû]"),   "u")
            .replace(Regex("[ç]"),    "c")
            .replace(Regex("\\s+"),   " ")
            .trim()

    private fun findDescCol(headers: List<String>): Int {
        val candidates = listOf("historico", "descri", "lancamento", "memo", "detalhe", "estabelecimento")
        for (c in candidates) {
            val idx = headers.indexOfFirst { it.contains(c) }
            if (idx >= 0) return idx
        }
        return -1
    }

    private fun parseDate(str: String): Long? {
        val clean = str.trim()
        val formats = listOf("dd/MM/yyyy", "yyyy-MM-dd", "dd-MM-yyyy", "MM/dd/yyyy")
        for (fmt in formats) {
            try {
                return SimpleDateFormat(fmt, Locale("pt", "BR")).parse(clean)?.time
            } catch (_: Exception) {}
        }
        return null
    }

    private fun parseValor(str: String): Double? {
        val s = str.trim()
        if (s.isBlank() || s == "-" || s == "0" || s == "0,00" || s == "0.00") return null
        // Formato brasileiro: 1.234,56  →  remove pontos, troca vírgula por ponto
        return if (s.contains(',')) {
            s.replace(".", "").replace(",", ".").replace(Regex("[^0-9.\\-]"), "").toDoubleOrNull()
        } else {
            s.replace(Regex("[^0-9.\\-]"), "").toDoubleOrNull()
        }
    }
}
