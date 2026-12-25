package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.MoneyOff
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AccountingCalculator
import com.example.data.DashboardMetrics
import com.example.data.Language
import com.example.data.LedgerEntry
import com.example.data.TransactionType
import com.example.ui.AppStrings
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LedgerEntryRowCard
import com.example.ui.theme.PathivaraBlue
import com.example.ui.theme.PathivaraBlueContainer
import com.example.ui.theme.PathivaraGoldContainer
import com.example.ui.theme.PathivaraGreen
import com.example.ui.theme.PathivaraGreenContainer
import com.example.ui.theme.PathivaraOnGoldContainer
import com.example.ui.theme.PathivaraRed
import com.example.ui.theme.PathivaraRedContainer

@Composable
fun DashboardScreen(
    metrics: DashboardMetrics,
    recentEntries: List<LedgerEntry>,
    language: Language,
    strings: AppStrings,
    onQuickEntry: (TransactionType) -> Unit,
    onViewAllReports: () -> Unit,
    onOpenStock: () -> Unit,
    onBackupClick: () -> Unit,
    onRestoreClick: () -> Unit,
    onEditEntry: (LedgerEntry) -> Unit,
    onRequestDeleteEntry: (LedgerEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Quick Action Big Buttons
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings.quickActions,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickActionButton(
                        label = strings.addBikri,
                        icon = Icons.Filled.PointOfSale,
                        containerColor = PathivaraGreen,
                        onClick = { onQuickEntry(TransactionType.BIKRI) },
                        testTag = "quick_bikri_button",
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionButton(
                        label = strings.addKharid,
                        icon = Icons.Filled.AddShoppingCart,
                        containerColor = PathivaraBlue,
                        onClick = { onQuickEntry(TransactionType.KHARID) },
                        testTag = "quick_kharid_button",
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionButton(
                        label = strings.addKharcha,
                        icon = Icons.Filled.MoneyOff,
                        containerColor = PathivaraRed,
                        onClick = { onQuickEntry(TransactionType.KHARCHA) },
                        testTag = "quick_kharcha_button",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // KPI Grid (2 columns, high contrast big typography)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        title = strings.todaySales,
                        value = AccountingCalculator.formatAmount(metrics.todaySales, language),
                        icon = Icons.Filled.PointOfSale,
                        accent = PathivaraGreen,
                        tintBg = PathivaraGreenContainer,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = strings.todayPurchase,
                        value = AccountingCalculator.formatAmount(metrics.todayPurchase, language),
                        icon = Icons.Filled.AddShoppingCart,
                        accent = PathivaraBlue,
                        tintBg = PathivaraBlueContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        title = strings.todayExpense,
                        value = AccountingCalculator.formatAmount(metrics.todayExpense, language),
                        icon = Icons.Filled.MoneyOff,
                        accent = PathivaraRed,
                        tintBg = PathivaraRedContainer,
                        modifier = Modifier.weight(1f)
                    )
                    val isProfitPositive = metrics.todayProfit >= 0.0
                    KpiCard(
                        title = strings.profit,
                        value = AccountingCalculator.formatAmount(metrics.todayProfit, language),
                        icon = Icons.Filled.TrendingUp,
                        accent = if (isProfitPositive) PathivaraGreen else PathivaraRed,
                        tintBg = if (isProfitPositive) PathivaraGreenContainer else PathivaraRedContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        title = strings.totalDue,
                        value = AccountingCalculator.formatAmount(metrics.totalDue, language),
                        icon = Icons.Filled.AccountBalanceWallet,
                        accent = if (metrics.totalDue > 0.0) PathivaraRed else PathivaraGreen,
                        tintBg = if (metrics.totalDue > 0.0) PathivaraRedContainer else PathivaraGreenContainer,
                        onClick = onViewAllReports,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = strings.stockValue,
                        value = AccountingCalculator.formatAmount(metrics.totalStockValue, language),
                        icon = Icons.Filled.Inventory2,
                        accent = PathivaraOnGoldContainer,
                        tintBg = PathivaraGoldContainer,
                        badgeText = if (metrics.lowStockCount > 0) "${metrics.lowStockCount} ${strings.lowStockAlerts}" else null,
                        onClick = onOpenStock,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Offline Backup & Restore Controls
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = strings.dataSafetyTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = strings.dataSafetySubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onBackupClick,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PathivaraGreen),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("backup_button")
                        ) {
                            Icon(Icons.Filled.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.backup, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = onRestoreClick,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.5.dp, PathivaraGreen),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("restore_button")
                        ) {
                            Icon(
                                Icons.Filled.Restore,
                                contentDescription = null,
                                tint = PathivaraGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                strings.restore,
                                color = PathivaraGreen,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Recent Entries Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.recentEntries,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                TextButton(
                    onClick = onViewAllReports,
                    modifier = Modifier.testTag("view_all_entries_button")
                ) {
                    Text(strings.viewAll, color = PathivaraGreen, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = PathivaraGreen,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        if (recentEntries.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.ReceiptLong,
                    title = strings.noEntriesYet,
                    subtitle = strings.tapQuickButtonTip
                )
            }
        } else {
            items(recentEntries.take(6), key = { it.id }) { entry ->
                LedgerEntryRowCard(
                    entry = entry,
                    language = language,
                    strings = strings,
                    onEdit = { onEditEntry(entry) },
                    onDelete = { onRequestDeleteEntry(entry) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun QuickActionButton(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = containerColor, contentColor = Color.White),
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 12.dp),
        modifier = modifier
            .height(62.dp)
            .testTag(testTag)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    tintBg: Color,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
    onClick: (() -> Unit)? = null
) {
    Card(
        modifier = modifier.let { base ->
            if (onClick != null) base.clickable(onClick = onClick) else base
        },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = tintBg,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                if (badgeText != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = PathivaraRedContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.WarningAmber,
                                contentDescription = null,
                                tint = PathivaraRed,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = PathivaraRed,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    fontSize = 19.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
