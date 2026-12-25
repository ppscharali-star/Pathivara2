package com.example

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AccountingCalculator
import com.example.data.AppTab
import com.example.data.Language
import com.example.data.LedgerEntry
import com.example.data.TransactionType
import com.example.ui.MainViewModel
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.StudioBottomBar
import com.example.ui.components.StudioHeader
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.EntryScreen
import com.example.ui.screens.ReportScreen
import com.example.ui.screens.StockScreen
import com.example.ui.stringsFor
import com.example.ui.theme.PathivaraStudioTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PathivaraApp(viewModel = viewModel)
        }
    }
}

@Composable
fun PathivaraApp(viewModel: MainViewModel) {
    val language by viewModel.language.collectAsStateWithLifecycle()
    val strings = remember(language) { stringsFor(language) }
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val showKharcha by viewModel.showKharchaScreen.collectAsStateWithLifecycle()
    val entrySubTab by viewModel.entrySubTab.collectAsStateWithLifecycle()
    val reportFilter by viewModel.reportFilter.collectAsStateWithLifecycle()
    val formState by viewModel.formState.collectAsStateWithLifecycle()
    val catalogItems by viewModel.catalogItems.collectAsStateWithLifecycle()
    val ledgerEntries by viewModel.ledgerEntries.collectAsStateWithLifecycle()
    val stockRows by viewModel.stockRows.collectAsStateWithLifecycle()
    val metrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle()
    val report by viewModel.financialReport.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var pendingDeleteEntry by remember { mutableStateOf<LedgerEntry?>(null) }
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }

    // Backup launcher: zero-permission Storage Access Framework JSON export
    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val json = viewModel.getBackupJson()
                val written = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        }
                    }.isSuccess
                }
                if (written) viewModel.notifyBackupSuccess()
            }
        }
    }

    // Restore launcher: zero-permission Storage Access Framework JSON import
    val openRestoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            pendingRestoreUri = uri
        }
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Handle system back cleanly for Kharcha sub-screen and non-Dashboard tabs
    BackHandler(enabled = showKharcha || activeTab != AppTab.DASHBOARD) {
        if (showKharcha) {
            viewModel.closeKharchaScreen()
        } else {
            viewModel.navigateToTab(AppTab.DASHBOARD)
        }
    }

    PathivaraStudioTheme(isNepali = language == Language.NE) {
        if (pendingDeleteEntry != null) {
            val target = pendingDeleteEntry!!
            ConfirmActionDialog(
                title = strings.confirmDeleteTitle,
                message = "${target.itemName} (${AccountingCalculator.formatAmount(target.total, language)})\n\n${strings.confirmDeleteMsg}",
                confirmLabel = strings.delete,
                cancelLabel = strings.cancel,
                isDestructive = true,
                onConfirm = {
                    viewModel.deleteEntry(target.id)
                    pendingDeleteEntry = null
                },
                onDismiss = { pendingDeleteEntry = null }
            )
        }

        if (pendingRestoreUri != null) {
            val uri = pendingRestoreUri!!
            ConfirmActionDialog(
                title = strings.confirmRestoreTitle,
                message = strings.confirmRestoreMsg,
                confirmLabel = strings.restore,
                cancelLabel = strings.cancel,
                isDestructive = false,
                onConfirm = {
                    pendingRestoreUri = null
                    scope.launch {
                        val content = withContext(Dispatchers.IO) {
                            runCatching {
                                context.contentResolver.openInputStream(uri)?.use { input ->
                                    input.bufferedReader(Charsets.UTF_8).readText()
                                }
                            }.getOrNull()
                        }
                        if (content != null) {
                            viewModel.restoreFromJson(content)
                        } else {
                            viewModel.restoreFromJson("")
                        }
                    }
                },
                onDismiss = { pendingRestoreUri = null }
            )
        }

        Scaffold(
            topBar = {
                StudioHeader(
                    strings = strings,
                    language = language,
                    onToggleLanguage = viewModel::setLanguage
                )
            },
            bottomBar = {
                StudioBottomBar(
                    activeTab = if (showKharcha) AppTab.DASHBOARD else activeTab,
                    strings = strings,
                    onSelectTab = viewModel::navigateToTab
                )
            },
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when {
                    showKharcha -> {
                        val kharchaEntries = remember(ledgerEntries) {
                            ledgerEntries.filter { it.transactionType == TransactionType.KHARCHA }
                        }
                        EntryScreen(
                            type = TransactionType.KHARCHA,
                            formState = formState,
                            catalogItems = catalogItems,
                            entriesForType = kharchaEntries,
                            selectedSubTab = entrySubTab,
                            language = language,
                            strings = strings,
                            showBackButton = true,
                            onBack = viewModel::closeKharchaScreen,
                            onSubTabChange = viewModel::setEntrySubTab,
                            onUpdateForm = viewModel::updateForm,
                            onSelectExistingItem = viewModel::selectExistingItem,
                            onSelectNewItemOption = viewModel::selectNewItemOption,
                            onFullPaid = viewModel::setFullPaid,
                            onSubmit = viewModel::submitForm,
                            onResetForm = { viewModel.resetForm(TransactionType.KHARCHA) },
                            onEditEntry = viewModel::startEditingEntry,
                            onRequestDeleteEntry = { pendingDeleteEntry = it }
                        )
                    }

                    activeTab == AppTab.DASHBOARD -> {
                        DashboardScreen(
                            metrics = metrics,
                            recentEntries = ledgerEntries,
                            language = language,
                            strings = strings,
                            onQuickEntry = viewModel::openQuickEntry,
                            onViewAllReports = { viewModel.navigateToTab(AppTab.REPORT) },
                            onOpenStock = { viewModel.navigateToTab(AppTab.STOCK) },
                            onBackupClick = {
                                val fileName = "pathivara_backup_${AccountingCalculator.todayIso()}.json"
                                createBackupLauncher.launch(fileName)
                            },
                            onRestoreClick = {
                                openRestoreLauncher.launch(arrayOf("application/json", "text/*"))
                            },
                            onEditEntry = viewModel::startEditingEntry,
                            onRequestDeleteEntry = { pendingDeleteEntry = it }
                        )
                    }

                    activeTab == AppTab.KHARID -> {
                        val kharidEntries = remember(ledgerEntries) {
                            ledgerEntries.filter { it.transactionType == TransactionType.KHARID }
                        }
                        EntryScreen(
                            type = TransactionType.KHARID,
                            formState = formState,
                            catalogItems = catalogItems,
                            entriesForType = kharidEntries,
                            selectedSubTab = entrySubTab,
                            language = language,
                            strings = strings,
                            onSubTabChange = viewModel::setEntrySubTab,
                            onUpdateForm = viewModel::updateForm,
                            onSelectExistingItem = viewModel::selectExistingItem,
                            onSelectNewItemOption = viewModel::selectNewItemOption,
                            onFullPaid = viewModel::setFullPaid,
                            onSubmit = viewModel::submitForm,
                            onResetForm = { viewModel.resetForm(TransactionType.KHARID) },
                            onEditEntry = viewModel::startEditingEntry,
                            onRequestDeleteEntry = { pendingDeleteEntry = it }
                        )
                    }

                    activeTab == AppTab.BIKRI -> {
                        val bikriEntries = remember(ledgerEntries) {
                            ledgerEntries.filter { it.transactionType == TransactionType.BIKRI }
                        }
                        EntryScreen(
                            type = TransactionType.BIKRI,
                            formState = formState,
                            catalogItems = catalogItems,
                            entriesForType = bikriEntries,
                            selectedSubTab = entrySubTab,
                            language = language,
                            strings = strings,
                            onSubTabChange = viewModel::setEntrySubTab,
                            onUpdateForm = viewModel::updateForm,
                            onSelectExistingItem = viewModel::selectExistingItem,
                            onSelectNewItemOption = viewModel::selectNewItemOption,
                            onFullPaid = viewModel::setFullPaid,
                            onSubmit = viewModel::submitForm,
                            onResetForm = { viewModel.resetForm(TransactionType.BIKRI) },
                            onEditEntry = viewModel::startEditingEntry,
                            onRequestDeleteEntry = { pendingDeleteEntry = it }
                        )
                    }

                    activeTab == AppTab.STOCK -> {
                        StockScreen(
                            stockRows = stockRows,
                            language = language,
                            strings = strings,
                            onSaveCatalogItem = viewModel::saveCatalogItem
                        )
                    }

                    activeTab == AppTab.REPORT -> {
                        ReportScreen(
                            report = report,
                            allEntries = ledgerEntries,
                            dateFilter = reportFilter,
                            language = language,
                            strings = strings,
                            onDateFilterChange = viewModel::setReportFilter,
                            onEditEntry = viewModel::startEditingEntry,
                            onRequestDeleteEntry = { pendingDeleteEntry = it },
                            onSettleCustomerDue = viewModel::settleCustomerDue
                        )
                    }
                }
            }
        }
    }
}
