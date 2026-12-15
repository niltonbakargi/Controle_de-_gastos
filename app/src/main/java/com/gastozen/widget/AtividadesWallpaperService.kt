package com.gastozen.widget

import android.graphics.*
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import com.gastozen.data.db.AppDatabase
import com.gastozen.data.model.Atividade
import com.gastozen.data.model.QuadranteAtividade
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.combine
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

// ── Paleta dark ───────────────────────────────────────────────────────────────
private const val BG_TOP      = "#0F172A"   // Slate 900
private const val BG_BOTTOM   = "#1E293B"   // Slate 800
private const val CARD_BG     = "#1E293B"
private const val CARD_BORDER = "#2D3F55"
private const val TEXT_HEADER = "#F1F5F9"   // Slate 100
private const val TEXT_DATE   = "#64748B"   // Slate 500
private const val TEXT_ITEM   = "#94A3B8"   // Slate 400
private const val TEXT_EMPTY  = "#475569"   // Slate 600
private const val TEXT_MORE   = "#64748B"
private const val DIVIDER     = "#2D3F55"

// Cores de acento por quadrante
private const val ACCENT_PROJETOS    = "#60A5FA"  // Blue 400
private const val ACCENT_PARA_HOJE   = "#34D399"  // Emerald 400
private const val ACCENT_FANTASMAS   = "#F87171"  // Red 400
private const val ACCENT_IMPORTANTES = "#FBBF24"  // Amber 400

class AtividadesWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = AtividadesEngine()

    inner class AtividadesEngine : Engine() {

        private val scope   = CoroutineScope(Dispatchers.Main + SupervisorJob())
        private val density get() = resources.displayMetrics.density

        private var projetos: List<Atividade>    = emptyList()
        private var paraHoje: List<Atividade>    = emptyList()
        private var fantasmas: List<Atividade>   = emptyList()
        private var importantes: List<Atividade> = emptyList()

        override fun onSurfaceCreated(holder: SurfaceHolder) {
            super.onSurfaceCreated(holder)
            startObserving()
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            draw()
        }

        override fun onVisibilityChanged(visible: Boolean) {
            super.onVisibilityChanged(visible)
            if (visible) draw()
        }

        override fun onDestroy() {
            scope.cancel()
            super.onDestroy()
        }

        // ── Dados ─────────────────────────────────────────────────────────────

        private fun startObserving() {
            val db   = AppDatabase.getInstance(applicationContext)
            val dao  = db.atividadeDao()
            val hoje = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)

            scope.launch {
                combine(
                    dao.observarPorQuadrante(QuadranteAtividade.PROJETOS),
                    dao.observarParaHoje(hoje),
                    dao.observarPorQuadrante(QuadranteAtividade.FANTASMAS),
                    dao.observarPorQuadrante(QuadranteAtividade.IMPORTANTES)
                ) { p, h, f, i ->
                    projetos    = p
                    paraHoje    = h
                    fantasmas   = f
                    importantes = i
                }.collect { draw() }
            }
        }

        // ── Renderização ───────────────────────────────────────────────────────

        private fun draw() {
            val canvas = surfaceHolder.lockCanvas() ?: return
            try { drawContent(canvas) }
            finally { surfaceHolder.unlockCanvasAndPost(canvas) }
        }

        private fun drawContent(canvas: Canvas) {
            val w = canvas.width.toFloat()
            val h = canvas.height.toFloat()

            // Fundo gradiente vertical
            val gradPaint = Paint().apply {
                shader = LinearGradient(
                    0f, 0f, 0f, h,
                    intArrayOf(Color.parseColor(BG_TOP), Color.parseColor(BG_BOTTOM)),
                    null, Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, w, h, gradPaint)

            val pad    = dp(18f)
            val gap    = dp(10f)
            val topOff = dp(233f)   // ~3,7 cm de margem superior

            // ── Cabecalho ────────────────────────────────────────────────────
            canvas.drawText(
                "Atividades",
                pad,
                topOff + dp(20f),
                paint(16f, TEXT_HEADER, bold = true)
            )

            val hoje = LocalDate.now()
            val diaSemana = hoje.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale("pt", "BR"))
                .replaceFirstChar { it.uppercase() }
            val dia = hoje.dayOfMonth
            val mes = hoje.month.getDisplayName(TextStyle.SHORT, Locale("pt", "BR"))
                .replaceFirstChar { it.uppercase() }
            val dataStr = "$diaSemana, $dia $mes"
            val dataPaint = paint(9.5f, TEXT_DATE)
            canvas.drawText(dataStr, w - pad - dataPaint.measureText(dataStr), topOff + dp(20f), dataPaint)

            // Linha separadora do cabecalho
            val sepY = topOff + dp(28f)
            val sepPaint = Paint().apply {
                color = Color.parseColor(CARD_BORDER)
                strokeWidth = dp(0.5f)
            }
            canvas.drawLine(pad, sepY, w - pad, sepY, sepPaint)

            // ── Grid 2x2 ─────────────────────────────────────────────────────
            val gridTop    = sepY + dp(12f)
            val colWidth   = (w - pad * 2 - gap) / 2f
            val gridHeight = h * 0.42f
            val rowHeight  = (gridHeight - gap) / 2f

            val quadrantes = listOf(
                Triple("Projetos",    projetos,    ACCENT_PROJETOS),
                Triple("Para Hoje",   paraHoje,    ACCENT_PARA_HOJE),
                Triple("Fantasmas",   fantasmas,   ACCENT_FANTASMAS),
                Triple("Importantes", importantes, ACCENT_IMPORTANTES)
            )

            quadrantes.forEachIndexed { index, (titulo, itens, accent) ->
                val col  = index % 2
                val row  = index / 2
                val left = pad + col * (colWidth + gap)
                val top  = gridTop + row * (rowHeight + gap)
                drawCard(canvas, left, top, left + colWidth, top + rowHeight, titulo, itens, accent)
            }
        }

        private fun drawCard(
            canvas: Canvas,
            left: Float, top: Float, right: Float, bottom: Float,
            titulo: String,
            itens: List<Atividade>,
            accentHex: String
        ) {
            val radius = dp(14f)
            val accent = Color.parseColor(accentHex)

            // Fundo do card
            canvas.drawRoundRect(
                left, top, right, bottom, radius, radius,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor(CARD_BG) }
            )

            // Borda sutil
            canvas.drawRoundRect(
                left, top, right, bottom, radius, radius,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor(CARD_BORDER)
                    style = Paint.Style.STROKE
                    strokeWidth = dp(0.8f)
                }
            )

            // Barra de acento no topo do card
            val barPath = Path().apply {
                val barH = dp(3f)
                addRoundRect(
                    RectF(left, top, right, top + barH),
                    floatArrayOf(radius, radius, radius, radius, 0f, 0f, 0f, 0f),
                    Path.Direction.CW
                )
            }
            canvas.drawPath(barPath, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent })

            // ── Conteudo interno ─────────────────────────────────────────────
            val ip = dp(10f)
            var y  = top + dp(3f) + ip + dp(13f)   // começa abaixo da barra de acento

            // Titulo
            val tituloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color    = accent
                textSize = dp(11f)
                typeface = Typeface.DEFAULT_BOLD
            }
            canvas.drawText(titulo, left + ip, y, tituloPaint)

            // Contagem (canto direito)
            if (itens.isNotEmpty()) {
                val countPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color    = accent
                    textSize = dp(10f)
                    alpha    = 180
                }
                val s = "${itens.size}"
                canvas.drawText(s, right - ip - countPaint.measureText(s), y, countPaint)
            }

            // Divisor
            y += dp(6f)
            canvas.drawLine(
                left + ip, y, right - ip, y,
                Paint().apply { color = Color.parseColor(DIVIDER); strokeWidth = dp(0.5f) }
            )
            y += dp(9f)

            // Itens
            if (itens.isEmpty()) {
                canvas.drawText(
                    "vazio",
                    left + ip, y,
                    paint(9f, TEXT_EMPTY, italic = true)
                )
            } else {
                val maxW      = right - left - ip * 2 - dp(6f)
                val itemPaint = paint(10f, TEXT_ITEM)
                itens.take(5).forEach { atividade ->
                    if (y + dp(8f) > bottom - ip) return@forEach
                    canvas.drawText(truncar("· ${atividade.texto}", itemPaint, maxW), left + ip, y, itemPaint)
                    y += dp(15f)
                }
                if (itens.size > 5 && y + dp(8f) < bottom - ip) {
                    canvas.drawText("+${itens.size - 5} mais", left + ip, y, paint(8.5f, TEXT_MORE))
                }
            }
        }

        // ── Helpers ────────────────────────────────────────────────────────────

        private fun dp(v: Float) = v * density

        private fun paint(
            sp: Float,
            hex: String,
            bold: Boolean = false,
            italic: Boolean = false
        ) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color    = Color.parseColor(hex)
            textSize = dp(sp)
            typeface = when {
                bold   -> Typeface.DEFAULT_BOLD
                italic -> Typeface.defaultFromStyle(Typeface.ITALIC)
                else   -> Typeface.DEFAULT
            }
        }

        private fun truncar(text: String, p: Paint, maxW: Float): String {
            if (p.measureText(text) <= maxW) return text
            var end = text.length
            while (end > 1 && p.measureText(text.substring(0, end) + "…") > maxW) end--
            return text.substring(0, end) + "…"
        }
    }
}
