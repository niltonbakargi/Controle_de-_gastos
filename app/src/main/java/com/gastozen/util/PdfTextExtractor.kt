package com.gastozen.util

import android.content.Context
import android.net.Uri

/**
 * Extrai texto de PDFs via OCR (ML Kit) em todas as páginas.
 * Funciona tanto para PDFs digitais quanto escaneados.
 */
object PdfTextExtractor {

    suspend fun extract(context: Context, uri: Uri): String =
        OcrHelper.fromPdfAllPages(context, uri)
}
