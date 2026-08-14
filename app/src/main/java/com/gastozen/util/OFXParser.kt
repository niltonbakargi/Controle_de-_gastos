package com.gastozen.util

import com.gastozen.data.model.TipoLancamento
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.abs

data class TransacaoOFX(
    val fitId: String,
    val tipo: TipoLancamento,
    val data: Long,
    val valor: Double,   // sempre positivo
    val memo: String
)

/**
 * Parser para extratos OFX (formato SGML 1.x usado pelo Bradesco/BB e XML 2.x).
 * Extrai a lista de transações do bloco <BANKTRANLIST>.
 */
object OFXParser {

    fun parse(content: String): List<TransacaoOFX> = try {
        if (isXml(content)) parseXml(content) else parseSgml(content)
    } catch (_: Exception) {
        emptyList()
    }

    // ── Detecta formato ──────────────────────────────────────────────────────

    private fun isXml(content: String): Boolean {
        val trimmed = content.trimStart()
        return trimmed.startsWith("<?xml") ||
                (trimmed.contains("<OFX>") && trimmed.contains("</OFX>"))
    }

    // ── SGML (OFX 1.x — Bradesco, BB, Itaú, etc.) ──────────────────────────

    private fun parseSgml(content: String): List<TransacaoOFX> {
        val result = mutableListOf<TransacaoOFX>()
        val blocks = content.split("<STMTTRN>", ignoreCase = true).drop(1)
        for (block in blocks) {
            val end = block.indexOf("</STMTTRN>", ignoreCase = true)
                .let { if (it < 0) block.length else it }
            parseTransacao(block.substring(0, end))?.let { result.add(it) }
        }
        return result
    }

    // ── XML (OFX 2.x) ───────────────────────────────────────────────────────

    private fun parseXml(content: String): List<TransacaoOFX> {
        val result = mutableListOf<TransacaoOFX>()
        Regex("<STMTTRN>(.*?)</STMTTRN>", RegexOption.DOT_MATCHES_ALL)
            .findAll(content)
            .forEach { match ->
                parseTransacao(match.groupValues[1])?.let { result.add(it) }
            }
        return result
    }

    // ── Parsing de uma transação ─────────────────────────────────────────────

    private fun parseTransacao(block: String): TransacaoOFX? {
        val trnType  = extractTag(block, "TRNTYPE") ?: return null
        val dtPosted = extractTag(block, "DTPOSTED") ?: return null
        val trnAmt   = extractTag(block, "TRNAMT")   ?: return null
        val memo     = extractTag(block, "MEMO")      ?: extractTag(block, "NAME") ?: ""
        val fitId    = extractTag(block, "FITID")     ?: System.nanoTime().toString()

        val valor = trnAmt.replace(",", ".").toDoubleOrNull() ?: return null
        val tipo = when {
            trnType.uppercase() == "CREDIT" -> TipoLancamento.RECEITA
            valor > 0                        -> TipoLancamento.RECEITA
            else                             -> TipoLancamento.DEBITO
        }

        return TransacaoOFX(
            fitId = fitId,
            tipo  = tipo,
            data  = parseDate(dtPosted),
            valor = abs(valor),
            memo  = memo.trim()
        )
    }

    // ── Extrai valor de uma tag (suporta SGML e XML) ─────────────────────────

    private fun extractTag(content: String, tag: String): String? {
        // XML: <TAG>value</TAG>
        Regex("<$tag>([^<]+)</$tag>", RegexOption.IGNORE_CASE)
            .find(content)?.let { return it.groupValues[1].trim() }
        // SGML: <TAG>value\n (sem fechamento)
        Regex("<$tag>([^\n<]+)", RegexOption.IGNORE_CASE)
            .find(content)?.let { return it.groupValues[1].trim() }
        return null
    }

    // ── Data OFX → timestamp ─────────────────────────────────────────────────
    // Formato: 20240814120000[-3:BRT] ou 20240814120000 ou 20240814

    private fun parseDate(raw: String): Long {
        val clean = raw.replace(Regex("\\[.*?]"), "").trim()
        val formats = listOf("yyyyMMddHHmmss", "yyyyMMddHHmm", "yyyyMMdd")
        for (fmt in formats) {
            if (clean.length < fmt.length) continue
            try {
                return SimpleDateFormat(fmt, Locale.US)
                    .parse(clean.take(fmt.length))?.time ?: continue
            } catch (_: Exception) {}
        }
        return System.currentTimeMillis()
    }
}
