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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AddShoppingCart
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Diamond
import androidx.compose.material.icons.outlined.Engineering
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.LedgerEntry
import com.example.data.LedgerEntryType
import com.example.data.OrderStatus
import com.example.data.RepairStatus
import com.example.domain.formatDateHeader
import com.example.domain.formatDateShort
import com.example.domain.formatGrams
import com.example.domain.formatInr
import com.example.domain.toSafeBigDecimal
import com.example.ui.components.EditorialButton
import com.example.ui.components.EditorialButtonStyle
import com.example.ui.components.EditorialDialog
import com.example.ui.components.EditorialIconButton
import com.example.ui.components.EditorialTransactionRow
import com.example.ui.components.EmptyEditorialState
import com.example.ui.components.LavenderOutlineIconBox
import com.example.ui.components.MetricStripItem
import com.example.ui.components.PrimaryPillActionRow
import com.example.ui.components.ProgressiveDisclosureSection
import com.example.ui.components.SectionHeader
import com.example.ui.components.SoftLuxuryTextTabs
import com.example.ui.components.SoftLuxuryTopBar
import com.example.ui.components.ThreeColumnMetricStrip
import com.example.ui.theme.ChampagneGoldText
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.NumericHeroStyle
import com.example.ui.theme.NumericMediumStyle
import com.example.ui.theme.NumericSmallStyle
import com.example.ui.theme.PureSurface
import com.example.ui.theme.StatusNegative
import com.example.ui.theme.StatusPositive
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.SuvarnaUiState
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Calendar

