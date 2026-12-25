package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AccountingCalculator
import com.example.data.CatalogItem
import com.example.data.Language
import com.example.data.StockRow
import com.example.ui.AppStrings
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.PathivaraGoldContainer
import com.example.ui.theme.PathivaraGreen
import com.example.ui.theme.PathivaraGreenContainer
import com.example.ui.theme.PathivaraOnGoldContainer
import com.example.ui.theme.PathivaraRed
import com.example.ui.theme.PathivaraRedContainer
import java.util.Locale

@Composable
fun StockScreen(
    stockRows: List<StockRow>,
    language: Language,
    strings: AppStrings,
    onSaveCatalogItem: (CatalogItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var editingItem by remember { mutableStateOf<CatalogItem?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val totalStockValue = remember(stockRows) { stockRows.sumOf { it.stockValue } }
    val lowStockCount = remember(stockRows) { stockRows.count { it.isLowStock } }

    val filtered = remember(stockRows, searchQuery) {
        if (searchQuery.isBlank()) stockRows
        else {
            val q = searchQuery.trim().lowercase(Locale.ROOT)
            stockRows.filter { it.item.name.lowercase(Locale.ROOT).contains(q) }
        }
    }

    if (editingItem != null || showAddDialog) {
        CatalogItemEditDialog(
            initial = editingItem,
            strings = strings,
            onSave = { item ->
                onSaveCatalogItem(item)
                editingItem = null
                showAddDialog = false
            },
            onDismiss = {
                editingItem = null
                showAddDialog = false
            }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Summary Banner
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.stockValue,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                            Text(
                                text = AccountingCalculator.formatAmount(totalStockValue, language),
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = PathivaraGreen
                                )
                            )
                        }
                        if (lowStockCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = PathivaraRedContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Filled.WarningAmber,
                                        contentDescription = null,
                                        tint = PathivaraRed,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "$lowStockCount ${strings.lowStockAlerts}",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = PathivaraRed,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Button(
                        onClick = { showAddDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PathivaraGreen),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("stock_add_item_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.addItemBtn, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Search Field
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(strings.searchHint) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = strings.clearForm)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("stock_search_input")
            )
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.Inventory2,
                    title = strings.stockItemsTitle,
                    subtitle = strings.addItemBtn
                )
            }
        } else {
            items(filtered, key = { it.item.id }) { row ->
                StockItemCard(
                    row = row,
                    language = language,
                    strings = strings,
                    onEdit = { editingItem = row.item }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }
    }
}

@Composable
private fun StockItemCard(
    row: StockRow,
    language: Language,
    strings: AppStrings,
    onEdit: () -> Unit
) {
    val isLow = row.isLowStock
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isLow) PathivaraRedContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = if (isLow) 1.5.dp else 1.dp,
            color = if (isLow) PathivaraRed.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = row.item.name,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isLow) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = PathivaraRed
                            ) {
                                Text(
                                    text = strings.lowStock,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = MaterialTheme.colorScheme.onError,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    ),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        } else if (row.item.isService) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = PathivaraGoldContainer
                            ) {
                                Text(
                                    text = "SVC",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = PathivaraOnGoldContainer,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    ),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "${strings.purchasedLabel}: ${AccountingCalculator.formatNumber(row.purchasedQty)}  •  ${strings.soldLabel}: ${AccountingCalculator.formatNumber(row.soldQty)}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("edit_stock_${row.item.id}")
                ) {
                    Icon(
                        Icons.Filled.Edit,
                        contentDescription = strings.edit,
                        tint = PathivaraGreen,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricCol(
                    label = strings.currentQty,
                    value = AccountingCalculator.formatNumber(row.currentQty),
                    valueColor = if (isLow) PathivaraRed else PathivaraGreen,
                    modifier = Modifier.weight(1f)
                )
                MetricCol(
                    label = strings.savedRate,
                    value = AccountingCalculator.formatAmount(row.item.rate, language),
                    valueColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1.2f)
                )
                MetricCol(
                    label = strings.value,
                    value = AccountingCalculator.formatAmount(row.stockValue, language),
                    valueColor = PathivaraGreen,
                    alignment = Alignment.End,
                    modifier = Modifier.weight(1.3f)
                )
            }
        }
    }
}

@Composable
private fun MetricCol(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    alignment: Alignment.Horizontal = Alignment.Start
) {
    Column(modifier = modifier, horizontalAlignment = alignment) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                color = valueColor
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CatalogItemEditDialog(
    initial: CatalogItem?,
    strings: AppStrings,
    onSave: (CatalogItem) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var rateText by remember { mutableStateOf(initial?.let { AccountingCalculator.formatPlainInput(it.rate) } ?: "") }
    var openingText by remember { mutableStateOf(initial?.let { AccountingCalculator.formatPlainInput(it.openingQty) } ?: "0") }
    var lowLimitText by remember { mutableStateOf(initial?.let { AccountingCalculator.formatPlainInput(it.lowStockThreshold) } ?: "5") }
    var isService by remember { mutableStateOf(initial?.isService ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) strings.addItemBtn else strings.editItemTitle,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.newItemNameLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = rateText,
                    onValueChange = { rateText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text(strings.rate) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = openingText,
                    onValueChange = { openingText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == '-' } },
                    label = { Text(strings.openingStock) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = lowLimitText,
                    onValueChange = { lowLimitText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text(strings.lowStockLimit) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = isService,
                        onCheckedChange = { isService = it }
                    )
                    Text(strings.serviceNoStock, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = name.trim()
                    if (cleanName.isNotEmpty()) {
                        onSave(
                            CatalogItem(
                                id = initial?.id ?: 0L,
                                name = cleanName,
                                rate = rateText.toDoubleOrNull() ?: 0.0,
                                openingQty = openingText.toDoubleOrNull() ?: 0.0,
                                lowStockThreshold = lowLimitText.toDoubleOrNull() ?: 5.0,
                                isService = isService
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = PathivaraGreen)
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}
