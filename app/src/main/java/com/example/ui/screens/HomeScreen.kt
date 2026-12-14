package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AddShoppingCart
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Diamond
import androidx.compose.material.icons.outlined.Engineering
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.LedgerEntry
import com.example.data.LedgerEntryType
import com.example.domain.formatDateHeader
import com.example.domain.formatDateShort
import com.example.domain.formatGrams
import com.example.domain.formatInr
import com.example.domain.toSafeBigDecimal
import com.example.ui.components.EmptyGlassState
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassDialog
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassSurface
import com.example.ui.components.GlassTransactionCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.DeepForest
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSecondary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MintHighlight
import com.example.ui.theme.NumericLargeStyle
import com.example.ui.theme.NumericMediumStyle
import com.example.ui.theme.NumericSmallStyle
import com.example.ui.theme.StatusNegative
import com.example.ui.theme.StatusPositive
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.SuvarnaUiState
import java.math.BigDecimal

@Composable
fun HomeScreen(
    uiState: SuvarnaUiState,
    onOpenCalculator: () -> Unit,
    onOpenAddSale: () -> Unit,
    onOpenAddCustomer: () -> Unit,
    onOpenAddInventory: () -> Unit,
    onOpenMakerLedger: () -> Unit,
    onOpenRecordExpense: () -> Unit,
    onOpenAllTransactions: () -> Unit,
    onOpenSettings: () -> Unit,
    onInspectLedgerEntry: (LedgerEntry) -> Unit,
) {
    val cfg = uiState.displayConfig
    val overview = uiState.overview
    val hasAlerts = overview.customerOutstandingInr > BigDecimal.ZERO ||
        overview.goldIssuedToMakersGrams > BigDecimal.ZERO
    var showNotificationsDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        // Editorial non-conventional header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.brand_wordmark),
                        style = MaterialTheme.typography.headlineLarge.copy(
                            letterSpacing = 4.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = GoldAccent,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = formatDateHeader(),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassIconButton(
                        icon = Icons.Outlined.Notifications,
                        contentDescription = stringResource(R.string.cd_notifications),
                        showBadge = hasAlerts,
                        onClick = { showNotificationsDialog = true },
                        modifier = Modifier.testTag("home_notifications_button"),
                    )
                    GlassIconButton(
                        icon = Icons.Outlined.Settings,
                        contentDescription = stringResource(R.string.cd_settings),
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("home_settings_button"),
                    )
                }
            }
        }

        // Luxury Hero Section with studio jewellery photography & floating business position strip
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(248.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .border(1.dp, GlassBorder, RoundedCornerShape(28.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_jewellery_1797241046415),
                    contentDescription = stringResource(R.string.cd_hero_jewellery),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                // Controlled directional forest gradient so left typography stays razor-sharp
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color(0xE6071A14),
                                    0.58f to Color(0xA6071A14),
                                    1.0f to Color(0x45071A14),
                                )
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color(0x28071A14),
                                    0.65f to Color(0x66071A14),
                                    1.0f to Color(0xEB071A14),
                                )
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            text = uiState.profile.shopName.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
                            color = MintHighlight,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.brand_tagline),
                            style = MaterialTheme.typography.displayMedium,
                            color = TextPrimary,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.brand_subtitle),
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextSecondary,
                        )
                    }

                    // Compact translucent floating business position panel
                    GlassSurface(
                        shape = RoundedCornerShape(18.dp),
                        containerColor = Color(0x99081E17),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            HeroStatPill(
                                label = "24K Gold Rate",
                                value = "${formatInr(uiState.profile.defaultGoldRate.toSafeBigDecimal(), cfg)}/g",
                                valueColor = GoldAccent,
                            )
                            HeroStatPill(
                                label = "Stock Pieces",
                                value = "${overview.totalInventoryCount}",
                                valueColor = TextPrimary,
                            )
                            HeroStatPill(
                                label = "Karigars",
                                value = "${overview.activeMakersCount}",
                                valueColor = MintHighlight,
                            )
                        }
                    }
                }
            }
        }

        // Quick Actions (6 glass action panels wired to real screens/workflows)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(title = "Quick Actions")
                val actions = listOf(
                    QuickActionSpec("Gold Calculator", Icons.Outlined.Calculate, true, "qa_gold_calc", onOpenCalculator),
                    QuickActionSpec("New Sale / Bill", Icons.Outlined.AddShoppingCart, false, "qa_add_sale", onOpenAddSale),
                    QuickActionSpec("Add Customer", Icons.Outlined.PersonAdd, false, "qa_add_customer", onOpenAddCustomer),
                    QuickActionSpec("Add Jewellery", Icons.Outlined.Diamond, true, "qa_add_jewellery", onOpenAddInventory),
                    QuickActionSpec("Maker Ledger", Icons.Outlined.Engineering, false, "qa_maker_ledger", onOpenMakerLedger),
                    QuickActionSpec("Record Expense", Icons.AutoMirrored.Outlined.ReceiptLong, false, "qa_record_expense", onOpenRecordExpense),
                )
                actions.chunked(3).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        rowItems.forEach { spec ->
                            QuickActionTile(
                                spec = spec,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        // Business Overview — Clean numerical glass panels (strictly ZERO charts/graphs)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = "Business Overview",
                    actionLabel = "Accounts",
                    onAction = onOpenAllTransactions,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OverviewMetricPanel(
                        label = "Gold Available",
                        value = formatGrams(overview.goldAvailableGrams, cfg),
                        subtitle = "Fine gold in stock",
                        isGold = true,
                        modifier = Modifier.weight(1f),
                    )
                    OverviewMetricPanel(
                        label = "Gold with Makers",
                        value = formatGrams(overview.goldIssuedToMakersGrams, cfg),
                        subtitle = "Pending karigar fine",
                        isGold = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OverviewMetricPanel(
                        label = "Customer Due",
                        value = formatInr(overview.customerOutstandingInr, cfg),
                        subtitle = "Receivable balance",
                        accentColor = MintHighlight,
                        modifier = Modifier.weight(1f),
                    )
                    OverviewMetricPanel(
                        label = "Maker Due",
                        value = formatInr(overview.makerOutstandingInr, cfg),
                        subtitle = "Payable to karigars",
                        accentColor = GoldAccent,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OverviewMetricPanel(
                        label = "Monthly Sales",
                        value = formatInr(overview.monthlySalesInr, cfg),
                        subtitle = "This month billed",
                        accentColor = StatusPositive,
                        modifier = Modifier.weight(1f),
                    )
                    OverviewMetricPanel(
                        label = "Monthly Expenses",
                        value = formatInr(overview.monthlyExpensesInr, cfg),
                        subtitle = "This month spend",
                        accentColor = StatusNegative,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Recent Activity
        item {
            SectionHeader(
                title = "Recent Activity",
                actionLabel = "Full Ledger",
                onAction = onOpenAllTransactions,
            )
        }

        if (uiState.ledger.isEmpty()) {
            item {
                EmptyGlassState(
                    icon = Icons.Outlined.AccountBalanceWallet,
                    title = "No transactions recorded yet",
                    message = "Start by recording a jewellery sale, issuing gold to a maker, or logging a shop expense. You can also load optional sample data from Settings.",
                    actionLabel = "Create First Sale",
                    onAction = onOpenAddSale,
                )
            }
        } else {
            items(uiState.ledger.take(8), key = { it.id.ifBlank { it.referenceCode } }) { entry ->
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
                    else -> if (isGoldFocused) GoldAccent else TextPrimary
                }

                GlassTransactionCard(
                    title = type.label,
                    subtitle = entry.personName,
                    dateText = formatDateShort(entry.entryDateMillis),
                    primaryAmount = primaryDisplay,
                    secondaryAmount = secondaryDisplay,
                    icon = ledgerEntryIcon(type),
                    amountColor = amountColor,
                    statusLabel = if (entry.status == "REVERSED") "REVERSED" else null,
                    isGoldAccent = isGoldFocused,
                    onClick = { onInspectLedgerEntry(entry) },
                )
            }
        }
    }

    if (showNotificationsDialog) {
        GlassDialog(
            onDismissRequest = { showNotificationsDialog = false },
            title = "Shop Alerts & Balances",
            subtitle = "Live summary derived from your books",
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AlertLine(
                    label = "Gold Issued to Makers",
                    value = formatGrams(overview.goldIssuedToMakersGrams, cfg),
                    valueColor = GoldAccent,
                )
                AlertLine(
                    label = "Customer Outstanding",
                    value = formatInr(overview.customerOutstandingInr, cfg),
                    valueColor = MintHighlight,
                )
                AlertLine(
                    label = "Maker Payable Balance",
                    value = formatInr(overview.makerOutstandingInr, cfg),
                    valueColor = TextPrimary,
                )
                AlertLine(
                    label = "Active Inventory Stock",
                    value = "${overview.totalInventoryCount} items",
                    valueColor = StatusPositive,
                )
                Spacer(modifier = Modifier.height(8.dp))
                GlassButton(
                    text = "Close",
                    onClick = { showNotificationsDialog = false },
                    primary = false,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

private data class QuickActionSpec(
    val label: String,
    val icon: ImageVector,
    val isGold: Boolean,
    val testTag: String,
    val onClick: () -> Unit,
)

@Composable
private fun QuickActionTile(
    spec: QuickActionSpec,
    modifier: Modifier = Modifier,
) {
    GlassCard(
        modifier = modifier.testTag(spec.testTag),
        shape = RoundedCornerShape(18.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 14.dp),
        onClick = spec.onClick,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (spec.isGold) GoldAccent.copy(alpha = 0.14f)
                        else EmeraldAccent.copy(alpha = 0.16f)
                    )
                    .border(
                        1.dp,
                        if (spec.isGold) GoldAccent.copy(alpha = 0.30f) else GlassBorder,
                        RoundedCornerShape(12.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = spec.icon,
                    contentDescription = spec.label,
                    tint = if (spec.isGold) GoldAccent else MintHighlight,
                    modifier = Modifier.size(19.dp),
                )
            }
            Spacer(modifier = Modifier.height(9.dp))
            Text(
                text = spec.label,
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun HeroStatPill(
    label: String,
    value: String,
    valueColor: Color,
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = NumericSmallStyle.copy(fontWeight = FontWeight.SemiBold),
            color = valueColor,
        )
    }
}

@Composable
private fun OverviewMetricPanel(
    label: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    isGold: Boolean = false,
    accentColor: Color = if (isGold) GoldAccent else TextPrimary,
) {
    GlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        accentBorder = if (isGold) GoldAccent.copy(alpha = 0.28f) else GlassBorder,
        contentPadding = PaddingValues(14.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = value,
            style = NumericMediumStyle.copy(fontSize = 19.sp),
            color = accentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted,
            maxLines = 1,
        )
    }
}

@Composable
private fun AlertLine(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(GlassSecondary)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Text(text = value, style = NumericSmallStyle.copy(fontWeight = FontWeight.SemiBold), color = valueColor)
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
