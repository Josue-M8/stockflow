package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Inventory Movement & Customer Orders Entity.
 * Tracks stock inputs (ENTRADA) and outputs (SALIDA / Customer orders).
 * Captures Customer DNI, phone, shipping address, payment method, and order status.
 */
@Entity(tableName = "movements")
data class Movement(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val productId: Long,
    val productSku: String,
    val productName: String,
    val type: String,                 // "ENTRADA" or "SALIDA"
    val quantity: Int,
    val unitPrice: Double,
    val customerDni: String = "",     // DNI / Documento del cliente
    val customerPhone: String = "",   // Teléfono / WhatsApp
    val shippingAddress: String = "", // Dirección o Agencia de envío
    val paymentMethod: String = "",   // "Efectivo", "Yape / Plin", "Transferencia", "Tarjeta"
    val orderStatus: String = "Entregado", // "Pendiente", "En Preparación", "Enviado", "Entregado", "Cancelado"
    val isDefectDiscard: Boolean = false, // Registrado a mano como descarte / daño
    val timestamp: Long = System.currentTimeMillis(),
    val notes: String = ""
)
