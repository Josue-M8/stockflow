package com.example.ui.screens

import android.graphics.Color as AndroidColor
import android.graphics.Typeface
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
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.model.Product
import com.example.domain.analytics.ProductTurnoverItem
import com.example.ui.theme.FreshMint
import com.example.ui.theme.WarmOrange
import com.example.ui.theme.YolkYellow
import com.github.mikephil.charting.charts.HorizontalBarChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.github.mikephil.charting.formatter.ValueFormatter
import java.util.Locale

@Composable
fun TurnoverDashboardScreen(
    ranking: List<ProductTurnoverItem>,
    selectedPeriodDays: Double,
    onPeriodChanged: (Double) -> Unit,
    onSelectProduct: (Product) -> Unit,
    modifier: Modifier = Modifier
) {
    val periods = listOf(7.0, 15.0, 30.0, 60.0, 90.0)

    val topModel = ranking.firstOrNull()
    val lowestModel = if (ranking.size > 1) ranking.lastOrNull() else null
    val totalVolumeIntegral = ranking.sumOf { it.accumulatedSalesIntegral }
    val averageTurnover = if (ranking.isNotEmpty()) totalVolumeIntegral / ranking.size else 0.0

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 88.dp)
    ) {
        // Hero Header
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(FreshMint)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Equalizer,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier
                                .size(24.dp)
                                .align(Alignment.Center)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Dashboard de Rotación de Inventario",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Ranking y demanda estimada por modelo",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Period Selector Chips
        Column(modifier = Modifier.padding(vertical = 4.dp)) {
            Text(
                text = "PERIODO DE ANÁLISIS DE ROTACIÓN (T)",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(periods) { p ->
                    val isSelected = p == selectedPeriodDays
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) YolkYellow else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .clickable { onPeriodChanged(p) }
                            .testTag("period_chip_${p.toInt()}")
                    ) {
                        Text(
                            text = "${p.toInt()} días",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) Color.Black else MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Summary Performance KPI Cards
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            // Top Model Card
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = FreshMint.copy(alpha = 0.12f)),
                modifier = Modifier
                    .weight(1f)
                    .border(1.2.dp, FreshMint, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.TrendingUp, contentDescription = null, tint = FreshMint, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Mayor Rotación", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = FreshMint))
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = topModel?.product?.name ?: "-",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                    Text(
                        text = "${String.format(Locale.US, "%.1f", topModel?.accumulatedSalesIntegral ?: 0.0)} unids",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = FreshMint)
                    )
                }
            }

            // Lowest Model Card
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = WarmOrange.copy(alpha = 0.12f)),
                modifier = Modifier
                    .weight(1f)
                    .border(1.2.dp, WarmOrange, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.TrendingDown, contentDescription = null, tint = WarmOrange, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Menor Rotación", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = WarmOrange))
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = lowestModel?.product?.name ?: "-",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1
                    )
                    Text(
                        text = "${String.format(Locale.US, "%.1f", lowestModel?.accumulatedSalesIntegral ?: 0.0)} unids",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = WarmOrange)
                    )
                }
            }
        }

        // Total Integral Volume Banner
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Column {
                    Text("Volumen Total Proyectado", style = MaterialTheme.typography.labelSmall)
                    Text(
                        text = "${String.format(Locale.US, "%.1f", totalVolumeIntegral)} unidades totales",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = YolkYellow)
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Promedio por Modelo", style = MaterialTheme.typography.labelSmall)
                    Text(
                        text = "${String.format(Locale.US, "%.1f", averageTurnover)} u/modelo",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // MPAndroidChart Horizontal Bar Chart Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .border(
                    width = 0.8.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                    shape = RoundedCornerShape(16.dp)
                )
                .testTag("mpandroidchart_turnover_card")
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Gráfico de Rotación (MPAndroidChart)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Mayor a menor",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Chart Legend
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(10.dp).background(FreshMint, CircleShape))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Top (Alta Rotación)", fontSize = 10.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(10.dp).background(YolkYellow, CircleShape))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Rotación Media", fontSize = 10.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(10.dp).background(WarmOrange, CircleShape))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Baja / Estancado", fontSize = 10.sp)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (ranking.isEmpty()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                    ) {
                        Text("No hay productos disponibles para calcular la rotación", style = MaterialTheme.typography.bodySmall)
                    }
                } else {
                    // MPAndroidChart HorizontalBarChart Integration
                    val isDarkTheme = MaterialTheme.colorScheme.surface.let {
                        // Determine brightness
                        (it.red * 0.299 + it.green * 0.587 + it.blue * 0.114) < 0.5
                    }
                    val textColor = if (isDarkTheme) AndroidColor.WHITE else AndroidColor.parseColor("#262626")

                    // Dynamic chart height based on number of items
                    val chartHeightDp = (ranking.size * 55 + 60).coerceIn(220, 420).dp

                    MPAndroidHorizontalBarChart(
                        ranking = ranking,
                        isDarkTheme = isDarkTheme,
                        textColor = textColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(chartHeightDp)
                            .testTag("mpandroidchart_view")
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Detailed Ranking List (Ordered from highest to lowest)
        Text(
            text = "RANKING DETALLADO DE PRODUCTOS",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )

        ranking.forEach { item ->
            TurnoverRankingItemCard(
                item = item,
                periodDays = selectedPeriodDays,
                onClick = { onSelectProduct(item.product) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
fun MPAndroidHorizontalBarChart(
    ranking: List<ProductTurnoverItem>,
    isDarkTheme: Boolean,
    textColor: Int,
    modifier: Modifier = Modifier
) {
    // Reverse order for MPAndroidChart HorizontalBarChart so index 0 (Top item) is rendered at the top!
    val chartItems = remember(ranking) { ranking.reversed() }

    AndroidView(
        factory = { ctx ->
            HorizontalBarChart(ctx).apply {
                description.isEnabled = false
                legend.isEnabled = false
                setDrawGridBackground(false)
                setDrawBarShadow(false)
                setDrawValueAboveBar(true)
                setPinchZoom(false)
                setScaleEnabled(false)

                // Configure X-Axis (Product Names)
                xAxis.apply {
                    position = XAxis.XAxisPosition.BOTTOM
                    setDrawGridLines(false)
                    setDrawAxisLine(true)
                    axisLineColor = if (isDarkTheme) AndroidColor.parseColor("#444444") else AndroidColor.parseColor("#CCCCCC")
                    this.textColor = textColor
                    textSize = 10.5f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    granularity = 1f
                    setLabelCount(chartItems.size, false)
                }

                // Configure Left Y-Axis (Values)
                axisLeft.apply {
                    setDrawGridLines(true)
                    gridColor = if (isDarkTheme) AndroidColor.parseColor("#262626") else AndroidColor.parseColor("#EAEAEA")
                    this.textColor = textColor
                    textSize = 10f
                    axisMinimum = 0f
                }

                // Disable Right Y-Axis
                axisRight.isEnabled = false
            }
        },
        update = { chart ->
            val labels = chartItems.map { item ->
                val name = item.product.name
                if (name.length > 16) name.take(14) + ".." else name
            }

            chart.xAxis.valueFormatter = IndexAxisValueFormatter(labels)

            val entries = chartItems.mapIndexed { index, item ->
                BarEntry(index.toFloat(), item.accumulatedSalesIntegral.toFloat())
            }

            // Apply colors: Top = Mint, Mid = Yolk Yellow, Low = Warm Orange
            val colors = chartItems.map { item ->
                when (item.turnoverCategory) {
                    "Alta Rotación (Top)" -> AndroidColor.rgb(38, 166, 154) // Fresh Mint
                    "Baja Rotación (Estancado)" -> AndroidColor.rgb(255, 112, 67) // Warm Orange
                    else -> AndroidColor.rgb(249, 184, 40) // Yolk Yellow
                }
            }

            val dataSet = BarDataSet(entries, "Ventas Acumuladas").apply {
                this.colors = colors
                valueTextColor = textColor
                valueTextSize = 10.5f
                valueTypeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                valueFormatter = object : ValueFormatter() {
                    override fun getFormattedValue(value: Float): String {
                        return "${String.format(Locale.US, "%.1f", value)} u"
                    }
                }
            }

            val barData = BarData(dataSet).apply {
                barWidth = 0.65f
            }

            chart.data = barData
            chart.invalidate()
            chart.animateY(500)
        },
        modifier = modifier
    )
}

@Composable
fun TurnoverRankingItemCard(
    item: ProductTurnoverItem,
    periodDays: Double,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val categoryColor = when (item.turnoverCategory) {
        "Alta Rotación (Top)" -> FreshMint
        "Baja Rotación (Estancado)" -> WarmOrange
        else -> YolkYellow
    }

    val rankBadgeBg = when (item.rank) {
        1 -> FreshMint
        2 -> YolkYellow
        else -> MaterialTheme.colorScheme.surfaceVariant
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier
            .border(
                width = 0.8.dp,
                color = categoryColor.copy(alpha = 0.4f),
                shape = RoundedCornerShape(14.dp)
            )
            .clickable { onClick() }
            .testTag("turnover_item_${item.product.sku}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(12.dp)
        ) {
            // Rank Number Pill
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(rankBadgeBg)
            ) {
                Text(
                    text = "#${item.rank}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = if (item.rank == 1) Color.White else Color.Black
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.product.name,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
                Text(
                    text = "${item.product.sku}  •  Venta diaria reg: ${item.dailyRate} u/d",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Demanda estimada (${periodDays.toInt()} días)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${String.format(Locale.US, "%.1f", item.accumulatedSalesIntegral)} u",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = categoryColor
                    )
                )

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(categoryColor.copy(alpha = 0.15f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = item.turnoverCategory,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        ),
                        color = categoryColor
                    )
                }
            }
        }
    }
}
