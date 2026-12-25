package com.example.data

import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max

object AccountingCalculator {

    private val isoFormat: SimpleDateFormat
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private val currencyFormat: DecimalFormat
        get() = DecimalFormat("#,##,##0.##")

    fun todayIso(): String = isoFormat.format(Date())

    fun currentMonthPrefix(): String = todayIso().take(7)

    fun calculateTotal(qty: Double, rate: Double, discount: Double): Double {
        return max(0.0, (qty * rate) - discount)
    }

    fun calculateDue(total: Double, paid: Double): Double {
        return total - paid
    }

    fun formatAmount(amount: Double, language: Language): String {
        val prefix = if (language == Language.NE) "रु. " else "Rs. "
        val sign = if (amount < -0.004) "-" else ""
        val formatted = formatNumber(abs(amount))
        return "$sign$prefix$formatted"
    }

    fun formatNumber(value: Double): String {
        // Use standard grouping for reliable readability across devices
        val rounded = if (abs(value - value.toLong().toDouble()) < 0.005) {
            value.toLong().toDouble()
        } else {
            value
        }
        return DecimalFormat("#,##0.##").format(rounded)
    }

    fun formatPlainInput(value: Double): String {
        return if (abs(value - value.toLong().toDouble()) < 0.0001) {
            value.toLong().toString()
        } else {
            DecimalFormat("0.##").format(value)
        }
    }

    fun filterEntriesByDate(entries: List<LedgerEntry>, filter: DateFilter, today: String = todayIso()): List<LedgerEntry> {
        val monthPrefix = today.take(7)
        return when (filter) {
            DateFilter.TODAY -> entries.filter { it.dateIso == today }
            DateFilter.THIS_MONTH -> entries.filter { it.dateIso.startsWith(monthPrefix) }
            DateFilter.ALL -> entries
        }
    }

    fun computeStockRows(
        items: List<CatalogItem>,
        entries: List<LedgerEntry>
    ): List<StockRow> {
        val purchasedByItem = mutableMapOf<String, Double>()
        val soldByItem = mutableMapOf<String, Double>()

        for (entry in entries) {
            val key = entry.itemName.trim().lowercase(Locale.ROOT)
            if (key.isEmpty()) continue
            when (entry.transactionType) {
                TransactionType.KHARID -> {
                    purchasedByItem[key] = (purchasedByItem[key] ?: 0.0) + entry.qty
                }
                TransactionType.BIKRI -> {
                    soldByItem[key] = (soldByItem[key] ?: 0.0) + entry.qty
                }
                TransactionType.KHARCHA -> Unit
            }
        }

        return items.sortedBy { it.name.lowercase(Locale.ROOT) }.map { item ->
            val key = item.name.trim().lowercase(Locale.ROOT)
            val purchased = purchasedByItem[key] ?: 0.0
            val sold = soldByItem[key] ?: 0.0
            val current = item.openingQty + purchased - sold
            val value = max(0.0, current) * item.rate
            val isLow = !item.isService && current <= item.lowStockThreshold
            StockRow(
                item = item,
                purchasedQty = purchased,
                soldQty = sold,
                currentQty = current,
                stockValue = value,
                isLowStock = isLow
            )
        }
    }

    fun computeDashboard(
        entries: List<LedgerEntry>,
        stockRows: List<StockRow>,
        today: String = todayIso()
    ): DashboardMetrics {
        val todayEntries = entries.filter { it.dateIso == today }
        val todaySales = todayEntries.filter { it.transactionType == TransactionType.BIKRI }.sumOf { it.total }
        val todayPurchase = todayEntries.filter { it.transactionType == TransactionType.KHARID }.sumOf { it.total }
        val todayExpense = todayEntries.filter { it.transactionType == TransactionType.KHARCHA }.sumOf { it.total }
        val totalCustomerDue = entries
            .filter { it.transactionType == TransactionType.BIKRI && it.due > 0.005 }
            .sumOf { it.due }
        val stockValue = stockRows.sumOf { it.stockValue }
        val lowStockCount = stockRows.count { it.isLowStock }

        return DashboardMetrics(
            todaySales = todaySales,
            todayPurchase = todayPurchase,
            todayExpense = todayExpense,
            todayProfit = todaySales - todayPurchase - todayExpense,
            totalDue = totalCustomerDue,
            totalStockValue = stockValue,
            lowStockCount = lowStockCount
        )
    }

