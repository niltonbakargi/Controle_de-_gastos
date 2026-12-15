package com.gastozen

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import com.gastozen.widget.AtividadesWallpaperService
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.gastozen.ui.theme.GastoZenTheme
import com.gastozen.util.ComprovanteContent
import com.gastozen.util.NotificationHelper
import com.gastozen.util.PixRecibo
import com.gastozen.util.PixReceiptParser
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    // Estado observável pelo Compose — garante recomposição via onNewIntent também
    private var pendingOfxUri           by mutableStateOf<android.net.Uri?>(null)
    private var pendingPixRecibo        by mutableStateOf<PixRecibo?>(null)
    private var pendingComprovanteContent by mutableStateOf<ComprovanteContent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        NotificationHelper.createChannels(this)
        handleIncomingIntent(intent)

        setContent {
            GastoZenTheme {
                GastoZenApp(
                    pendingOfxUri = pendingOfxUri,
                    onOfxHandled = { pendingOfxUri = null },
                    pendingPixRecibo = pendingPixRecibo,
                    onPixHandled = { pendingPixRecibo = null },
                    pendingComprovanteContent = pendingComprovanteContent,
                    onComprovanteHandled = { pendingComprovanteContent = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val action = intent?.action ?: return

        when {
            // Imagem → comprovante PIX
            action == Intent.ACTION_SEND && intent.type?.startsWith("image/") == true -> {
                @Suppress("DEPRECATION")
                val uri = intent.getParcelableExtra<android.net.Uri>(Intent.EXTRA_STREAM) ?: return
                pendingComprovanteContent = ComprovanteContent.Imagem(uri)
            }
            // PDF → fatura de cartão (importar lançamentos)
            action == Intent.ACTION_SEND && intent.type == "application/pdf" -> {
                @Suppress("DEPRECATION")
                val uri = intent.getParcelableExtra<android.net.Uri>(Intent.EXTRA_STREAM) ?: return
                pendingOfxUri = uri
            }
            // Arquivo com EXTRA_STREAM → verifica extensão .csv ou .ofx
            action == Intent.ACTION_SEND && intent.hasExtra(Intent.EXTRA_STREAM) -> {
                @Suppress("DEPRECATION")
                val uri = intent.getParcelableExtra<android.net.Uri>(Intent.EXTRA_STREAM) ?: return
                if (isArquivoExtrato(uri)) pendingOfxUri = uri
                // extensão desconhecida → ignora silenciosamente
            }
            // Texto puro (sem stream) → tenta PIX
            action == Intent.ACTION_SEND && intent.type == "text/plain" -> {
                val texto = intent.getStringExtra(Intent.EXTRA_TEXT) ?: return
                pendingPixRecibo = PixReceiptParser.parse(texto) ?: return
            }
            // Abrir arquivo diretamente (VIEW) → verifica extensão
            action == Intent.ACTION_VIEW -> {
                val uri = intent.data ?: return
                if (isArquivoExtrato(uri)) pendingOfxUri = uri
            }
            // Atalho de longa pressão → definir como papel de fundo
            action == "com.gastozen.ACTION_SET_WALLPAPER" -> {
                startActivity(
                    Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
                        putExtra(
                            WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                            ComponentName(this@MainActivity, AtividadesWallpaperService::class.java)
                        )
                    }
                )
            }
        }
    }

    private fun isArquivoExtrato(uri: android.net.Uri): Boolean {
        val nome = try {
            val cursor = contentResolver.query(uri, null, null, null, null)
            cursor?.use {
                val idx = it.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (it.moveToFirst() && idx >= 0) it.getString(idx) else null
            }
        } catch (_: Exception) { null }
            ?: uri.lastPathSegment
            ?: return false
        return nome.lowercase().let { it.endsWith(".csv") || it.endsWith(".ofx") }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GastoZenApp(
    pendingOfxUri: android.net.Uri?,
    onOfxHandled: () -> Unit,
    pendingPixRecibo: PixRecibo?,
    onPixHandled: () -> Unit,
    pendingComprovanteContent: ComprovanteContent?,
    onComprovanteHandled: () -> Unit
) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    // Atividades_Graph aponta para o grafo aninhado; ao navegar para ele o
    // NavController abre o startDestination (Routes.ATIVIDADES).
    val bottomItems = listOf(
        Triple(Routes.DASHBOARD,       Icons.Default.Home,         "Início"),
        Triple(Routes.HISTORICO,       Icons.Default.History,      "Histórico"),
        Triple(Routes.CARTOES,         Icons.Default.CreditCard,   "Cartões"),
        Triple(Routes.DESPESAS_FIXAS,  Icons.Default.Receipt,      "Fixas"),
        Triple(Routes.CUSTO_VIDA,      Icons.Default.Savings,      "Custo"),
        Triple(Routes.ATIVIDADES_GRAPH, Icons.Default.CheckCircle, "Tarefas")
    )

    // Mostra a barra também em qualquer sub-tela do grafo de Atividades
    val showBottomBar = currentRoute in bottomItems.map { it.first } ||
            currentRoute in Routes.atividadesRoutes

    // Navega para o lançamento assim que houver PIX pendente.
    // NÃO chama onPixHandled() aqui — a limpeza acontece dentro de MainNavGraph
    // após o remember { criarLancamentoViewModelComPix(pix) } já ter capturado o valor.
    LaunchedEffect(pendingPixRecibo) {
        if (pendingPixRecibo != null) {
            navController.navigate(Routes.NOVO_LANCAMENTO)
        }
    }

    // Idem para comprovante.
    LaunchedEffect(pendingComprovanteContent) {
        if (pendingComprovanteContent != null) {
            navController.navigate(Routes.RECEBER_COMPROVANTE)
        }
    }

    // Navega para importação de extrato OFX/CSV/PDF
    LaunchedEffect(pendingOfxUri) {
        pendingOfxUri?.let { uri ->
            navController.navigate(Routes.importarExtrato(uri))
            onOfxHandled()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomItems.forEach { (route, icon, label) ->
                        val selected = if (route == Routes.ATIVIDADES_GRAPH) {
                            currentRoute in Routes.atividadesRoutes
                        } else {
                            currentRoute == route
                        }
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(route) {
                                    popUpTo(Routes.DASHBOARD) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(icon, label) },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        MainNavGraph(
            navController = navController,
            pendingPixRecibo = pendingPixRecibo,
            onPixConsumed = onPixHandled,
            pendingComprovanteContent = pendingComprovanteContent,
            onComprovanteConsumed = onComprovanteHandled,
            modifier = Modifier.padding(innerPadding)
        )
    }
}
