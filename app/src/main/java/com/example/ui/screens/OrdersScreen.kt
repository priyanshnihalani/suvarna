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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import com.example.data.Customer
import com.example.data.CustomerOrder
import com.example.data.ExchangeOrnamentItem
import com.example.data.JEWELLERY_CATEGORIES
import com.example.data.Maker
import com.example.data.MakingChargeType
import com.example.data.MetalType
import com.example.data.OrderLineItem
import com.example.data.OrderStatus
import com.example.data.PaymentMethod
import com.example.data.PricingMode
import com.example.data.purityPresetsFor
import com.example.domain.BillingCalculator
import com.example.domain.GoldCalculatorEngine
import com.example.domain.formatDateShort
import com.example.domain.formatGrams
import com.example.domain.formatInr
import com.example.domain.toCanonicalString
import com.example.domain.toSafeBigDecimal
import com.example.ui.components.EditorialBackground
import com.example.ui.components.EditorialBottomSheet
import com.example.ui.components.EditorialButton
import com.example.ui.components.EditorialButtonStyle
import com.example.ui.components.EditorialCard
import com.example.ui.components.EditorialDialog
import com.example.ui.components.EditorialIconButton
import com.example.ui.components.EditorialInputField
import com.example.ui.components.EditorialSegmentedTabs
import com.example.ui.components.EditorialSelectableChip
import com.example.ui.components.EmptyEditorialState
import com.example.ui.components.ExchangeOrnamentsBreakdownStrip
import com.example.ui.components.MetricStripItem
import com.example.ui.components.MultiOrnamentExchangeEditor
import com.example.ui.components.PrimaryPillActionRow
import com.example.ui.components.PrintBillAnimationDialog
import com.example.ui.components.PrintDocumentSpec
import com.example.ui.components.SoftLuxuryTopBar
import com.example.ui.components.StatusBadge
import com.example.ui.components.ThreeColumnMetricStrip
import com.example.ui.theme.ChampagneGold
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

