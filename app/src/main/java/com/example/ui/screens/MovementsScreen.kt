package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Movement
import com.example.data.model.Product
import com.example.ui.theme.CriticalRed
import com.example.ui.theme.FreshMint
import com.example.ui.theme.WarmOrange
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.YolkYellow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MovementsScreen(
    movements: List<Movement>,
    products: List<Product>,
    onUpdateStatus: (Long, String) -> Unit,
    onDeleteMovement: (Long) -> Unit,
    onOpenOrderDialog: (Product) -> Unit,
    modifier: Modifier = Modifier
) {
    var typeFilter by remember { mutableStateOf("Todos") }
    var statusFilter by remember { mutableStateOf("Todos") }
    var showSelectProductForOrder by remember { mutableStateOf(false) }

    val typeOptions = listOf("Todos", "Salidas (Ventas)", "Entradas (Import)", "Mermas")
    val statusOptions = listOf("Todos", "Pendiente", "En Preparación", "Enviado", "Entregado", "Cancelado")

    val filteredMovements = remember(movements, typeFilter, statusFilter) {
        movements.filter { m ->
            val matchType = when (typeFilter) {
                "Salidas (Ventas)" -> m.type == "SALIDA" && !m.isDefectDiscard
                "Entradas (Import)" -> m.type == "ENTRADA"
                "Mermas" -> m.isDefectDiscard
                else -> true
            }
            val matchStatus = statusFilter == "Todos" || m.orderStatus.equals(statusFilter, ignoreCase = true)
            matchType && matchStatus
        }
    }

    val totalVentas = movements.filter { it.type == "SALIDA" && !it.isDefectDiscard }.sumOf { it.quantity * it.unitPrice }
    val totalOrdersCount = movements.count { it.type == "SALIDA" && !it.isDefectDiscard }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Summary Header Card
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                ) {
                    Column {
                        Text(
                            text = "Total Ventas a Clientes",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "S/ ${String.format(Locale.US, "%.2f", totalVentas)}",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = YolkYellow
                            )
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Pedidos Gestionados",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "$totalOrdersCount pedidos",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = FreshMint
                            )
                        )
                    }
                }
            }

            // Type filter chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(typeOptions) { type ->
                    val isSel = typeFilter == type
                    Surface(
                        color = if (isSel) YolkYellow else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.clickable { typeFilter = type }
                    ) {
                        Text(
                            text = type,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSel) Color.Black else MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Status filter chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(statusOptions) { status ->
                    val isSel = statusFilter == status
                    Surface(
                        color = if (isSel) FreshMint else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.clickable { statusFilter = status }
                    ) {
                        Text(
                            text = status,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // List of movements
            if (filteredMovements.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Receipt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No hay registros con estos filtros",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Registra una venta o entrada presionando el botón '+'",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredMovements, key = { it.id }) { movement ->
                        MovementItemCard(
                            movement = movement,
                            onUpdateStatus = { newStatus -> onUpdateStatus(movement.id, newStatus) },
                            onDelete = { onDeleteMovement(movement.id) }
                        )
                    }
                }
            }
        }

        // FAB to create a new customer order / movement
        FloatingActionButton(
            onClick = { showSelectProductForOrder = true },
            containerColor = WarmOrange,
            contentColor = Color.White,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("add_movement_fab")
        ) {
            Icon(imageVector = Icons.Default.Add, contentDescription = "Nuevo Pedido / Movimiento")
        }
    }

    // Select Product Sheet / Dialog for Order
    if (showSelectProductForOrder) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showSelectProductForOrder = false },
            title = { Text("Selecciona el Producto para el Pedido", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState())) {
                    if (products.isEmpty()) {
                        Text("Primero debes registrar productos en la pestaña de Inventario.")
                    } else {
                        products.forEach { prod ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clickable {
                                        showSelectProductForOrder = false
                                        onOpenOrderDialog(prod)
                                    }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(prod.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text("${prod.sku} • Stock: ${prod.stockAvailable} u • S/ ${prod.salePrice}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text("Seleccionar", color = FreshMint, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showSelectProductForOrder = false }) {
                    Text("Cerrar")
                }
            }
        )
    }
}

