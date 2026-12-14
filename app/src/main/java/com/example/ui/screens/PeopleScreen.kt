package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Engineering
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.BillingCalculator
import com.example.domain.DisplayPrecisionConfig
import com.example.domain.formatGrams
import com.example.domain.formatInr
import com.example.domain.toSafeBigDecimal
import com.example.ui.components.EditorialBottomSheet
import com.example.ui.components.EditorialButton
import com.example.ui.components.EditorialButtonStyle
import com.example.ui.components.EditorialIconButton
import com.example.ui.components.EditorialInputField
import com.example.ui.components.EditorialSelectableChip
import com.example.ui.components.EmptyEditorialState
import com.example.ui.components.LavenderOutlineMonogramBox
import com.example.ui.components.MetricStripItem
import com.example.ui.components.PrimaryPillActionRow
import com.example.ui.components.ProgressiveDisclosureSection
import com.example.ui.components.SoftLuxuryTextTabs
import com.example.ui.components.SoftLuxuryTopBar
import com.example.ui.components.StatusBadge
import com.example.ui.components.ThreeColumnMetricStrip
import com.example.ui.theme.ChampagneGoldText
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.NumericSmallStyle
import com.example.ui.theme.PureSurface
import com.example.ui.theme.StatusNegative
import com.example.ui.theme.StatusPositive
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.SuvarnaUiState
import java.math.BigDecimal
import java.math.RoundingMode