@Composable
fun OrdersScreen(
    uiState: SuvarnaUiState,
    onBack: () -> Unit,
    onAddOrder: (
        customerId: String,
        customerName: String,
        customerPhone: String,
        expectedDeliveryMillis: Long,
        goldRatePerGram: BigDecimal,
        silverRatePerGram: BigDecimal,
        items: List<OrderLineItem>,
        advancePaidInr: BigDecimal,
        advancePaymentMethod: PaymentMethod,
        exchangeMetalType: String,
        exchangeDescription: String,
        exchangeWeightGrams: BigDecimal,
        exchangePurityTouch: BigDecimal,
        exchangeRatePerGram: BigDecimal,
        exchangeValueInr: BigDecimal,
        exchangeItems: List<ExchangeOrnamentItem>,
        assignedMakerName: String,
        notes: String,
        onSaved: (CustomerOrder) -> Unit,
    ) -> Unit,
    onUpdateOrder: (
        orderId: String,
        customerId: String,
        customerName: String,
        customerPhone: String,
        expectedDeliveryMillis: Long,
        goldRatePerGram: BigDecimal,
        silverRatePerGram: BigDecimal,
        items: List<OrderLineItem>,
        advancePaidInr: BigDecimal,
        advancePaymentMethod: PaymentMethod,
        exchangeMetalType: String,
        exchangeDescription: String,
        exchangeWeightGrams: BigDecimal,
        exchangePurityTouch: BigDecimal,
        exchangeRatePerGram: BigDecimal,
        exchangeValueInr: BigDecimal,
        exchangeItems: List<ExchangeOrnamentItem>,
        assignedMakerName: String,
        notes: String,
        status: OrderStatus,
        onUpdated: () -> Unit,
    ) -> Unit,
    onTransitionStatus: (String, OrderStatus) -> Unit,
    onDeleteOrder: (String) -> Unit,
) {
    BackHandler { onBack() }

    val cfg = uiState.displayConfig
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("ALL") }
    var metalFilter by remember { mutableStateOf("ALL") }
    var showCreateSheet by remember { mutableStateOf(false) }
    var editingOrder by remember { mutableStateOf<CustomerOrder?>(null) }
    var deletingOrder by remember { mutableStateOf<CustomerOrder?>(null) }
    var printingOrder by remember { mutableStateOf<CustomerOrder?>(null) }
    var newlyCreatedOrder by remember { mutableStateOf<CustomerOrder?>(null) }

    val activeOrders = remember(uiState.orders) {
        uiState.orders.filter { OrderStatus.fromRaw(it.status).isActive }
    }
    val totalAdvanceHeld = remember(activeOrders) {
        activeOrders.fold(BigDecimal.ZERO) { acc, o -> acc.add(o.advancePaidInr.toSafeBigDecimal()) }
    }
    val totalExchangeCredits = remember(activeOrders) {
        activeOrders.fold(BigDecimal.ZERO) { acc, o -> acc.add(o.exchangeValueInr.toSafeBigDecimal()) }
    }

    val filteredOrders = remember(uiState.orders, searchQuery, statusFilter, metalFilter) {
        uiState.orders.filter { order ->
            val matchesStatus = when (statusFilter) {
                "ALL" -> true
                "ACTIVE" -> OrderStatus.fromRaw(order.status).isActive
                else -> order.status == statusFilter
            }
            val matchesMetal = when (metalFilter) {
                "ALL" -> true
                else -> order.items.any { it.metalType.equals(metalFilter, ignoreCase = true) } ||
                    order.exchangeMetalType.equals(metalFilter, ignoreCase = true)
            }
            val q = searchQuery.trim()
            val matchesSearch = q.isBlank() ||
                order.customerName.contains(q, ignoreCase = true) ||
                order.orderNumber.contains(q, ignoreCase = true) ||
                order.items.any {
                    it.itemName.contains(q, ignoreCase = true) ||
                        it.category.contains(q, ignoreCase = true)
                }
            matchesStatus && matchesMetal && matchesSearch
        }
    }

    EditorialBackground {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .widthIn(max = 760.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                SoftLuxuryTopBar(
                    title = "Customer Orders",
                    subtitle = "Gold & Silver custom bookings",
                    onBack = onBack,
                    backTestTag = "orders_back_button",
                )
            }

            // 3-Column Top Summary Strip
            item {
                ThreeColumnMetricStrip(
                    metrics = listOf(
                        MetricStripItem(
                            label = "Active Orders",
                            value = "${activeOrders.size}",
                            valueColor = TextPrimary,
                        ),
                        MetricStripItem(
                            label = "Advance Held",
                            value = formatInr(totalAdvanceHeld, cfg),
                            valueColor = StatusPositive,
                        ),
                        MetricStripItem(
                            label = "Exchange",
                            value = formatInr(totalExchangeCredits, cfg),
                            valueColor = ChampagneGoldText,
                        ),
                    ),
                )
            }

            // Primary Outlined Gold Pill CTA
            item {
                PrimaryPillActionRow(
                    actionText = "Create New Order",
                    actionIcon = Icons.Outlined.Add,
                    onActionClick = { showCreateSheet = true },
                    actionTestTag = "add_order_button",
                )
            }

            // Search & Filters
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    EditorialInputField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = "",
                        placeholder = "Search customer, order #, or ornament…",
                        leadingIcon = Icons.Outlined.Search,
                        modifier = Modifier.testTag("orders_search_input"),
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val statusTabs = listOf(
                            "ALL" to "All (${uiState.orders.size})",
                            "ACTIVE" to "Active (${activeOrders.size})",
                            OrderStatus.BOOKED.name to "Booked",
                            OrderStatus.IN_MAKING.name to "In Making",
                            OrderStatus.READY_FOR_DELIVERY.name to "Ready",
                            OrderStatus.DELIVERED.name to "Delivered",
                            OrderStatus.CANCELLED.name to "Cancelled",
                        )
                        items(statusTabs) { (key, label) ->
                            EditorialSelectableChip(
                                label = label,
                                selected = statusFilter == key,
                                onClick = { statusFilter = key },
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("ALL" to "All Metals", MetalType.GOLD.name to "Gold", MetalType.SILVER.name to "Silver").forEach { (key, label) ->
                            EditorialSelectableChip(
                                label = label,
                                selected = metalFilter == key,
                                onClick = { metalFilter = key },
                                goldTone = key == MetalType.GOLD.name,
                            )
                        }
                    }
                }
            }

            if (filteredOrders.isEmpty()) {
                item {
                    EmptyEditorialState(
                        icon = Icons.Outlined.Assignment,
                        title = "No Ornament Orders Found",
                        message = "Book custom Gold or Silver ornament orders with carat/touch pricing, customer advance, old gold/silver exchange, and printable order receipts.",
                        actionLabel = "Book First Order",
                        onAction = { showCreateSheet = true },
                    )
                }
            } else {
                items(filteredOrders, key = { it.id }) { order ->
                    OrderListCard(
                        order = order,
                        uiState = uiState,
                        onNextStatus = { next -> onTransitionStatus(order.id, next) },
                        onPrintReceipt = { printingOrder = order },
                        onEdit = { editingOrder = order },
                        onDelete = { deletingOrder = order },
                    )
                }
            }
        }
    }

    if (showCreateSheet) {
        AddEditOrderSheet(
            existing = null,
            customers = uiState.customers,
            makers = uiState.makers,
            defaultGoldRate = uiState.profile.defaultGoldRate,
            defaultSilverRate = uiState.profile.defaultSilverRate,
            uiState = uiState,
            onDismiss = { showCreateSheet = false },
            onSave = { custId, custName, custPhone, deliveryMs, goldRate, silverRate, items, advPaid, advMethod, exMetal, exDesc, exWt, exTouch, exRate, exVal, exItems, makerName, notes, _ ->
                onAddOrder(
                    custId, custName, custPhone, deliveryMs, goldRate, silverRate, items,
                    advPaid, advMethod, exMetal, exDesc, exWt, exTouch, exRate, exVal, exItems, makerName, notes,
                ) { created ->
                    showCreateSheet = false
                    newlyCreatedOrder = created
                }
            },
        )
    }

    editingOrder?.let { existing ->
        AddEditOrderSheet(
            existing = existing,
            customers = uiState.customers,
            makers = uiState.makers,
            defaultGoldRate = uiState.profile.defaultGoldRate,
            defaultSilverRate = uiState.profile.defaultSilverRate,
            uiState = uiState,
            onDismiss = { editingOrder = null },
            onSave = { custId, custName, custPhone, deliveryMs, goldRate, silverRate, items, advPaid, advMethod, exMetal, exDesc, exWt, exTouch, exRate, exVal, exItems, makerName, notes, status ->
                onUpdateOrder(
                    existing.id, custId, custName, custPhone, deliveryMs, goldRate, silverRate, items,
                    advPaid, advMethod, exMetal, exDesc, exWt, exTouch, exRate, exVal, exItems, makerName, notes, status,
                ) {
                    editingOrder = null
                }
            },
        )
    }

    newlyCreatedOrder?.let { created ->
        EditorialDialog(
            onDismissRequest = { newlyCreatedOrder = null },
            title = "Order Booked",
            subtitle = "${created.orderNumber} · ${created.customerName}",
        ) {
            Text(
                text = "Estimated Total: ${formatInr(created.estimatedSubtotalInr.toSafeBigDecimal(), cfg)}\nBalance Payable: ${formatInr(created.balancePayableInr.toSafeBigDecimal(), cfg)}",
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
            )
            Spacer(Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                EditorialButton(
                    text = "Done",
                    onClick = { newlyCreatedOrder = null },
                    style = EditorialButtonStyle.OUTLINED_SECONDARY,
                    modifier = Modifier.weight(1f),
                )
                EditorialButton(
                    text = "Print Receipt PDF",
                    onClick = {
                        val target = created
                        newlyCreatedOrder = null
                        printingOrder = target
                    },
                    icon = Icons.Outlined.Print,
                    style = EditorialButtonStyle.LAVENDER_PRIMARY,
                    modifier = Modifier.weight(1f).testTag("order_created_print_button"),
                )
            }
        }
    }

    deletingOrder?.let { order ->
        EditorialDialog(
            onDismissRequest = { deletingOrder = null },
            title = "Delete Order?",
            subtitle = "${order.orderNumber} · ${order.customerName}",
        ) {
            Text(
                "This permanently removes this customer order record.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )
            Spacer(Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                EditorialButton(
                    text = "Cancel",
                    onClick = { deletingOrder = null },
                    style = EditorialButtonStyle.OUTLINED_SECONDARY,
                    modifier = Modifier.weight(1f),
                )
                EditorialButton(
                    text = "Delete",
                    onClick = {
                        onDeleteOrder(order.id)
                        deletingOrder = null
                    },
                    style = EditorialButtonStyle.LAVENDER_PRIMARY,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    printingOrder?.let { order ->
        PrintBillAnimationDialog(
            profile = uiState.profile,
            spec = PrintDocumentSpec.OrderReceiptDoc(order = order, cfg = cfg),
            onDismiss = { printingOrder = null },
        )
    }
}

@Composable
private fun OrderListCard(
    order: CustomerOrder,
    uiState: SuvarnaUiState,
    onNextStatus: (OrderStatus) -> Unit,
    onPrintReceipt: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val cfg = uiState.displayConfig
    val status = OrderStatus.fromRaw(order.status)
    val nextStatus = status.nextStatus()
    val exchangeVal = order.exchangeValueInr.toSafeBigDecimal()
    val advanceVal = order.advancePaidInr.toSafeBigDecimal()
    val balanceVal = order.balancePayableInr.toSafeBigDecimal()

    EditorialCard(containerColor = PureSurface) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = order.orderNumber,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = ChampagneGoldText,
                    )
                    StatusBadge(label = status.shortLabel)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = order.customerName,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val metaParts = buildList {
                    add("Ordered ${formatDateShort(order.orderDateMillis)}")
                    if (order.expectedDeliveryMillis > 0L) add("Due ${formatDateShort(order.expectedDeliveryMillis)}")
                    if (order.assignedMakerName.isNotBlank()) add("Karigar: ${order.assignedMakerName}")
                }
                Text(
                    text = metaParts.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                EditorialIconButton(
                    icon = Icons.Outlined.Edit,
                    contentDescription = "Edit order",
                    onClick = onEdit,
                    size = 38.dp,
                )
                EditorialIconButton(
                    icon = Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete order",
                    onClick = onDelete,
                    tint = StatusNegative,
                    size = 38.dp,
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = HairlineBorder)
        Spacer(Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            order.items.forEach { item ->
                val metal = MetalType.fromRaw(item.metalType)
                val mode = PricingMode.fromRaw(item.pricingMode)
                val chargeType = MakingChargeType.fromRaw(item.makingChargeType)
                val formulaHint = if (mode == PricingMode.CARAT_PLUS_MAKING_PERCENT && chargeType == MakingChargeType.PERCENT) {
                    "${item.caratLabel.substringBefore(" ").ifBlank { "${item.purityTouch}%" }} · ${item.makingPercent}% making"
                } else {
                    "${item.caratLabel.substringBefore(" ").ifBlank { "${item.purityTouch}%" }} (${item.purityTouch}%) + ${formatInr(item.makingChargesInr.toSafeBigDecimal(), cfg)}"
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "[${metal.label}] ${item.itemName} (${item.category})",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${formatGrams(item.estimatedWeightGrams.toSafeBigDecimal(), cfg)} · $formulaHint",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = formatInr(item.estimatedTotalInr.toSafeBigDecimal(), cfg),
                        style = NumericSmallStyle.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimary,
                    )
                }
            }
        }

        if (exchangeVal > BigDecimal.ZERO || order.exchangeItems.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            ExchangeOrnamentsBreakdownStrip(
                exchangeItems = order.exchangeItems,
                legacyMetalType = order.exchangeMetalType,
                legacyDescription = order.exchangeDescription,
                legacyWeightGrams = order.exchangeWeightGrams,
                legacyPurityTouch = order.exchangePurityTouch,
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
                .padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text("EST. TOTAL", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Text(formatInr(order.estimatedSubtotalInr.toSafeBigDecimal(), cfg), style = NumericSmallStyle, color = TextPrimary)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("ADVANCE", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Text(formatInr(advanceVal, cfg), style = NumericSmallStyle, color = StatusPositive)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("BALANCE DUE", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Text(
                    formatInr(balanceVal, cfg),
                    style = NumericSmallStyle.copy(fontWeight = FontWeight.SemiBold),
                    color = ChampagneGoldText,
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            EditorialButton(
                text = "Order Receipt PDF",
                onClick = onPrintReceipt,
                icon = Icons.Outlined.Print,
                style = EditorialButtonStyle.IVORY_GOLD,
                modifier = Modifier.weight(1f),
            )
            if (nextStatus != null && status.nextActionLabel != null) {
                EditorialButton(
                    text = status.nextActionLabel,
                    onClick = { onNextStatus(nextStatus) },
                    style = EditorialButtonStyle.LAVENDER_PRIMARY,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun AddEditOrderSheet(
    existing: CustomerOrder?,
    customers: List<Customer>,
    makers: List<Maker>,
    defaultGoldRate: String,
    defaultSilverRate: String,
    uiState: SuvarnaUiState,
    onDismiss: () -> Unit,
    onSave: (
        customerId: String,
        customerName: String,
        customerPhone: String,
        expectedDeliveryMillis: Long,
        goldRatePerGram: BigDecimal,
        silverRatePerGram: BigDecimal,
        items: List<OrderLineItem>,
        advancePaidInr: BigDecimal,
        advancePaymentMethod: PaymentMethod,
        exchangeMetalType: String,
        exchangeDescription: String,
        exchangeWeightGrams: BigDecimal,
        exchangePurityTouch: BigDecimal,
        exchangeRatePerGram: BigDecimal,
        exchangeValueInr: BigDecimal,
        exchangeItems: List<ExchangeOrnamentItem>,
        assignedMakerName: String,
        notes: String,
        status: OrderStatus,
    ) -> Unit,
) {
    val cfg = uiState.displayConfig
    var selectedCustomerId by remember { mutableStateOf(existing?.customerId ?: "") }
    var customerName by remember { mutableStateOf(existing?.customerName ?: "") }
    var customerPhone by remember { mutableStateOf(existing?.customerPhone ?: "") }
    var goldRateText by remember { mutableStateOf(existing?.goldRatePerGram?.takeIf { it.isNotBlank() && it != "0" } ?: defaultGoldRate) }
    var silverRateText by remember { mutableStateOf(existing?.silverRatePerGram?.takeIf { it.isNotBlank() && it != "0" } ?: defaultSilverRate) }
    var deliveryDays by remember { mutableIntStateOf(7) }
    var assignedMakerName by remember { mutableStateOf(existing?.assignedMakerName ?: "") }
    var orderStatus by remember { mutableStateOf(OrderStatus.fromRaw(existing?.status)) }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }

    // Line items in order
    val lineItems = remember {
        mutableStateListOf<OrderLineItem>().apply {
            if (existing != null) addAll(existing.items)
        }
    }

    // Current ornament draft fields
    var itemMetal by remember { mutableStateOf(MetalType.GOLD) }
    var itemName by remember { mutableStateOf("") }
    var itemCategory by remember { mutableStateOf(JEWELLERY_CATEGORIES.first()) }
    var itemWeightText by remember { mutableStateOf("") }
    var pricingMode by remember { mutableStateOf(PricingMode.TOUCH_PLUS_MAKING_AMOUNT) }
    var makingChargeType by remember { mutableStateOf(MakingChargeType.PERCENT) }
    var caratLabel by remember { mutableStateOf("22K (91.6%)") }
    var touchText by remember { mutableStateOf("91.60") }
    var makingInputText by remember { mutableStateOf("") }
    var stoneText by remember { mutableStateOf("") }

    // Advance
    var advanceText by remember { mutableStateOf(existing?.advancePaidInr?.takeIf { it != "0" } ?: "") }
    var advanceMethod by remember { mutableStateOf(PaymentMethod.fromRaw(existing?.advancePaymentMethod)) }

    // Multi-Ornament Old Gold / Silver Exchange (each ornament with its own touch %)
    val exchangeItems = remember {
        mutableStateListOf<ExchangeOrnamentItem>().apply {
            if (existing != null) {
                if (existing.exchangeItems.isNotEmpty()) {
                    addAll(existing.exchangeItems)
                } else if (existing.exchangeValueInr.toSafeBigDecimal() > BigDecimal.ZERO) {
                    val wt = existing.exchangeWeightGrams.toSafeBigDecimal()
                    val tch = existing.exchangePurityTouch.toSafeBigDecimal()
                    val rt = existing.exchangeRatePerGram.toSafeBigDecimal()
                    val calc = BillingCalculator.calculateExchangeOrnament(wt, tch, rt)
                    add(
                        ExchangeOrnamentItem(
                            metalType = existing.exchangeMetalType.ifBlank { MetalType.GOLD.name },
                            ornamentName = existing.exchangeDescription.ifBlank { "Old Exchange Ornament" },
                            category = "Other",
                            weightGrams = existing.exchangeWeightGrams,
                            purityTouch = existing.exchangePurityTouch,
                            fineWeightGrams = calc.fineWeightGrams.toCanonicalString(4),
                            ratePerGram = existing.exchangeRatePerGram,
                            exchangeValueInr = existing.exchangeValueInr,
                        )
                    )
                }
            }
        }
    }
    var hasExchange by remember {
        mutableStateOf(
            exchangeItems.isNotEmpty() || (existing?.exchangeValueInr?.toSafeBigDecimal() ?: BigDecimal.ZERO) > BigDecimal.ZERO
        )
    }

    var validationError by remember { mutableStateOf<String?>(null) }

    val activeRateForDraft = if (itemMetal == MetalType.SILVER) {
        silverRateText.toSafeBigDecimal()
    } else {
        goldRateText.toSafeBigDecimal()
    }
    val draftCalc = BillingCalculator.calculateOrnamentPrice(
        netWeightGrams = itemWeightText.toSafeBigDecimal(),
        purityTouchPercent = touchText.toSafeBigDecimal(),
        metalRatePerGramInr = activeRateForDraft,
        pricingMode = pricingMode,
        makingChargeType = if (pricingMode == PricingMode.TOUCH_PLUS_MAKING_AMOUNT) MakingChargeType.AMOUNT else makingChargeType,
        makingInputValue = makingInputText.toSafeBigDecimal(),
        stoneChargesInr = stoneText.toSafeBigDecimal(),
    )

    val orderSubtotal = lineItems.fold(BigDecimal.ZERO) { acc, it -> acc.add(it.estimatedTotalInr.toSafeBigDecimal()) }
    val newFineGoldTotal = lineItems
        .filter { MetalType.fromRaw(it.metalType) == MetalType.GOLD }
        .fold(BigDecimal.ZERO) { acc, it ->
            acc.add(GoldCalculatorEngine.calculateFineGold(it.estimatedWeightGrams.toSafeBigDecimal(), it.purityTouch.toSafeBigDecimal()))
        }
    val newFineSilverTotal = lineItems
        .filter { MetalType.fromRaw(it.metalType) == MetalType.SILVER }
        .fold(BigDecimal.ZERO) { acc, it ->
            acc.add(GoldCalculatorEngine.calculateFineGold(it.estimatedWeightGrams.toSafeBigDecimal(), it.purityTouch.toSafeBigDecimal()))
        }
    val activeExchangeList = if (hasExchange) exchangeItems.toList() else emptyList()
    val exchangeSummary = BillingCalculator.summarizeExchangeOrnaments(activeExchangeList)
    val exchangeCredit = exchangeSummary.totalExchangeValueInr
    val advanceVal = advanceText.toSafeBigDecimal()
    val balanceDue = orderSubtotal.subtract(exchangeCredit).subtract(advanceVal).max(BigDecimal.ZERO)

    EditorialBottomSheet(
        onDismissRequest = onDismiss,
        title = if (existing == null) "Book Ornament Order" else "Edit Order ${existing.orderNumber}",
        subtitle = "Supports Gold & Silver, dual making charges, advance & old ornament exchange",
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 1. Customer selection
            if (customers.isNotEmpty()) {
                Text("Select Existing Customer", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(customers, key = { it.id }) { c ->
                        EditorialSelectableChip(
                            label = c.fullName,
                            selected = selectedCustomerId == c.id,
                            onClick = {
                                selectedCustomerId = c.id
                                customerName = c.fullName
                                customerPhone = c.phone
                            },
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                EditorialInputField(
                    value = customerName,
                    onValueChange = {
                        customerName = it
                        if (selectedCustomerId.isNotBlank() && customers.none { c -> c.id == selectedCustomerId && c.fullName == it }) {
                            selectedCustomerId = ""
                        }
                    },
                    label = "Customer Name *",
                    placeholder = "e.g., Meera Sharma",
                    modifier = Modifier.weight(1.2f).testTag("order_customer_name_input"),
                )
                EditorialInputField(
                    value = customerPhone,
                    onValueChange = { customerPhone = it },
                    label = "Phone",
                    placeholder = "98xxx",
                    modifier = Modifier.weight(1f),
                )
            }

            // 2. Gold & Silver rates
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                EditorialInputField(
                    value = goldRateText,
                    onValueChange = { goldRateText = it },
                    label = "24K Gold Rate",
                    prefix = "₹",
                    unitSuffix = "/g",
                    isNumeric = true,
                    modifier = Modifier.weight(1f),
                )
                EditorialInputField(
                    value = silverRateText,
                    onValueChange = { silverRateText = it },
                    label = "999 Silver Rate",
                    prefix = "₹",
                    unitSuffix = "/g",
                    isNumeric = true,
                    modifier = Modifier.weight(1f),
                )
            }

            HorizontalDivider(color = HairlineBorder)

            // 3. Add Ornament Builder
            Text("Add Ornament to Order", style = MaterialTheme.typography.titleMedium, color = TextPrimary)

            EditorialSegmentedTabs(
                tabs = listOf("Gold Ornament" to "order_metal_gold", "Silver Ornament" to "order_metal_silver"),
                selectedIndex = if (itemMetal == MetalType.GOLD) 0 else 1,
                onSelect = { idx ->
                    itemMetal = if (idx == 0) MetalType.GOLD else MetalType.SILVER
                    val firstPreset = purityPresetsFor(itemMetal).first()
                    caratLabel = firstPreset.first
                    touchText = firstPreset.second
                },
            )

            EditorialInputField(
                value = itemName,
                onValueChange = { itemName = it },
                label = "Ornament Design / Description",
                placeholder = if (itemMetal == MetalType.GOLD) "e.g., Temple Choker Necklace" else "e.g., Bridal Silver Payal",
                modifier = Modifier.testTag("order_item_name_input"),
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(JEWELLERY_CATEGORIES) { cat ->
                    EditorialSelectableChip(
                        label = cat,
                        selected = itemCategory == cat,
                        onClick = { itemCategory = cat },
                    )
                }
            }

            // Two Pricing Modes
            Text("Charge Calculation Method", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EditorialSelectableChip(
                    label = "Carat + Touch + Making ₹",
                    selected = pricingMode == PricingMode.TOUCH_PLUS_MAKING_AMOUNT,
                    onClick = { pricingMode = PricingMode.TOUCH_PLUS_MAKING_AMOUNT },
                    modifier = Modifier.weight(1f).testTag("pricing_mode_touch_amount"),
                )
                EditorialSelectableChip(
                    label = "Carat + Making % / ₹",
                    selected = pricingMode == PricingMode.CARAT_PLUS_MAKING_PERCENT,
                    onClick = { pricingMode = PricingMode.CARAT_PLUS_MAKING_PERCENT },
                    modifier = Modifier.weight(1f).testTag("pricing_mode_carat_percent"),
                )
            }

            // Carat / Purity presets
            Text(
                if (itemMetal == MetalType.GOLD) "Select Carat / Purity" else "Select Silver Purity",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(purityPresetsFor(itemMetal)) { (label, pct) ->
                    EditorialSelectableChip(
                        label = label,
                        selected = caratLabel == label,
                        onClick = {
                            caratLabel = label
                            touchText = pct
                        },
                        goldTone = itemMetal == MetalType.GOLD,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                EditorialInputField(
                    value = itemWeightText,
                    onValueChange = { itemWeightText = it },
                    label = "Est. Weight *",
                    unitSuffix = "g",
                    isNumeric = true,
                    modifier = Modifier.weight(1f).testTag("order_item_weight_input"),
                )
                EditorialInputField(
                    value = touchText,
                    onValueChange = { touchText = it },
                    label = if (pricingMode == PricingMode.TOUCH_PLUS_MAKING_AMOUNT) "Touch %" else "Purity %",
                    unitSuffix = "%",
                    isNumeric = true,
                    modifier = Modifier.weight(1f),
                )
            }

            if (pricingMode == PricingMode.CARAT_PLUS_MAKING_PERCENT) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EditorialSelectableChip(
                        label = "Making in %",
                        selected = makingChargeType == MakingChargeType.PERCENT,
                        onClick = { makingChargeType = MakingChargeType.PERCENT },
                        modifier = Modifier.weight(1f),
                    )
                    EditorialSelectableChip(
                        label = "Making in ₹ Amount",
                        selected = makingChargeType == MakingChargeType.AMOUNT,
                        onClick = { makingChargeType = MakingChargeType.AMOUNT },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            val isPercentMaking = pricingMode == PricingMode.CARAT_PLUS_MAKING_PERCENT &&
                makingChargeType == MakingChargeType.PERCENT

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                EditorialInputField(
                    value = makingInputText,
                    onValueChange = { makingInputText = it },
                    label = if (isPercentMaking) "Making Charge (%)" else "Making Amount (₹)",
                    prefix = if (isPercentMaking) null else "₹",
                    unitSuffix = if (isPercentMaking) "%" else null,
                    isNumeric = true,
                    modifier = Modifier.weight(1f).testTag("order_item_making_input"),
                )
                EditorialInputField(
                    value = stoneText,
                    onValueChange = { stoneText = it },
                    label = "Stone Charges",
                    prefix = "₹",
                    isNumeric = true,
                    modifier = Modifier.weight(1f),
                )
            }

            if (itemWeightText.toSafeBigDecimal() > BigDecimal.ZERO) {
                EditorialCard(containerColor = WarmIvory, borderColor = WarmIvoryBorder, contentPadding = PaddingValues(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${itemMetal.label} Value (${formatGrams(draftCalc.fineWeightGrams, cfg)})", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Text(formatInr(draftCalc.goldValueInr, cfg), style = NumericSmallStyle, color = TextPrimary)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            if (isPercentMaking) "Making (${makingInputText.ifBlank { "0" }}%)" else "Making Amount",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                        Text(formatInr(draftCalc.resolvedMakingChargesInr, cfg), style = NumericSmallStyle, color = TextPrimary)
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Est. Ornament Price", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                        Text(formatInr(draftCalc.finalPriceInr, cfg), style = NumericSmallStyle.copy(fontWeight = FontWeight.SemiBold), color = ChampagneGoldText)
                    }
                }
            }

            EditorialButton(
                text = "Add Ornament to Order",
                onClick = {
                    val wt = itemWeightText.toSafeBigDecimal()
                    if (wt <= BigDecimal.ZERO) {
                        validationError = "Enter estimated ornament weight greater than 0g."
                        return@EditorialButton
                    }
                    validationError = null
                    val effectiveChargeType = if (pricingMode == PricingMode.TOUCH_PLUS_MAKING_AMOUNT) {
                        MakingChargeType.AMOUNT
                    } else {
                        makingChargeType
                    }
                    lineItems.add(
                        OrderLineItem(
                            metalType = itemMetal.name,
                            itemName = itemName.trim().ifBlank { "${itemMetal.label} $itemCategory" },
                            category = itemCategory,
                            estimatedWeightGrams = wt.toCanonicalString(4),
                            caratLabel = caratLabel,
                            purityTouch = touchText.toSafeBigDecimal(BigDecimal(itemMetal.defaultTouch)).toCanonicalString(2),
                            ratePerGram = activeRateForDraft.toCanonicalString(2),
                            pricingMode = pricingMode.name,
                            makingChargeType = effectiveChargeType.name,
                            makingPercent = if (effectiveChargeType == MakingChargeType.PERCENT) {
                                makingInputText.toSafeBigDecimal().toCanonicalString(2)
                            } else {
                                "0"
                            },
                            makingChargesInr = draftCalc.resolvedMakingChargesInr.toCanonicalString(2),
                            stoneChargesInr = stoneText.toSafeBigDecimal().toCanonicalString(2),
                            estimatedTotalInr = draftCalc.finalPriceInr.toCanonicalString(2),
                        )
                    )
                    itemName = ""
                    itemWeightText = ""
                    makingInputText = ""
                    stoneText = ""
                },
                icon = Icons.Outlined.Add,
                style = EditorialButtonStyle.OUTLINED_SECONDARY,
                modifier = Modifier.fillMaxWidth().testTag("order_add_line_item_button"),
            )

            // Added line items list
            if (lineItems.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Ordered Ornaments (${lineItems.size})", style = MaterialTheme.typography.labelMedium, color = LavenderInk)
                    lineItems.forEachIndexed { idx, li ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(PureSurface)
                                .border(1.dp, HairlineBorder, RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "[${MetalType.fromRaw(li.metalType).label}] ${li.itemName}",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = TextPrimary,
                                )
                                Text(
                                    "${formatGrams(li.estimatedWeightGrams.toSafeBigDecimal(), cfg)} · ${li.purityTouch}% · ${formatInr(li.estimatedTotalInr.toSafeBigDecimal(), cfg)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                            }
                            EditorialIconButton(
                                icon = Icons.Outlined.DeleteOutline,
                                contentDescription = "Remove item",
                                onClick = { lineItems.removeAt(idx) },
                                tint = StatusNegative,
                                size = 36.dp,
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = HairlineBorder)

            // 4. Advance Payment
            Text("Customer Advance", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            EditorialInputField(
                value = advanceText,
                onValueChange = { advanceText = it },
                label = "Advance Amount Received (Optional)",
                prefix = "₹",
                isNumeric = true,
                modifier = Modifier.testTag("order_advance_input"),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PaymentMethod.entries.forEach { method ->
                    EditorialSelectableChip(
                        label = method.label,
                        selected = advanceMethod == method,
                        onClick = { advanceMethod = method },
                    )
                }
            }

            // 5. Multi-Ornament Old Gold / Silver Exchange (different touches per ornament)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(SecondaryBackground)
                    .border(1.dp, HairlineBorder, RoundedCornerShape(10.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Old Gold / Silver Exchange", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Text("Add one or more old ornaments, each with its own touch %", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
                Switch(
                    checked = hasExchange,
                    onCheckedChange = { enabled -> hasExchange = enabled },
                    colors = SwitchDefaults.colors(checkedThumbColor = PureSurface, checkedTrackColor = LavenderInk),
                )
            }

            if (hasExchange) {
                MultiOrnamentExchangeEditor(
                    exchangeItems = exchangeItems,
                    onAddExchangeItem = { exchangeItems.add(it) },
                    onRemoveExchangeItem = { idx -> exchangeItems.removeAt(idx) },
                    goldRatePerGram = goldRateText,
                    silverRatePerGram = silverRateText,
                    cfg = cfg,
                    newFineGoldGrams = newFineGoldTotal,
                    newFineSilverGrams = newFineSilverTotal,
                    testTagPrefix = "order_exch",
                )
            }

            // 6. Delivery, Karigar & Notes
            Text("Expected Delivery", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(3 to "3 Days", 7 to "7 Days", 14 to "14 Days", 30 to "30 Days").forEach { (d, label) ->
                    EditorialSelectableChip(
                        label = label,
                        selected = deliveryDays == d,
                        onClick = { deliveryDays = d },
                    )
                }
            }

            if (makers.isNotEmpty()) {
                Text("Assign Maker / Karigar (Optional)", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        EditorialSelectableChip(
                            label = "Unassigned",
                            selected = assignedMakerName.isBlank(),
                            onClick = { assignedMakerName = "" },
                        )
                    }
                    items(makers, key = { it.id }) { m ->
                        EditorialSelectableChip(
                            label = m.name,
                            selected = assignedMakerName == m.name,
                            onClick = { assignedMakerName = m.name },
                        )
                    }
                }
            }

            if (existing != null) {
                Text("Order Status", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(OrderStatus.entries) { st ->
                        EditorialSelectableChip(
                            label = st.shortLabel,
                            selected = orderStatus == st,
                            onClick = { orderStatus = st },
                        )
                    }
                }
            }

            EditorialInputField(
                value = notes,
                onValueChange = { notes = it },
                label = "Design / Delivery Notes",
                placeholder = "Ring size, engraving, delivery instructions…",
                singleLine = false,
            )

            // Final Summary Box
            EditorialCard(containerColor = LavenderSurface, borderColor = SoftLilac) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Estimated Order Total", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Text(formatInr(orderSubtotal, cfg), style = NumericSmallStyle, color = TextPrimary)
                }
                if (exchangeCredit > BigDecimal.ZERO) {
                    Spacer(Modifier.height(4.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            "Less: Old Metal Exchange (${activeExchangeList.size} pc${if (activeExchangeList.size > 1) "s" else ""})",
                            style = MaterialTheme.typography.bodySmall,
                            color = ChampagneGoldText,
                        )
                        Text("- ${formatInr(exchangeCredit, cfg)}", style = NumericSmallStyle, color = ChampagneGoldText)
                    }
                }
                if (advanceVal > BigDecimal.ZERO) {
                    Spacer(Modifier.height(4.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Less: Advance (${advanceMethod.label})", style = MaterialTheme.typography.bodySmall, color = StatusPositive)
                        Text("- ${formatInr(advanceVal, cfg)}", style = NumericSmallStyle, color = StatusPositive)
                    }
                }
                Spacer(Modifier.height(6.dp))
                HorizontalDivider(color = SoftLilac)
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Est. Balance Payable", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Text(formatInr(balanceDue, cfg), style = NumericMediumStyle, color = ChampagneGoldText)
                }
            }

            if (validationError != null) {
                Text(validationError!!, style = MaterialTheme.typography.bodySmall, color = StatusNegative)
            }

            EditorialButton(
                text = if (existing == null) "Save Order & Generate Receipt" else "Save Order Changes",
                onClick = {
                    if (customerName.trim().isEmpty()) {
                        validationError = "Please enter or select a customer name."
                        return@EditorialButton
                    }
                    // If user filled draft ornament fields but forgot to tap Add, auto-include it
                    val finalItems = lineItems.toMutableList()
                    val draftWt = itemWeightText.toSafeBigDecimal()
                    if (finalItems.isEmpty() && draftWt > BigDecimal.ZERO) {
                        val effectiveChargeType = if (pricingMode == PricingMode.TOUCH_PLUS_MAKING_AMOUNT) {
                            MakingChargeType.AMOUNT
                        } else {
                            makingChargeType
                        }
                        finalItems.add(
                            OrderLineItem(
                                metalType = itemMetal.name,
                                itemName = itemName.trim().ifBlank { "${itemMetal.label} $itemCategory" },
                                category = itemCategory,
                                estimatedWeightGrams = draftWt.toCanonicalString(4),
                                caratLabel = caratLabel,
                                purityTouch = touchText.toSafeBigDecimal(BigDecimal(itemMetal.defaultTouch)).toCanonicalString(2),
                                ratePerGram = activeRateForDraft.toCanonicalString(2),
                                pricingMode = pricingMode.name,
                                makingChargeType = effectiveChargeType.name,
                                makingPercent = if (effectiveChargeType == MakingChargeType.PERCENT) {
                                    makingInputText.toSafeBigDecimal().toCanonicalString(2)
                                } else {
                                    "0"
                                },
                                makingChargesInr = draftCalc.resolvedMakingChargesInr.toCanonicalString(2),
                                stoneChargesInr = stoneText.toSafeBigDecimal().toCanonicalString(2),
                                estimatedTotalInr = draftCalc.finalPriceInr.toCanonicalString(2),
                            )
                        )
                    }
                    if (finalItems.isEmpty()) {
                        validationError = "Add at least one Gold or Silver ornament to the order."
                        return@EditorialButton
                    }
                    val deliveryMillis = existing?.expectedDeliveryMillis?.takeIf { it > 0L }
                        ?: (System.currentTimeMillis() + deliveryDays * 86_400_000L)
                    val avgTouch = BillingCalculator.effectiveAverageTouch(
                        exchangeSummary.totalFineWeightGrams,
                        exchangeSummary.totalWeightGrams,
                    )
                    val dominantMetal = exchangeSummary.dominantMetalType
                    val fallbackRate = if (dominantMetal == MetalType.SILVER.name) {
                        silverRateText.toSafeBigDecimal()
                    } else {
                        goldRateText.toSafeBigDecimal()
                    }
                    val descSummary = activeExchangeList.joinToString(", ") {
                        "${it.ornamentName.ifBlank { it.category }} (${it.purityTouch}%)"
                    }
                    onSave(
                        selectedCustomerId,
                        customerName.trim(),
                        customerPhone.trim(),
                        deliveryMillis,
                        goldRateText.toSafeBigDecimal(),
                        silverRateText.toSafeBigDecimal(),
                        finalItems,
                        advanceVal,
                        advanceMethod,
                        dominantMetal,
                        descSummary,
                        exchangeSummary.totalWeightGrams,
                        avgTouch,
                        if (activeExchangeList.isNotEmpty()) fallbackRate else BigDecimal.ZERO,
                        exchangeCredit,
                        activeExchangeList,
                        assignedMakerName,
                        notes.trim(),
                        orderStatus,
                    )
                },
                style = EditorialButtonStyle.LAVENDER_PRIMARY,
                modifier = Modifier.fillMaxWidth().testTag("save_order_button"),
            )
        }
    }
}
