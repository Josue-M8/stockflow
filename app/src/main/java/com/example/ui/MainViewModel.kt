package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppDatabase
import com.example.data.model.Movement
import com.example.data.model.Product
import com.example.data.repository.InventoryRepository
import com.example.domain.analytics.PredictionParameters
import com.example.domain.analytics.PredictionResult
import com.example.domain.export.ReportExporter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: InventoryRepository

    init {
        val db = AppDatabase.getInstance(application)
        repository = InventoryRepository(db.productDao(), db.movementDao())
    }

    val products: StateFlow<List<Product>> = repository.allProducts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val movements: StateFlow<List<Movement>> = repository.allMovements
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Selected product for logistics prediction
    private val _selectedProduct = MutableStateFlow<Product?>(null)
    val selectedProduct: StateFlow<Product?> = _selectedProduct.asStateFlow()

    // Interactive slider overrides for real-time dynamic simulation
    private val _customParams = MutableStateFlow<PredictionParameters?>(null)
    val customParams: StateFlow<PredictionParameters?> = _customParams.asStateFlow()

    // Active prediction result
    private val _currentPrediction = MutableStateFlow<PredictionResult?>(null)
    val currentPrediction: StateFlow<PredictionResult?> = _currentPrediction.asStateFlow()

    // All predictions summary (for dashboard alerts & reports)
    val allProductPredictions: StateFlow<List<Pair<Product, PredictionResult>>> = products
        .combine(movements) { prodList, _ ->
            prodList.map { p -> p to repository.computePrediction(p) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Turnover ranking evaluation period (default 30 days)
    private val _turnoverPeriodDays = MutableStateFlow(30.0)
    val turnoverPeriodDays: StateFlow<Double> = _turnoverPeriodDays.asStateFlow()

    val turnoverRanking: StateFlow<List<com.example.domain.analytics.ProductTurnoverItem>> = products
        .combine(_turnoverPeriodDays) { prodList, period ->
            com.example.domain.analytics.StockPredictionEngine.calculateTurnoverRanking(prodList, period)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Selected main navigation tab: 0: Inventario, 1: Entradas/Salidas, 2: Predicción, 3: Rotación, 4: Reportes
    private val _currentTab = MutableStateFlow(0)
    val currentTab: StateFlow<Int> = _currentTab.asStateFlow()

    // Filter and search
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _categoryFilter = MutableStateFlow("Todas")
    val categoryFilter: StateFlow<String> = _categoryFilter.asStateFlow()

    // Dark mode toggle (null = follow system, true = dark, false = light)
    private val _isDarkMode = MutableStateFlow<Boolean?>(null)
    val isDarkMode: StateFlow<Boolean?> = _isDarkMode.asStateFlow()

    // Exported report status feedback
    private val _exportedFile = MutableStateFlow<File?>(null)
    val exportedFile: StateFlow<File?> = _exportedFile.asStateFlow()

    private val _exportMimeType = MutableStateFlow("")
    val exportMimeType: StateFlow<String> = _exportMimeType.asStateFlow()

    private val _exportMessage = MutableStateFlow<String?>(null)
    val exportMessage: StateFlow<String?> = _exportMessage.asStateFlow()

    fun setTab(tabIndex: Int) {
        _currentTab.value = tabIndex
    }

    fun setTurnoverPeriod(days: Double) {
        _turnoverPeriodDays.value = days
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setCategoryFilter(category: String) {
        _categoryFilter.value = category
    }

    fun toggleDarkMode() {
        _isDarkMode.value = when (_isDarkMode.value) {
            true -> false
            false -> null
            null -> true
        }
    }

    fun selectProductForPrediction(product: Product) {
        _selectedProduct.value = product
        _customParams.value = null // reset custom sliders to product's defaults
        recalculatePrediction(product, null)
    }

    fun updateCustomParameters(newParams: PredictionParameters) {
        _customParams.value = newParams
        val prod = _selectedProduct.value
        if (prod != null) {
            _currentPrediction.value = repository.computePrediction(prod, newParams)
        }
    }

    private fun recalculatePrediction(product: Product, overrideParams: PredictionParameters?) {
        _currentPrediction.value = repository.computePrediction(product, overrideParams)
    }

    // CRUD & Movement Operations
    fun saveProduct(product: Product) {
        viewModelScope.launch {
            if (product.id == 0L) {
                val newId = repository.insertProduct(product)
                val inserted = repository.getProductById(newId)
                if (_selectedProduct.value == null && inserted != null) {
                    selectProductForPrediction(inserted)
                }
            } else {
                repository.updateProduct(product)
                if (_selectedProduct.value?.id == product.id) {
                    selectProductForPrediction(product)
                }
            }
        }
    }

    fun deleteProduct(product: Product) {
        viewModelScope.launch {
            repository.deleteProduct(product)
            if (_selectedProduct.value?.id == product.id) {
                _selectedProduct.value = null
                _currentPrediction.value = null
            }
        }
    }

    fun recordManualEntry(
        product: Product,
        quantity: Int,
        supplierName: String,
        importReference: String,
        notes: String
    ) {
        viewModelScope.launch {
            repository.recordManualEntry(product, quantity, supplierName, importReference, notes)
            // Refresh prediction
            val updated = repository.getProductById(product.id)
            if (updated != null && _selectedProduct.value?.id == product.id) {
                selectProductForPrediction(updated)
            }
        }
    }

    fun recordCustomerOrder(
        product: Product,
        quantity: Int,
        unitPrice: Double,
        customerDni: String,
        customerPhone: String,
        shippingAddress: String,
        paymentMethod: String,
        orderStatus: String,
        notes: String
    ) {
        viewModelScope.launch {
            repository.recordCustomerOrder(
                product, quantity, unitPrice, customerDni, customerPhone,
                shippingAddress, paymentMethod, orderStatus, notes
            )
            // Refresh prediction
            val updated = repository.getProductById(product.id)
            if (updated != null && _selectedProduct.value?.id == product.id) {
                selectProductForPrediction(updated)
            }
        }
    }

    fun recordDefects(
        product: Product,
        defectsToAdd: Int,
        deductFromSellable: Boolean,
        notes: String
    ) {
        viewModelScope.launch {
            repository.recordDefectiveUnits(product, defectsToAdd, deductFromSellable, notes)
            val updated = repository.getProductById(product.id)
            if (updated != null && _selectedProduct.value?.id == product.id) {
                selectProductForPrediction(updated)
            }
        }
    }

    fun updateOrderStatus(movementId: Long, status: String) {
        viewModelScope.launch {
            repository.updateOrderStatus(movementId, status)
        }
    }

    fun deleteMovement(movementId: Long) {
        viewModelScope.launch {
            repository.deleteMovementById(movementId)
        }
    }

    fun savePredictionConfig(
        productId: Long,
        sSafety: Double,
        leadTime: Double,
        vBase: Double,
        amplitude: Double,
        cycleDays: Double,
        defectRateMu: Double = 0.0
    ) {
        viewModelScope.launch {
            repository.updatePredictionConfig(productId, sSafety, leadTime, vBase, amplitude, cycleDays, defectRateMu)
            val updated = repository.getProductById(productId)
            if (updated != null) {
                selectProductForPrediction(updated)
            }
        }
    }

    fun exportExcelReport() {
        viewModelScope.launch {
            try {
                val prods = products.value
                val movs = movements.value
                val preds = allProductPredictions.value
                val file = ReportExporter.generateExcelReport(getApplication(), prods, movs, preds)
                _exportedFile.value = file
                _exportMimeType.value = "text/csv"
                _exportMessage.value = "Reporte Excel (.csv) generado exitosamente (${file.name})"
            } catch (e: Exception) {
                _exportMessage.value = "Error al exportar Excel: ${e.message}"
            }
        }
    }

    fun exportPdfReport() {
        viewModelScope.launch {
            try {
                val prods = products.value
                val movs = movements.value
                val preds = allProductPredictions.value
                val file = ReportExporter.generatePdfReport(getApplication(), prods, movs, preds)
                _exportedFile.value = file
                _exportMimeType.value = "application/pdf"
                _exportMessage.value = "Reporte PDF oficial generado exitosamente (${file.name})"
            } catch (e: Exception) {
                _exportMessage.value = "Error al exportar PDF: ${e.message}"
            }
        }
    }

    fun clearExportMessage() {
        _exportMessage.value = null
    }

    fun clearExportedFile() {
        _exportedFile.value = null
    }
}
