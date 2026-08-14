package com.gastozen.util

import com.gastozen.data.model.TipoLancamento
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.abs

/**
 * Parser de extratos bancários em CSV (Bradesco, BB e outros bancos brasileiros).
 *
 * Suporta:
 *  - Linhas de cabeçalho/metadados antes da tabela (ignora automaticamente)
 *  - Separadores ; ou , detectados a partir da linha de cabeçalho
 *  - Colunas Crédito/Débito separadas ou coluna Valor + Tipo
 *  - Valores no formato brasileiro (1.234,56) e americano (1234.56)
 *  - BOM UTF-8 e encoding ISO-8859-1/Windows-1252
 */
object CSVExtratoParser {

    fun parse(content: String): List<TransacaoOFX> {
        // Remove BOM e normaliza quebras de linha
        val cleaned = content.trimStart('\uFEFF', '\u00EF', '\u00BB', '\u00BF')
        val lines = cleaned.lines()
            .map { it.trimEnd('\r') }
            .filter { it.isNotBlank() }

        if (lines.isEmpty()) return emptyList()

        // Encontra a linha de cabeçalho — contém pelo menos 2 colunas com palavras-chave
        val headerIdx = lines.indexOfFirst { line ->
            val norm = normalizeHeader(line)
            (norm.contains("data") || norm.contains("date")) &&
                    (norm.contains("historico") || norm.contains("valor") ||
                            norm.contains("lancamento") || norm.contains("credito") ||
                            norm.contains("debito") || norm.contains("descri"))
        }
        if (headerIdx < 0) return emptyList()

        // Detecta separador a partir da linha de cabeçalho (não da primeira linha)
        val sep = detectSeparator(lines[headerIdx])
        val headers = splitLine(lines[headerIdx], sep).map { normalizeHeader(it) }

        // Mapeia colunas por nome
        val dateCol   = headers.indexOfFirst { it.contains("data") || it.contains("date") }
        val descCol   = findDescCol(headers)
        val creditCol = headers.indexOfFirst {
            it.contains("credit") || it.contains("credito") || it == "entrada"
        }
        val debitCol  = headers.indexOfFirst {
            it.contains("debit") || it.contains("debito") || it == "saida"
        }
        val valorCol  = headers.indexOfFirst {
            it == "valor" || it.contains("amount") || it.contains("vlr")
        }
        val tipoCol   = headers.indexOfFirst {
            it == "tipo" || it == "type" || it == "d/c" ||
                    it == "natureza" || it.contains("tipo lanc")
        }

        if (dateCol < 0) return emptyList()

        val result  = mutableListOf<TransacaoOFX>()
        var counter = 0

        for (line in lines.drop(headerIdx + 1)) {
            val cols = splitLine(line, sep).map { it.trim('"', ' ') }
            if (cols.size <= dateCol) continue

            val dateStr = cols.getOrNull(dateCol)?.trim() ?: continue
            val data = parseDate(dateStr) ?: continue
            val desc = cols.getOrNull(descCol)?.trim() ?: ""

            // Ignora linhas de totais/saldo
            val descNorm = normalizeHeader(desc)
            if (descNorm.let { it.contains("saldo") || it.contains("total") } && descNorm.length < 20) continue

            if (creditCol >= 0 || debitCol >= 0) {
                // ── Modelo: Crédito e Débito em colunas separadas ────────────
                val creditVal = cols.getOrNull(creditCol)?.let { parseValor(it) }?.takeIf { it > 0 }
                val debitVal  = cols.getOrNull(debitCol)?.let  { parseValor(it) }?.takeIf { it > 0 }

                creditVal?.let { result.add(transacao(counter++, TipoLancamento.RECEITA, data, it, desc)) }
                debitVal?.let  { result.add(transacao(counter++, TipoLancamento.DEBITO,  data, it, desc)) }

            } else if (valorCol >= 0) {
                // ── Modelo: coluna Valor + coluna Tipo ───────────────────────
                val valorStr = cols.getOrNull(valorCol)?.trim() ?: continue
                val valor    = parseValor(valorStr) ?: continue
                val tipoStr  = cols.getOrNull(tipoCol)?.trim()?.uppercase()

                val tipo = when {
                    tipoStr == null                                            -> if (valor > 0) TipoLancamento.RECEITA else TipoLancamento.DEBITO
                    tipoStr.startsWith("C") || tipoStr.contains("CRED")       -> TipoLancamento.RECEITA
                    tipoStr.startsWith("D") || tipoStr.contains("DEB")        -> TipoLancamento.DEBITO
                    valor > 0                                                  -> TipoLancamento.RECEITA
                    else                                                       -> TipoLancamento.DEBITO
                }
                result.add(transacao(counter++, tipo, data, abs(valor), desc))
            }
        }

        return result
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private fun transacao(id: Int, tipo: TipoLancamento, data: Long, valor: Double, memo: String) =
        TransacaoOFX(fitId = "csv_$id", tipo = tipo, data = data, valor = valor, memo = memo)

    /** Detecta separador mais frequente na linha (ignora separadores dentro de aspas) */
    private fun detectSeparator(line: String): Char {
        var semis = 0; var commas = 0; var inQ = false
        for (c in line) {
            when { c == '"' -> inQ = !inQ; c == ';' && !inQ -> semis++; c == ',' && !inQ -> commas++ }
        }
        return if (semis >= commas) ';' else ','
    }

    private fun splitLine(line: String, sep: Char): List<String> {
        val result  = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        for (c in line) {
            when {
                c == '"'              -> inQuotes = !inQuotes
                c == sep && !inQuotes -> { result.add(current.toString()); current.clear() }
                else                  -> current.append(c)
            }
        }
        result.add(current.toString())
        return result
    }

    private fun normalizeHeader(s: String): String =
        s.trim('"', ' ', '\t')
            .lowercase(Locale("pt", "BR"))
            .replace(Regex("[áàâãä]"), "a")
            .replace(Regex("[éèêë]"),  "e")
            .replace(Regex("[íìîï]"),  "i")
            .replace(Regex("[óòôõö]"), "o")
            .replace(Regex("[úùûü]"),  "u")
            .replace(Regex("[ç]"),     "c")
            .replace(Regex("\\s+"),    " ")
            .trim()

    private fun findDescCol(headers: List<String>): Int {
        val candidates = listOf(
            "historico", "descri", "lancamento", "memo",
            "detalhe", "estabelecimento", "complemento", "informacao"
        )
        for (c in candidates) {
            val idx = headers.indexOfFirst { it.contains(c) }
            if (idx >= 0) return idx
        }
        // Fallback: segunda coluna se não encontrar pelo nome
        return if (headers.size > 1) 1 else -1
    }

    private fun parseDate(str: String): Long? {
        val clean = str.trim().replace(Regex("\\s+"), " ").take(10)
        val formats = listOf("dd/MM/yyyy", "yyyy-MM-dd", "dd-MM-yyyy", "MM/dd/yyyy", "dd/MM/yy")
        for (fmt in formats) {
            if (clean.length < fmt.replace(Regex("[^Mdy/\\-]"), "").length) continue
            try {
                return SimpleDateFormat(fmt, Locale("pt", "BR")).parse(clean)?.time
            } catch (_: Exception) {}
        }
        return null
    }

    private fun parseValor(str: String): Double? {
        val s = str.trim().trimStart('+')
        if (s.isBlank() || s == "-") return null
        // Formato BR: 1.234,56 → remove pontos, troca vírgula por ponto
        val normalized = if (s.contains(',')) {
            s.replace(".", "").replace(",", ".")
        } else s
        return normalized.replace(Regex("[^0-9.\\-]"), "").toDoubleOrNull()
            ?.takeIf { it != 0.0 }
    }
}