@Composable
fun PeopleScreen(
    uiState: SuvarnaUiState,
    initialTab: Int = 1, // 0 = Makers (Karigar Ledger), 1 = Customers (Khata), 2 = Overdue, 3 = Advances
    openAddCustomerSheet: Boolean = false,
    onConsumeAddCustomerTrigger: () -> Unit = {},
    onSelectMaker: (String) -> Unit,
    onSelectCustomer: (String) -> Unit,
    onAddMaker: (String, String, String, String, String, String, () -> Unit) -> Unit,
    onAddCustomer: (String, String, String, String, () -> Unit) -> Unit,
) {
    val cfg = uiState.displayConfig
    var selectedTab by rememberSaveable { mutableIntStateOf(initialTab) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showSearchBar by rememberSaveable { mutableStateOf(false) }
    var showFilterChips by rememberSaveable { mutableStateOf(false) }
    var customerStatusFilter by rememberSaveable { mutableStateOf("ALL") }
    var makerStatusFilter by rememberSaveable { mutableStateOf("ALL") }
    var showAddMakerSheet by remember { mutableStateOf(false) }
    var showAddCustomerSheet by remember { mutableStateOf(false) }

    LaunchedEffect(initialTab) {
        selectedTab = initialTab
    }
    LaunchedEffect(openAddCustomerSheet) {
        if (openAddCustomerSheet) {
            selectedTab = 1
            showAddCustomerSheet = true
            onConsumeAddCustomerTrigger()
        }
    }

    val goldRate24k = uiState.profile.defaultGoldRate.toSafeBigDecimal()

    val totalCustomerReceivable = remember(uiState.customerSummaries) {
        uiState.customerSummaries.fold(BigDecimal.ZERO) { acc, s -> acc.add(s.outstandingInr) }
    }
    val totalCustomerAdvance = remember(uiState.customerSummaries) {
        uiState.customerSummaries.fold(BigDecimal.ZERO) { acc, s -> acc.add(s.advanceInr) }
    }
    val advanceGoldEquivalent = remember(totalCustomerAdvance, goldRate24k) {
        if (goldRate24k > BigDecimal.ZERO && totalCustomerAdvance > BigDecimal.ZERO) {
            totalCustomerAdvance.divide(goldRate24k, 3, RoundingMode.HALF_UP)
        } else {
            BigDecimal.ZERO
        }
    }
    val overdueCount = remember(uiState.customerSummaries) {
        uiState.customerSummaries.count { it.outstandingInr > BigDecimal.ZERO }
    }
    val advanceCount = remember(uiState.customerSummaries) {
        uiState.customerSummaries.count { it.advanceInr > BigDecimal.ZERO }
    }

    val customerGoldWeightMap = remember(uiState.sales) {
        uiState.sales.groupBy { it.customerId }.mapValues { (_, invoices) ->
            invoices.fold(BigDecimal.ZERO) { acc, inv ->
                val invGrams = inv.items.fold(BigDecimal.ZERO) { iAcc, item ->
                    iAcc.add(item.netWeightGrams.toSafeBigDecimal())
                }
                acc.add(invGrams)
            }
        }
    }

    val filteredMakers = remember(uiState.makerSummaries, searchQuery, makerStatusFilter) {
        val q = searchQuery.trim().lowercase()
        uiState.makerSummaries.filter { summary ->
            val matchesQuery = q.isEmpty() ||
                summary.maker.name.lowercase().contains(q) ||
                summary.maker.phone.lowercase().contains(q)
            val matchesFilter = when (makerStatusFilter) {
                "GOLD_DUE" -> summary.pendingGoldGrams > BigDecimal.ZERO
                "CASH_DUE" -> summary.pendingMoneyInr > BigDecimal.ZERO
                else -> true
            }
            matchesQuery && matchesFilter
        }
    }

    val filteredCustomers = remember(uiState.customerSummaries, searchQuery, selectedTab, customerStatusFilter) {
        val q = searchQuery.trim().lowercase()
        uiState.customerSummaries.filter { summary ->
            val matchesQuery = q.isEmpty() ||
                summary.customer.fullName.lowercase().contains(q) ||
                summary.customer.phone.lowercase().contains(q) ||
                summary.customer.customerCode.lowercase().contains(q)
            val matchesTab = when (selectedTab) {
                2 -> summary.outstandingInr > BigDecimal.ZERO
                3 -> summary.advanceInr > BigDecimal.ZERO
                else -> true
            }
            val matchesFilter = when (customerStatusFilter) {
                "DUE" -> summary.outstandingInr > BigDecimal.ZERO
                "ADVANCE" -> summary.advanceInr > BigDecimal.ZERO
                "SETTLED" -> summary.outstandingInr.compareTo(BigDecimal.ZERO) == 0 &&
                    summary.advanceInr.compareTo(BigDecimal.ZERO) == 0
                else -> true
            }
            matchesQuery && matchesTab && matchesFilter
        }
    }

    val isMakerTab = selectedTab == 0
    val hasActiveFilter = if (isMakerTab) makerStatusFilter != "ALL" else customerStatusFilter != "ALL"

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PureSurface)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 14.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // 1. Flat Editorial Header
        item {
            SoftLuxuryTopBar(
                title = if (isMakerTab) "Karigar Ledger" else "Customer Khata",
                subtitle = if (isMakerTab) {
                    "${uiState.makers.size} Artisan Accounts"
                } else {
                    "${uiState.customers.size} Registered Clients"
                },
                trailingActions = {
                    EditorialIconButton(
                        icon = if (showSearchBar) Icons.Outlined.Close else Icons.Outlined.Search,
                        contentDescription = if (showSearchBar) "Close search" else "Search accounts",
                        isActive = showSearchBar || searchQuery.isNotBlank(),
                        onClick = {
                            showSearchBar = !showSearchBar
                            if (!showSearchBar) searchQuery = ""
                        },
                        modifier = Modifier.testTag("people_search_toggle"),
                    )
                    EditorialIconButton(
                        icon = Icons.Outlined.Tune,
                        contentDescription = "Filter accounts",
                        isActive = showFilterChips || hasActiveFilter,
                        showBadge = hasActiveFilter,
                        onClick = { showFilterChips = !showFilterChips },
                        modifier = Modifier.testTag("people_top_filter_btn"),
                    )
                },
            )
        }

        // 2. Horizontal Text Tabs with Matte Gold active indicator
        item {
            SoftLuxuryTextTabs(
                tabs = listOf(
                    "Karigars (${uiState.makers.size})" to "people_makers_tab",
                    "Customers (${uiState.customers.size})" to "people_customers_tab",
                    "Overdue ($overdueCount)" to "people_overdue_tab",
                    "Advances ($advanceCount)" to "people_advances_tab",
                ),
                selectedIndex = selectedTab,
                onSelect = { selectedTab = it },
                useGoldIndicator = true,
            )
        }

        // 3. Flat Hairline-Divided 3-Column Summary Strip
        item {
            if (isMakerTab) {
                ThreeColumnMetricStrip(
                    metrics = listOf(
                        MetricStripItem(
                            label = "Gold Issued",
                            value = formatGrams(uiState.overview.goldIssuedToMakersGrams, cfg),
                            valueColor = ChampagneGoldText,
                        ),
                        MetricStripItem(
                            label = "Cash Payable",
                            value = formatInr(uiState.overview.makerOutstandingInr, cfg),
                            valueColor = TextPrimary,
                        ),
                        MetricStripItem(
                            label = "Active Makers",
                            value = "${uiState.makers.size}",
                            valueColor = TextPrimary,
                        ),
                    ),
                )
            } else {
                ThreeColumnMetricStrip(
                    metrics = listOf(
                        MetricStripItem(
                            label = "Receivable",
                            value = formatInr(totalCustomerReceivable, cfg),
                            valueColor = ChampagneGoldText,
                        ),
                        MetricStripItem(
                            label = "Advance Gold",
                            value = if (advanceGoldEquivalent > BigDecimal.ZERO) {
                                formatGrams(advanceGoldEquivalent, cfg)
                            } else {
                                formatInr(totalCustomerAdvance, cfg)
                            },
                            valueColor = TextPrimary,
                            caption = if (advanceGoldEquivalent > BigDecimal.ZERO) formatInr(totalCustomerAdvance, cfg) else null,
                        ),
                        MetricStripItem(
                            label = "Overdue",
                            value = "$overdueCount",
                            valueColor = if (overdueCount > 0) StatusNegative else StatusPositive,
                            caption = "accounts",
                        ),
                    ),
                )
            }
        }

        // 4. Primary Solid Matte Gold Pill CTA + Lavender-Outlined Filter Button
        item {
            PrimaryPillActionRow(
                actionText = if (isMakerTab) "Add New Karigar" else "Add New Customer",
                actionIcon = Icons.Outlined.PersonAdd,
                onActionClick = {
                    if (isMakerTab) showAddMakerSheet = true else showAddCustomerSheet = true
                },
                actionTestTag = "people_add_button",
                filterActive = showFilterChips || hasActiveFilter,
                onFilterClick = { showFilterChips = !showFilterChips },
                filterTestTag = "people_inline_filter_btn",
            )
        }

        // Optional Search Input
        item {
            AnimatedVisibility(visible = showSearchBar) {
                EditorialInputField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = "",
                    placeholder = if (isMakerTab) "Search karigar by name or phone…" else "Search by name, phone, or Customer ID…",
                    leadingIcon = Icons.Outlined.Search,
                    modifier = Modifier.testTag("people_search_input"),
                )
            }
        }

        // Optional Quick Filter Pills
        item {
            AnimatedVisibility(visible = showFilterChips) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (isMakerTab) {
                        listOf(
                            "ALL" to "All Karigars",
                            "GOLD_DUE" to "Gold Pending",
                            "CASH_DUE" to "Cash Payable",
                        ).forEach { (key, label) ->
                            EditorialSelectableChip(
                                label = label,
                                selected = makerStatusFilter == key,
                                goldTone = key == "GOLD_DUE",
                                onClick = { makerStatusFilter = key },
                            )
                        }
                    } else {
                        listOf(
                            "ALL" to "All Clients",
                            "DUE" to "Overdue / Due",
                            "ADVANCE" to "Advance Credit",
                            "SETTLED" to "Settled",
                        ).forEach { (key, label) ->
                            EditorialSelectableChip(
                                label = label,
                                selected = customerStatusFilter == key,
                                goldTone = key == "DUE",
                                onClick = { customerStatusFilter = key },
                            )
                        }
                    }
                }
            }
        }

        // 5. Flat Editorial Vertical List Rows (Zero Boxes — 38dp Lavender Outline Squares + Hairline Dividers)
        if (isMakerTab) {
            if (filteredMakers.isEmpty()) {
                item {
                    EmptyEditorialState(
                        icon = Icons.Outlined.Engineering,
                        title = "No karigars found",
                        message = "Create an individual karigar ledger to track gold issued, fine touch calculations, finished jewellery received, and settlements.",
                        actionLabel = "Add New Karigar",
                        onAction = { showAddMakerSheet = true },
                    )
                }
            } else {
                itemsIndexed(filteredMakers, key = { _, it -> it.maker.id }) { idx, summary ->
                    MakerFlatListRow(
                        summary = summary,
                        cfg = cfg,
                        showDivider = idx < filteredMakers.lastIndex,
                        onClick = { onSelectMaker(summary.maker.id) },
                    )
                }
            }
        } else {
            if (filteredCustomers.isEmpty()) {
                item {
                    EmptyEditorialState(
                        icon = Icons.Outlined.Person,
                        title = if (selectedTab == 2) "No overdue accounts" else "No customers found",
                        message = if (selectedTab == 2) {
                            "Every registered client balance is currently settled."
                        } else {
                            "Register clients to track itemized purchase history, gold weight owed, payments, and advances."
                        },
                        actionLabel = "Add New Customer",
                        onAction = { showAddCustomerSheet = true },
                    )
                }
            } else {
                itemsIndexed(filteredCustomers, key = { _, it -> it.customer.id }) { idx, summary ->
                    val goldWeight = customerGoldWeightMap[summary.customer.id] ?: BigDecimal.ZERO
                    val owedGoldEq = if (goldRate24k > BigDecimal.ZERO && summary.outstandingInr > BigDecimal.ZERO) {
                        summary.outstandingInr.divide(goldRate24k, 3, RoundingMode.HALF_UP)
                    } else {
                        goldWeight
                    }
                    CustomerFlatListRow(
                        summary = summary,
                        goldMetricGrams = owedGoldEq,
                        isGoldOwed = summary.outstandingInr > BigDecimal.ZERO && goldRate24k > BigDecimal.ZERO,
                        cfg = cfg,
                        showDivider = idx < filteredCustomers.lastIndex,
                        onClick = { onSelectCustomer(summary.customer.id) },
                    )
                }
            }
        }
    }

    if (showAddMakerSheet) {
        AddMakerSheet(
            onDismiss = { showAddMakerSheet = false },
            onSave = { name, phone, address, startGold, startCash, notes ->
                onAddMaker(name, phone, address, startGold, startCash, notes) {
                    showAddMakerSheet = false
                }
            },
        )
    }

    if (showAddCustomerSheet) {
        AddCustomerSheet(
            onDismiss = { showAddCustomerSheet = false },
            onSave = { fullName, phone, address, notes ->
                onAddCustomer(fullName, phone, address, notes) {
                    showAddCustomerSheet = false
                }
            },
        )
    }
}

