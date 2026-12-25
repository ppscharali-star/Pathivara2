package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Update
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

@Dao
interface CatalogItemDao {
    @Query("SELECT * FROM catalog_items ORDER BY LOWER(name) ASC")
    fun observeAll(): Flow<List<CatalogItem>>

    @Query("SELECT * FROM catalog_items ORDER BY LOWER(name) ASC")
    suspend fun getAllOnce(): List<CatalogItem>

    @Query("SELECT * FROM catalog_items WHERE LOWER(name) = LOWER(:name) LIMIT 1")
    suspend fun findByNameIgnoreCase(name: String): CatalogItem?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: CatalogItem): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<CatalogItem>)

    @Update
    suspend fun update(item: CatalogItem)

    @Delete
    suspend fun delete(item: CatalogItem)

    @Query("DELETE FROM catalog_items")
    suspend fun deleteAll()
}

@Dao
interface LedgerEntryDao {
    @Query("SELECT * FROM ledger_entries ORDER BY dateIso DESC, createdAt DESC, id DESC")
    fun observeAll(): Flow<List<LedgerEntry>>

    @Query("SELECT * FROM ledger_entries ORDER BY dateIso DESC, createdAt DESC, id DESC")
    suspend fun getAllOnce(): List<LedgerEntry>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: LedgerEntry): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<LedgerEntry>)

    @Update
    suspend fun update(entry: LedgerEntry)

    @Query("DELETE FROM ledger_entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM ledger_entries")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceBackup(
        itemDao: CatalogItemDao,
        items: List<CatalogItem>,
        entries: List<LedgerEntry>
    ) {
        deleteAll()
        itemDao.deleteAll()
        if (items.isNotEmpty()) itemDao.insertAll(items)
        if (entries.isNotEmpty()) insertAll(entries)
    }
}

@Database(
    entities = [CatalogItem::class, LedgerEntry::class],
    version = 1,
    exportSchema = false
)
abstract class PathivaraDatabase : RoomDatabase() {
    abstract fun catalogItemDao(): CatalogItemDao
    abstract fun ledgerEntryDao(): LedgerEntryDao

    companion object {
        @Volatile
        private var INSTANCE: PathivaraDatabase? = null

        val DEFAULT_SERVICES: List<CatalogItem> = listOf(
            CatalogItem(name = "Passport Photo", rate = 150.0, openingQty = 0.0, lowStockThreshold = 5.0),
            CatalogItem(name = "Photo Print 4x6", rate = 30.0, openingQty = 0.0, lowStockThreshold = 10.0),
            CatalogItem(name = "Photo Print 5x7", rate = 60.0, openingQty = 0.0, lowStockThreshold = 5.0),
            CatalogItem(name = "Photo Print 8x12", rate = 180.0, openingQty = 0.0, lowStockThreshold = 5.0),
            CatalogItem(name = "Photo Frame", rate = 350.0, openingQty = 0.0, lowStockThreshold = 5.0),
            CatalogItem(name = "Lamination", rate = 40.0, openingQty = 0.0, lowStockThreshold = 10.0),
            CatalogItem(name = "Photocopy", rate = 5.0, openingQty = 0.0, lowStockThreshold = 20.0),
            CatalogItem(name = "Print", rate = 10.0, openingQty = 0.0, lowStockThreshold = 20.0),
            CatalogItem(name = "Scan", rate = 25.0, openingQty = 0.0, lowStockThreshold = 5.0),
            CatalogItem(name = "Flex Print", rate = 80.0, openingQty = 0.0, lowStockThreshold = 5.0),
            CatalogItem(name = "Mug Print", rate = 450.0, openingQty = 0.0, lowStockThreshold = 5.0),
            CatalogItem(name = "Wedding Photography", rate = 15000.0, openingQty = 0.0, lowStockThreshold = 1.0, isService = true)
        )

        fun getInstance(context: Context): PathivaraDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    PathivaraDatabase::class.java,
                    "pathivara_accounting.db"
                )
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                INSTANCE?.catalogItemDao()?.insertAll(DEFAULT_SERVICES)
                            }
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
