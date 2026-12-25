package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AccountingCalculator
import com.example.data.CustomerDueRow
import com.example.data.DateFilter
import com.example.data.FinancialReport
import com.example.data.Language
import com.example.data.LedgerEntry
import com.example.data.TransactionType
import com.example.ui.AppStrings
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LedgerEntryRowCard
import com.example.ui.theme.PathivaraBlue
import com.example.ui.theme.PathivaraBlueContainer
import com.example.ui.theme.PathivaraGreen
import com.example.ui.theme.PathivaraGreenContainer
import com.example.ui.theme.PathivaraRed
import com.example.ui.theme.PathivaraRedContainer
import java.util.Locale

@Composable
fun ReportScreen(
    report: FinancialReport,
    allEntries: List<LedgerEntry>,
    dateFilter: DateFilter,
    language: Language,
    strings: AppStrings,
    onDateFilterChange: (DateFilter) -> Unit,
    onEditEntry: (LedgerEntry) -> Unit,
    onRequestDeleteEntry: (LedgerEntry) -> Unit,
    onSettleCustomerDue: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeSection by remember { mutableIntStateOf(0) } // 0 = Summary, 1 = Customer Due, 2 = All Entries
    var searchQuery by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf<TransactionType?>(null) }
    var settleTarget by remember { mutableStateOf<CustomerDueRow?>(null) }

    if (settleTarget != null) {
        val target = settleTarget!!
        ConfirmActionDialog(
            title = strings.confirmSettleTitle,
            message = "${target.partyName} — ${AccountingCalculator.formatAmount(target.totalDue, language)}\n\n${strings.confirmSettleMsg}",
            confirmLabel = strings.markPaid,
            cancelLabel = strings.cancel,
            isDestructive = false,
            onConfirm = {
                onSettleCustomerDue(target.partyName, target.mobile)
                settleTarget = null
            },
            onDismiss = { settleTarget = null }
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Date Filter + Section Switcher
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        DateFilter.TODAY to strings.todayFilter,
                        DateFilter.THIS_MONTH to strings.thisMonthFilter,
                        DateFilter.ALL to strings.allFilter
                    ).forEach { (filter, label) ->
                        val selected = dateFilter == filter
                        FilterChip(
                            selected = selected,
                            onClick = { onDateFilterChange(filter) },
                            label = { Text(label, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PathivaraGreenContainer,
                                selectedLabelColor = PathivaraGreen
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("filter_${filter.name.lowercase()}")
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SectionTabChip(
                        label = strings.reportSummaryTab,
                        selected = activeSection == 0,
                        onClick = { activeSection = 0 },
                        testTag = "report_tab_summary"
                    )
                    SectionTabChip(
                        label = "${strings.reportDueTab} (${report.customerDues.size})",
                        selected = activeSection == 1,
                        onClick = { activeSection = 1 },
                        testTag = "report_tab_due"
                    )
                    SectionTabChip(
                        label = "${strings.reportAllEntriesTab} (${allEntries.size})",
                        selected = activeSection == 2,
                        onClick = { activeSection = 2 },
                        testTag = "report_tab_all"
                    )
                }
            }
        }

        when (activeSection) {
            0 -> SummaryReportContent(report = report, language = language, strings = strings)
            1 -> CustomerDueContent(
                dues = report.customerDues,
                language = language,
                strings = strings,
                onSettleClick = { settleTarget = it }
            )
            else -> AllEntriesTableContent(
                allEntries = allEntries,
                dateFilter = dateFilter,
                searchQuery = searchQuery,
                typeFilter = typeFilter,
                language = language,
                strings = strings,
                onSearchChange = { searchQuery = it },
                onTypeFilterChange = { typeFilter = it },
                onEditEntry = onEditEntry,
                onRequestDeleteEntry = onRequestDeleteEntry
            )
        }
    }
}

