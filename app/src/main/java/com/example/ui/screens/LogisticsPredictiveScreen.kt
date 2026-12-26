package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Product
import com.example.domain.analytics.AlertStatus
import com.example.domain.analytics.PredictionParameters
import com.example.domain.analytics.PredictionResult
import com.example.domain.analytics.StockPredictionEngine
import com.example.ui.theme.CriticalRed
import com.example.ui.theme.FreshMint
import com.example.ui.theme.WarmOrange
import com.example.ui.theme.YolkYellow
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

@Composable
fun LogisticsPredictiveScreen(
    products: List<Product>,
    selectedProduct: Product?,
    predictionResult: PredictionResult?,
    onSelectProduct: (Product) -> Unit,
    onSaveConfig: (productId: Long, sSafety: Double, leadTime: Double, vBase: Double, amplitude: Double, cycleDays: Double, defectRateMu: Double) -> Unit,
    modifier: Modifier = Modifier
) {
    if (products.isEmpty()) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .fillMaxSize()
                .padding(32.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.Functions,
                    contentDescription = null,
                    tint = YolkYellow,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "No hay productos registrados",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Agrega productos importados en la pestaña Inventario para proyectar curvas de control de stock.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }

    val activeProduct = selectedProduct ?: products.first()

    // Local state for interactive user sliders
    var sliderVBase by remember(activeProduct.id) { mutableFloatStateOf(activeProduct.baseSalesRate.toFloat()) }
    var sliderA by remember(activeProduct.id) { mutableFloatStateOf(activeProduct.peakSalesAmplitude.toFloat()) }
    var sliderSSafety by remember(activeProduct.id) { mutableFloatStateOf(activeProduct.safetyStock.toFloat()) }
    var sliderLeadTime by remember(activeProduct.id) { mutableFloatStateOf(activeProduct.leadTimeDays.toFloat()) }
    var sliderCycleT by remember(activeProduct.id) { mutableFloatStateOf(activeProduct.cycleDays.toFloat()) }
    var includeShrinkage by remember(activeProduct.id) {
        mutableStateOf(activeProduct.defectRateMu > 0.0 || activeProduct.defectiveUnits > 0)
    }

    // Determine defect rate mu
    val defectRateMu = remember(activeProduct, includeShrinkage) {
        if (!includeShrinkage) {
            0.0
        } else if (activeProduct.defectRateMu > 0.0) {
            activeProduct.defectRateMu
        } else {
            val totalProcessed = (activeProduct.stockAvailable + activeProduct.defectiveUnits).toDouble()
            if (totalProcessed > 0 && activeProduct.defectiveUnits > 0) {
                (activeProduct.defectiveUnits.toDouble() / totalProcessed) * 0.05
            } else 0.0
        }
    }

    // Dynamic real-time calculation based on user controls
    val dynamicParams = remember(
        activeProduct.stockAvailable,
        sliderVBase,
        sliderA,
        sliderSSafety,
        sliderLeadTime,
        sliderCycleT,
        defectRateMu
    ) {
        PredictionParameters(
            initialStock = activeProduct.stockAvailable.toDouble(),
            safetyStock = sliderSSafety.toDouble(),
            leadTimeDays = sliderLeadTime.toDouble(),
            baseSalesRate = sliderVBase.toDouble(),
            peakSalesAmplitude = sliderA.toDouble(),
            cyclePeriodDays = sliderCycleT.toDouble(),
            defectRateMu = defectRateMu
        )
    }

    val dynamicResult = remember(dynamicParams) {
        StockPredictionEngine.simulate(dynamicParams, horizonDays = 35)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 88.dp)
    ) {
        // Product Selector Horizontal Bar
        Column(modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)) {
            Text(
                text = "SELECCIONA EL PRODUCTO A PREDECIR",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(products) { prod ->
                    val isSelected = prod.id == activeProduct.id
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) YolkYellow else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .clickable { onSelectProduct(prod) }
                            .testTag("select_predict_product_${prod.sku}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = prod.sku,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (isSelected) Color.Black else MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "(${prod.stockAvailable} u)",
                                fontSize = 11.sp,
                                color = if (isSelected) Color.Black.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Selected Product Header
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .border(
                    width = 0.8.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                    shape = RoundedCornerShape(16.dp)
                )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = activeProduct.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Stock Inicial: ${activeProduct.stockAvailable} u  •  Mermas registradas: ${activeProduct.defectiveUnits} u",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (dynamicResult.alertStatus == AlertStatus.CRITICAL) CriticalRed.copy(alpha = 0.15f) else FreshMint.copy(alpha = 0.15f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = dynamicResult.alertTitle,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        ),
                        color = if (dynamicResult.alertStatus == AlertStatus.CRITICAL) CriticalRed else FreshMint
                    )
                }
            }
        }

        // DECISION ENGINE ALERT BANNER (Holgura H = t_crit - L)
        val alertBg = when (dynamicResult.alertStatus) {
            AlertStatus.CRITICAL -> CriticalRed
            AlertStatus.WARNING -> WarmOrange
            AlertStatus.OPTIMAL -> FreshMint
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = alertBg.copy(alpha = 0.15f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .border(1.5.dp, alertBg, RoundedCornerShape(16.dp))
                .testTag("decision_alert_card")
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = when (dynamicResult.alertStatus) {
                            AlertStatus.CRITICAL -> Icons.Default.Warning
                            AlertStatus.WARNING -> Icons.Default.Speed
                            AlertStatus.OPTIMAL -> Icons.Default.CheckCircle
                        },
                        contentDescription = null,
                        tint = alertBg,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (dynamicResult.alertStatus == AlertStatus.CRITICAL) "¡ORDENAR YA!" else "ESTADO: ${dynamicResult.alertTitle.uppercase()}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = alertBg
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = dynamicResult.alertMessage,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(10.dp))
                // Metric pill chips with updated user-friendly titles
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text("Tiempo al Stock Crítico", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "${String.format(Locale.US, "%.2f", dynamicResult.criticalTimeDays)} días",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    Column {
                        Text("Tiempo de Importación", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "${dynamicParams.leadTimeDays.toInt()} días",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    Column {
                        Text("Holgura Operativa (H)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "${String.format(Locale.US, "%+.2f", dynamicResult.operationalMarginH)} días",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = alertBg
                            )
                        )
                    }
                    Column {
                        Text("Estado", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = dynamicResult.alertTitle,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = alertBg
                            )
                        )
                    }
                }
            }
        }

        // INTERACTIVE CANVAS CHART
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .border(
                    width = 0.8.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                    shape = RoundedCornerShape(16.dp)
                )
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Curva de Variación de Stock",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Horizonte: 35 días",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Chart Legend with updated titles
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(10.dp).background(YolkYellow, CircleShape))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("I(t) Stock", fontSize = 10.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(10.dp).background(WarmOrange, CircleShape))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reserva de Emergencia (${dynamicParams.safetyStock.toInt()} u)", fontSize = 10.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(10.dp).background(FreshMint, CircleShape))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Demanda Diaria", fontSize = 10.sp)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Canvas Chart
                StockCurveCanvas(
                    result = dynamicResult,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .testTag("stock_prediction_canvas")
                )
            }
        }

        // DYNAMIC DASHBOARD CONTROLS (SLIDERS WITH MANDATORY USER-FACING LABELS)
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "PARÁMETROS DE PREDICCIÓN",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = YolkYellow)
                    )

                    Button(
                        onClick = {
                            onSaveConfig(
                                activeProduct.id,
                                sliderSSafety.toDouble(),
                                sliderLeadTime.toDouble(),
                                sliderVBase.toDouble(),
                                sliderA.toDouble(),
                                sliderCycleT.toDouble(),
                                defectRateMu
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = YolkYellow,
                            contentColor = Color.Black
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("save_config_button")
                    ) {
                        Icon(imageVector = Icons.Default.Save, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Guardar", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Slider 1: Venta Diaria Regular (v_base)
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Venta Diaria Regular", style = MaterialTheme.typography.bodySmall)
                    Text("${String.format(Locale.US, "%.1f", sliderVBase)} u/día", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                Slider(
                    value = sliderVBase,
                    onValueChange = { sliderVBase = it },
                    valueRange = 0.2f..25f,
                    colors = SliderDefaults.colors(thumbColor = YolkYellow, activeTrackColor = YolkYellow)
                )

                // Slider 2: Ventas en Días Pico (A)
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Ventas en Días Pico", style = MaterialTheme.typography.bodySmall)
                    Text("${String.format(Locale.US, "%.1f", sliderA)} u/día", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                Slider(
                    value = sliderA,
                    onValueChange = { sliderA = it },
                    valueRange = 0f..30f,
                    colors = SliderDefaults.colors(thumbColor = FreshMint, activeTrackColor = FreshMint)
                )

                // Slider 3: Tiempo de Importación (L)
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Tiempo de Importación", style = MaterialTheme.typography.bodySmall)
                    Text("${sliderLeadTime.toInt()} días", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                Slider(
                    value = sliderLeadTime,
                    onValueChange = { sliderLeadTime = it },
                    valueRange = 1f..60f,
                    colors = SliderDefaults.colors(thumbColor = WarmOrange, activeTrackColor = WarmOrange)
                )

                // Slider 4: Reserva de Emergencia (S_safety)
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Reserva de Emergencia", style = MaterialTheme.typography.bodySmall)
                    Text("${sliderSSafety.toInt()} unids", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                Slider(
                    value = sliderSSafety,
                    onValueChange = { sliderSSafety = it },
                    valueRange = 1f..max(50f, activeProduct.stockAvailable.toFloat()),
                    colors = SliderDefaults.colors(thumbColor = YolkYellow, activeTrackColor = YolkYellow)
                )

                // Slider 5: Frecuencia de Picos (Días)
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Frecuencia de Picos (Días)", style = MaterialTheme.typography.bodySmall)
                    Text("${sliderCycleT.toInt()} días", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                Slider(
                    value = sliderCycleT,
                    onValueChange = { sliderCycleT = it },
                    valueRange = 2f..30f,
                    colors = SliderDefaults.colors(thumbColor = FreshMint, activeTrackColor = FreshMint)
                )

                // Switch for shrinkage mu
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Factor de Merma Diario (μ)",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = if (defectRateMu > 0.0) "Tasa activa: ${String.format(Locale.US, "%.2f", defectRateMu * 100)}% diario" else "Sin factor de merma activo",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = includeShrinkage,
                        onCheckedChange = { includeShrinkage = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = WarmOrange, checkedTrackColor = WarmOrange.copy(alpha = 0.5f))
                    )
                }
            }
        }
    }
}

@Composable
fun StockCurveCanvas(
    result: PredictionResult,
    modifier: Modifier = Modifier
) {
    val points = result.simulationPoints
    val sSafety = result.parameters.safetyStock.toFloat()
    val initialStock = result.parameters.initialStock.toFloat()
    val maxStock = max(initialStock * 1.15f, sSafety * 2f).coerceAtLeast(10f)
    val maxDays = if (points.isNotEmpty()) points.last().day.toFloat() else 35f

    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height

        val padLeft = 45f
        val padRight = 25f
        val padTop = 15f
        val padBottom = 35f

        val plotW = width - padLeft - padRight
        val plotH = height - padTop - padBottom

        fun mapX(day: Float): Float = padLeft + (day / maxDays) * plotW
        fun mapY(stock: Float): Float = padTop + plotH - (stock / maxStock) * plotH

        // Draw coordinate axes
        drawLine(
            color = Color.Gray.copy(alpha = 0.35f),
            start = Offset(padLeft, padTop + plotH),
            end = Offset(padLeft + plotW, padTop + plotH),
            strokeWidth = 2f
        )
        drawLine(
            color = Color.Gray.copy(alpha = 0.35f),
            start = Offset(padLeft, padTop),
            end = Offset(padLeft, padTop + plotH),
            strokeWidth = 2f
        )

        // Draw horizontal grid lines
        val gridSteps = 4
        for (i in 1..gridSteps) {
            val yVal = (maxStock / gridSteps) * i
            val yPos = mapY(yVal)
            drawLine(
                color = Color.Gray.copy(alpha = 0.15f),
                start = Offset(padLeft, yPos),
                end = Offset(padLeft + plotW, yPos),
                strokeWidth = 1f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
            )
        }

        // Draw Reserva de Emergencia (S_safety) threshold horizontal dashed line (Warm Orange)
        val safetyY = mapY(sSafety)
        drawLine(
            color = Color(0xFFFF7043),
            start = Offset(padLeft, safetyY),
            end = Offset(padLeft + plotW, safetyY),
            strokeWidth = 2.5f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
        )

        // Draw Reorder margin zone
        val tCrit = result.criticalTimeDays.toFloat()
        val leadTime = result.parameters.leadTimeDays.toFloat()
        val reorderDay = tCrit - leadTime

        if (reorderDay < maxDays) {
            val reorderX = mapX(max(0f, reorderDay))
            val critX = mapX(min(maxDays, tCrit))

            drawRect(
                color = Color(0xFFFF7043).copy(alpha = 0.12f),
                topLeft = Offset(reorderX, padTop),
                size = androidx.compose.ui.geometry.Size(critX - reorderX, plotH)
            )

            drawLine(
                color = if (reorderDay < 0) Color(0xFFE53935) else Color(0xFFFF7043),
                start = Offset(reorderX, padTop),
                end = Offset(reorderX, padTop + plotH),
                strokeWidth = 2f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f), 0f)
            )
        }

        // Plot Stock Curve I(t)
        if (points.isNotEmpty()) {
            val path = Path()
            val fillPath = Path()

            val firstX = mapX(points.first().day.toFloat())
            val firstY = mapY(points.first().stockLevel.toFloat())

            path.moveTo(firstX, firstY)
            fillPath.moveTo(firstX, padTop + plotH)
            fillPath.lineTo(firstX, firstY)

            for (pt in points) {
                val px = mapX(pt.day.toFloat())
                val py = mapY(pt.stockLevel.toFloat())
                path.lineTo(px, py)
                fillPath.lineTo(px, py)
            }

            val lastX = mapX(points.last().day.toFloat())
            fillPath.lineTo(lastX, padTop + plotH)
            fillPath.close()

            // Fill under curve
            drawPath(
                path = fillPath,
                color = Color(0xFFF9B828).copy(alpha = 0.15f)
            )

            // Stroke I(t)
            drawPath(
                path = path,
                color = Color(0xFFF9B828),
                style = Stroke(width = 3.5f, cap = StrokeCap.Round)
            )
        }

        // Draw Critical Point Circle (t_crit, S_safety)
        if (tCrit <= maxDays) {
            val cx = mapX(tCrit)
            val cy = safetyY
            drawCircle(
                color = Color(0xFFE53935),
                radius = 6.dp.toPx(),
                center = Offset(cx, cy)
            )
            drawCircle(
                color = Color.White,
                radius = 3.dp.toPx(),
                center = Offset(cx, cy)
            )
        }
    }
}
