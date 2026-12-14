package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Engineering
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.BillingCalculator
import com.example.domain.DisplayPrecisionConfig
import com.example.domain.formatGrams
import com.example.domain.formatInr
import com.example.ui.components.EmptyGlassState
import com.example.ui.components.GlassBottomSheet
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassInputField
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSecondary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MintHighlight
import com.example.ui.theme.NumericSmallStyle
import com.example.ui.theme.StatusNegative
import com.example.ui.theme.StatusPositive
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.SuvarnaUiState
import java.math.BigDecimal

@Composable
fun PeopleScreen(
    uiState: SuvarnaUiState,
    initialTab: Int = 0, // 0 = Makers, 1 = Customers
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

    val filteredMakers = remember(uiState.makerSummaries, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) uiState.makerSummaries
        else uiState.makerSummaries.filter {
            it.maker.name.lowercase().contains(q) || it.maker.phone.lowercase().contains(q)
        }
    }

    val filteredCustomers = remember(uiState.customerSummaries, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) uiState.customerSummaries
        else uiState.customerSummaries.filter {
            it.customer.fullName.lowercase().contains(q) ||
                it.customer.phone.lowercase().contains(q) ||
                it.customer.customerCode.lowercase().contains(q)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (selectedTab == 0) "Makers & Karigars" else "Customers",
                        style = MaterialTheme.typography.displayMedium,
                        color = TextPrimary,
                    )
                    Text(
                        text = if (selectedTab == 0) "${uiState.makers.size} artisan accounts" else "${uiState.customers.size} registered buyers",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                GlassIconButton(
                    icon = Icons.Outlined.Add,
                    contentDescription = if (selectedTab == 0) "Add Maker" else "Add Customer",
                    onClick = {
                        if (selectedTab == 0) showAddMakerSheet = true else showAddCustomerSheet = true
                    },
                    modifier = Modifier.testTag("people_add_button"),
                )
            }
        }

        // Segmented Switcher
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(GlassSecondary)
                    .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                PeopleTabPill(
                    label = "Makers (${uiState.makers.size})",
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("people_makers_tab"),
                )
                PeopleTabPill(
                    label = "Customers (${uiState.customers.size})",
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("people_customers_tab"),
                )
            }
        }

        // Search Bar
        item {
            GlassInputField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = if (selectedTab == 0) "Search Makers" else "Search by Name, Phone, or Customer ID",
                placeholder = if (selectedTab == 0) "Name or phone…" else "e.g. Meera, 98111, CUST-…",
                leadingIcon = Icons.Outlined.Search,
                modifier = Modifier.testTag("people_search_input"),
            )
        }

        if (selectedTab == 0) {
            if (filteredMakers.isEmpty()) {
                item {
                    EmptyGlassState(
                        icon = Icons.Outlined.Engineering,
                        title = "No makers found",
                        message = "Create an individual karigar ledger to track gold issued, finished jewellery received, making charges, and cash settlements.",
                        actionLabel = "Add Maker",
                        onAction = { showAddMakerSheet = true },
                    )
                }
            } else {
                items(filteredMakers, key = { it.maker.id }) { summary ->
                    MakerRowCard(
                        summary = summary,
                        cfg = cfg,
                        onClick = { onSelectMaker(summary.maker.id) },
                    )
                }
            }
        } else {
            if (filteredCustomers.isEmpty()) {
                item {
                    EmptyGlassState(
                        icon = Icons.Outlined.Person,
                        title = "No customers found",
                        message = "Register customers to track itemized purchase history, payments, outstanding balances, and advances.",
                        actionLabel = "Add Customer",
                        onAction = { showAddCustomerSheet = true },
                    )
                }
            } else {
                items(filteredCustomers, key = { it.customer.id }) { summary ->
                    CustomerRowCard(
                        summary = summary,
                        cfg = cfg,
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
private fun PeopleTabPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) EmeraldAccent.copy(alpha = 0.28f) else Color.Transparent)
            .border(
                1.dp,
                if (selected) EmeraldAccent.copy(alpha = 0.65f) else Color.Transparent,
                RoundedCornerShape(12.dp),
            )
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) MintHighlight else TextSecondary,
        )
    }
}

