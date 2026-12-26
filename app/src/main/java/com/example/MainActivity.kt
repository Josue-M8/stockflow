package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.Product
import com.example.domain.analytics.AlertStatus
import com.example.domain.export.ReportExporter
import com.example.ui.MainViewModel
import com.example.ui.components.StockFlowBottomNav
import com.example.ui.components.StockFlowTopBar
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.LogisticsPredictiveScreen
import com.example.ui.screens.MovementsScreen
import com.example.ui.screens.RecordCustomerOrderDialog
import com.example.ui.screens.ReportsExportScreen
import com.example.ui.screens.TurnoverDashboardScreen
import com.example.ui.theme.StockFlowTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            StockFlowApp()
        }
    }
}

@Composable
fun StockFlowApp(viewModel: MainViewModel = viewModel()) {
    val systemDark = isSystemInDarkTheme()
    val darkModeOverride by viewModel.isDarkMode.collectAsStateWithLifecycle()
    val isDark = darkModeOverride ?: systemDark

    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val movements by viewModel.movements.collectAsStateWithLifecycle()
    val selectedProduct by viewModel.selectedProduct.collectAsStateWithLifecycle()
    val predictionResult by viewModel.currentPrediction.collectAsStateWithLifecycle()
    val allPredictions by viewModel.allProductPredictions.collectAsStateWithLifecycle()

    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val categoryFilter by viewModel.categoryFilter.collectAsStateWithLifecycle()

    val turnoverRanking by viewModel.turnoverRanking.collectAsStateWithLifecycle()
    val turnoverPeriod by viewModel.turnoverPeriodDays.collectAsStateWithLifecycle()

    val exportedFile by viewModel.exportedFile.collectAsStateWithLifecycle()
    val exportMimeType by viewModel.exportMimeType.collectAsStateWithLifecycle()
    val exportMessage by viewModel.exportMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    // Quick customer order modal state (accessible from any screen)
    var productForGlobalOrder by remember { mutableStateOf<Product?>(null) }

    // Critical alerts count for top bar badge (H <= 0)
    val criticalAlertsCount = remember(allPredictions) {
        allPredictions.count { it.second.alertStatus == AlertStatus.CRITICAL }
    }

    // Handle back button on secondary tabs
    if (currentTab != 0) {
        BackHandler {
            viewModel.setTab(0)
        }
    }

    // Handle export message snackbar
    val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(exportMessage, exportedFile) {
        exportMessage?.let { msg ->
            val result = snackbarHostState.showSnackbar(
                message = msg,
                actionLabel = if (exportedFile != null) "Abrir" else null,
                duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed && exportedFile != null) {
                val intent = ReportExporter.getShareIntent(context, exportedFile!!, exportMimeType)
                context.startActivity(Intent.createChooser(intent, "Descargar / Compartir Reporte"))
            }
            viewModel.clearExportMessage()
        }
    }

    StockFlowTheme(darkTheme = isDark) {
        Scaffold(
            topBar = {
                StockFlowTopBar(
                    title = "StockFlow",
                    subtitle = when (currentTab) {
                        0 -> "Inventario y Mermas de Importación"
                        1 -> "Entradas, Salidas y Clientes"
                        2 -> "Predicción con Cálculo Diferencial"
                        3 -> "Rotación y Ventas Acumuladas"
                        4 -> "Exportación de Reportes Excel/PDF"
                        else -> "Control de Inventario"
                    },
                    isDarkMode = isDark,
                    criticalAlertsCount = criticalAlertsCount,
                    onToggleDarkMode = { viewModel.toggleDarkMode() }
                )
            },
            bottomBar = {
                StockFlowBottomNav(
                    selectedTab = currentTab,
                    onTabSelected = { tabIndex -> viewModel.setTab(tabIndex) }
                )
            },
            snackbarHost = { SnackbarHost(snackbarHostState) },
            modifier = Modifier.fillMaxSize()
        ) { innerPadding ->
            when (currentTab) {
                0 -> {
                    InventoryScreen(
                        products = products,
                        searchQuery = searchQuery,
                        selectedCategory = categoryFilter,
                        onSearchChanged = { viewModel.setSearchQuery(it) },
                        onCategoryChanged = { viewModel.setCategoryFilter(it) },
                        onSaveProduct = { viewModel.saveProduct(it) },
                        onDeleteProduct = { viewModel.deleteProduct(it) },
                        onRecordEntry = { prod, qty, sup, doc, notes ->
                            viewModel.recordManualEntry(prod, qty, sup, doc, notes)
                        },
                        onRecordOrder = { prod, qty, pr, dni, phone, addr, pay, st, notes ->
                            viewModel.recordCustomerOrder(prod, qty, pr, dni, phone, addr, pay, st, notes)
                        },
                        onRecordDefects = { prod, qty, deduct, notes ->
                            viewModel.recordDefects(prod, qty, deduct, notes)
                        },
                        onSelectForPrediction = { prod ->
                            viewModel.selectProductForPrediction(prod)
                            viewModel.setTab(2) // Jump to prediction tab
                        },
                        modifier = Modifier.padding(innerPadding)
                    )
                }

                1 -> {
                    MovementsScreen(
                        movements = movements,
                        products = products,
                        onUpdateStatus = { id, status -> viewModel.updateOrderStatus(id, status) },
                        onDeleteMovement = { id -> viewModel.deleteMovement(id) },
                        onOpenOrderDialog = { prod -> productForGlobalOrder = prod },
                        modifier = Modifier.padding(innerPadding)
                    )
                }

                2 -> {
                    LogisticsPredictiveScreen(
                        products = products,
                        selectedProduct = selectedProduct,
                        predictionResult = predictionResult,
                        onSelectProduct = { viewModel.selectProductForPrediction(it) },
                        onSaveConfig = { id, sSafety, leadTime, vBase, amp, cycle, mu ->
                            viewModel.savePredictionConfig(id, sSafety, leadTime, vBase, amp, cycle, mu)
                        },
                        modifier = Modifier.padding(innerPadding)
                    )
                }

                3 -> {
                    TurnoverDashboardScreen(
                        ranking = turnoverRanking,
                        selectedPeriodDays = turnoverPeriod,
                        onPeriodChanged = { viewModel.setTurnoverPeriod(it) },
                        onSelectProduct = { prod ->
                            viewModel.selectProductForPrediction(prod)
                            viewModel.setTab(2)
                        },
                        modifier = Modifier.padding(innerPadding)
                    )
                }

                4 -> {
                    ReportsExportScreen(
                        products = products,
                        movements = movements,
                        predictions = allPredictions,
                        exportedFile = exportedFile,
                        exportMimeType = exportMimeType,
                        exportMessage = exportMessage,
                        onExportExcel = { viewModel.exportExcelReport() },
                        onExportPdf = { viewModel.exportPdfReport() },
                        onClearMessage = { viewModel.clearExportMessage() },
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }

        // Global Customer Order Dialog
        productForGlobalOrder?.let { prod ->
            RecordCustomerOrderDialog(
                product = prod,
                onDismiss = { productForGlobalOrder = null },
                onConfirm = { qty, price, dni, phone, address, payment, status, notes ->
                    viewModel.recordCustomerOrder(prod, qty, price, dni, phone, address, payment, status, notes)
                    productForGlobalOrder = null
                }
            )
        }
    }
}