@Composable
private fun MakerFlatListRow(
    summary: BillingCalculator.MakerAccountSummary,
    cfg: DisplayPrecisionConfig,
    showDivider: Boolean,
    onClick: () -> Unit,
) {
    val statusTag = when {
        summary.pendingGoldGrams > BigDecimal.ZERO -> "GOLD DUE"
        summary.pendingMoneyInr > BigDecimal.ZERO -> "PENDING"
        else -> "SETTLED"
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("maker_card_${summary.maker.id}")
            .background(PureSurface),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LavenderOutlineMonogramBox(
                initials = summary.maker.name.trim().ifBlank { "K" },
                size = 38.dp,
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = summary.maker.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    StatusBadge(label = statusTag)
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "${summary.maker.phone.ifBlank { "Karigar Account" }} · ${summary.transactionCount} entries",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatGrams(summary.pendingGoldGrams, cfg),
                    style = NumericSmallStyle.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp),
                    color = ChampagneGoldText,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = formatInr(summary.pendingMoneyInr, cfg),
                    style = NumericSmallStyle.copy(fontSize = 12.sp),
                    color = if (summary.pendingMoneyInr > BigDecimal.ZERO) TextPrimary else TextSecondary,
                )
            }
        }
        if (showDivider) {
            HorizontalDivider(thickness = 1.dp, color = HairlineBorder)
        }
    }
}