@Composable
private fun MakerRowCard(
    summary: BillingCalculator.MakerAccountSummary,
    cfg: DisplayPrecisionConfig,
    onClick: () -> Unit,
) {
    GlassCard(
        onClick = onClick,
        contentPadding = PaddingValues(15.dp),
        modifier = Modifier.testTag("maker_card_${summary.maker.id}"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(GoldAccent.copy(alpha = 0.16f))
                    .border(1.dp, GoldAccent.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = summary.maker.name.take(1).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = GoldAccent,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = summary.maker.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${summary.maker.phone.ifBlank { "No phone" }} · ${summary.transactionCount} entries",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatGrams(summary.pendingGoldGrams, cfg),
                    style = NumericSmallStyle.copy(fontWeight = FontWeight.SemiBold),
                    color = GoldAccent,
                )
                Text(
                    text = formatInr(summary.pendingMoneyInr, cfg),
                    style = NumericSmallStyle,
                    color = if (summary.pendingMoneyInr > BigDecimal.ZERO) MintHighlight else TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun CustomerRowCard(
    summary: BillingCalculator.CustomerAccountSummary,
    cfg: DisplayPrecisionConfig,
    onClick: () -> Unit,
) {
    GlassCard(
        onClick = onClick,
        contentPadding = PaddingValues(15.dp),
        modifier = Modifier.testTag("customer_card_${summary.customer.id}"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(EmeraldAccent.copy(alpha = 0.18f))
                    .border(1.dp, EmeraldAccent.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = summary.customer.fullName.take(1).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = MintHighlight,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = summary.customer.fullName,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${summary.customer.customerCode} · ${summary.customer.phone.ifBlank { "No phone" }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                when {
                    summary.outstandingInr > BigDecimal.ZERO -> {
                        Text(
                            text = formatInr(summary.outstandingInr, cfg),
                            style = NumericSmallStyle.copy(fontWeight = FontWeight.SemiBold),
                            color = StatusNegative,
                        )
                        Text(text = "Due", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    }
                    summary.advanceInr > BigDecimal.ZERO -> {
                        Text(
                            text = formatInr(summary.advanceInr, cfg),
                            style = NumericSmallStyle.copy(fontWeight = FontWeight.SemiBold),
                            color = StatusPositive,
                        )
                        Text(text = "Advance", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    }
                    else -> {
                        Text(
                            text = formatInr(summary.totalPurchasesInr, cfg),
                            style = NumericSmallStyle,
                            color = MintHighlight,
                        )
                        Text(text = "Settled", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    }
                }
            }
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
    var error by remember { mutableStateOf<String?>(null) }

    GlassBottomSheet(
        onDismissRequest = onDismiss,
        title = "Add Karigar / Maker",
        subtitle = "Create a dedicated gold & cash ledger account",
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GlassInputField(
                value = name,
                onValueChange = { name = it; error = null },
                label = "Maker Name *",
                placeholder = "e.g. Ramesh Soni",
                errorText = error,
                modifier = Modifier.testTag("add_maker_name_input"),
            )
            GlassInputField(
                value = phone,
                onValueChange = { phone = it },
                label = "Phone Number",
                placeholder = "+91 98200 00000",
                keyboardType = KeyboardType.Phone,
            )
            GlassInputField(
                value = address,
                onValueChange = { address = it },
                label = "Workshop Address",
                placeholder = "Street, lane, city",
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassInputField(
                    value = startingGold,
                    onValueChange = { startingGold = sanitizeDecimalInput(it, allowNegative = true) },
                    label = "Opening Fine Gold",
                    unitSuffix = "g",
                    isNumeric = true,
                    modifier = Modifier.weight(1f),
                )
                GlassInputField(
                    value = startingCash,
                    onValueChange = { startingCash = sanitizeDecimalInput(it, allowNegative = true) },
                    label = "Opening Cash",
                    prefix = "₹",
                    isNumeric = true,
                    modifier = Modifier.weight(1f),
                )
            }
            GlassInputField(
                value = notes,
                onValueChange = { notes = it },
                label = "Notes",
                placeholder = "Specialization, wastage terms…",
                singleLine = false,
            )
            Spacer(modifier = Modifier.height(6.dp))
            GlassButton(
                text = "Save Maker Account",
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
    var error by remember { mutableStateOf<String?>(null) }

    GlassBottomSheet(
        onDismissRequest = onDismiss,
        title = "Add Customer",
        subtitle = "Auto-assigns a unique Customer ID for billing & history",
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GlassInputField(
                value = fullName,
                onValueChange = { fullName = it; error = null },
                label = "Full Name *",
                placeholder = "e.g. Meera Deshmukh",
                errorText = error,
                modifier = Modifier.testTag("add_customer_name_input"),
            )
            GlassInputField(
                value = phone,
                onValueChange = { phone = it },
                label = "Phone Number",
                placeholder = "+91 98111 22334",
                keyboardType = KeyboardType.Phone,
            )
            GlassInputField(
                value = address,
                onValueChange = { address = it },
                label = "Address",
                placeholder = "Residence or office address",
            )
            GlassInputField(
                value = notes,
                onValueChange = { notes = it },
                label = "Notes",
                placeholder = "Preferences, anniversary, family reference…",
                singleLine = false,
            )
            Spacer(modifier = Modifier.height(6.dp))
            GlassButton(
                text = "Save Customer",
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
