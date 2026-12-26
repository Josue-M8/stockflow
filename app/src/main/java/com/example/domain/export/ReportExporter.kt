package com.example.domain.export

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.model.Movement
import com.example.data.model.Product
import com.example.domain.analytics.PredictionResult
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ReportExporter {

    private val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
    private val fileTimestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())

    /**
     * Generates a comprehensive Excel (CSV with UTF-8 BOM) report containing:
     * 1. Inventory Summary with sellable stock and independent defect count
     * 2. Customer movements and orders with DNI, phone, address, payment, and status
     * 3. Advanced Logistics & Integral Calculus projection data
     */
    fun generateExcelReport(
        context: Context,
        products: List<Product>,
        movements: List<Movement>,
        predictions: List<Pair<Product, PredictionResult>>
    ): File {
        val fileName = "StockFlow_Reporte_Inventario_Logistica_${fileTimestamp.format(Date())}.csv"
        val reportsDir = File(context.cacheDir, "reports")
        if (!reportsDir.exists()) reportsDir.mkdirs()

        val file = File(reportsDir, fileName)

        FileOutputStream(file).use { output ->
            // Write UTF-8 BOM so Excel opens with proper accents
            output.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))

            val writer = output.bufferedWriter(Charsets.UTF_8)

            writer.appendLine("==========================================================================================")
            writer.appendLine("STOCKFLOW - SISTEMA DE GESTIÓN DE INVENTARIOS Y PREDICCIÓN LOGÍSTICA")
            writer.appendLine("REPORTE EJECUTIVO INTEGRAL: INVENTARIO, PEDIDOS Y MODELO MATEMÁTICO PREDICTIVO")
            writer.appendLine("Fecha de generación;${dateFormat.format(Date())}")
            writer.appendLine("==========================================================================================")
            writer.appendLine()

            // SECTION 1: INVENTORY
            writer.appendLine("--- SECCIÓN 1: INVENTARIO DE PRODUCTOS IMPORTADOS ---")
            writer.appendLine("ID;Código (SKU);Producto;Categoría;Color;Talla;Costo CIF (S/);Precio Venta (S/);Margen %;Stock Disponible (I_0);Mermas / Defectos (independiente);País Origen;Proveedor;Reserva de Emergencia;Tiempo de Importación (días);Valor Total Stock (S/)")
            for (p in products) {
                val margin = if (p.purchaseCost > 0) ((p.salePrice - p.purchaseCost) / p.purchaseCost) * 100 else 0.0
                val totalValue = p.stockAvailable * p.purchaseCost
                writer.appendLine(
                    "${p.id};\"${p.sku}\";\"${p.name}\";\"${p.category}\";\"${p.color}\";\"${p.size}\";" +
                    "${String.format(Locale.US, "%.2f", p.purchaseCost)};${String.format(Locale.US, "%.2f", p.salePrice)};" +
                    "${String.format(Locale.US, "%.1f", margin)}%;${p.stockAvailable};${p.defectiveUnits};" +
                    "\"${p.originCountry}\";\"${p.supplier}\";${p.safetyStock};${p.leadTimeDays};${String.format(Locale.US, "%.2f", totalValue)}"
                )
            }
            writer.appendLine()

            // SECTION 2: MOVEMENTS & ORDERS
            writer.appendLine("--- SECCIÓN 2: GESTIÓN DE ENTRADAS, SALIDAS Y PEDIDOS DE CLIENTES ---")
            writer.appendLine("ID;Fecha/Hora;Tipo;SKU;Producto;Cantidad;Precio Unitario (S/);Total (S/);DNI / Doc Cliente;Teléfono;Dirección de Envío;Método de Pago;Estado del Pedido;Merma/Daño;Notas")
            for (m in movements) {
                val total = m.quantity * m.unitPrice
                writer.appendLine(
                    "${m.id};\"${dateFormat.format(Date(m.timestamp))}\";\"${m.type}\";\"${m.productSku}\";\"${m.productName}\";" +
                    "${m.quantity};${String.format(Locale.US, "%.2f", m.unitPrice)};${String.format(Locale.US, "%.2f", total)};" +
                    "\"${m.customerDni}\";\"${m.customerPhone}\";\"${m.shippingAddress}\";\"${m.paymentMethod}\";\"${m.orderStatus}\";" +
                    "${if (m.isDefectDiscard) "SÍ" else "NO"};\"${m.notes.replace(";", ",")}\""
                )
            }
            writer.appendLine()

            // SECTION 3: PREDICTIVE LOGISTICS
            writer.appendLine("--- SECCIÓN 3: PREDICCIÓN LOGÍSTICA (CONTROL DE STOCK) ---")
            writer.appendLine("SKU;Producto;Stock Inicial I_0;Reserva de Emergencia;Tiempo de Importación (días);Venta Diaria Regular;Ventas en Días Pico;Frecuencia de Picos (Días);Tasa Mermas mu;Tiempo Crítico t_crit (días);Holgura H (días);Estado de Alerta;Diagnóstico y Recomendación")
            for ((prod, pred) in predictions) {
                writer.appendLine(
                    "\"${prod.sku}\";\"${prod.name}\";${prod.stockAvailable};${prod.safetyStock};${prod.leadTimeDays};" +
                    "${prod.baseSalesRate};${prod.peakSalesAmplitude};${prod.cycleDays};${String.format(Locale.US, "%.4f", pred.parameters.defectRateMu)};" +
                    "${String.format(Locale.US, "%.2f", pred.criticalTimeDays)};" +
                    "${String.format(Locale.US, "%.2f", pred.operationalMarginH)};\"${pred.alertTitle}\";\"${pred.alertMessage.replace(";", ",")}\""
                )
            }
            writer.appendLine()

            // SECTION 4: DAILY SIMULATION CURVE FOR FIRST PRODUCT (OR SELECTED)
            if (predictions.isNotEmpty()) {
                val (featuredProd, featuredPred) = predictions.first()
                writer.appendLine("--- DETALLE DÍA A DÍA DE SIMULACIÓN PARA: ${featuredProd.sku} - ${featuredProd.name} ---")
                writer.appendLine("Día (t);Demanda Diaria V(t);Inventario Proyectado I(t);Ventas Acumuladas Integral;Mermas Acumuladas Integral;Stock Básico (sin mermas)")
                for (pt in featuredPred.simulationPoints) {
                    writer.appendLine(
                        "${String.format(Locale.US, "%.1f", pt.day)};${String.format(Locale.US, "%.2f", pt.demandRate)};" +
                        "${String.format(Locale.US, "%.2f", pt.stockLevel)};${String.format(Locale.US, "%.2f", pt.accumulatedSales)};" +
                        "${String.format(Locale.US, "%.2f", pt.accumulatedShrinkage)};${String.format(Locale.US, "%.2f", pt.stockBasic)}"
                    )
                }
            }

            writer.flush()
        }

        return file
    }

    /**
     * Generates a multi-page PDF Document with branded StockFlow styling:
     * - Page 1: Executive Summary, Product Inventory Table, Movement/Orders Snapshot
     * - Page 2: Advanced Logistics & Predictive Differential Equations Report with formulas and alerts
     */
    fun generatePdfReport(
        context: Context,
        products: List<Product>,
        movements: List<Movement>,
        predictions: List<Pair<Product, PredictionResult>>
    ): File {
        val fileName = "StockFlow_Reporte_Oficial_${fileTimestamp.format(Date())}.pdf"
        val reportsDir = File(context.cacheDir, "reports")
        if (!reportsDir.exists()) reportsDir.mkdirs()
        val file = File(reportsDir, fileName)

        val document = PdfDocument()

        // Page width 595 x 842 pt (A4 size standard)
        val pageWidth = 595
        val pageHeight = 842

        val titlePaint = Paint().apply {
            color = Color.rgb(20, 20, 24)
            textSize = 16f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        val subtitlePaint = Paint().apply {
            color = Color.rgb(80, 80, 86)
            textSize = 9.5f
            typeface = Typeface.DEFAULT
            isAntiAlias = true
        }

        val headerBgPaint = Paint().apply {
            color = Color.rgb(249, 184, 40) // Yolk yellow
            style = Paint.Style.FILL
        }

        val sectionBgPaint = Paint().apply {
            color = Color.rgb(255, 243, 205)
            style = Paint.Style.FILL
        }

        val tableHeaderPaint = Paint().apply {
            color = Color.rgb(28, 27, 31)
            textSize = 8.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        val textPaint = Paint().apply {
            color = Color.rgb(30, 30, 35)
            textSize = 8f
            typeface = Typeface.DEFAULT
            isAntiAlias = true
        }

        val accentPaint = Paint().apply {
            color = Color.rgb(38, 166, 154) // Mint
            style = Paint.Style.FILL
        }

        val alertCritPaint = Paint().apply {
            color = Color.rgb(229, 57, 53)
            textSize = 8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val linePaint = Paint().apply {
            color = Color.rgb(220, 220, 225)
            strokeWidth = 0.8f
        }

        // ================= PAGE 1 =================
        val pageInfo1 = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page1 = document.startPage(pageInfo1)
        val canvas1: Canvas = page1.canvas

        // Header Banner
        canvas1.drawRect(0f, 0f, pageWidth.toFloat(), 65f, headerBgPaint)
        canvas1.drawRect(0f, 65f, pageWidth.toFloat(), 68f, accentPaint)

        canvas1.drawText("STOCKFLOW - GESTIÓN DE INVENTARIOS DE IMPORTACIÓN", 24f, 32f, titlePaint)
        canvas1.drawText("Reporte General de Stock y Movimientos de Clientes | Generado: ${dateFormat.format(Date())}", 24f, 48f, subtitlePaint)

        var y = 85f

        // Summary cards banner
        val totalSellableUnits = products.sumOf { it.stockAvailable }
        val totalDefectiveUnits = products.sumOf { it.defectiveUnits }
        val totalInventoryValue = products.sumOf { it.stockAvailable * it.purchaseCost }

        canvas1.drawRoundRect(24f, y, pageWidth - 24f, y + 42f, 8f, 8f, sectionBgPaint)
        canvas1.drawText("MÉTRICAS CLAVE DE ALMACÉN:", 34f, y + 16f, tableHeaderPaint)
        canvas1.drawText("• Unidades para venta (I_0): $totalSellableUnits unids", 34f, y + 30f, textPaint)
        canvas1.drawText("• Mermas registradas: $totalDefectiveUnits unids", 220f, y + 30f, textPaint)
        canvas1.drawText("• Valoración CIF: S/ ${String.format(Locale.US, "%.2f", totalInventoryValue)}", 380f, y + 30f, textPaint)

        y += 56f

        // Table 1: Inventory
        canvas1.drawText("CATÁLOGO DE PRODUCTOS IMPORTADOS (STOCK & PARÁMETROS)", 24f, y, tableHeaderPaint)
        y += 8f
        canvas1.drawLine(24f, y, pageWidth - 24f, y, linePaint)
        y += 14f

        // Table headers
        canvas1.drawText("SKU", 26f, y, tableHeaderPaint)
        canvas1.drawText("Producto", 80f, y, tableHeaderPaint)
        canvas1.drawText("Cat/Color", 185f, y, tableHeaderPaint)
        canvas1.drawText("Talla", 255f, y, tableHeaderPaint)
        canvas1.drawText("Costo", 285f, y, tableHeaderPaint)
        canvas1.drawText("Venta", 325f, y, tableHeaderPaint)
        canvas1.drawText("Stock I_0", 365f, y, tableHeaderPaint)
        canvas1.drawText("Mermas", 415f, y, tableHeaderPaint)
        canvas1.drawText("S_safety", 455f, y, tableHeaderPaint)
        canvas1.drawText("L (días)", 505f, y, tableHeaderPaint)
        y += 4f
        canvas1.drawLine(24f, y, pageWidth - 24f, y, linePaint)
        y += 12f

        for (p in products.take(9)) {
            canvas1.drawText(p.sku, 26f, y, textPaint)
            val truncatedName = if (p.name.length > 18) p.name.take(16) + "..." else p.name
            canvas1.drawText(truncatedName, 80f, y, textPaint)
            canvas1.drawText("${p.category} / ${p.color.take(8)}", 185f, y, textPaint)
            canvas1.drawText(p.size, 255f, y, textPaint)
            canvas1.drawText("S/${p.purchaseCost.toInt()}", 285f, y, textPaint)
            canvas1.drawText("S/${p.salePrice.toInt()}", 325f, y, textPaint)
            canvas1.drawText("${p.stockAvailable}", 365f, y, tableHeaderPaint)
            canvas1.drawText("${p.defectiveUnits}", 415f, y, textPaint)
            canvas1.drawText("${p.safetyStock.toInt()}", 455f, y, textPaint)
            canvas1.drawText("${p.leadTimeDays.toInt()}d", 505f, y, textPaint)
            y += 14f
        }

        y += 10f

        // Table 2: Recent Movements & Orders
        canvas1.drawText("HISTORIAL RECIENTE DE PEDIDOS Y GESTIÓN DE CLIENTES", 24f, y, tableHeaderPaint)
        y += 8f
        canvas1.drawLine(24f, y, pageWidth - 24f, y, linePaint)
        y += 14f

        canvas1.drawText("Tipo", 26f, y, tableHeaderPaint)
        canvas1.drawText("Producto", 70f, y, tableHeaderPaint)
        canvas1.drawText("Cant", 175f, y, tableHeaderPaint)
        canvas1.drawText("DNI Cliente", 205f, y, tableHeaderPaint)
        canvas1.drawText("Teléfono", 270f, y, tableHeaderPaint)
        canvas1.drawText("Destino / Agencia", 345f, y, tableHeaderPaint)
        canvas1.drawText("Pago", 460f, y, tableHeaderPaint)
        canvas1.drawText("Estado", 515f, y, tableHeaderPaint)
        y += 4f
        canvas1.drawLine(24f, y, pageWidth - 24f, y, linePaint)
        y += 12f

        for (m in movements.take(12)) {
            val typeColor = if (m.type == "ENTRADA") Color.rgb(38, 166, 154) else Color.rgb(255, 112, 67)
            val rowPaint = Paint(textPaint).apply { color = typeColor }
            canvas1.drawText(m.type.take(3), 26f, y, rowPaint)
            val name = if (m.productName.length > 17) m.productName.take(15) + ".." else m.productName
            canvas1.drawText(name, 70f, y, textPaint)
            canvas1.drawText("${m.quantity}", 175f, y, textPaint)
            canvas1.drawText(if (m.customerDni.isNotBlank()) m.customerDni else "-", 205f, y, textPaint)
            canvas1.drawText(if (m.customerPhone.isNotBlank()) m.customerPhone.take(11) else "-", 270f, y, textPaint)
            val addr = if (m.shippingAddress.length > 20) m.shippingAddress.take(18) + ".." else m.shippingAddress
            canvas1.drawText(if (addr.isNotBlank()) addr else "Mostrador", 345f, y, textPaint)
            canvas1.drawText(m.paymentMethod.take(9), 460f, y, textPaint)
            canvas1.drawText(m.orderStatus, 515f, y, textPaint)
            y += 13f
        }

        // Footer Page 1
        canvas1.drawText("Página 1 de 2 | StockFlow Mobile Logistics", 24f, pageHeight - 18f, subtitlePaint)
        document.finishPage(page1)

        // ================= PAGE 2 =================
        val pageInfo2 = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 2).create()
        val page2 = document.startPage(pageInfo2)
        val canvas2: Canvas = page2.canvas

        // Header Banner Page 2
        canvas2.drawRect(0f, 0f, pageWidth.toFloat(), 65f, headerBgPaint)
        canvas2.drawRect(0f, 65f, pageWidth.toFloat(), 68f, accentPaint)
        canvas2.drawText("STOCKFLOW - SISTEMA DE PREDICCIÓN LOGÍSTICA AVANZADA", 24f, 32f, titlePaint)
        canvas2.drawText("Modelo Matemático: Ecuaciones Diferenciales y Cálculo Integral de Stock", 24f, 48f, subtitlePaint)

        y = 85f

        // Math Foundation Box
        val formulaBg = Paint().apply {
            color = Color.rgb(240, 244, 248)
            style = Paint.Style.FILL
        }
        canvas2.drawRoundRect(24f, y, pageWidth - 24f, y + 80f, 8f, 8f, formulaBg)
        val formulaTitlePaint = Paint().apply {
            color = Color.rgb(28, 27, 31)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas2.drawText("ECUACIONES MATEMÁTICAS APLICADAS EN ESTE REPORTE:", 34f, y + 18f, formulaTitlePaint)
        canvas2.drawText("1. Demanda cíclica: V(t) = v_base + A · sen²(ω·t)  con frecuencia angular  ω = 2π / T", 34f, y + 33f, textPaint)
        canvas2.drawText("2. Ecuación diferencial de stock: dI/dt = -V(t) - μ·I(t)   con stock inicial I(0) = I_0", 34f, y + 47f, textPaint)
        canvas2.drawText("3. Solución integral: I(t) = e^(-μ·t) [ I_0 - ∫₀ᵗ e^(μ·τ) V(τ) dτ ] | Ventas(T) = ∫₀ᵀ V(t) dt", 34f, y + 61f, textPaint)
        canvas2.drawText("4. Motor de decisiones: Raíz I(t_crit) = S_safety  |  Holgura Operativa: H = t_crit - L", 34f, y + 74f, textPaint)

        y += 95f

        // Table 3: Prediction Diagnosis per Product
        canvas2.drawText("DIAGNÓSTICO DE CONTROL DE STOCK Y MOTOR DE ALERTAS", 24f, y, tableHeaderPaint)
        y += 8f
        canvas2.drawLine(24f, y, pageWidth - 24f, y, linePaint)
        y += 14f

        canvas2.drawText("SKU", 26f, y, tableHeaderPaint)
        canvas2.drawText("Producto", 80f, y, tableHeaderPaint)
        canvas2.drawText("I_0", 175f, y, tableHeaderPaint)
        canvas2.drawText("Reserva", 205f, y, tableHeaderPaint)
        canvas2.drawText("T. Importación", 250f, y, tableHeaderPaint)
        canvas2.drawText("t_crit (Días)", 315f, y, tableHeaderPaint)
        canvas2.drawText("Holgura H", 380f, y, tableHeaderPaint)
        canvas2.drawText("Estado", 435f, y, tableHeaderPaint)
        canvas2.drawText("Decisión", 505f, y, tableHeaderPaint)
        y += 4f
        canvas2.drawLine(24f, y, pageWidth - 24f, y, linePaint)
        y += 12f

        for ((prod, pred) in predictions) {
            canvas2.drawText(prod.sku, 26f, y, textPaint)
            val name = if (prod.name.length > 15) prod.name.take(13) + ".." else prod.name
            canvas2.drawText(name, 80f, y, textPaint)
            canvas2.drawText("${prod.stockAvailable}", 175f, y, textPaint)
            canvas2.drawText("${prod.safetyStock.toInt()}", 205f, y, textPaint)
            canvas2.drawText("${prod.leadTimeDays.toInt()} días", 250f, y, textPaint)
            canvas2.drawText("${String.format(Locale.US, "%.2f", pred.criticalTimeDays)}d", 315f, y, textPaint)
            canvas2.drawText("${String.format(Locale.US, "%+.2f", pred.operationalMarginH)}d", 380f, y, textPaint)

            val statusPaint = when (pred.alertStatus) {
                com.example.domain.analytics.AlertStatus.CRITICAL -> alertCritPaint
                com.example.domain.analytics.AlertStatus.WARNING -> Paint(textPaint).apply {
                    color = Color.rgb(255, 112, 67)
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                com.example.domain.analytics.AlertStatus.OPTIMAL -> Paint(textPaint).apply {
                    color = Color.rgb(46, 125, 50)
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
            }

            canvas2.drawText(pred.alertTitle, 435f, y, statusPaint)
            val action = if (pred.alertStatus == com.example.domain.analytics.AlertStatus.CRITICAL) "ORDENAR YA" else "Normal"
            canvas2.drawText(action, 505f, y, statusPaint)

            y += 15f
        }

        y += 15f

        // Featured Daily Projection Table
        if (predictions.isNotEmpty()) {
            val (featP, featR) = predictions.first()
            canvas2.drawText("TABLA DE PROYECCIÓN DIARIA INTEGRAL: ${featP.sku} (${featP.name})", 24f, y, tableHeaderPaint)
            y += 8f
            canvas2.drawLine(24f, y, pageWidth - 24f, y, linePaint)
            y += 14f

            canvas2.drawText("Día (t)", 26f, y, tableHeaderPaint)
            canvas2.drawText("Demanda V(t)", 90f, y, tableHeaderPaint)
            canvas2.drawText("Stock I(t)", 175f, y, tableHeaderPaint)
            canvas2.drawText("Ventas Acumuladas ∫V dt", 255f, y, tableHeaderPaint)
            canvas2.drawText("Mermas Acumuladas ∫μI dt", 380f, y, tableHeaderPaint)
            canvas2.drawText("Margen a S_safety", 490f, y, tableHeaderPaint)
            y += 4f
            canvas2.drawLine(24f, y, pageWidth - 24f, y, linePaint)
            y += 12f

            // Filter sample points at interval of 2 days
            val displayPoints = featR.simulationPoints.filterIndexed { index, _ -> index % 4 == 0 }.take(14)
            for (pt in displayPoints) {
                canvas2.drawText("Día ${pt.day.toInt()}", 26f, y, textPaint)
                canvas2.drawText("${String.format(Locale.US, "%.1f", pt.demandRate)} u/d", 90f, y, textPaint)
                canvas2.drawText("${String.format(Locale.US, "%.1f", pt.stockLevel)} u", 175f, y, tableHeaderPaint)
                canvas2.drawText("${String.format(Locale.US, "%.1f", pt.accumulatedSales)} u", 255f, y, textPaint)
                canvas2.drawText("${String.format(Locale.US, "%.2f", pt.accumulatedShrinkage)} u", 380f, y, textPaint)
                val diffToSafety = pt.stockLevel - featP.safetyStock
                val safetyTxt = if (diffToSafety >= 0) "+${diffToSafety.toInt()} u" else "${diffToSafety.toInt()} u (CRÍTICO)"
                val sPaint = if (diffToSafety < 0) alertCritPaint else textPaint
                canvas2.drawText(safetyTxt, 490f, y, sPaint)
                y += 13f
            }
        }

        // Footer Page 2
        canvas2.drawText("Página 2 de 2 | StockFlow Analytical Prediction Engine", 24f, pageHeight - 18f, subtitlePaint)
        document.finishPage(page2)

        document.writeTo(FileOutputStream(file))
        document.close()

        return file
    }

    /**
     * Creates an Android Intent to share or download/open the generated file
     * using the registered FileProvider.
     */
    fun getShareIntent(context: Context, file: File, mimeType: String): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        return Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, file.name)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