@Composable
private fun CustomerFlatListRow(
    summary: BillingCalculator.CustomerAccountSummary,
    goldMetricGrams: BigDecimal,
    isGoldOwed: Boolean,
    cfg: DisplayPrecisionConfig,
    showDivider: Boolean,
    onClick: () -> Unit,
) {
    val statusLabel = when {
        summary.outstandingInr > BigDecimal.ZERO -> "DUE"
        summary.advanceInr > BigDecimal.ZERO -> "ADVANCE"
        else -> "SETTLED"
    }
    val initials = summary.customer.fullName
        .trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.take(1).uppercase() }
        .ifBlank { "C" }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("customer_card_${summary.customer.id}")
            .background(PureSurface),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LavenderOutlineMonogramBox(
                initials = initials,
                size = 38.dp,
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = summary.customer.fullName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    StatusBadge(label = statusLabel)
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "${summary.customer.customerCode} · ${summary.customer.phone.ifBlank { "No phone" }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.End) {
                when {
                    summary.outstandingInr > BigDecimal.ZERO -> {
                        Text(
                            text = formatInr(summary.outstandingInr, cfg),
                            style = NumericSmallStyle.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp),
                            color = StatusNegative,
                        )
                        if (goldMetricGrams > BigDecimal.ZERO) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${if (isGoldOwed) "≈ " else ""}${formatGrams(goldMetricGrams, cfg)}",
                                style = NumericSmallStyle.copy(fontSize = 12.sp),
                                color = ChampagneGoldText,
                            )
                        }
                    }
                    summary.advanceInr > BigDecimal.ZERO -> {
                        Text(
                            text = formatInr(summary.advanceInr, cfg),
                            style = NumericSmallStyle.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp),
                            color = StatusPositive,
                        )
                        if (goldMetricGrams > BigDecimal.ZERO) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = formatGrams(goldMetricGrams, cfg),
                                style = NumericSmallStyle.copy(fontSize = 12.sp),
                                color = ChampagneGoldText,
                            )
                        }
                    }
                    else -> {
                        Text(
                            text = formatInr(summary.totalPurchasesInr, cfg),
                            style = NumericSmallStyle.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp),
                            color = TextPrimary,
                        )
                        if (goldMetricGrams > BigDecimal.ZERO) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = formatGrams(goldMetricGrams, cfg),
                                style = NumericSmallStyle.copy(fontSize = 12.sp),
                                color = ChampagneGoldText,
                            )
                        }
                    }
                }
            }
        }
        if (showDivider) {
            HorizontalDivider(thickness = 1.dp, color = HairlineBorder)
        }
    }
}

