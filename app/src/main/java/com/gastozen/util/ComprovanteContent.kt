package com.gastozen.util

import android.net.Uri

sealed class ComprovanteContent {
    data class Imagem(val uri: Uri) : ComprovanteContent()
    data class Pdf(val uri: Uri)    : ComprovanteContent()
}
