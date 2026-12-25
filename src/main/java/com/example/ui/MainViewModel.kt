package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccountingCalculator
import com.example.data.AccountingRepository
import com.example.data.AppTab
import com.example.data.CatalogItem
import com.example.data.DashboardMetrics
import com.example.data.DateFilter
import com.example.data.FinancialReport
import com.example.data.Language
import com.example.data.LedgerEntry
import com.example.data.PathivaraDatabase
import com.example.data.StockRow
import com.example.data.TransactionType
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class EntryFormState(
    val editingId: Long? = null,
    val type: TransactionType = TransactionType.BIKRI,
    val dateIso: String = AccountingCalculator.todayIso(),
    val partyName: String = "",
    val mobile: String = "",
    val selectedItemName: String = "",
    val isCustomNewItem: Boolean = false,
    val newItemName: String = "",
    val qtyText: String = "1",
    val rateText: String = "",
    val discountText: String = "0",
    val paidText: String = "",
    val note: String = "",
    val userEditedPaid: Boolean = false
) {
    val activeItemName: String
        get() = if (isCustomNewItem) newItemName.trim() else selectedItemName.trim()

    val qty: Double get() = qtyText.toDoubleOrNull() ?: 0.0
    val rate: Double get() = rateText.toDoubleOrNull() ?: 0.0
    val discount: Double get() = discountText.toDoubleOrNull() ?: 0.0
    val total: Double get() = AccountingCalculator.calculateTotal(qty, rate, discount)
    val paid: Double
        get() = if (userEditedPaid) (paidText.toDoubleOrNull() ?: 0.0) else total
    val due: Double get() = AccountingCalculator.calculateDue(total, paid)
    val isEditing: Boolean get() = editingId != null
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val db = PathivaraDatabase.getInstance(application)
    private val repository = AccountingRepository(
        context = application,
        itemDao = db.catalogItemDao(),
        entryDao = db.ledgerEntryDao()
    )

    private val _language = MutableStateFlow(repository.getSavedLanguage())
    val language: StateFlow<Language> = _language.asStateFlow()

    private val _activeTab = MutableStateFlow(AppTab.DASHBOARD)
    val activeTab: StateFlow<AppTab> = _activeTab.asStateFlow()

    private val _showKharchaScreen = MutableStateFlow(false)
    val showKharchaScreen: StateFlow<Boolean> = _showKharchaScreen.asStateFlow()

    private val _entrySubTab = MutableStateFlow(0) // 0 = Form, 1 = List
    val entrySubTab: StateFlow<Int> = _entrySubTab.asStateFlow()

    private val _reportFilter = MutableStateFlow(DateFilter.TODAY)
    val reportFilter: StateFlow<DateFilter> = _reportFilter.asStateFlow()

    private val _formState = MutableStateFlow(EntryFormState())
    val formState: StateFlow<EntryFormState> = _formState.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>()
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    val catalogItems: StateFlow<List<CatalogItem>> = repository.allItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val ledgerEntries: StateFlow<List<LedgerEntry>> = repository.allEntries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val stockRows: StateFlow<List<StockRow>> = combine(catalogItems, ledgerEntries) { items, entries ->
        AccountingCalculator.computeStockRows(items, entries)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dashboardMetrics: StateFlow<DashboardMetrics> = combine(ledgerEntries, stockRows) { entries, stock ->
        AccountingCalculator.computeDashboard(entries, stock)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        DashboardMetrics(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0)
    )

    val financialReport: StateFlow<FinancialReport> = combine(
        ledgerEntries,
        stockRows,
        _reportFilter
    ) { entries, stock, filter ->
        AccountingCalculator.computeReport(entries, stock, filter)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        AccountingCalculator.computeReport(emptyList(), emptyList(), DateFilter.TODAY)
    )

    init {
        viewModelScope.launch {
            repository.ensureDefaultItemsLoaded()
        }
    }

    fun toggleLanguage() {
        val next = if (_language.value == Language.EN) Language.NE else Language.EN
        _language.value = next
        repository.saveLanguage(next)
    }

    fun setLanguage(lang: Language) {
        _language.value = lang
        repository.saveLanguage(lang)
    }

    fun navigateToTab(tab: AppTab) {
        _showKharchaScreen.value = false
        _activeTab.value = tab
        when (tab) {
            AppTab.KHARID -> {
                if (_formState.value.editingId == null) {
                    _formState.value = EntryFormState(type = TransactionType.KHARID)
                } else if (_formState.value.type != TransactionType.KHARID) {
                    _formState.value = EntryFormState(type = TransactionType.KHARID)
                }
                _entrySubTab.value = 0
            }
            AppTab.BIKRI -> {
                if (_formState.value.editingId == null || _formState.value.type != TransactionType.BIKRI) {
                    _formState.value = EntryFormState(type = TransactionType.BIKRI)
                }
                _entrySubTab.value = 0
            }
            else -> Unit
        }
    }

    fun openQuickEntry(type: TransactionType) {
        _formState.value = EntryFormState(type = type)
        _entrySubTab.value = 0
        when (type) {
            TransactionType.BIKRI -> {
                _showKharchaScreen.value = false
                _activeTab.value = AppTab.BIKRI
            }
            TransactionType.KHARID -> {
                _showKharchaScreen.value = false
                _activeTab.value = AppTab.KHARID
            }
            TransactionType.KHARCHA -> {
                _showKharchaScreen.value = true
            }
        }
    }

    fun closeKharchaScreen() {
        _showKharchaScreen.value = false
        _formState.value = EntryFormState(type = _formState.value.type)
    }

    fun setEntrySubTab(index: Int) {
        _entrySubTab.value = index
    }

    fun setReportFilter(filter: DateFilter) {
        _reportFilter.value = filter
    }

    fun startEditingEntry(entry: LedgerEntry) {
        val type = entry.transactionType
        _formState.value = EntryFormState(
            editingId = entry.id,
            type = type,
            dateIso = entry.dateIso,
            partyName = entry.partyName,
            mobile = entry.mobile,
            selectedItemName = entry.itemName,
            isCustomNewItem = false,
            newItemName = "",
            qtyText = AccountingCalculator.formatPlainInput(entry.qty),
            rateText = AccountingCalculator.formatPlainInput(entry.rate),
            discountText = AccountingCalculator.formatPlainInput(entry.discount),
            paidText = AccountingCalculator.formatPlainInput(entry.paid),
            note = entry.note,
            userEditedPaid = true
        )
        _entrySubTab.value = 0
        when (type) {
            TransactionType.BIKRI -> {
                _showKharchaScreen.value = false
                _activeTab.value = AppTab.BIKRI
            }
            TransactionType.KHARID -> {
                _showKharchaScreen.value = false
                _activeTab.value = AppTab.KHARID
            }
            TransactionType.KHARCHA -> {
                _showKharchaScreen.value = true
            }
        }
    }

    fun resetForm(type: TransactionType = _formState.value.type) {
        _formState.value = EntryFormState(type = type)
    }

    fun updateForm(transform: (EntryFormState) -> EntryFormState) {
        _formState.value = transform(_formState.value)
    }

    fun selectExistingItem(item: CatalogItem) {
        val rateStr = AccountingCalculator.formatPlainInput(item.rate)
        _formState.value = _formState.value.copy(
            selectedItemName = item.name,
            isCustomNewItem = false,
            newItemName = "",
            rateText = rateStr,
            userEditedPaid = false,
            paidText = ""
        )
    }

    fun selectNewItemOption() {
        _formState.value = _formState.value.copy(
            selectedItemName = "",
            isCustomNewItem = true,
            newItemName = "",
            rateText = "",
            userEditedPaid = false,
            paidText = ""
        )
    }

    fun setFullPaid() {
        val current = _formState.value
        _formState.value = current.copy(
            paidText = AccountingCalculator.formatPlainInput(current.total),
            userEditedPaid = true
        )
    }

    fun submitForm() {
        val strings = stringsFor(_language.value)
        val state = _formState.value
        val itemName = state.activeItemName
        if (itemName.isBlank()) {
            emitMessage(strings.itemRequiredError)
            return
        }
        if (state.qty <= 0.0 || state.rate < 0.0) {
            emitMessage(strings.validQtyRateError)
            return
        }

        val entry = LedgerEntry(
            id = state.editingId ?: 0L,
            type = state.type.key,
            dateIso = state.dateIso.ifBlank { AccountingCalculator.todayIso() },
            partyName = state.partyName,
            mobile = state.mobile,
            itemName = itemName,
            qty = state.qty,
            rate = state.rate,
            discount = state.discount.coerceAtLeast(0.0),
            total = state.total,
            paid = state.paid.coerceAtLeast(0.0),
            due = state.due,
            note = state.note.trim()
        )

        val wasEdit = state.isEditing
        viewModelScope.launch {
            repository.saveEntryWithAutoItem(entry, isUpdate = wasEdit)
            _formState.value = EntryFormState(type = state.type, dateIso = state.dateIso)
            emitMessage(if (wasEdit) strings.updatedSuccess else strings.savedSuccess)
        }
    }

    fun deleteEntry(id: Long) {
        val strings = stringsFor(_language.value)
        viewModelScope.launch {
            repository.deleteEntry(id)
            if (_formState.value.editingId == id) {
                _formState.value = EntryFormState(type = _formState.value.type)
            }
            emitMessage(strings.deletedSuccess)
        }
    }

    fun saveCatalogItem(item: CatalogItem) {
        val strings = stringsFor(_language.value)
        viewModelScope.launch {
            repository.upsertCatalogItem(item)
                .onSuccess { emitMessage(strings.savedSuccess) }
                .onFailure { emitMessage(it.message ?: strings.itemRequiredError) }
        }
    }

    fun settleCustomerDue(partyName: String, mobile: String) {
        val strings = stringsFor(_language.value)
        viewModelScope.launch {
            repository.settleCustomerDue(partyName, mobile)
            emitMessage(strings.settledSuccess)
        }
    }

    suspend fun getBackupJson(): String = repository.exportBackupJson()

    fun notifyBackupSuccess() {
        emitMessage(stringsFor(_language.value).backupSuccess)
    }

    fun restoreFromJson(jsonText: String) {
        val strings = stringsFor(_language.value)
        viewModelScope.launch {
            repository.restoreBackupJson(jsonText)
                .onSuccess { (itemsCount, entriesCount) ->
                    emitMessage("${strings.restoreSuccess} ($itemsCount items, $entriesCount bills)")
                }
                .onFailure {
                    emitMessage(strings.restoreError)
                }
        }
    }

    private fun emitMessage(message: String) {
        viewModelScope.launch {
            _snackbarEvents.emit(message)
        }
    }
}