@Composable
fun MovementItemCard(
    movement: Movement,
    onUpdateStatus: (String) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    var statusMenuExpanded by remember { mutableStateOf(false) }
    val dateStr = remember(movement.timestamp) {
        val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        sdf.format(Date(movement.timestamp))
    }

    val isEntrada = movement.type == "ENTRADA"
    val isDefect = movement.isDefectDiscard
    val totalAmount = movement.quantity * movement.unitPrice

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 0.8.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                shape = RoundedCornerShape(16.dp)
            )
            .testTag("movement_card_${movement.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header Row: Type badge, SKU, Date and Delete
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Type badge
                val (badgeColor, badgeText, badgeIcon) = when {
                    isDefect -> Triple(WarningAmber, "MERMA", Icons.Default.Warning)
                    isEntrada -> Triple(FreshMint, "ENTRADA", Icons.Default.ArrowDownward)
                    else -> Triple(WarmOrange, "SALIDA (VENTA)", Icons.Default.ArrowUpward)
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(badgeColor.copy(alpha = 0.18f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = badgeIcon,
                            contentDescription = null,
                            tint = badgeColor,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            ),
                            color = badgeColor
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = movement.productSku,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.weight(1f))

                Text(
                    text = dateStr,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Eliminar Registro",
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Product & Total
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = movement.productName,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    ),
                    modifier = Modifier.weight(1f)
                )

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${if (isEntrada) "+" else "-"}${movement.quantity} unids",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = if (isEntrada) FreshMint else WarmOrange
                        )
                    )
                    Text(
                        text = "Total: S/ ${String.format(Locale.US, "%.2f", totalAmount)}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }

            // Customer Details Block (For orders)
            if (!isEntrada && !isDefect) {
                Spacer(modifier = Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        .padding(10.dp)
                ) {
                    // DNI & Phone
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(imageVector = Icons.Default.Person, contentDescription = null, modifier = Modifier.size(14.dp), tint = YolkYellow)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "DNI / RUC: ${if (movement.customerDni.isNotBlank()) movement.customerDni else "Sin registrar"}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium)
                        )

                        Spacer(modifier = Modifier.width(16.dp))

                        if (movement.customerPhone.isNotBlank()) {
                            Icon(imageVector = Icons.Default.Call, contentDescription = null, modifier = Modifier.size(14.dp), tint = FreshMint)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = movement.customerPhone,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium)
                            )
                        }
                    }

                    // Shipping Address / Agency
                    if (movement.shippingAddress.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(imageVector = Icons.Default.Place, contentDescription = null, modifier = Modifier.size(14.dp), tint = WarmOrange)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Envío: ${movement.shippingAddress}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    // Payment Method & Status Selector
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Payment, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Pago: ${movement.paymentMethod.ifBlank { "Efectivo" }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Order Status Interactive Chip
                        Box {
                            val statusBg = when (movement.orderStatus) {
                                "Entregado" -> FreshMint
                                "Enviado" -> YolkYellow
                                "En Preparación" -> WarmOrange
                                "Cancelado" -> CriticalRed
                                else -> MaterialTheme.colorScheme.outline
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = statusBg.copy(alpha = 0.2f),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { statusMenuExpanded = true }
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(imageVector = Icons.Default.LocalShipping, contentDescription = null, modifier = Modifier.size(12.dp), tint = statusBg)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "${movement.orderStatus} ▾",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp
                                        ),
                                        color = statusBg
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = statusMenuExpanded,
                                onDismissRequest = { statusMenuExpanded = false }
                            ) {
                                listOf("Pendiente", "En Preparación", "Enviado", "Entregado", "Cancelado").forEach { st ->
                                    DropdownMenuItem(
                                        text = { Text(st) },
                                        onClick = {
                                            statusMenuExpanded = false
                                            onUpdateStatus(st)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (isEntrada) {
                // Import shipment reference
                if (movement.customerDni.isNotBlank() || movement.shippingAddress.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${movement.customerDni}  ${movement.shippingAddress}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Notes if any
            if (movement.notes.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Nota: ${movement.notes}",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
