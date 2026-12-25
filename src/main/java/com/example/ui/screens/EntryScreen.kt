package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AccountingCalculator
import com.example.data.CatalogItem
import com.example.data.Language
import com.example.data.LedgerEntry
import com.example.data.TransactionType
import com.example.ui.AppStrings
import com.example.ui.EntryFormState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LedgerEntryRowCard
import com.example.ui.theme.PathivaraBlue
import com.example.ui.theme.PathivaraGreen
import com.example.ui.theme.PathivaraGreenContainer
import com.example.ui.theme.PathivaraRed
import com.example.ui.theme.PathivaraRedContainer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntryScreen(
    type: TransactionType,
    formState: EntryFormState,
    catalogItems: List<CatalogItem>,
    entriesForType: List<LedgerEntry>,
    selectedSubTab: Int,
    language: Language,
    strings: AppStrings,
    showBackButton: Boolean = false,
    onBack: () -> Unit = {},
    onSubTabChange: (Int) -> Unit,
    onUpdateForm: ((EntryFormState) -> EntryFormState) -> Unit,
    onSelectExistingItem: (CatalogItem) -> Unit,
    onSelectNewItemOption: () -> Unit,
    onFullPaid: () -> Unit,
    onSubmit: () -> Unit,
    onResetForm: () -> Unit,
    onEditEntry: (LedgerEntry) -> Unit,
    onRequestDeleteEntry: (LedgerEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }

    val accentColor = when (type) {
        TransactionType.BIKRI -> PathivaraGreen
        TransactionType.KHARID -> PathivaraBlue
        TransactionType.KHARCHA -> PathivaraRed
    }

    val titleText = when {
        formState.isEditing -> strings.editEntryTitle
        type == TransactionType.BIKRI -> strings.newEntryTitleBikri
        type == TransactionType.KHARID -> strings.newEntryTitleKharid
        else -> strings.newEntryTitleKharcha
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val millis = datePickerState.selectedDateMillis
                        if (millis != null) {
                            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                                timeZone = TimeZone.getTimeZone("UTC")
                            }
                            val picked = fmt.format(Date(millis))
                            onUpdateForm { it.copy(dateIso = picked) }
                        }
                        showDatePicker = false
                    }
                ) { Text(strings.confirm) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(strings.cancel) }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Header strip with Form | Records segmented tabs
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (showBackButton) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("kharcha_back_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = strings.cancel
                            )
                        }
                    }
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = accentColor
                        ),
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (formState.isEditing) {
                        TextButton(onClick = onResetForm) {
                            Text(strings.cancelEdit, color = PathivaraRed)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SubTabPill(
                        label = strings.entryFormTab,
                        selected = selectedSubTab == 0,
                        accent = accentColor,
                        onClick = { onSubTabChange(0) },
                        testTag = "subtab_form",
                        modifier = Modifier.weight(1f)
                    )
                    SubTabPill(
                        label = "${strings.recordsTab} (${entriesForType.size})",
                        selected = selectedSubTab == 1,
                        accent = accentColor,
                        onClick = { onSubTabChange(1) },
                        testTag = "subtab_records",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (selectedSubTab == 0) {
            // ENTRY FORM
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Date Picker Row
                            OutlinedTextField(
                                value = formState.dateIso,
                                onValueChange = { value -> onUpdateForm { it.copy(dateIso = value) } },
                                label = { Text(strings.dateLabel) },
                                singleLine = true,
                                trailingIcon = {
                                    IconButton(
                                        onClick = { showDatePicker = true },
                                        modifier = Modifier.testTag("pick_date_button")
                                    ) {
                                        Icon(Icons.Filled.CalendarToday, contentDescription = strings.dateLabel, tint = accentColor)
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("input_date")
                            )

                            // Party Name
                            val partyLabel = when (type) {
                                TransactionType.BIKRI -> strings.customerName
                                TransactionType.KHARID -> strings.supplierName
                                TransactionType.KHARCHA -> strings.payeeName
                            }
                            OutlinedTextField(
                                value = formState.partyName,
                                onValueChange = { value -> onUpdateForm { it.copy(partyName = value) } },
                                label = { Text(partyLabel) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("input_party")
                            )

                            // Mobile Number
                            OutlinedTextField(
                                value = formState.mobile,
                                onValueChange = { value ->
                                    onUpdateForm { it.copy(mobile = value.filter { ch -> ch.isDigit() || ch == '+' || ch == '-' || ch == ' ' }) }
                                },
                                label = { Text(strings.mobileNo) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("input_mobile")
                            )

                            // MOST IMPORTANT FEATURE: Auto-saving Item/Service Dropdown
                            ItemAutoSaveDropdown(
                                catalogItems = catalogItems,
                                formState = formState,
                                language = language,
                                strings = strings,
                                accentColor = accentColor,
                                onSelectExistingItem = onSelectExistingItem,
                                onSelectNewItemOption = onSelectNewItemOption,
                                onNewItemNameChange = { value -> onUpdateForm { it.copy(newItemName = value) } }
                            )

                            // Qty & Rate Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = formState.qtyText,
                                    onValueChange = { value ->
                                        val cleaned = sanitizeDecimalInput(value)
                                        onUpdateForm { it.copy(qtyText = cleaned) }
                                    },
                                    label = { Text(strings.qty) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("input_qty")
                                )
                                OutlinedTextField(
                                    value = formState.rateText,
                                    onValueChange = { value ->
                                        val cleaned = sanitizeDecimalInput(value)
                                        onUpdateForm { it.copy(rateText = cleaned) }
                                    },
                                    label = { Text(strings.rate) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("input_rate")
                                )
                            }

                            // Discount & Paid Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = formState.discountText,
                                    onValueChange = { value ->
                                        val cleaned = sanitizeDecimalInput(value)
                                        onUpdateForm { it.copy(discountText = cleaned) }
                                    },
                                    label = { Text(strings.discount) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("input_discount")
                                )
                                OutlinedTextField(
                                    value = if (formState.userEditedPaid) formState.paidText else AccountingCalculator.formatPlainInput(formState.total),
                                    onValueChange = { value ->
                                        val cleaned = sanitizeDecimalInput(value)
                                        onUpdateForm { it.copy(paidText = cleaned, userEditedPaid = true) }
                                    },
                                    label = { Text(strings.paid) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    trailingIcon = {
                                        IconButton(
                                            onClick = onFullPaid,
                                            modifier = Modifier.testTag("full_paid_button")
                                        ) {
                                            Icon(
                                                Icons.Filled.CheckCircle,
                                                contentDescription = strings.fullPaidBtn,
                                                tint = PathivaraGreen
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("input_paid")
                                )
                            }

                            // Auto-Calculation Summary Banner (Total & Due)
                            val dueAmount = formState.due
                            val isDue = dueAmount > 0.005
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isDue) PathivaraRedContainer else PathivaraGreenContainer,
                                border = BorderStroke(
                                    1.dp,
                                    if (isDue) PathivaraRed.copy(alpha = 0.5f) else PathivaraGreen.copy(alpha = 0.4f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = strings.total,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        )
                                        Text(
                                            text = AccountingCalculator.formatAmount(formState.total, language),
                                            style = MaterialTheme.typography.headlineSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            ),
                                            modifier = Modifier.testTag("calc_total_text")
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = strings.due,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                color = if (isDue) PathivaraRed else PathivaraGreen
                                            )
                                        )
                                        Text(
                                            text = AccountingCalculator.formatAmount(dueAmount, language),
                                            style = MaterialTheme.typography.headlineSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = if (isDue) PathivaraRed else PathivaraGreen
                                            ),
                                            modifier = Modifier.testTag("calc_due_text")
                                        )
                                    }
                                }
                            }

                            // Optional Note
                            OutlinedTextField(
                                value = formState.note,
                                onValueChange = { value -> onUpdateForm { it.copy(note = value) } },
                                label = { Text(strings.noteOptional) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("input_note")
                            )

                            // Big Action Buttons
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onResetForm,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .height(54.dp)
                                        .testTag("clear_form_button")
                                ) {
                                    Text(strings.clearForm)
                                }
                                Button(
                                    onClick = onSubmit,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(54.dp)
                                        .testTag("save_entry_button")
                                ) {
                                    Icon(Icons.Filled.Save, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    val saveLabel = when {
                                        formState.isEditing -> strings.updateEntry
                                        type == TransactionType.BIKRI -> strings.saveBikri
                                        type == TransactionType.KHARID -> strings.saveKharid
                                        else -> strings.saveKharcha
                                    }
                                    Text(
                                        text = saveLabel,
                                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(14.dp)) }
            }
        } else {
            // SEARCHABLE RECORDS LIST FOR THIS TYPE
            val filtered = remember(entriesForType, searchQuery) {
                if (searchQuery.isBlank()) entriesForType
                else {
                    val q = searchQuery.trim().lowercase(Locale.ROOT)
                    entriesForType.filter {
                        it.partyName.lowercase(Locale.ROOT).contains(q) ||
                            it.itemName.lowercase(Locale.ROOT).contains(q) ||
                            it.mobile.contains(q) ||
                            it.dateIso.contains(q)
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
                            .testTag("entry_list_search")
                    )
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
                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ItemAutoSaveDropdown(
    catalogItems: List<CatalogItem>,
    formState: EntryFormState,
    language: Language,
    strings: AppStrings,
    accentColor: Color,
    onSelectExistingItem: (CatalogItem) -> Unit,
    onSelectNewItemOption: () -> Unit,
    onNewItemNameChange: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = !expanded },
            modifier = Modifier.fillMaxWidth()
        ) {
            val displayValue = when {
                formState.isCustomNewItem -> strings.addNewItemOption
                formState.selectedItemName.isNotEmpty() -> formState.selectedItemName
                else -> ""
            }
            OutlinedTextField(
                value = displayValue,
                onValueChange = {},
                readOnly = true,
                label = { Text(strings.itemService) },
                placeholder = { Text(strings.selectItemHint) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                singleLine = true,
                modifier = Modifier
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth()
                    .testTag("item_dropdown_field")
            )

            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                catalogItems.forEach { item ->
                    DropdownMenuItem(
                        text = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = AccountingCalculator.formatAmount(item.rate, language),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = PathivaraGreen,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        },
                        onClick = {
                            onSelectExistingItem(item)
                            expanded = false
                        },
                        modifier = Modifier.testTag("dropdown_item_${item.name.lowercase().replace(" ", "_")}")
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                // Mandatory "+ New Entry / नयाँ Item" option at bottom of dropdown
                DropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(PathivaraGreenContainer, RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                Icons.Filled.AddCircle,
                                contentDescription = null,
                                tint = PathivaraGreen,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.addNewItemOption,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = PathivaraGreen,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    },
                    onClick = {
                        onSelectNewItemOption()
                        expanded = false
                    },
                    modifier = Modifier.testTag("dropdown_add_new_item")
                )
            }
        }

        // Inline input when "+ New Entry / नयाँ Item" is selected
        AnimatedVisibility(visible = formState.isCustomNewItem) {
            OutlinedTextField(
                value = formState.newItemName,
                onValueChange = onNewItemNameChange,
                label = { Text(strings.newItemNameLabel) },
                placeholder = { Text(strings.newItemNameHint) },
                singleLine = true,
                leadingIcon = { Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = accentColor) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_new_item_name")
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = PathivaraGreen,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = strings.autoSaveHint,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}

@Composable
private fun SubTabPill(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) accent else MaterialTheme.colorScheme.surfaceVariant,
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun sanitizeDecimalInput(raw: String): String {
    val filtered = raw.filter { it.isDigit() || it == '.' }
    val firstDot = filtered.indexOf('.')
    return if (firstDot == -1) filtered
    else filtered.substring(0, firstDot + 1) + filtered.substring(firstDot + 1).replace(".", "")
}
