package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.JEWELLERY_CATEGORIES
import com.example.data.MakingChargeType
import com.example.data.MetalType
import com.example.data.PaymentMethod
import com.example.data.PricingMode
import com.example.data.SaleInvoice
import com.example.domain.formatDateShort
import com.example.domain.formatGrams
import com.example.domain.formatInr
import com.example.domain.toSafeBigDecimal
import com.example.ui.components.EditorialBackground
import com.example.ui.components.EditorialButton
import com.example.ui.components.EditorialButtonStyle
import com.example.ui.components.EditorialCard
import com.example.ui.components.EditorialDialog
import com.example.ui.components.EditorialIconButton
import com.example.ui.components.EditorialInputField
import com.example.ui.components.EditorialSelectableChip
import com.example.ui.components.EmptyEditorialState
import com.example.ui.components.ExchangeOrnamentsBreakdownStrip
import com.example.ui.components.MetricStripItem
import com.example.ui.components.PrimaryPillActionRow
import com.example.ui.components.PrintBillAnimationDialog
import com.example.ui.components.PrintDocumentSpec
import com.example.ui.components.SoftLuxuryTopBar
import com.example.ui.components.StatusBadge
import com.example.ui.components.ThreeColumnMetricStrip
import com.example.ui.theme.ChampagneGoldText
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.LavenderInk
import com.example.ui.theme.LavenderSurface
import com.example.ui.theme.NumericMediumStyle
import com.example.ui.theme.NumericSmallStyle
import com.example.ui.theme.PureSurface
import com.example.ui.theme.SecondaryBackground
import com.example.ui.theme.SoftLilac
import com.example.ui.theme.StatusNegative
import com.example.ui.theme.StatusPositive
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmIvory
import com.example.ui.theme.WarmIvoryBorder
import com.example.viewmodel.SuvarnaUiState
import java.math.BigDecimal
import java.util.Calendar

private val MONTH_NAMES = listOf(
    0 to "Jan", 1 to "Feb", 2 to "Mar", 3 to "Apr", 4 to "May", 5 to "Jun",
    6 to "Jul", 7 to "Aug", 8 to "Sep", 9 to "Oct", 10 to "Nov", 11 to "Dec",
)