@Composable
private fun SectionTabChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        modifier = Modifier
            .height(48.dp)
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) PathivaraGreen else MaterialTheme.colorScheme.surfaceVariant
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SummaryReportContent(
    report: FinancialReport,
    language: Language,
    strings: AppStrings
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Profit & Loss Card
        item {
            val isProfit = report.netProfit >= 0.0
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.5.dp, if (isProfit) PathivaraGreen else PathivaraRed)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = strings.profitAndLoss,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    ReportLineRow(strings.salesReport, AccountingCalculator.formatAmount(report.sales.totalAmount, language), PathivaraGreen)
                    ReportLineRow("− ${strings.purchaseReport}", AccountingCalculator.formatAmount(report.purchases.totalAmount, language), PathivaraBlue)
                    ReportLineRow("− ${strings.expenseReport}", AccountingCalculator.formatAmount(report.expenses.totalAmount, language), PathivaraRed)
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isProfit) strings.netProfit else "${strings.netProfit} (${strings.cashLossLabel})",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = AccountingCalculator.formatAmount(report.netProfit, language),
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = if (isProfit) PathivaraGreen else PathivaraRed
                            ),
                            modifier = Modifier.testTag("report_net_profit")
                        )
                    }
                }
            }
        }

        // Sales Report Summary
        item {
            TypeSummaryCard(
                title = strings.salesReport,
                count = report.sales.count,
                total = report.sales.totalAmount,
                paid = report.sales.totalPaid,
                due = report.sales.totalDue,
                accent = PathivaraGreen,
                tint = PathivaraGreenContainer,
                language = language,
                strings = strings
            )
        }

        // Purchase Report Summary
        item {
            TypeSummaryCard(
                title = strings.purchaseReport,
                count = report.purchases.count,
                total = report.purchases.totalAmount,
                paid = report.purchases.totalPaid,
                due = report.purchases.totalDue,
                accent = PathivaraBlue,
                tint = PathivaraBlueContainer,
                language = language,
                strings = strings
            )
        }

        // Expense Report Summary
        item {
            TypeSummaryCard(
                title = strings.expenseReport,
                count = report.expenses.count,
                total = report.expenses.totalAmount,
                paid = report.expenses.totalPaid,
                due = report.expenses.totalDue,
                accent = PathivaraRed,
                tint = PathivaraRedContainer,
                language = language,
                strings = strings
            )
        }

        // Balance Sheet Card
        item {
            val bs = report.balanceSheet
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.AccountBalance, contentDescription = null, tint = PathivaraGreen)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.balanceSheet,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    Text(
                        text = strings.assets,
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = PathivaraGreen,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    ReportLineRow(strings.stockValue, AccountingCalculator.formatAmount(bs.stockValue, language))
                    ReportLineRow(strings.customerDue, AccountingCalculator.formatAmount(bs.customerDue, language))
                    ReportLineRow(strings.cashInHand, AccountingCalculator.formatAmount(bs.cashInHand, language))
                    ReportLineRow(
                        label = strings.totalAssets,
                        value = AccountingCalculator.formatAmount(bs.totalAssets, language),
                        valueColor = PathivaraGreen,
                        bold = true
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                    Text(
                        text = "${strings.liabilities} & ${strings.capitalAndProfit}",
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = PathivaraBlue,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    ReportLineRow(strings.supplierDue, AccountingCalculator.formatAmount(bs.supplierDue, language), PathivaraRed)
                    ReportLineRow(strings.capitalLabel, AccountingCalculator.formatAmount(bs.capitalBalance, language))
                    ReportLineRow(
                        strings.netProfit,
                        AccountingCalculator.formatAmount(bs.netProfit, language),
                        if (bs.netProfit >= 0.0) PathivaraGreen else PathivaraRed
                    )
                    ReportLineRow(
                        label = "${strings.liabilities} + ${strings.capitalAndProfit}",
                        value = AccountingCalculator.formatAmount(bs.totalLiabilitiesAndEquity, language),
                        valueColor = PathivaraBlue,
                        bold = true
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }
    }
}

@Composable
private fun TypeSummaryCard(
    title: String,
    count: Int,
    total: Double,
    paid: Double,
    due: Double,
    accent: Color,
    tint: Color,
    language: Language,
    strings: AppStrings
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = accent)
                )
                Surface(shape = RoundedCornerShape(8.dp), color = tint) {
                    Text(
                        text = "$count ${strings.billsCount}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, color = accent),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            ReportLineRow(strings.total, AccountingCalculator.formatAmount(total, language), accent, bold = true)
            ReportLineRow(strings.paid, AccountingCalculator.formatAmount(paid, language), PathivaraGreen)
            ReportLineRow(strings.due, AccountingCalculator.formatAmount(due, language), if (due > 0.0) PathivaraRed else MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ReportLineRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    bold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurface
            ),
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
                color = valueColor
            )
        )
    }
}

