package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Product
import com.example.ui.theme.CriticalRed
import com.example.ui.theme.FreshMint
import com.example.ui.theme.WarmOrange
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.YolkYellow
import java.util.Locale

@Composable
fun InventoryScreen(
    products: List<Product>,
    searchQuery: String,
    selectedCategory: String,
    onSearchChanged: (String) -> Unit,
    onCategoryChanged: (String) -> Unit,
    onSaveProduct: (Product) -> Unit,
    onDeleteProduct: (Product) -> Unit,
    onRecordEntry: (Product, Int, String, String, String) -> Unit,
    onRecordOrder: (Product, Int, Double, String, String, String, String, String, String) -> Unit,
    onRecordDefects: (Product, Int, Boolean, String) -> Unit,
    onSelectForPrediction: (Product) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddEditDialog by remember { mutableStateOf(false) }
    var productToEdit by remember { mutableStateOf<Product?>(null) }

    var productForEntry by remember { mutableStateOf<Product?>(null) }
    var productForOrder by remember { mutableStateOf<Product?>(null) }
    var productForDefect by remember { mutableStateOf<Product?>(null) }

    // Categories list
    val categories = remember(products) {
        val unique = products.map { it.category }.filter { it.isNotBlank() }.distinct()
        listOf("Todas") + unique
    }

    val filteredProducts = remember(products, searchQuery, selectedCategory) {
        products.filter { p ->
            val matchQuery = searchQuery.isBlank() ||
                p.name.contains(searchQuery, ignoreCase = true) ||
                p.sku.contains(searchQuery, ignoreCase = true) ||
                p.color.contains(searchQuery, ignoreCase = true) ||
                p.supplier.contains(searchQuery, ignoreCase = true)
            val matchCategory = selectedCategory == "Todas" || p.category.equals(selectedCategory, ignoreCase = true)
            matchQuery && matchCategory
        }
    }

    val totalSellable = products.sumOf { it.stockAvailable }
    val totalDefects = products.sumOf { it.defectiveUnits }
    val totalValuation = products.sumOf { it.stockAvailable * it.purchaseCost }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Stats summary card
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                ) {
                    Column {
                        Text(
                            text = "Stock Disponible (I₀)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "$totalSellable unids",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = FreshMint
                            )
                        )
                    }
                    Column {
                        Text(
                            text = "Mermas (μ)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "$totalDefects unids",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = WarmOrange
                            )
                        )
                    }
                    Column {
                        Text(
                            text = "Valor Total CIF",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "S/ ${String.format(Locale.US, "%.0f", totalValuation)}",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = YolkYellow
                            )
                        )
                    }
                }
            }

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChanged,
                placeholder = { Text("Buscar por SKU, nombre, color o proveedor...") },
                leadingIcon = {
                    Icon(imageVector = Icons.Default.Search, contentDescription = "Buscar")
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChanged("") }) {
                            Icon(imageVector = Icons.Default.Clear, contentDescription = "Limpiar")
                        }
                    }
                },
                shape = RoundedCornerShape(12.dp),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("inventory_search_field")
            )

            // Category Chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(categories) { category ->
                    val isSelected = selectedCategory == category
                    Surface(
                        color = if (isSelected) YolkYellow else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .clickable { onCategoryChanged(category) }
                    ) {
                        Text(
                            text = category,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) Color.Black else MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Empty state or list
            if (filteredProducts.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Outlined.Inventory2,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No se encontraron productos",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Registra un nuevo producto importado tocando el botón '+'",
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
                    items(filteredProducts, key = { it.id }) { product ->
                        ProductItemCard(
                            product = product,
                            onEdit = {
                                productToEdit = product
                                showAddEditDialog = true
                            },
                            onDelete = { onDeleteProduct(product) },
                            onQuickEntry = { productForEntry = product },
                            onQuickOrder = { productForOrder = product },
                            onQuickDefect = { productForDefect = product },
                            onPredict = { onSelectForPrediction(product) }
                        )
                    }
                }
            }
        }

        // FAB to add product
        FloatingActionButton(
            onClick = {
                productToEdit = null
                showAddEditDialog = true
            },
            containerColor = YolkYellow,
            contentColor = Color.Black,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("add_product_fab")
        ) {
            Icon(imageVector = Icons.Default.Add, contentDescription = "Registrar Producto")
        }
    }

    // Dialog: Add/Edit Product
    if (showAddEditDialog) {
        AddEditProductDialog(
            initialProduct = productToEdit,
            onDismiss = { showAddEditDialog = false },
            onSave = { product ->
                onSaveProduct(product)
                showAddEditDialog = false
            }
        )
    }

    // Dialog: Record Manual Entry (Import shipment arrival)
    productForEntry?.let { prod ->
        RecordEntryDialog(
            product = prod,
            onDismiss = { productForEntry = null },
            onConfirm = { qty, supplier, docRef, notes ->
                onRecordEntry(prod, qty, supplier, docRef, notes)
                productForEntry = null
            }
        )
    }

    // Dialog: Record Customer Order / Outflow
    productForOrder?.let { prod ->
        RecordCustomerOrderDialog(
            product = prod,
            onDismiss = { productForOrder = null },
            onConfirm = { qty, price, dni, phone, address, payment, status, notes ->
                onRecordOrder(prod, qty, price, dni, phone, address, payment, status, notes)
                productForOrder = null
            }
        )
    }

    // Dialog: Record Defect / Merma (Isolated from available stock)
    productForDefect?.let { prod ->
        RecordDefectDialog(
            product = prod,
            onDismiss = { productForDefect = null },
            onConfirm = { qty, deductFromSellable, notes ->
                onRecordDefects(prod, qty, deductFromSellable, notes)
                productForDefect = null
            }
        )
    }
}