@Composable
fun PurchaseHistoryScreen(
    uiState: SuvarnaUiState,
    onBack: () -> Unit,
    onNewSale: () -> Unit,
    onUpdateSale: (SaleInvoice, BigDecimal, PaymentMethod, String) -> Unit,
    onDeleteSale: (String) -> Unit,
) {
    BackHandler { onBack() }

    val cfg = uiState.displayConfig
    var customerSearch by remember { mutableStateOf("") }
    var selectedCustomerName by remember { mutableStateOf("ALL") }
    var selectedYear by remember { mutableStateOf<Int?>(null) }
    var selectedMonth by remember { mutableStateOf<Int?>(null) }
    var selectedOrnamentType by remember { mutableStateOf("ALL") }
    var selectedMetal by remember { mutableStateOf("ALL") }

    var printingSale by remember { mutableStateOf<SaleInvoice?>(null) }
    var editingSale by remember { mutableStateOf<SaleInvoice?>(null) }
    var deletingSale by remember { mutableStateOf<SaleInvoice?>(null) }

    val distinctCustomers = remember(uiState.sales) {
        uiState.sales.map { it.customerName.trim() }.filter { it.isNotBlank() }.distinct().sorted()
    }

    val distinctYears = remember(uiState.sales) {
        val cal = Calendar.getInstance()
        val years = uiState.sales.mapNotNull { sale ->
            if (sale.saleDateMillis > 0L) {
                cal.timeInMillis = sale.saleDateMillis
                cal.get(Calendar.YEAR)
            } else {
                null
            }
        }.distinct().sortedDescending()
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        if (years.isEmpty()) listOf(currentYear) else years
    }

    val ornamentTypes = remember(uiState.sales) {
        val fromSales = uiState.sales.flatMap { s -> s.items.map { it.category } }.filter { it.isNotBlank() }
        (fromSales + JEWELLERY_CATEGORIES).distinct()
    }

    val filteredSales = remember(
        uiState.sales,
        customerSearch,
        selectedCustomerName,
        selectedYear,
        selectedMonth,
        selectedOrnamentType,
        selectedMetal,
    ) {
        val cal = Calendar.getInstance()
        uiState.sales.filter { sale ->
            val q = customerSearch.trim()
            val matchesQuery = q.isBlank() ||
                sale.customerName.contains(q, ignoreCase = true) ||
                sale.invoiceNumber.contains(q, ignoreCase = true) ||
                sale.items.any {
                    it.itemName.contains(q, ignoreCase = true) ||
                        it.category.contains(q, ignoreCase = true)
                }

            val matchesCustomerChip = selectedCustomerName == "ALL" ||
                sale.customerName.equals(selectedCustomerName, ignoreCase = true)

            val matchesDate = if (selectedYear == null && selectedMonth == null) {
                true
            } else if (sale.saleDateMillis <= 0L) {
                false
            } else {
                cal.timeInMillis = sale.saleDateMillis
                val yOk = selectedYear == null || cal.get(Calendar.YEAR) == selectedYear
                val mOk = selectedMonth == null || cal.get(Calendar.MONTH) == selectedMonth
                yOk && mOk
            }

            val matchesOrnament = selectedOrnamentType == "ALL" ||
                sale.items.any { it.category.equals(selectedOrnamentType, ignoreCase = true) }

            val matchesMetal = selectedMetal == "ALL" ||
                sale.items.any { it.metalType.equals(selectedMetal, ignoreCase = true) }

            matchesQuery && matchesCustomerChip && matchesDate && matchesOrnament && matchesMetal
        }
    }

    val totalBilled = remember(filteredSales) {
        filteredSales.fold(BigDecimal.ZERO) { acc, s -> acc.add(s.subtotalInr.toSafeBigDecimal()) }
    }
    val totalCollected = remember(filteredSales) {
        filteredSales.fold(BigDecimal.ZERO) { acc, s ->
            acc.add(s.amountPaidInr.toSafeBigDecimal()).add(s.exchangeValueInr.toSafeBigDecimal())
        }
    }
    val totalPending = remember(filteredSales) {
        filteredSales.fold(BigDecimal.ZERO) { acc, s -> acc.add(s.pendingAmountInr.toSafeBigDecimal()) }
    }
    val hasActiveFilter = customerSearch.isNotBlank() ||
        selectedCustomerName != "ALL" ||
        selectedYear != null ||
        selectedMonth != null ||
        selectedOrnamentType != "ALL" ||
        selectedMetal != "ALL"

    EditorialBackground {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                SoftLuxuryTopBar(
                    title = "Customer Purchases",
                    subtitle = "Filter by client, year & ornament",
                    onBack = onBack,
                    backTestTag = "purchases_back_button",
                )
            }

            // 3-Column Summary Strip
            item {
                ThreeColumnMetricStrip(
                    metrics = listOf(
                        MetricStripItem(
                            label = "Bills",
                            value = "${filteredSales.size}",
                            valueColor = TextPrimary,
                        ),
                        MetricStripItem(
                            label = "Total Billed",
                            value = formatInr(totalBilled, cfg),
                            valueColor = ChampagneGoldText,
                            caption = if (totalCollected > BigDecimal.ZERO) "Paid ${formatInr(totalCollected, cfg)}" else null,
                        ),
                        MetricStripItem(
                            label = "Pending Due",
                            value = formatInr(totalPending, cfg),
                            valueColor = if (totalPending > BigDecimal.ZERO) StatusNegative else StatusPositive,
                        ),
                    ),
                )
            }

            // Primary Outlined Gold Pill CTA
            item {
                PrimaryPillActionRow(
                    actionText = "Create New Sale Bill",
                    actionIcon = Icons.Outlined.Add,
                    onActionClick = onNewSale,
                    actionTestTag = "purchases_new_sale_button",
                )
            }

            // Filter Panel
            item {
                EditorialCard(containerColor = PureSurface, contentPadding = PaddingValues(14.dp)) {
                    EditorialInputField(
                        value = customerSearch,
                        onValueChange = { customerSearch = it },
                        label = "Search Customer, Invoice, or Ornament",
                        placeholder = "Type customer name or ornament…",
                        leadingIcon = Icons.Outlined.Search,
                        modifier = Modifier.testTag("purchases_search_input"),
                    )

                    if (distinctCustomers.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Text("Filter by Customer", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                EditorialSelectableChip(
                                    label = "All Customers",
                                    selected = selectedCustomerName == "ALL",
                                    onClick = { selectedCustomerName = "ALL" },
                                )
                            }
                            items(distinctCustomers) { cname ->
                                EditorialSelectableChip(
                                    label = cname,
                                    selected = selectedCustomerName == cname,
                                    onClick = { selectedCustomerName = cname },
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text("Filter by Year & Month", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            EditorialSelectableChip(
                                label = "All Years",
                                selected = selectedYear == null,
                                onClick = {
                                    selectedYear = null
                                    selectedMonth = null
                                },
                            )
                        }
                        items(distinctYears) { yr ->
                            EditorialSelectableChip(
                                label = yr.toString(),
                                selected = selectedYear == yr,
                                onClick = { selectedYear = yr },
                                goldTone = true,
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            EditorialSelectableChip(
                                label = "All Months",
                                selected = selectedMonth == null,
                                onClick = { selectedMonth = null },
                            )
                        }
                        items(MONTH_NAMES) { (mIndex, mLabel) ->
                            EditorialSelectableChip(
                                label = mLabel,
                                selected = selectedMonth == mIndex,
                                onClick = { selectedMonth = mIndex },
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text("Filter by Ornament Type & Metal", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("ALL" to "All Metals", MetalType.GOLD.name to "Gold", MetalType.SILVER.name to "Silver").forEach { (k, lbl) ->
                            EditorialSelectableChip(
                                label = lbl,
                                selected = selectedMetal == k,
                                onClick = { selectedMetal = k },
                                goldTone = k == MetalType.GOLD.name,
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            EditorialSelectableChip(
                                label = "All Ornaments",
                                selected = selectedOrnamentType == "ALL",
                                onClick = { selectedOrnamentType = "ALL" },
                            )
                        }
                        items(ornamentTypes) { type ->
                            EditorialSelectableChip(
                                label = type,
                                selected = selectedOrnamentType == type,
                                onClick = { selectedOrnamentType = type },
                            )
                        }
                    }

                    if (hasActiveFilter) {
                        Spacer(Modifier.height(10.dp))
                        EditorialButton(
                            text = "Clear All Filters",
                            onClick = {
                                customerSearch = ""
                                selectedCustomerName = "ALL"
                                selectedYear = null
                                selectedMonth = null
                                selectedOrnamentType = "ALL"
                                selectedMetal = "ALL"
                            },
                            style = EditorialButtonStyle.OUTLINED_SECONDARY,
                            modifier = Modifier.fillMaxWidth().testTag("clear_purchase_filters_button"),
                        )
                    }
                }
            }

            if (filteredSales.isEmpty()) {
                item {
                    EmptyEditorialState(
                        icon = Icons.Outlined.ReceiptLong,
                        title = if (hasActiveFilter) "No Matching Purchases" else "No Customer Purchases Yet",
                        message = if (hasActiveFilter) {
                            "Try clearing or broadening the customer, year/month, or ornament type filters."
                        } else {
                            "Create a jewellery sale bill to start tracking customer purchases across Gold and Silver ornaments."
                        },
                        actionLabel = if (hasActiveFilter) "Reset Filters" else "Create First Sale",
                        onAction = {
                            if (hasActiveFilter) {
                                customerSearch = ""
                                selectedCustomerName = "ALL"
                                selectedYear = null
                                selectedMonth = null
                                selectedOrnamentType = "ALL"
                                selectedMetal = "ALL"
                            } else {
                                onNewSale()
                            }
                        },
                    )
                }
            } else {
                items(filteredSales, key = { it.id }) { sale ->
                    PurchaseInvoiceCard(
                        sale = sale,
                        uiState = uiState,
                        onPrint = { printingSale = sale },
                        onEdit = { editingSale = sale },
                        onDelete = { deletingSale = sale },
                    )
                }
            }
        }
    }

    editingSale?.let { sale ->
        var paidText by remember(sale.id) { mutableStateOf(sale.amountPaidInr) }
        var paymentMethod by remember(sale.id) { mutableStateOf(PaymentMethod.fromRaw(sale.paymentMethod)) }
        var notesText by remember(sale.id) { mutableStateOf(sale.notes) }

        EditorialDialog(
            onDismissRequest = { editingSale = null },
            title = "Edit Invoice ${sale.invoiceNumber}",
            subtitle = "${sale.customerName} · Total ${formatInr(sale.subtotalInr.toSafeBigDecimal(), cfg)}",
        ) {
            EditorialInputField(
                value = paidText,
                onValueChange = { paidText = it },
                label = "Amount Paid (₹)",
                prefix = "₹",
                isNumeric = true,
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PaymentMethod.entries.forEach { method ->
                    EditorialSelectableChip(
                        label = method.label,
                        selected = paymentMethod == method,
                        onClick = { paymentMethod = method },
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            EditorialInputField(
                value = notesText,
                onValueChange = { notesText = it },
                label = "Notes",
                singleLine = false,
            )
            Spacer(Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                EditorialButton(
                    text = "Cancel",
                    onClick = { editingSale = null },
                    style = EditorialButtonStyle.OUTLINED_SECONDARY,
                    modifier = Modifier.weight(1f),
                )
                EditorialButton(
                    text = "Save",
                    onClick = {
                        onUpdateSale(sale, paidText.toSafeBigDecimal(), paymentMethod, notesText.trim())
                        editingSale = null
                    },
                    style = EditorialButtonStyle.LAVENDER_PRIMARY,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    deletingSale?.let { sale ->
        EditorialDialog(
            onDismissRequest = { deletingSale = null },
            title = "Delete Invoice?",
            subtitle = "${sale.invoiceNumber} · ${sale.customerName}",
        ) {
            Text(
                "This permanently removes the invoice record from purchase history.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )
            Spacer(Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                EditorialButton(
                    text = "Cancel",
                    onClick = { deletingSale = null },
                    style = EditorialButtonStyle.OUTLINED_SECONDARY,
                    modifier = Modifier.weight(1f),
                )
                EditorialButton(
                    text = "Delete",
                    onClick = {
                        onDeleteSale(sale.id)
                        deletingSale = null
                    },
                    style = EditorialButtonStyle.LAVENDER_PRIMARY,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    printingSale?.let { sale ->
        val customer = uiState.customers.firstOrNull { it.id == sale.customerId }
        PrintBillAnimationDialog(
            profile = uiState.profile,
            spec = PrintDocumentSpec.CustomerInvoiceDoc(invoice = sale, customer = customer, cfg = cfg),
            onDismiss = { printingSale = null },
        )
    }
}

@Composable
private fun PurchaseInvoiceCard(
    sale: SaleInvoice,
    uiState: SuvarnaUiState,
    onPrint: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val cfg = uiState.displayConfig
    val exchangeVal = sale.exchangeValueInr.toSafeBigDecimal()
    val pendingVal = sale.pendingAmountInr.toSafeBigDecimal()

    EditorialCard(containerColor = PureSurface) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = sale.invoiceNumber,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = ChampagneGoldText,
                    )
                    StatusBadge(label = sale.status)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = sale.customerName,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${formatDateShort(sale.saleDateMillis)} · ${PaymentMethod.fromRaw(sale.paymentMethod).label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                EditorialIconButton(
                    icon = Icons.Outlined.Print,
                    contentDescription = "Print PDF bill",
                    onClick = onPrint,
                    tint = ChampagneGoldText,
                    size = 38.dp,
                )
                EditorialIconButton(
                    icon = Icons.Outlined.Edit,
                    contentDescription = "Edit invoice",
                    onClick = onEdit,
                    size = 38.dp,
                )
                EditorialIconButton(
                    icon = Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete invoice",
                    onClick = onDelete,
                    tint = StatusNegative,
                    size = 38.dp,
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = HairlineBorder)
        Spacer(Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            sale.items.forEach { item ->
                val metal = MetalType.fromRaw(item.metalType)
                val makingInfo = if (
                    PricingMode.fromRaw(item.pricingMode) == PricingMode.CARAT_PLUS_MAKING_PERCENT &&
                    MakingChargeType.fromRaw(item.makingChargeType) == MakingChargeType.PERCENT &&
                    item.makingPercent.toSafeBigDecimal() > BigDecimal.ZERO
                ) {
                    "Making ${item.makingPercent}%"
                } else {
                    "Making ${formatInr(item.makingChargesInr.toSafeBigDecimal(), cfg)}"
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "[${metal.label}] ${item.itemName} · ${item.category}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${formatGrams(item.netWeightGrams.toSafeBigDecimal(), cfg)} · ${item.purityTouch}% · $makingInfo",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = formatInr(item.finalPriceInr.toSafeBigDecimal(), cfg),
                        style = NumericSmallStyle.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimary,
                    )
                }
            }
        }

        if (exchangeVal > BigDecimal.ZERO || sale.exchangeItems.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            ExchangeOrnamentsBreakdownStrip(
                exchangeItems = sale.exchangeItems,
                legacyMetalType = sale.exchangeMetalType,
                legacyDescription = sale.exchangeDescription,
                legacyWeightGrams = sale.exchangeWeightGrams,
                legacyPurityTouch = sale.exchangePurityTouch,
                totalExchangeValueInr = exchangeVal,
                cfg = cfg,
            )
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(SecondaryBackground)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text("TOTAL", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Text(formatInr(sale.subtotalInr.toSafeBigDecimal(), cfg), style = NumericSmallStyle, color = TextPrimary)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("PAID", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Text(formatInr(sale.amountPaidInr.toSafeBigDecimal(), cfg), style = NumericSmallStyle, color = StatusPositive)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("PENDING", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Text(
                    formatInr(pendingVal, cfg),
                    style = NumericSmallStyle.copy(fontWeight = FontWeight.SemiBold),
                    color = if (pendingVal > BigDecimal.ZERO) StatusNegative else StatusPositive,
                )
            }
        }
    }
}