@Composable
private fun CustomerDueContent(
    dues: List<CustomerDueRow>,
    language: Language,
    strings: AppStrings,
    onSettleClick: (CustomerDueRow) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (dues.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.People,
                    title = strings.noCustomerDues,
                    subtitle = strings.customerDueList
                )
            }
        } else {
            items(dues, key = { "${it.partyName}|${it.mobile}" }) { dueRow ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, PathivaraRed.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = dueRow.partyName,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (dueRow.mobile.isNotBlank()) {
                                Text(
                                    text = dueRow.mobile,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                            Text(
                                text = "${dueRow.billCount} ${strings.billsCount} • ${dueRow.lastDateIso}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = AccountingCalculator.formatAmount(dueRow.totalDue, language),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = PathivaraRed
                                )
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Button(
                                onClick = { onSettleClick(dueRow) },
                                colors = ButtonDefaults.buttonColors(containerColor = PathivaraGreen),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.markPaid, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(14.dp)) }
    }
}

@Composable
private fun AllEntriesTableContent(
    allEntries: List<LedgerEntry>,
    dateFilter: DateFilter,
    searchQuery: String,
    typeFilter: TransactionType?,
    language: Language,
    strings: AppStrings,
    onSearchChange: (String) -> Unit,
    onTypeFilterChange: (TransactionType?) -> Unit,
    onEditEntry: (LedgerEntry) -> Unit,
    onRequestDeleteEntry: (LedgerEntry) -> Unit
) {
    val filtered = remember(allEntries, dateFilter, searchQuery, typeFilter) {
        val byDate = AccountingCalculator.filterEntriesByDate(allEntries, dateFilter)
        val byType = if (typeFilter == null) byDate else byDate.filter { it.transactionType == typeFilter }
        if (searchQuery.isBlank()) byType
        else {
            val q = searchQuery.trim().lowercase(Locale.ROOT)
            byType.filter {
                it.partyName.lowercase(Locale.ROOT).contains(q) ||
                    it.itemName.lowercase(Locale.ROOT).contains(q) ||
                    it.mobile.contains(q) ||
                    it.dateIso.contains(q) ||
                    it.type.lowercase(Locale.ROOT).contains(q)
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text(strings.searchHint) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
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
                    .testTag("all_entries_search")
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = typeFilter == null,
                    onClick = { onTypeFilterChange(null) },
                    label = { Text(strings.allFilter) },
                    modifier = Modifier.height(48.dp)
                )
                FilterChip(
                    selected = typeFilter == TransactionType.BIKRI,
                    onClick = { onTypeFilterChange(TransactionType.BIKRI) },
                    label = { Text(strings.navBikri) },
                    modifier = Modifier.height(48.dp)
                )
                FilterChip(
                    selected = typeFilter == TransactionType.KHARID,
                    onClick = { onTypeFilterChange(TransactionType.KHARID) },
                    label = { Text(strings.navKharid) },
                    modifier = Modifier.height(48.dp)
                )
                FilterChip(
                    selected = typeFilter == TransactionType.KHARCHA,
                    onClick = { onTypeFilterChange(TransactionType.KHARCHA) },
                    label = { Text(strings.kharchaLabel) },
                    modifier = Modifier.height(48.dp)
                )
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.ReceiptLong,
                    title = strings.noEntriesYet,
                    subtitle = strings.tapQuickButtonTip
                )
            }
        } else {
            items(filtered, key = { it.id }) { entry ->
                LedgerEntryRowCard(
                    entry = entry,
                    language = language,
                    strings = strings,
                    onEdit = { onEditEntry(entry) },
                    onDelete = { onRequestDeleteEntry(entry) }
                )
            }
        }
        item { Spacer(modifier = Modifier.height(14.dp)) }
    }
}
