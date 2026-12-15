package com.gastozen

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.navArgument
import com.gastozen.util.ComprovanteContent
import com.gastozen.util.PixRecibo
import com.gastozen.ui.atividades.AtividadesScreen
import com.gastozen.ui.atividades.AtividadesViewModel
import com.gastozen.ui.atividades.AvaliacaoDiaScreen
import com.gastozen.ui.atividades.CalendarioAtividadesScreen
import com.gastozen.ui.atividades.GraficoAvaliacaoScreen
import com.gastozen.ui.cartoes.CartoesScreen
import com.gastozen.ui.cartoes.CartoesViewModel
import com.gastozen.ui.cartoes.FaturaScreen
import com.gastozen.ui.cartoes.FaturaViewModel
import com.gastozen.ui.categorias.CategoriasScreen
import com.gastozen.ui.categorias.CategoriasViewModel
import com.gastozen.ui.categorizar.CategorizarPendentesScreen
import com.gastozen.ui.categorizar.CategorizarPendentesViewModel
import com.gastozen.ui.comprovante.ReceberComprovanteScreen
import com.gastozen.ui.comprovante.ReceberComprovanteViewModel
import com.gastozen.ui.configuracoes.ConfiguracoesScreen
import com.gastozen.ui.configuracoes.ConfiguracoesViewModel
import com.gastozen.ui.dashboard.DashboardScreen
import com.gastozen.ui.dashboard.DashboardViewModel
import com.gastozen.ui.dashboard.GastosCategoriaScreen
import com.gastozen.ui.dashboard.GastosCategoriaViewModel
import com.gastozen.ui.despesasfixas.DespesasFixasScreen
import com.gastozen.ui.despesasfixas.DespesasFixasViewModel
import com.gastozen.ui.extrato.ImportarExtratoScreen
import com.gastozen.ui.extrato.ImportarExtratoViewModel
import com.gastozen.ui.historico.HistoricoScreen
import com.gastozen.ui.historico.HistoricoViewModel
import com.gastozen.ui.lancamento.ClassificarProdutosScreen
import com.gastozen.ui.lancamento.ClassificarProdutosViewModel
import com.gastozen.ui.lancamento.LancamentoDetalheScreen
import com.gastozen.ui.lancamento.LancamentoDetalheViewModel
import com.gastozen.ui.lancamento.LancamentoScreen
import com.gastozen.ui.lancamento.LancamentoViewModel
import com.gastozen.ui.lancamento.QrCodeScreen
import com.gastozen.ui.lancamento.QrCodeViewModel
import com.gastozen.ui.custovida.CustoVidaScreen
import com.gastozen.ui.custovida.CustoVidaViewModel
import com.gastozen.ui.produtos.ProdutosCompradosScreen
import com.gastozen.ui.produtos.ProdutosCompradosViewModel

object Routes {
    const val DASHBOARD              = "dashboard"
    const val NOVO_LANCAMENTO        = "lancamento/novo"
    const val QR_CODE                = "lancamento/qrcode"
    const val CATEGORIAS             = "categorias"
    const val HISTORICO              = "historico"
    const val CONFIGURACOES          = "configuracoes"
    const val PRODUTOS_COMPRADOS     = "produtos_comprados"
    const val CLASSIFICAR_PRODUTOS   = "classificar_produtos/{lancamentoId}"
    const val GASTOS_CATEGORIA       = "gastos_categoria/{categoriaId}/{year}/{month}"
    const val RECEBER_COMPROVANTE    = "receber_comprovante"
    const val IMPORTAR_EXTRATO       = "importar_extrato?uri={uri}"
    const val DESPESAS_FIXAS         = "despesas_fixas"
    const val CARTOES                = "cartoes"
    const val FATURA                 = "fatura/{cartaoId}"
    const val LANCAMENTO_DETALHE     = "lancamento/detalhe/{lancamentoId}"
    const val CATEGORIZAR_PENDENTES  = "categorizar_pendentes"
    const val CUSTO_VIDA             = "custo_vida"

    // ── Atividades — grafo aninhado ───────────────────────────────────────────
    /** Rota do nested-graph; é o destino que o bottom nav aponta. */
    const val ATIVIDADES_GRAPH       = "atividades_graph"
    const val ATIVIDADES             = "atividades"
    const val CALENDARIO_ATIVIDADES  = "calendario_atividades"
    const val AVALIACAO_DIA          = "avaliacao_dia"
    const val GRAFICO_AVALIACAO      = "grafico_avaliacao"

    fun classificarProdutos(lancamentoId: Long) = "classificar_produtos/$lancamentoId"
    fun fatura(cartaoId: Long) = "fatura/$cartaoId"
    fun gastosCategoria(categoriaId: Long, year: Int, month: Int) =
        "gastos_categoria/$categoriaId/$year/$month"
    fun lancamentoDetalhe(lancamentoId: Long) = "lancamento/detalhe/$lancamentoId"
    fun importarExtrato(uri: android.net.Uri) =
        "importar_extrato?uri=${android.net.Uri.encode(uri.toString())}"

