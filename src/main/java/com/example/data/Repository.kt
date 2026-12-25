package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class AccountingRepository(
    context: Context,
    private val itemDao: CatalogItemDao,
    private val entryDao: LedgerEntryDao
) {
    private val prefs = context.getSharedPreferences("pathivara_prefs", Context.MODE_PRIVATE)

    val allItems: Flow<List<CatalogItem>> = itemDao.observeAll()
    val allEntries: Flow<List<LedgerEntry>> = entryDao.observeAll()

    fun getSavedLanguage(): Language {
        val code = prefs.getString("language", Language.EN.code) ?: Language.EN.code
        return if (code == Language.NE.code) Language.NE else Language.EN
    }

    fun saveLanguage(language: Language) {
        prefs.edit().putString("language", language.code).apply()
    }

    suspend fun ensureDefaultItemsLoaded() = withContext(Dispatchers.IO) {
        val current = itemDao.getAllOnce()
        if (current.isEmpty()) {
            itemDao.insertAll(PathivaraDatabase.DEFAULT_SERVICES)
        }
    }

    /**
     * Saves or updates a ledger entry and ALWAYS auto-saves the item/service name and rate.
     * If the item already exists with a different rate, its saved rate is updated automatically.
     */
    suspend fun saveEntryWithAutoItem(entry: LedgerEntry, isUpdate: Boolean) = withContext(Dispatchers.IO) {
        val cleanName = entry.itemName.trim()
        if (cleanName.isNotEmpty() && entry.transactionType != TransactionType.KHARCHA) {
            val existing = itemDao.findByNameIgnoreCase(cleanName)
            if (existing == null) {
                itemDao.insert(
                    CatalogItem(
                        name = cleanName,
                        rate = entry.rate,
                        openingQty = 0.0,
                        lowStockThreshold = 5.0,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            } else if (existing.rate != entry.rate && entry.rate >= 0.0) {
                itemDao.update(
                    existing.copy(
                        rate = entry.rate,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
        } else if (cleanName.isNotEmpty() && entry.transactionType == TransactionType.KHARCHA) {
            // Also remember expense items/categories so the dropdown offers them next time
            val existing = itemDao.findByNameIgnoreCase(cleanName)
            if (existing == null) {
                itemDao.insert(
                    CatalogItem(
                        name = cleanName,
                        rate = entry.rate,
                        openingQty = 0.0,
                        lowStockThreshold = 0.0,
                        isService = true,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            } else if (existing.rate != entry.rate && entry.rate > 0.0) {
                itemDao.update(
                    existing.copy(
                        rate = entry.rate,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
        }

        val normalizedEntry = entry.copy(
            itemName = cleanName,
            partyName = entry.partyName.trim(),
            mobile = entry.mobile.trim()
        )
        if (isUpdate && entry.id > 0L) {
            entryDao.update(normalizedEntry)
        } else {
            entryDao.insert(normalizedEntry.copy(id = 0L, createdAt = System.currentTimeMillis()))
        }
    }

    suspend fun deleteEntry(id: Long) = withContext(Dispatchers.IO) {
        entryDao.deleteById(id)
    }

    suspend fun upsertCatalogItem(item: CatalogItem): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanName = item.name.trim()
            require(cleanName.isNotEmpty()) { "Item name required" }
            val existing = itemDao.findByNameIgnoreCase(cleanName)
            if (item.id == 0L && existing != null) {
                itemDao.update(
                    existing.copy(
                        rate = item.rate,
                        openingQty = item.openingQty,
                        lowStockThreshold = item.lowStockThreshold,
                        isService = item.isService,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            } else if (item.id == 0L) {
                itemDao.insert(item.copy(name = cleanName, updatedAt = System.currentTimeMillis()))
            } else {
                itemDao.update(item.copy(name = cleanName, updatedAt = System.currentTimeMillis()))
            }
            Unit
        }
    }

    suspend fun deleteCatalogItem(item: CatalogItem) = withContext(Dispatchers.IO) {
        itemDao.delete(item)
    }

    suspend fun settleCustomerDue(partyName: String, mobile: String) = withContext(Dispatchers.IO) {
        val entries = entryDao.getAllOnce()
        val matching = entries.filter {
            it.transactionType == TransactionType.BIKRI &&
                it.due > 0.005 &&
                it.partyName.trim().equals(partyName.trim(), ignoreCase = true) &&
                it.mobile.trim() == mobile.trim()
        }
        matching.forEach { entry ->
            entryDao.update(entry.copy(paid = entry.total, due = 0.0))
        }
    }

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val items = itemDao.getAllOnce()
        val entries = entryDao.getAllOnce()
        val root = JSONObject().apply {
            put("app", "Pathivara Photo Studio")
            put("version", 1)
            put("exportedAt", System.currentTimeMillis())
            put("items", JSONArray().apply {
                items.forEach { item ->
                    put(JSONObject().apply {
                        put("id", item.id)
                        put("name", item.name)
                        put("rate", item.rate)
                        put("openingQty", item.openingQty)
                        put("lowStockThreshold", item.lowStockThreshold)
                        put("isService", item.isService)
                        put("updatedAt", item.updatedAt)
                    })
                }
            })
            put("entries", JSONArray().apply {
                entries.forEach { e ->
                    put(JSONObject().apply {
                        put("id", e.id)
                        put("type", e.type)
                        put("dateIso", e.dateIso)
                        put("partyName", e.partyName)
                        put("mobile", e.mobile)
                        put("itemName", e.itemName)
                        put("qty", e.qty)
                        put("rate", e.rate)
                        put("discount", e.discount)
                        put("total", e.total)
                        put("paid", e.paid)
                        put("due", e.due)
                        put("note", e.note)
                        put("createdAt", e.createdAt)
                    })
                }
            })
        }
        root.toString(2)
    }

    suspend fun restoreBackupJson(jsonText: String): Result<Pair<Int, Int>> = withContext(Dispatchers.IO) {
        runCatching {
            val root = JSONObject(jsonText)
            val itemsArray = root.optJSONArray("items") ?: JSONArray()
            val entriesArray = root.optJSONArray("entries") ?: JSONArray()

            val items = mutableListOf<CatalogItem>()
            for (i in 0 until itemsArray.length()) {
                val obj = itemsArray.getJSONObject(i)
                val name = obj.optString("name").trim()
                if (name.isEmpty()) continue
                items.add(
                    CatalogItem(
                        id = obj.optLong("id", 0L),
                        name = name,
                        rate = obj.optDouble("rate", 0.0),
                        openingQty = obj.optDouble("openingQty", 0.0),
                        lowStockThreshold = obj.optDouble("lowStockThreshold", 5.0),
                        isService = obj.optBoolean("isService", false),
                        updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }

            val entries = mutableListOf<LedgerEntry>()
            for (i in 0 until entriesArray.length()) {
                val obj = entriesArray.getJSONObject(i)
                val itemName = obj.optString("itemName").trim()
                val dateIso = obj.optString("dateIso", AccountingCalculator.todayIso())
                val typeKey = obj.optString("type", TransactionType.BIKRI.key)
                entries.add(
                    LedgerEntry(
                        id = obj.optLong("id", 0L),
                        type = TransactionType.fromKey(typeKey).key,
                        dateIso = dateIso,
                        partyName = obj.optString("partyName", ""),
                        mobile = obj.optString("mobile", ""),
                        itemName = itemName,
                        qty = obj.optDouble("qty", 1.0),
                        rate = obj.optDouble("rate", 0.0),
                        discount = obj.optDouble("discount", 0.0),
                        total = obj.optDouble("total", 0.0),
                        paid = obj.optDouble("paid", 0.0),
                        due = obj.optDouble("due", 0.0),
                        note = obj.optString("note", ""),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }

            require(items.isNotEmpty() || entries.isNotEmpty()) {
                "Backup file has no data"
            }

            entryDao.replaceBackup(itemDao, items, entries)
            items.size to entries.size
        }
    }
}