@Composable
fun HomeScreen(
    uiState: SuvarnaUiState,
    onOpenCalculator: () -> Unit,
    onOpenAddSale: () -> Unit,
    onOpenAddCustomer: () -> Unit,
    onOpenAddInventory: () -> Unit,
    onOpenMakerLedger: () -> Unit,
    onOpenRecordExpense: () -> Unit,
    onOpenRepairs: () -> Unit,
    onOpenOrders: () -> Unit,
    onOpenPurchases: () -> Unit,
    onOpenAllTransactions: () -> Unit,
    onOpenSettings: () -> Unit,
    onInspectLedgerEntry: (LedgerEntry) -> Unit,
) {
    val cfg = uiState.displayConfig
    val overview = uiState.overview
    val activeRepairsCount = remember(uiState.repairs) {
        uiState.repairs.count { RepairStatus.fromRaw(it.status).isActive }
    }
    val activeOrdersCount = remember(uiState.orders) {
        uiState.orders.count { OrderStatus.fromRaw(it.status).isActive }
    }
    val hasAlerts = overview.customerOutstandingInr > BigDecimal.ZERO ||
        overview.goldIssuedToMakersGrams > BigDecimal.ZERO ||
        activeRepairsCount > 0 ||
        activeOrdersCount > 0

    var showNotificationsDialog by remember { mutableStateOf(false) }
    var showMoreMetrics by rememberSaveable { mutableStateOf(false) }
    var selectedHubTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Daily Desk, 1 = Orders & Repairs

    val rate24k = uiState.profile.defaultGoldRate.toSafeBigDecimal()
    val rate22k = remember(rate24k) {
        rate24k.multiply(BigDecimal("0.916")).setScale(2, RoundingMode.HALF_UP)
    }
    val rateSilver999 = uiState.profile.defaultSilverRate.toSafeBigDecimal()

    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour < 12 -> "Good morning"
            hour < 17 -> "Good afternoon"
            else -> "Good evening"
        }
    }
    val ownerFirstName = uiState.profile.ownerName.trim().substringBefore(' ').ifBlank { "Atelier" }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PureSurface)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 14.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        // 1. Minimalist Flat Editorial Header
        item {
            SoftLuxuryTopBar(
                title = stringResource(R.string.brand_wordmark),
                subtitle = uiState.profile.shopName.ifBlank { "Jewellery Atelier & Ledger" },
                trailingActions = {
                    EditorialIconButton(
                        icon = Icons.Outlined.Notifications,
                        contentDescription = stringResource(R.string.cd_notifications),
                        showBadge = hasAlerts,
                        onClick = { showNotificationsDialog = true },
                        modifier = Modifier.testTag("home_notifications_button"),
                    )
                    EditorialIconButton(
                        icon = Icons.Outlined.Settings,
                        contentDescription = stringResource(R.string.cd_settings),
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("home_settings_button"),
                    )
                },
            )
        }

        // 2. Flat Editorial Bullion Hero Section (generous whitespace, zero boxes)
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = formatDateHeader().uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                            color = TextSecondary,
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "$greeting, $ownerFirstName",
                            style = MaterialTheme.typography.headlineLarge,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = "Edit Rates",
                        style = MaterialTheme.typography.labelMedium,
                        color = LavenderAccent,
                        modifier = Modifier
                            .clip(CircleShape)
                            .border(1.dp, LavenderAccent, CircleShape)
                            .clickable(onClick = onOpenSettings)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = "TODAY'S 24K FINE GOLD",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                    color = ChampagneGoldText,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = formatInr(rate24k, cfg),
                            style = NumericHeroStyle.copy(fontSize = 34.sp),
                            color = ChampagneGoldText,
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "/g",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            modifier = Modifier.padding(bottom = 5.dp),
                        )
                    }

                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = "22K · ${formatInr(rate22k, cfg)}/g",
                            style = NumericSmallStyle.copy(fontWeight = FontWeight.SemiBold),
                            color = TextPrimary,
                        )
                        Text(
                            text = "Silver 999 · ${formatInr(rateSilver999, cfg)}/g",
                            style = NumericSmallStyle,
                            color = TextSecondary,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(thickness = 1.dp, color = HairlineBorder)
            }
        }

        // 3. Flat Hairline-Divided 3-Column Summary Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ThreeColumnMetricStrip(
                    metrics = listOf(
                        MetricStripItem(
                            label = "Receivable",
                            value = formatInr(overview.customerOutstandingInr, cfg),
                            valueColor = ChampagneGoldText,
                        ),
                        MetricStripItem(
                            label = "Gold Stock",
                            value = formatGrams(overview.goldAvailableGrams, cfg),
                            valueColor = TextPrimary,
                        ),
                        MetricStripItem(
                            label = "With Makers",
                            value = formatGrams(overview.goldIssuedToMakersGrams, cfg),
                            valueColor = TextPrimary,
                        ),
                    ),
                )

                ProgressiveDisclosureSection(
                    expanded = showMoreMetrics,
                    onToggle = { showMoreMetrics = !showMoreMetrics },
                    collapsedLabel = "More figures (Maker payable, monthly sales & silver)",
                    expandedLabel = "Hide additional figures",
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        FlatStatColumn(
                            label = "Maker Payable",
                            amount = formatInr(overview.makerOutstandingInr, cfg),
                            caption = "${overview.activeMakersCount} karigars",
                            valueColor = ChampagneGoldText,
                            onClick = onOpenMakerLedger,
                            modifier = Modifier.weight(1f),
                        )
                        FlatStatColumn(
                            label = "Monthly Sales",
                            amount = formatInr(overview.monthlySalesInr, cfg),
                            caption = "Expenses ${formatInr(overview.monthlyExpensesInr, cfg)}",
                            valueColor = TextPrimary,
                            onClick = onOpenAllTransactions,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        // 4. Primary Solid Matte Gold Pill CTA + Lavender-Outlined Calculator Button
        item {
            PrimaryPillActionRow(
                actionText = "Create New Sale",
                actionIcon = Icons.Outlined.AddShoppingCart,
                onActionClick = onOpenAddSale,
                actionTestTag = "qa_add_sale",
                onFilterClick = onOpenCalculator,
                filterIcon = Icons.Outlined.Calculate,
                filterContentDescription = "Open Gold Calculator",
                filterTestTag = "qa_gold_calc",
            )
        }

        // 5. Horizontal Text Tabs for Atelier Desks
        item {
            SoftLuxuryTextTabs(
                tabs = listOf(
                    "Daily Desk" to "home_tab_daily",
                    "Orders & Repairs (${activeOrdersCount + activeRepairsCount})" to "home_tab_orders",
                ),
                selectedIndex = selectedHubTab,
                onSelect = { selectedHubTab = it },
                useGoldIndicator = true,
            )
        }

        // 6. Flat Editorial Icon Rows (38dp lavender-outlined rounded squares + hairline dividers, zero boxes)
        item {
            val actions = if (selectedHubTab == 0) {
                listOf(
                    QuickActionSpec("Jewellery Vault", "Catalogue & fine stock", "${overview.totalInventoryCount} pcs", Icons.Outlined.Diamond, "qa_add_jewellery", onOpenAddInventory),
                    QuickActionSpec("Karigar Ledger", "Gold issued & making accounts", "${overview.activeMakersCount} makers", Icons.Outlined.Engineering, "qa_maker_ledger", onOpenMakerLedger),
                    QuickActionSpec("Add Customer", "Register new khata profile", "New", Icons.Outlined.PersonAdd, "qa_add_customer", onOpenAddCustomer),
                    QuickActionSpec("Record Expense", "Shop rent, wages & daily cashbook", "Entry", Icons.AutoMirrored.Outlined.ReceiptLong, "qa_record_expense", onOpenRecordExpense),
                )
            } else {
                listOf(
                    QuickActionSpec("Customer Orders", "Custom gold & silver bookings", "$activeOrdersCount active", Icons.Outlined.Assignment, "qa_customer_orders", onOpenOrders),
                    QuickActionSpec("Repair Desk", "Drop-off, karigar handover & delivery", "$activeRepairsCount active", Icons.Outlined.Build, "qa_repair_desk", onOpenRepairs),
                    QuickActionSpec("Purchase History", "Filter by customer, year & ornament", "${uiState.sales.size} bills", Icons.AutoMirrored.Outlined.ReceiptLong, "qa_customer_purchases", onOpenPurchases),
                    QuickActionSpec("Gold Calculator", "Touch, weight & multi-ornament exchange", "Open", Icons.Outlined.Calculate, "qa_gold_calc_card", onOpenCalculator),
                )
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                actions.forEachIndexed { idx, spec ->
                    FlatQuickActionRow(
                        spec = spec,
                        showDivider = idx < actions.lastIndex,
                    )
                }
            }
        }

        // 7. Recent Activity List (Flat Editorial Hairline-Divided Rows)
        item {
            SectionHeader(
                title = "Recent Activity",
                actionLabel = "View all",
                onAction = onOpenAllTransactions,
            )
        }

        if (uiState.ledger.isEmpty()) {
            item {
                EmptyEditorialState(
                    icon = Icons.Outlined.AccountBalanceWallet,
                    title = "No transactions recorded yet",
                    message = "Begin with a jewellery sale, a karigar entry, or a shop expense. Optional sample data is available in Settings.",
                    actionLabel = "Create First Sale",
                    onAction = onOpenAddSale,
                )
            }
        } else {
            val recent = uiState.ledger.take(3)
            itemsIndexed(recent, key = { _, it -> it.id.ifBlank { it.referenceCode } }) { idx, entry ->
                val type = LedgerEntryType.fromRaw(entry.entryType)
                val fine = entry.fineGoldGrams.toSafeBigDecimal()
                val cash = entry.cashAmountInr.toSafeBigDecimal()
                val primaryDisplay = when {
                    cash.compareTo(BigDecimal.ZERO) != 0 -> formatInr(cash, cfg)
                    fine.compareTo(BigDecimal.ZERO) != 0 -> formatGrams(fine, cfg)
                    else -> "—"
                }
                val secondaryDisplay = if (cash.compareTo(BigDecimal.ZERO) != 0 && fine.compareTo(BigDecimal.ZERO) != 0) {
                    formatGrams(fine, cfg)
                } else null

                val isGoldFocused = type == LedgerEntryType.GOLD_ISSUED_TO_MAKER ||
                    type == LedgerEntryType.FINISHED_JEWELLERY_RECEIVED ||
                    type == LedgerEntryType.UNUSED_GOLD_RECEIVED

                val amountColor = when (type) {
                    LedgerEntryType.EXPENSE, LedgerEntryType.MAKER_CASH_PAID -> StatusNegative
                    LedgerEntryType.CUSTOMER_SALE, LedgerEntryType.CUSTOMER_PAYMENT,
                    LedgerEntryType.CUSTOMER_ADVANCE, LedgerEntryType.OTHER_INCOME -> StatusPositive
                    else -> if (isGoldFocused) ChampagneGoldText else TextPrimary
                }

                EditorialTransactionRow(
                    title = type.label,
                    subtitle = entry.personName,
                    dateText = formatDateShort(entry.entryDateMillis),
                    primaryAmount = primaryDisplay,
                    secondaryAmount = secondaryDisplay,
                    icon = ledgerEntryIcon(type),
                    amountColor = amountColor,
                    statusLabel = if (entry.status == "REVERSED") "REVERSED" else null,
                    showDivider = idx < recent.lastIndex,
                    onClick = { onInspectLedgerEntry(entry) },
                )
            }
        }
    }

    if (showNotificationsDialog) {
        EditorialDialog(
            onDismissRequest = { showNotificationsDialog = false },
            title = "Atelier Summary",
            subtitle = "Live figures calculated from your books",
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                AlertLine(
                    label = "Gold with Makers",
                    value = formatGrams(overview.goldIssuedToMakersGrams, cfg),
                    valueColor = ChampagneGoldText,
                )
                AlertLine(
                    label = "Customer Receivable",
                    value = formatInr(overview.customerOutstandingInr, cfg),
                    valueColor = TextPrimary,
                )
                AlertLine(
                    label = "Maker Payable",
                    value = formatInr(overview.makerOutstandingInr, cfg),
                    valueColor = TextPrimary,
                )
                AlertLine(
                    label = "Inventory Pieces",
                    value = "${overview.totalInventoryCount} items",
                    valueColor = StatusPositive,
                )
                AlertLine(
                    label = "Active Orders & Repairs",
                    value = "$activeOrdersCount orders · $activeRepairsCount repairs",
                    valueColor = TextPrimary,
                )
                Spacer(modifier = Modifier.height(14.dp))
                EditorialButton(
                    text = "Close",
                    style = EditorialButtonStyle.CHAMPAGNE_PRIMARY,
                    onClick = { showNotificationsDialog = false },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

private data class QuickActionSpec(
    val label: String,
    val caption: String,
    val trailingMetric: String,
    val icon: ImageVector,
    val testTag: String,
    val onClick: () -> Unit,
)

@Composable
private fun FlatStatColumn(
    label: String,
    amount: String,
    caption: String,
    valueColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
            color = ChampagneGoldText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = amount,
            style = NumericMediumStyle.copy(fontSize = 18.sp),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = caption,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun FlatQuickActionRow(
    spec: QuickActionSpec,
    showDivider: Boolean,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .testTag(spec.testTag)
                .clickable(onClick = spec.onClick)
                .padding(vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LavenderOutlineIconBox(
                icon = spec.icon,
                contentDescription = spec.label,
                size = 38.dp,
                iconSize = 18.dp,
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = spec.label,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = spec.caption,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = spec.trailingMetric,
                style = NumericSmallStyle,
                color = TextSecondary,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = LavenderAccent,
                modifier = Modifier.size(18.dp),
            )
        }
        if (showDivider) {
            HorizontalDivider(thickness = 1.dp, color = HairlineBorder)
        }
    }
}

@Composable
private fun AlertLine(label: String, value: String, valueColor: Color) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            Text(text = value, style = NumericSmallStyle.copy(fontWeight = FontWeight.Bold), color = valueColor)
        }
        HorizontalDivider(thickness = 1.dp, color = HairlineBorder)
    }
}

fun ledgerEntryIcon(type: LedgerEntryType): ImageVector = when (type) {
    LedgerEntryType.GOLD_ISSUED_TO_MAKER,
    LedgerEntryType.FINISHED_JEWELLERY_RECEIVED,
    LedgerEntryType.UNUSED_GOLD_RECEIVED -> Icons.Outlined.Diamond
    LedgerEntryType.MAKER_CASH_PAID,
    LedgerEntryType.MAKER_CASH_RECEIVED,
    LedgerEntryType.MAKER_MAKING_CHARGES,
    LedgerEntryType.MAKER_ADJUSTMENT -> Icons.Outlined.Engineering
    LedgerEntryType.CUSTOMER_SALE -> Icons.Outlined.AddShoppingCart
    LedgerEntryType.CUSTOMER_RETURN -> Icons.Outlined.SwapHoriz
    LedgerEntryType.EXPENSE -> Icons.AutoMirrored.Outlined.ReceiptLong
    else -> Icons.Outlined.AccountBalanceWallet
}