@Composable
fun ProductItemCard(
    product: Product,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onQuickEntry: () -> Unit,
    onQuickOrder: () -> Unit,
    onQuickDefect: () -> Unit,
    onPredict: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val isLowStock = product.stockAvailable <= product.safetyStock
    val marginPercent = if (product.purchaseCost > 0) {
        ((product.salePrice - product.purchaseCost) / product.purchaseCost) * 100
    } else 0.0

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = if (isLowStock) 1.5.dp else 0.8.dp,
                color = if (isLowStock) WarmOrange else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                shape = RoundedCornerShape(16.dp)
            )
            .testTag("product_card_${product.sku}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Top row: SKU, badges, and menu
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(YolkYellow.copy(alpha = 0.2f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = product.sku,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = product.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                if (isLowStock) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(WarmOrange.copy(alpha = 0.15f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = WarmOrange,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "¡Stock Crítico!",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                ),
                                color = WarmOrange
                            )
                        }
                    }
                }

                Box {
                    IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(32.dp)) {
                        Icon(imageVector = Icons.Default.MoreVert, contentDescription = "Opciones")
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Editar Producto") },
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onEdit()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Eliminar", color = CriticalRed) },
                            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = CriticalRed) },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Product name and variants
            Text(
                text = product.name,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 2.dp)
            ) {
                Text(
                    text = "Color: ${product.color}  •  Talla: ${product.size}  •  Origen: ${product.originCountry}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Stock & Financial details
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Column {
                    Text("Stock Venta (I₀)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = "${product.stockAvailable} unids",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = if (isLowStock) WarmOrange else FreshMint
                        )
                    )
                }

                Column {
                    Text("Mermas (μ)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = "${product.defectiveUnits} unids",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    )
                }

                Column {
                    Text("P. Venta / Costo", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = "S/${product.salePrice.toInt()} (S/${product.purchaseCost.toInt()})",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                }

                Column {
                    Text("Margen", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = "+${String.format(Locale.US, "%.0f", marginPercent)}%",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = FreshMint
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Quick actions buttons
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Entrada
                OutlinedButton(
                    onClick = onQuickEntry,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(imageVector = Icons.Default.ArrowDownward, contentDescription = null, tint = FreshMint, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("+Entrada", fontSize = 11.sp, color = FreshMint, fontWeight = FontWeight.Bold)
                }

                // Venta / Salida
                OutlinedButton(
                    onClick = onQuickOrder,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1.1f)
                ) {
                    Icon(imageVector = Icons.Default.ArrowUpward, contentDescription = null, tint = WarmOrange, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("-Venta/Pedido", fontSize = 11.sp, color = WarmOrange, fontWeight = FontWeight.Bold)
                }

                // Merma
                OutlinedButton(
                    onClick = onQuickDefect,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(0.9f)
                ) {
                    Text("⚠️ Merma", fontSize = 11.sp, color = WarningAmber, fontWeight = FontWeight.Medium)
                }

                // Predecir
                Button(
                    onClick = onPredict,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = YolkYellow,
                        contentColor = Color.Black
                    ),
                    modifier = Modifier.weight(1.1f)
                ) {
                    Icon(imageVector = Icons.Default.QueryStats, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Predecir", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// Dialog: Add / Edit Product with full parameters
@Composable
fun AddEditProductDialog(
    initialProduct: Product?,
    onDismiss: () -> Unit,
    onSave: (Product) -> Unit
) {
    var sku by remember { mutableStateOf(initialProduct?.sku ?: "") }
    var name by remember { mutableStateOf(initialProduct?.name ?: "") }
    var category by remember { mutableStateOf(initialProduct?.category ?: "Calzado") }
    var color by remember { mutableStateOf(initialProduct?.color ?: "") }
    var size by remember { mutableStateOf(initialProduct?.size ?: "") }
    var purchaseCost by remember { mutableStateOf(initialProduct?.purchaseCost?.toString() ?: "35.00") }
    var salePrice by remember { mutableStateOf(initialProduct?.salePrice?.toString() ?: "89.90") }

    // STRICT RULES: Independent stockAvailable I_0 and defectiveUnits
    var stockAvailable by remember { mutableStateOf(initialProduct?.stockAvailable?.toString() ?: "50") }
    var defectiveUnits by remember { mutableStateOf(initialProduct?.defectiveUnits?.toString() ?: "0") }

    var originCountry by remember { mutableStateOf(initialProduct?.originCountry ?: "China") }
    var supplier by remember { mutableStateOf(initialProduct?.supplier ?: "") }

    // Predictive math parameters
    var safetyStock by remember { mutableStateOf(initialProduct?.safetyStock?.toString() ?: "15.0") }
    var leadTimeDays by remember { mutableStateOf(initialProduct?.leadTimeDays?.toString() ?: "20.0") }
    var baseSalesRate by remember { mutableStateOf(initialProduct?.baseSalesRate?.toString() ?: "3.0") }
    var peakSalesAmplitude by remember { mutableStateOf(initialProduct?.peakSalesAmplitude?.toString() ?: "4.5") }
    var cycleDays by remember { mutableStateOf(initialProduct?.cycleDays?.toString() ?: "7.0") }
    var notes by remember { mutableStateOf(initialProduct?.notes ?: "") }

    var showMathSection by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialProduct == null) "Nuevo Producto de Importación" else "Editar Producto",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .fillMaxWidth()
            ) {
                Text(
                    text = "INFORMACIÓN BÁSICA DEL PRODUCTO",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = YolkYellow)
                )
                Spacer(modifier = Modifier.height(4.dp))

                OutlinedTextField(
                    value = sku,
                    onValueChange = { sku = it.uppercase() },
                    label = { Text("Código SKU * (ej. IMP-ZAP-01)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("product_sku_input")
                )
                Spacer(modifier = Modifier.height(6.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre del Producto *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("product_name_input")
                )
                Spacer(modifier = Modifier.height(6.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Categoría") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = color,
                        onValueChange = { color = it },
                        label = { Text("Color") },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = size,
                        onValueChange = { size = it },
                        label = { Text("Talla (ej. M, 41)") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = originCountry,
                        onValueChange = { originCountry = it },
                        label = { Text("País de Origen") },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = purchaseCost,
                        onValueChange = { purchaseCost = it },
                        label = { Text("Costo CIF S/") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = salePrice,
                        onValueChange = { salePrice = it },
                        label = { Text("Precio Venta S/") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // STRICT SEPARATION OF SELLABLE STOCK AND DEFECTS
                Text(
                    text = "CONTROL DE INVENTARIO Y MERMAS (SEPARACIÓN ESTRICTA)",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = FreshMint)
                )
                Text(
                    text = "Las unidades para venta y mermas se gestionan por separado para no alterar I₀.",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = stockAvailable,
                        onValueChange = { stockAvailable = it },
                        label = { Text("Stock Disponible I₀ *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f).testTag("product_stock_input")
                    )
                    OutlinedTextField(
                        value = defectiveUnits,
                        onValueChange = { defectiveUnits = it },
                        label = { Text("Mermas / Defectos (μ)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f).testTag("product_defects_input")
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Predictive Parameters section
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showMathSection = !showMathSection }
                ) {
                    Text(
                        text = "PARÁMETROS DE PREDICCIÓN",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = WarmOrange)
                    )
                    Text(
                        text = if (showMathSection) "Ocultar" else "Editar",
                        style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.primary)
                    )
                }

                AnimatedVisibility(visible = showMathSection) {
                    Column(modifier = Modifier.padding(top = 4.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = safetyStock,
                                onValueChange = { safetyStock = it },
                                label = { Text("Reserva de Emergencia") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = leadTimeDays,
                                onValueChange = { leadTimeDays = it },
                                label = { Text("Tiempo de Importación") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = baseSalesRate,
                                onValueChange = { baseSalesRate = it },
                                label = { Text("Venta Diaria Regular") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = peakSalesAmplitude,
                                onValueChange = { peakSalesAmplitude = it },
                                label = { Text("Ventas en Días Pico") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))

                        OutlinedTextField(
                            value = cycleDays,
                            onValueChange = { cycleDays = it },
                            label = { Text("Frecuencia de Picos (Días)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = supplier,
                    onValueChange = { supplier = it },
                    label = { Text("Proveedor / Embarcador") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notas de importación") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (sku.isNotBlank() && name.isNotBlank()) {
                        val product = Product(
                            id = initialProduct?.id ?: 0L,
                            sku = sku.trim(),
                            name = name.trim(),
                            category = category.trim().ifBlank { "General" },
                            color = color.trim().ifBlank { "Estándar" },
                            size = size.trim().ifBlank { "Única" },
                            purchaseCost = purchaseCost.toDoubleOrNull() ?: 35.0,
                            salePrice = salePrice.toDoubleOrNull() ?: 89.9,
                            stockAvailable = stockAvailable.toIntOrNull() ?: 0,
                            defectiveUnits = defectiveUnits.toIntOrNull() ?: 0,
                            originCountry = originCountry.trim().ifBlank { "China" },
                            supplier = supplier.trim(),
                            safetyStock = safetyStock.toDoubleOrNull() ?: 15.0,
                            leadTimeDays = leadTimeDays.toDoubleOrNull() ?: 20.0,
                            baseSalesRate = baseSalesRate.toDoubleOrNull() ?: 3.0,
                            peakSalesAmplitude = peakSalesAmplitude.toDoubleOrNull() ?: 4.5,
                            cycleDays = cycleDays.toDoubleOrNull() ?: 7.0,
                            defectRateMu = initialProduct?.defectRateMu ?: 0.0,
                            notes = notes.trim(),
                            updatedAt = System.currentTimeMillis()
                        )
                        onSave(product)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = YolkYellow, contentColor = Color.Black),
                modifier = Modifier.testTag("save_product_button")
            ) {
                Text("Guardar Producto", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

// Dialog: Record Manual Entry (Import arrival)
@Composable
fun RecordEntryDialog(
    product: Product,
    onDismiss: () -> Unit,
    onConfirm: (quantity: Int, supplier: String, importRef: String, notes: String) -> Unit
) {
    var quantityText by remember { mutableStateOf("25") }
    var supplierText by remember { mutableStateOf(product.supplier) }
    var importRefText by remember { mutableStateOf("DUA / Lote 2026") }
    var notesText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Entrada de Mercadería Importada", fontWeight = FontWeight.Bold)
        },
        text = {
            Column {
                Text("Producto: ${product.name} (${product.sku})", style = MaterialTheme.typography.bodyMedium)
                Text("Stock disponible actual: ${product.stockAvailable} unids", color = FreshMint, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = quantityText,
                    onValueChange = { quantityText = it },
                    label = { Text("Cantidad que ingresa *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("entry_quantity_input")
                )
                Spacer(modifier = Modifier.height(6.dp))

                OutlinedTextField(
                    value = supplierText,
                    onValueChange = { supplierText = it },
                    label = { Text("Proveedor / Embarcador") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))

                OutlinedTextField(
                    value = importRefText,
                    onValueChange = { importRefText = it },
                    label = { Text("N° DUA / Guía de importación") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))

                OutlinedTextField(
                    value = notesText,
                    onValueChange = { notesText = it },
                    label = { Text("Observaciones de aduana / almacén") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val qty = quantityText.toIntOrNull() ?: 0
                    if (qty > 0) {
                        onConfirm(qty, supplierText, importRefText, notesText)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = FreshMint, contentColor = Color.White),
                modifier = Modifier.testTag("confirm_entry_button")
            ) {
                Text("Confirmar Entrada")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

// Dialog: Record Customer Order / Outflow
@Composable
fun RecordCustomerOrderDialog(
    product: Product,
    onDismiss: () -> Unit,
    onConfirm: (
        quantity: Int,
        unitPrice: Double,
        dni: String,
        phone: String,
        address: String,
        payment: String,
        status: String,
        notes: String
    ) -> Unit
) {
    var quantityText by remember { mutableStateOf("1") }
    var priceText by remember { mutableStateOf(product.salePrice.toString()) }
    var dniText by remember { mutableStateOf("") }
    var phoneText by remember { mutableStateOf("") }
    var addressText by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf("Yape / Plin") }
    var orderStatus by remember { mutableStateOf("Entregado") }
    var notesText by remember { mutableStateOf("") }

    val paymentOptions = listOf("Yape / Plin", "Transferencia", "Efectivo", "Tarjeta")
    val statusOptions = listOf("Entregado", "Enviado", "En Preparación", "Pendiente")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Registrar Venta / Pedido de Cliente", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text("${product.name} (${product.sku})", fontWeight = FontWeight.Bold)
                Text("Stock actual: ${product.stockAvailable} unids", color = FreshMint)
                Spacer(modifier = Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = quantityText,
                        onValueChange = { quantityText = it },
                        label = { Text("Cantidad *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f).testTag("order_quantity_input")
                    )
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it },
                        label = { Text("Precio Unitario S/") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text("DATOS DEL CLIENTE (GESTIÓN A MANO)", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = YolkYellow))
                Spacer(modifier = Modifier.height(4.dp))

                OutlinedTextField(
                    value = dniText,
                    onValueChange = { dniText = it },
                    label = { Text("DNI / RUC del Cliente *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("order_customer_dni")
                )
                Spacer(modifier = Modifier.height(6.dp))

                OutlinedTextField(
                    value = phoneText,
                    onValueChange = { phoneText = it },
                    label = { Text("Teléfono / WhatsApp *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth().testTag("order_customer_phone")
                )
                Spacer(modifier = Modifier.height(6.dp))

                OutlinedTextField(
                    value = addressText,
                    onValueChange = { addressText = it },
                    label = { Text("Dirección de Envío / Agencia (ej. Olva, Shalom) *") },
                    modifier = Modifier.fillMaxWidth().testTag("order_shipping_address")
                )
                Spacer(modifier = Modifier.height(8.dp))

                // Payment selector chips
                Text("Método de Pago", style = MaterialTheme.typography.labelSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                    items(paymentOptions) { method ->
                        val isSel = paymentMethod == method
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSel) YolkYellow else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.clickable { paymentMethod = method }
                        ) {
                            Text(
                                text = method,
                                fontSize = 11.sp,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSel) Color.Black else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                // Order Status selector chips
                Spacer(modifier = Modifier.height(6.dp))
                Text("Estado del Pedido", style = MaterialTheme.typography.labelSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                    items(statusOptions) { status ->
                        val isSel = orderStatus == status
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSel) FreshMint else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.clickable { orderStatus = status }
                        ) {
                            Text(
                                text = status,
                                fontSize = 11.sp,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = notesText,
                    onValueChange = { notesText = it },
                    label = { Text("Notas del pedido (talla, empaque, etc.)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val qty = quantityText.toIntOrNull() ?: 1
                    val pr = priceText.toDoubleOrNull() ?: product.salePrice
                    if (qty > 0) {
                        onConfirm(qty, pr, dniText, phoneText, addressText, paymentMethod, orderStatus, notesText)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = WarmOrange, contentColor = Color.White),
                modifier = Modifier.testTag("confirm_order_button")
            ) {
                Text("Registrar Venta")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

// Dialog: Record Defect / Merma
@Composable
fun RecordDefectDialog(
    product: Product,
    onDismiss: () -> Unit,
    onConfirm: (defects: Int, deductFromSellable: Boolean, notes: String) -> Unit
) {
    var defectsText by remember { mutableStateOf("1") }
    var deductFromSellable by remember { mutableStateOf(true) }
    var notesText by remember { mutableStateOf("Daño en transporte marítimo / costura defectuosa") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Registrar Merma / Unidad Defectuosa", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text("${product.name} (${product.sku})", fontWeight = FontWeight.Bold)
                Text(
                    text = "Regla de cumplimiento: Esta cantidad se registra en el campo independiente de mermas (variable μ) para el cálculo de ecuaciones diferenciales y no se suma al stock disponible.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = defectsText,
                    onValueChange = { defectsText = it },
                    label = { Text("Cantidad de unidades defectuosas *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("defect_quantity_input")
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Descontar del stock disponible actual (${product.stockAvailable})",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = deductFromSellable,
                        onCheckedChange = { deductFromSellable = it }
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = notesText,
                    onValueChange = { notesText = it },
                    label = { Text("Motivo / Detalle del defecto") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val count = defectsText.toIntOrNull() ?: 1
                    if (count > 0) {
                        onConfirm(count, deductFromSellable, notesText)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = WarningAmber, contentColor = Color.Black),
                modifier = Modifier.testTag("confirm_defect_button")
            ) {
                Text("Registrar Merma")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
