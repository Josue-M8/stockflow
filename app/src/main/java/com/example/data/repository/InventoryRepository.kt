package com.example.data.repository

import com.example.data.db.MovementDao
import com.example.data.db.ProductDao
import com.example.data.model.Movement
import com.example.data.model.Product
import com.example.domain.analytics.PredictionParameters
import com.example.domain.analytics.PredictionResult
import com.example.domain.analytics.StockPredictionEngine
import kotlinx.coroutines.flow.Flow
import kotlin.math.max

class InventoryRepository(
    private val productDao: ProductDao,
    private val movementDao: MovementDao
) {
    val allProducts: Flow<List<Product>> = productDao.getAllProducts()
    val allMovements: Flow<List<Movement>> = movementDao.getAllMovements()

    suspend fun getProductById(id: Long): Product? = productDao.getProductById(id)

    suspend fun insertProduct(product: Product): Long = productDao.insertProduct(product)

    suspend fun updateProduct(product: Product) = productDao.updateProduct(product)

    suspend fun deleteProduct(product: Product) = productDao.deleteProduct(product)

    suspend fun deleteProductById(id: Long) = productDao.deleteProductById(id)

    suspend fun deleteMovementById(id: Long) = movementDao.deleteMovementById(id)

    suspend fun updateOrderStatus(movementId: Long, status: String) =
        movementDao.updateOrderStatus(movementId, status)

    /**
     * Records a manual stock arrival (Import shipment received).
     * Increases available sellable stock I_0.
     */
    suspend fun recordManualEntry(
        product: Product,
        quantity: Int,
        supplierName: String = "",
        importReference: String = "",
        notes: String = ""
    ) {
        val newStock = product.stockAvailable + quantity
        productDao.updateStockAvailable(product.id, newStock)

        val movement = Movement(
            productId = product.id,
            productSku = product.sku,
            productName = product.name,
            type = "ENTRADA",
            quantity = quantity,
            unitPrice = product.purchaseCost,
            customerDni = if (supplierName.isNotBlank()) "PROV: $supplierName" else "",
            shippingAddress = importReference,
            paymentMethod = "Importación",
            orderStatus = "Entregado",
            isDefectDiscard = false,
            notes = notes
        )
        movementDao.insertMovement(movement)
    }

    /**
     * Records a manual customer sale / order.
     * Decreases available sellable stock I_0 and records complete customer delivery information.
     */
    suspend fun recordCustomerOrder(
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
        val newStock = max(0, product.stockAvailable - quantity)
        productDao.updateStockAvailable(product.id, newStock)

        val movement = Movement(
            productId = product.id,
            productSku = product.sku,
            productName = product.name,
            type = "SALIDA",
            quantity = quantity,
            unitPrice = unitPrice,
            customerDni = customerDni,
            customerPhone = customerPhone,
            shippingAddress = shippingAddress,
            paymentMethod = paymentMethod,
            orderStatus = orderStatus,
            isDefectDiscard = false,
            notes = notes
        )
        movementDao.insertMovement(movement)
    }

    /**
     * Records manual defect / damage (Merma).
     * STRICT RULE: Defective units are stored in an independent field to calculate mu.
     * They are NEVER added to available stock I_0.
     */
    suspend fun recordDefectiveUnits(
        product: Product,
        defectsToAdd: Int,
        deductFromSellable: Boolean = true,
        reasonNotes: String = ""
    ) {
        val newDefectTotal = product.defectiveUnits + defectsToAdd
        productDao.updateDefectiveUnits(product.id, newDefectTotal)

        if (deductFromSellable && product.stockAvailable > 0) {
            val updatedSellable = max(0, product.stockAvailable - defectsToAdd)
            productDao.updateStockAvailable(product.id, updatedSellable)
        }

        val movement = Movement(
            productId = product.id,
            productSku = product.sku,
            productName = product.name,
            type = "SALIDA",
            quantity = defectsToAdd,
            unitPrice = product.purchaseCost,
            customerDni = "MERMA / DAÑO",
            shippingAddress = "Descarte en almacén",
            paymentMethod = "Pérdida",
            orderStatus = "Entregado",
            isDefectDiscard = true,
            notes = reasonNotes
        )
        movementDao.insertMovement(movement)
    }

    /**
     * Updates logistics prediction parameters (S_safety, LeadTime L, v_base, A, T).
     */
    suspend fun updatePredictionConfig(
        productId: Long,
        sSafety: Double,
        leadTime: Double,
        vBase: Double,
        amplitude: Double,
        cycleDays: Double,
        defectRateMu: Double = 0.0
    ) {
        productDao.updatePredictionConfig(
            productId = productId,
            sSafety = sSafety,
            leadTime = leadTime,
            vBase = vBase,
            amplitude = amplitude,
            cycleDays = cycleDays,
            defectRateMu = defectRateMu
        )
    }

    /**
     * Computes differential equation prediction for a given product.
     * Uses product.defectRateMu (e.g. 0.01 for 1% daily loss) or computes from defectiveUnits.
     */
    fun computePrediction(product: Product, customParams: PredictionParameters? = null): PredictionResult {
        val params = customParams ?: run {
            val mu = if (product.defectRateMu > 0.0) {
                product.defectRateMu
            } else {
                val totalProcessed = (product.stockAvailable + product.defectiveUnits).toDouble()
                if (totalProcessed > 0 && product.defectiveUnits > 0) {
                    (product.defectiveUnits.toDouble() / totalProcessed) * 0.05
                } else 0.0
            }

            PredictionParameters(
                initialStock = product.stockAvailable.toDouble(),
                safetyStock = product.safetyStock,
                leadTimeDays = product.leadTimeDays,
                baseSalesRate = product.baseSalesRate,
                peakSalesAmplitude = product.peakSalesAmplitude,
                cyclePeriodDays = product.cycleDays,
                defectRateMu = mu
            )
        }

        return StockPredictionEngine.simulate(params)
    }
}
