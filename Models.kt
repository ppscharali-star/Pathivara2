package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class Language(val code: String) {
    EN("en"),
    NE("ne")
}

enum class TransactionType(val key: String) {
    BIKRI("BIKRI"),     // Sales
    KHARID("KHARID"),   // Purchase
    KHARCHA("KHARCHA"); // Expense

    companion object {
        fun fromKey(key: String): TransactionType =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: BIKRI
    }
}

enum class DateFilter {
    TODAY,
    THIS_MONTH,
    ALL
}

enum class AppTab {
    DASHBOARD,
    KHARID,
    BIKRI,
    STOCK,
    REPORT
}

@Entity(
    tableName = "catalog_items",
    indices = [Index(value = ["name"], unique = true)]
)
data class CatalogItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val rate: Double,
    val openingQty: Double = 0.0,
    val lowStockThreshold: Double = 5.0,
    val isService: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "ledger_entries",
    indices = [Index(value = ["dateIso"]), Index(value = ["type"]), Index(value = ["itemName"])]
)
data class LedgerEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,          // BIKRI | KHARID | KHARCHA
    val dateIso: String,       // YYYY-MM-DD
    val partyName: String,
    val mobile: String,
    val itemName: String,
    val qty: Double,
    val rate: Double,
    val discount: Double,
    val total: Double,
    val paid: Double,
    val due: Double,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    val transactionType: TransactionType
        get() = TransactionType.fromKey(type)
}

data class StockRow(
    val item: CatalogItem,
    val purchasedQty: Double,
    val soldQty: Double,
    val currentQty: Double,
    val stockValue: Double,
    val isLowStock: Boolean
)

data class CustomerDueRow(
    val partyName: String,
    val mobile: String,
    val totalAmount: Double,
    val totalPaid: Double,
    val totalDue: Double,
    val billCount: Int,
    val lastDateIso: String
)

data class TypeReportSummary(
    val count: Int,
    val totalAmount: Double,
    val totalPaid: Double,
    val totalDue: Double
)

data class BalanceSheet(
    val stockValue: Double,
    val customerDue: Double,
    val cashInHand: Double,
    val totalAssets: Double,
    val supplierDue: Double,
    val netProfit: Double,
    val capitalBalance: Double,
    val totalLiabilitiesAndEquity: Double
)

data class FinancialReport(
    val sales: TypeReportSummary,
    val purchases: TypeReportSummary,
    val expenses: TypeReportSummary,
    val netProfit: Double,
    val balanceSheet: BalanceSheet,
    val customerDues: List<CustomerDueRow>
)

data class DashboardMetrics(
    val todaySales: Double,
    val todayPurchase: Double,
    val todayExpense: Double,
    val todayProfit: Double,
    val totalDue: Double,
    val totalStockValue: Double,
    val lowStockCount: Int
)

data class BackupPayload(
    val version: Int = 1,
    val exportedAt: Long,
    val items: List<CatalogItem>,
    val entries: List<LedgerEntry>
)
