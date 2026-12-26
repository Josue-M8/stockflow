package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Product Entity for import businesses.
 *
 * STRICT BUSINESS RULE:
 * - stockAvailable (I_0) is the manually entered sellable units.
 * - defectiveUnits is the manually entered damaged/shrinkage units.
 * Never sum them together to avoid corrupting the initial stock I_0 calculations.
 */
@Entity(tableName = "products")
data class Product(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val sku: String,
    val name: String,
    val category: String,
    val color: String,
    val size: String,
    val purchaseCost: Double,         // CIF import cost (e.g. S/ 35.00)
    val salePrice: Double,            // Retail price (e.g. S/ 89.90)
    val stockAvailable: Int,          // I_0 sellable units
    val defectiveUnits: Int = 0,      // Defect units recorded by hand independently
    val originCountry: String = "China",
    val supplier: String = "",
    val safetyStock: Double = 10.0,   // Reserva de Emergencia (S_safety)
    val leadTimeDays: Double = 20.0,  // Tiempo de Importación (L)
    val baseSalesRate: Double = 3.0,  // Venta Diaria Regular (a / v_base)
    val peakSalesAmplitude: Double = 0.0, // Ventas en Días Pico (A)
    val cycleDays: Double = 7.0,      // Frecuencia de Picos en Días (T)
    val defectRateMu: Double = 0.0,   // Factor de Merma Diario (mu)
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)
