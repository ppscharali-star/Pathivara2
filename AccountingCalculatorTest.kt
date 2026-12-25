package com.example

import com.example.data.AccountingCalculator
import com.example.data.CatalogItem
import com.example.data.DateFilter
import com.example.data.LedgerEntry
import com.example.data.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountingCalculatorTest {

    @Test
    fun totalAndDueCalculation_isExact() {
        val total = AccountingCalculator.calculateTotal(qty = 4.0, rate = 150.0, discount = 50.0)
        assertEquals(550.0, total, 0.001)
        assertEquals(150.0, AccountingCalculator.calculateDue(total, 400.0), 0.001)
        assertEquals(0.0, AccountingCalculator.calculateTotal(1.0, 50.0, 100.0), 0.001)
    }

    @Test
    fun stockAndReports_balanceCorrectly() {
        val items = listOf(
            CatalogItem(id = 1, name = "Photo Frame", rate = 350.0, openingQty = 0.0, lowStockThreshold = 5.0),
            CatalogItem(id = 2, name = "Passport Photo", rate = 150.0, openingQty = 0.0, lowStockThreshold = 5.0)
        )
        val entries = listOf(
            LedgerEntry(
                id = 1, type = TransactionType.KHARID.key, dateIso = "2026-12-24",
                partyName = "Kathmandu Frames", mobile = "9800000001",
                itemName = "Photo Frame", qty = 10.0, rate = 200.0, discount = 0.0,
                total = 2000.0, paid = 1200.0, due = 800.0
            ),
            LedgerEntry(
                id = 2, type = TransactionType.BIKRI.key, dateIso = "2026-12-24",
                partyName = "Sita Sharma", mobile = "9800000002",
                itemName = "Photo Frame", qty = 3.0, rate = 350.0, discount = 50.0,
                total = 1000.0, paid = 600.0, due = 400.0
            ),
            LedgerEntry(
                id = 3, type = TransactionType.KHARCHA.key, dateIso = "2026-12-24",
                partyName = "Electricity", mobile = "",
                itemName = "Shop Bill", qty = 1.0, rate = 300.0, discount = 0.0,
                total = 300.0, paid = 300.0, due = 0.0
            )
        )

        val stock = AccountingCalculator.computeStockRows(items, entries)
        val frameStock = stock.first { it.item.name == "Photo Frame" }
        assertEquals(7.0, frameStock.currentQty, 0.001)
        assertEquals(2450.0, frameStock.stockValue, 0.001)
        assertFalse(frameStock.isLowStock)

        val passportStock = stock.first { it.item.name == "Passport Photo" }
        assertEquals(0.0, passportStock.currentQty, 0.001)
        assertTrue(passportStock.isLowStock)

        val report = AccountingCalculator.computeReport(entries, stock, DateFilter.TODAY, today = "2026-12-24")
        assertEquals(1000.0, report.sales.totalAmount, 0.001)
        assertEquals(2000.0, report.purchases.totalAmount, 0.001)
        assertEquals(300.0, report.expenses.totalAmount, 0.001)
        assertEquals(-1300.0, report.netProfit, 0.001)
        assertEquals(1, report.customerDues.size)
        assertEquals("Sita Sharma", report.customerDues.first().partyName)
        assertEquals(400.0, report.customerDues.first().totalDue, 0.001)

        // Balance sheet equation: Assets == Liabilities + Capital + Profit
        assertEquals(
            report.balanceSheet.totalAssets,
            report.balanceSheet.totalLiabilitiesAndEquity,
            0.001
        )
    }
}
