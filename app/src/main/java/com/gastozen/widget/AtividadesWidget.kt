package com.gastozen.widget

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.Intent
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.*
import androidx.glance.text.*
import androidx.glance.unit.ColorProvider
import com.gastozen.MainActivity
import com.gastozen.data.db.AppDatabase
import com.gastozen.data.model.Atividade
import com.gastozen.data.model.QuadranteAtividade
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class AtividadesWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val db   = AppDatabase.getInstance(context)
        val dao  = db.atividadeDao()
        val hoje = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)

        val projetos    = dao.observarPorQuadrante(QuadranteAtividade.PROJETOS).first()
        val paraHoje    = dao.observarParaHoje(hoje).first()
        val fantasmas   = dao.observarPorQuadrante(QuadranteAtividade.FANTASMAS).first()
        val importantes = dao.observarPorQuadrante(QuadranteAtividade.IMPORTANTES).first()

        provideContent {
            GlanceTheme {
                WidgetContent(
                    projetos    = projetos,
                    paraHoje    = paraHoje,
                    fantasmas   = fantasmas,
                    importantes = importantes
                )
            }
        }
    }
}

@androidx.glance.GlanceComposable
@androidx.compose.runtime.Composable
private fun WidgetContent(
    projetos: List<Atividade>,
    paraHoje: List<Atividade>,
    fantasmas: List<Atividade>,
    importantes: List<Atividade>
) {
    val abrirApp = actionStartActivity(Intent(LocalContext.current, MainActivity::class.java))

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(Color.White)
            .clickable(abrirApp)
            .padding(8.dp)
    ) {
        // Cabecalho
        Text(
            text = "Atividades",
            style = TextStyle(
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = ColorProvider(Color(0xFF37474F))
            ),
            modifier = GlanceModifier.padding(bottom = 6.dp)
        )

        // Linha 1: Projetos | Para Hoje
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .defaultWeight()
        ) {
            QuadranteBox(
                titulo  = "Projetos",
                itens   = projetos,
                corFundo = Color(0xFFE3F2FD),
                modifier = GlanceModifier.defaultWeight().fillMaxHeight().padding(end = 3.dp)
            )
            QuadranteBox(
                titulo  = "Para Hoje",
                itens   = paraHoje,
                corFundo = Color(0xFFE8F5E9),
                modifier = GlanceModifier.defaultWeight().fillMaxHeight().padding(start = 3.dp)
            )
        }

        Spacer(GlanceModifier.height(5.dp))

        // Linha 2: Fantasmas | Importantes
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .defaultWeight()
        ) {
            QuadranteBox(
                titulo  = "Fantasmas",
                itens   = fantasmas,
                corFundo = Color(0xFFFCE4EC),
                modifier = GlanceModifier.defaultWeight().fillMaxHeight().padding(end = 3.dp)
            )
            QuadranteBox(
                titulo  = "Importantes",
                itens   = importantes,
                corFundo = Color(0xFFFFF8E1),
                modifier = GlanceModifier.defaultWeight().fillMaxHeight().padding(start = 3.dp)
            )
        }
    }
}

@androidx.glance.GlanceComposable
@androidx.compose.runtime.Composable
private fun QuadranteBox(
    titulo: String,
    itens: List<Atividade>,
    corFundo: Color,
    modifier: GlanceModifier = GlanceModifier
) {
    Column(
        modifier = modifier
            .background(corFundo)
            .padding(5.dp)
    ) {
        // Titulo + contagem
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = titulo,
                style = TextStyle(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = ColorProvider(Color(0xFF37474F))
                ),
                modifier = GlanceModifier.defaultWeight()
            )
            if (itens.isNotEmpty()) {
                Text(
                    text = "${itens.size}",
                    style = TextStyle(
                        fontSize = 9.sp,
                        color = ColorProvider(Color(0xFF607D8B))
                    )
                )
            }
        }

        // Itens ou estado vazio
        if (itens.isEmpty()) {
            Text(
                text = "vazio",
                style = TextStyle(
                    fontSize = 9.sp,
                    fontStyle = FontStyle.Italic,
                    color = ColorProvider(Color(0xFF90A4AE))
                ),
                modifier = GlanceModifier.padding(top = 2.dp)
            )
        } else {
            itens.take(3).forEach { atividade ->
                Text(
                    text = "· ${atividade.texto}",
                    style = TextStyle(
                        fontSize = 9.sp,
                        color = ColorProvider(Color(0xFF263238))
                    ),
                    maxLines = 1,
                    modifier = GlanceModifier.padding(top = 2.dp)
                )
            }
            if (itens.size > 3) {
                Text(
                    text = "+${itens.size - 3} mais",
                    style = TextStyle(
                        fontSize = 8.sp,
                        color = ColorProvider(Color(0xFF607D8B))
                    ),
                    modifier = GlanceModifier.padding(top = 1.dp)
                )
            }
        }
    }
}