    fun computeReport(
        allEntries: List<LedgerEntry>,
        stockRows: List<StockRow>,
        filter: DateFilter,
        today: String = todayIso()
    ): FinancialReport {
        val filtered = filterEntriesByDate(allEntries, filter, today)
        val salesSummary = summarize(filtered.filter { it.transactionType == TransactionType.BIKRI })
        val purchaseSummary = summarize(filtered.filter { it.transactionType == TransactionType.KHARID })
        val expenseSummary = summarize(filtered.filter { it.transactionType == TransactionType.KHARCHA })
        val netProfit = salesSummary.totalAmount - purchaseSummary.totalAmount - expenseSummary.totalAmount

        // Balance sheet uses overall live position across all recorded transactions
        val allSales = summarize(allEntries.filter { it.transactionType == TransactionType.BIKRI })
        val allPurchases = summarize(allEntries.filter { it.transactionType == TransactionType.KHARID })
        val allExpenses = summarize(allEntries.filter { it.transactionType == TransactionType.KHARCHA })

        val totalStockValue = stockRows.sumOf { it.stockValue }
        val customerDue = max(0.0, allSales.totalDue)
        val supplierDue = max(0.0, allPurchases.totalDue)
        val cashInHand = allSales.totalPaid - allPurchases.totalPaid - allExpenses.totalPaid
        val totalAssets = totalStockValue + customerDue + cashInHand
        val overallProfit = allSales.totalAmount - allPurchases.totalAmount - allExpenses.totalAmount
        val capitalBalance = totalAssets - supplierDue - overallProfit

        val balanceSheet = BalanceSheet(
            stockValue = totalStockValue,
            customerDue = customerDue,
            cashInHand = cashInHand,
            totalAssets = totalAssets,
            supplierDue = supplierDue,
            netProfit = overallProfit,
            capitalBalance = capitalBalance,
            totalLiabilitiesAndEquity = supplierDue + capitalBalance + overallProfit
        )

        val customerDues = allEntries
            .filter { it.transactionType == TransactionType.BIKRI && it.due > 0.005 }
            .groupBy { entry ->
                val nameKey = entry.partyName.trim().lowercase(Locale.ROOT).ifEmpty { "walk-in" }
                "$nameKey|${entry.mobile.trim()}"
            }
            .values
            .map { group ->
                val displayName = group.firstOrNull { it.partyName.isNotBlank() }?.partyName ?: "Cash / Walk-in"
                val displayMobile = group.firstOrNull { it.mobile.isNotBlank() }?.mobile ?: ""
                CustomerDueRow(
                    partyName = displayName,
                    mobile = displayMobile,
                    totalAmount = group.sumOf { it.total },
                    totalPaid = group.sumOf { it.paid },
                    totalDue = group.sumOf { it.due },
                    billCount = group.size,
                    lastDateIso = group.maxOfOrNull { it.dateIso } ?: today
                )
            }
            .sortedByDescending { it.totalDue }

        return FinancialReport(
            sales = salesSummary,
            purchases = purchaseSummary,
            expenses = expenseSummary,
            netProfit = netProfit,
            balanceSheet = balanceSheet,
            customerDues = customerDues
        )
    }

    private fun summarize(list: List<LedgerEntry>): TypeReportSummary {
        return TypeReportSummary(
            count = list.size,
            totalAmount = list.sumOf { it.total },
            totalPaid = list.sumOf { it.paid },
            totalDue = list.sumOf { max(0.0, it.due) }
        )
    }
}