@Composable
fun AddMakerSheet(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var startingGold by remember { mutableStateOf("0") }
    var startingCash by remember { mutableStateOf("0") }
    var notes by remember { mutableStateOf("") }
    var showOptional by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    EditorialBottomSheet(
        onDismissRequest = onDismiss,
        title = "Add Karigar / Maker",
        subtitle = "Create a dedicated gold & cash ledger account",
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            EditorialInputField(
                value = name,
                onValueChange = { name = it; error = null },
                label = "Maker Name *",
                placeholder = "e.g. Ramesh Soni",
                errorText = error,
                modifier = Modifier.testTag("add_maker_name_input"),
            )
            EditorialInputField(
                value = phone,
                onValueChange = { phone = it },
                label = "Phone Number",
                placeholder = "+91 98200 00000",
                keyboardType = KeyboardType.Phone,
            )

            ProgressiveDisclosureSection(
                expanded = showOptional,
                onToggle = { showOptional = !showOptional },
                collapsedLabel = "Add opening balances, address & notes (optional)",
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    EditorialInputField(
                        value = startingGold,
                        onValueChange = { startingGold = sanitizeDecimalInput(it, allowNegative = true) },
                        label = "Opening Fine Gold",
                        unitSuffix = "g",
                        isNumeric = true,
                        modifier = Modifier.weight(1f),
                    )
                    EditorialInputField(
                        value = startingCash,
                        onValueChange = { startingCash = sanitizeDecimalInput(it, allowNegative = true) },
                        label = "Opening Cash",
                        prefix = "₹",
                        isNumeric = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                EditorialInputField(
                    value = address,
                    onValueChange = { address = it },
                    label = "Workshop Address",
                    placeholder = "Street, lane, city",
                )
                EditorialInputField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = "Notes",
                    placeholder = "Specialization, wastage terms…",
                    singleLine = false,
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            EditorialButton(
                text = "Save Karigar Account",
                style = EditorialButtonStyle.CHAMPAGNE_PRIMARY,
                onClick = {
                    if (name.isBlank()) {
                        error = "Maker name is required."
                    } else {
                        onSave(name, phone, address, startingGold, startingCash, notes)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_maker_button"),
            )
        }
    }
}

@Composable
fun AddCustomerSheet(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit,
) {
    var fullName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var showOptional by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    EditorialBottomSheet(
        onDismissRequest = onDismiss,
        title = "Add New Customer",
        subtitle = "Auto-assigns a unique Customer ID for khata, billing & history",
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            EditorialInputField(
                value = fullName,
                onValueChange = { fullName = it; error = null },
                label = "Full Name *",
                placeholder = "e.g. Meera Deshmukh",
                errorText = error,
                modifier = Modifier.testTag("add_customer_name_input"),
            )
            EditorialInputField(
                value = phone,
                onValueChange = { phone = it },
                label = "Phone Number",
                placeholder = "+91 98111 22334",
                keyboardType = KeyboardType.Phone,
            )

            ProgressiveDisclosureSection(
                expanded = showOptional,
                onToggle = { showOptional = !showOptional },
                collapsedLabel = "Add address & client notes (optional)",
            ) {
                EditorialInputField(
                    value = address,
                    onValueChange = { address = it },
                    label = "Address",
                    placeholder = "Residence or office address",
                )
                EditorialInputField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = "Notes",
                    placeholder = "Preferences, anniversary, family reference…",
                    singleLine = false,
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            EditorialButton(
                text = "Save Customer",
                style = EditorialButtonStyle.CHAMPAGNE_PRIMARY,
                onClick = {
                    if (fullName.isBlank()) {
                        error = "Customer full name is required."
                    } else {
                        onSave(fullName, phone, address, notes)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_customer_button"),
            )
        }
    }
}