    /** Todas as rotas pertencentes ao grafo de Atividades. */
    val atividadesRoutes = setOf(ATIVIDADES, CALENDARIO_ATIVIDADES, AVALIACAO_DIA, GRAFICO_AVALIACAO)
}

@Composable
fun MainNavGraph(
    navController: NavHostController,
    pendingPixRecibo: PixRecibo?,
    onPixConsumed: () -> Unit,
    pendingComprovanteContent: ComprovanteContent?,
    onComprovanteConsumed: () -> Unit,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = Routes.DASHBOARD,   // finance app — começa no dashboard
        modifier = modifier
    ) {
        // ── Dashboard ─────────────────────────────────────────────────────────
        composable(Routes.DASHBOARD) {
            val vm: DashboardViewModel = hiltViewModel()
            val extratoLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument()
            ) { uri ->
                uri?.let { navController.navigate(Routes.importarExtrato(it)) }
            }
            DashboardScreen(
                viewModel = vm,
                onNovoLancamento = { navController.navigate(Routes.NOVO_LANCAMENTO) },
                onVerLancamento = { id -> navController.navigate(Routes.lancamentoDetalhe(id)) },
                onQrCode = { navController.navigate(Routes.QR_CODE) },
                onProdutosComprados = { navController.navigate(Routes.PRODUTOS_COMPRADOS) },
                onCategoria = { catId, year, month ->
                    navController.navigate(Routes.gastosCategoria(catId, year, month))
                },
                onImportarExtrato = { extratoLauncher.launch(arrayOf("*/*")) },
                onConfiguracoes = { navController.navigate(Routes.CONFIGURACOES) }
            )
        }

        // ── Lançamentos ───────────────────────────────────────────────────────
        composable(Routes.NOVO_LANCAMENTO) {
            val pix = pendingPixRecibo
            val vm = hiltViewModel<LancamentoViewModel, LancamentoViewModel.Factory> { factory ->
                factory.create(pix)
            }
            LaunchedEffect(Unit) { onPixConsumed() }
            LancamentoScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.QR_CODE) {
            val vm: QrCodeViewModel = hiltViewModel()
            QrCodeScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() },
                onNfeDetected = { navController.popBackStack() },
                onClassificarProdutos = { lancamentoId ->
                    navController.navigate(Routes.classificarProdutos(lancamentoId)) {
                        popUpTo(Routes.QR_CODE) { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = Routes.CLASSIFICAR_PRODUTOS,
            arguments = listOf(navArgument("lancamentoId") { type = NavType.LongType })
        ) { backStack ->
            val lancamentoId = backStack.arguments?.getLong("lancamentoId") ?: return@composable
            val vm = hiltViewModel<ClassificarProdutosViewModel, ClassificarProdutosViewModel.Factory> { factory ->
                factory.create(lancamentoId)
            }
            ClassificarProdutosScreen(
                viewModel = vm,
                onConcluido = {
                    navController.navigate(Routes.DASHBOARD) {
                        popUpTo(Routes.DASHBOARD) { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = Routes.LANCAMENTO_DETALHE,
            arguments = listOf(navArgument("lancamentoId") { type = NavType.LongType })
        ) { backStack ->
            val lancamentoId = backStack.arguments?.getLong("lancamentoId") ?: return@composable
            val vm = hiltViewModel<LancamentoDetalheViewModel, LancamentoDetalheViewModel.Factory> { factory ->
                factory.create(lancamentoId)
            }
            LancamentoDetalheScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() }
            )
        }

        // ── Categorias & gastos ───────────────────────────────────────────────
        composable(Routes.CATEGORIAS) {
            val vm: CategoriasViewModel = hiltViewModel()
            CategoriasScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Routes.GASTOS_CATEGORIA,
            arguments = listOf(
                navArgument("categoriaId") { type = NavType.LongType },
                navArgument("year")        { type = NavType.IntType  },
                navArgument("month")       { type = NavType.IntType  }
            )
        ) { backStack ->
            val categoriaId = backStack.arguments?.getLong("categoriaId") ?: return@composable
            val year        = backStack.arguments?.getInt("year")         ?: return@composable
            val month       = backStack.arguments?.getInt("month")        ?: return@composable
            val vm = hiltViewModel<GastosCategoriaViewModel, GastosCategoriaViewModel.Factory> { factory ->
                factory.create(categoriaId, year, month)
            }
            GastosCategoriaScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() },
                onVerLancamento = { id -> navController.navigate(Routes.lancamentoDetalhe(id)) }
            )
        }

        // ── Histórico ─────────────────────────────────────────────────────────
        composable(Routes.HISTORICO) {
            val vm: HistoricoViewModel = hiltViewModel()
            HistoricoScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() },
                onVerLancamento = { id -> navController.navigate(Routes.lancamentoDetalhe(id)) }
            )
        }

        // ── Produtos ──────────────────────────────────────────────────────────
        composable(Routes.PRODUTOS_COMPRADOS) {
            val vm: ProdutosCompradosViewModel = hiltViewModel()
            ProdutosCompradosScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() },
                onVerLancamento = { id -> navController.navigate(Routes.lancamentoDetalhe(id)) }
            )
        }

        // ── Configurações ─────────────────────────────────────────────────────
        composable(Routes.CONFIGURACOES) {
            val vm: ConfiguracoesViewModel = hiltViewModel()
            ConfiguracoesScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() },
                onCategorias = { navController.navigate(Routes.CATEGORIAS) }
            )
        }

        // ── Comprovante & extrato ─────────────────────────────────────────────
        composable(Routes.RECEBER_COMPROVANTE) {
            val content = pendingComprovanteContent
            val vm = hiltViewModel<ReceberComprovanteViewModel, ReceberComprovanteViewModel.Factory> { factory ->
                factory.create(content)
            }
            LaunchedEffect(Unit) { onComprovanteConsumed() }
            ReceberComprovanteScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Routes.IMPORTAR_EXTRATO,
            arguments = listOf(navArgument("uri") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
            })
        ) { backStack ->
            val uriString = backStack.arguments?.getString("uri")
            val vm = hiltViewModel<ImportarExtratoViewModel, ImportarExtratoViewModel.Factory> { factory ->
                factory.create(uriString)
            }
            ImportarExtratoScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() },
                onSucesso = {
                    navController.navigate(Routes.CATEGORIZAR_PENDENTES) {
                        popUpTo(Routes.IMPORTAR_EXTRATO) { inclusive = true }
                    }
                }
            )
        }

        composable(Routes.CATEGORIZAR_PENDENTES) {
            val vm: CategorizarPendentesViewModel = hiltViewModel()
            CategorizarPendentesScreen(
                viewModel = vm,
                onConcluido = {
                    navController.navigate(Routes.DASHBOARD) {
                        popUpTo(Routes.DASHBOARD) { inclusive = true }
                    }
                }
            )
        }

        // ── Despesas fixas & cartões ──────────────────────────────────────────
        composable(Routes.DESPESAS_FIXAS) {
            val vm: DespesasFixasViewModel = hiltViewModel()
            DespesasFixasScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.CARTOES) {
            val vm: CartoesViewModel = hiltViewModel()
            CartoesScreen(
                viewModel = vm,
                onCartao = { cartaoId -> navController.navigate(Routes.fatura(cartaoId)) },
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Routes.FATURA,
            arguments = listOf(navArgument("cartaoId") { type = NavType.LongType })
        ) { backStack ->
            val cartaoId = backStack.arguments?.getLong("cartaoId") ?: return@composable
            val vm = hiltViewModel<FaturaViewModel, FaturaViewModel.Factory> { factory ->
                factory.create(cartaoId)
            }
            FaturaScreen(
                viewModel = vm,
                onBack = { navController.popBackStack() },
                onVerLancamento = { id -> navController.navigate(Routes.lancamentoDetalhe(id)) }
            )
        }

        // ── Custo de vida ─────────────────────────────────────────────────────
        composable(Routes.CUSTO_VIDA) {
            val vm: CustoVidaViewModel = hiltViewModel()
            CustoVidaScreen(viewModel = vm)
        }

        // ── Atividades — grafo aninhado ───────────────────────────────────────
        // AtividadesViewModel é escopo do grafo: todas as 4 telas compartilham a
        // mesma instância enquanto o grafo estiver no back stack.
        navigation(
            route = Routes.ATIVIDADES_GRAPH,
            startDestination = Routes.ATIVIDADES
        ) {
            composable(Routes.ATIVIDADES) { backStack ->
                val graphEntry = remember(backStack) {
                    navController.getBackStackEntry(Routes.ATIVIDADES_GRAPH)
                }
                val vm: AtividadesViewModel = hiltViewModel(graphEntry)
                AtividadesScreen(
                    viewModel = vm,
                    onCalendario = { navController.navigate(Routes.CALENDARIO_ATIVIDADES) },
                    onAvaliacao = { navController.navigate(Routes.AVALIACAO_DIA) },
                    onGastos = { navController.navigate(Routes.DASHBOARD) },
                    onGraficoAvaliacao = { navController.navigate(Routes.GRAFICO_AVALIACAO) }
                )
            }

            composable(Routes.CALENDARIO_ATIVIDADES) { backStack ->
                val graphEntry = remember(backStack) {
                    navController.getBackStackEntry(Routes.ATIVIDADES_GRAPH)
                }
                val vm: AtividadesViewModel = hiltViewModel(graphEntry)
                CalendarioAtividadesScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.AVALIACAO_DIA) { backStack ->
                val graphEntry = remember(backStack) {
                    navController.getBackStackEntry(Routes.ATIVIDADES_GRAPH)
                }
                val vm: AtividadesViewModel = hiltViewModel(graphEntry)
                AvaliacaoDiaScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.GRAFICO_AVALIACAO) { backStack ->
                val graphEntry = remember(backStack) {
                    navController.getBackStackEntry(Routes.ATIVIDADES_GRAPH)
                }
                val vm: AtividadesViewModel = hiltViewModel(graphEntry)
                GraficoAvaliacaoScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}
