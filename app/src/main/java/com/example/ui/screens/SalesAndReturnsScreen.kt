package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.InventoryStatus
import com.example.data.JEWELLERY_CATEGORIES
import com.example.data.PaymentMethod
import com.example.data.ReturnDisposition
import com.example.data.SaleInvoice
import com.example.data.SaleLineItem
import com.example.domain.BillingCalculator
import com.example.domain.formatDateShort
import com.example.domain.formatGrams
import com.example.domain.formatInr
import com.example.domain.toCanonicalString
import com.example.domain.toSafeBigDecimal
import com.example.ui.components.EmptyGlassState
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassDialog
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassInputField
import com.example.ui.components.SectionHeader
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
fun NewSaleScreen(
    uiState: SuvarnaUiState,
    preselectedCustomerId: String? = null,
    onBack: () -> Unit,
    onCreateInlineCustomer: (String, String, String, String, (String) -> Unit) -> Unit,
    onRecordSale: (
        customerId: String,
        customerName: String,
        goldRate: BigDecimal,
        items: List<SaleLineItem>,
        amountPaid: BigDecimal,
        method: PaymentMethod,
        notes: String,
        onSaved: (SaleInvoice) -> Unit,
    ) -> Unit,
    onFormatShareInvoice: (SaleInvoice) -> String,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val cfg = uiState.displayConfig

    var selectedCustomerId by remember(preselectedCustomerId, uiState.customers) {
        mutableStateOf(preselectedCustomerId ?: uiState.customers.firstOrNull()?.id.orEmpty())
    }
    var goldRate by remember(uiState.profile.defaultGoldRate) {
        mutableStateOf(uiState.profile.defaultGoldRate)
    }
    val lineItems = remember { mutableStateListOf<SaleLineItem>() }

    // Line item composer fields
    var itemName by remember { mutableStateOf("") }
    var itemCategory by remember { mutableStateOf(JEWELLERY_CATEGORIES.first()) }
    var linkedInventoryId by remember { mutableStateOf("") }
    var grossWeight by remember { mutableStateOf("") }
    var netWeight by remember { mutableStateOf("") }
    var purity by remember { mutableStateOf("91.60") }
    var makingCharges by remember { mutableStateOf("0") }
    var stoneCharges by remember { mutableStateOf("0") }

    // Payment fields
    var amountPaid by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var notes by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    var showNewCustomerSheet by remember { mutableStateOf(false) }
    var completedInvoice by remember { mutableStateOf<SaleInvoice?>(null) }

    val availableInventory = remember(uiState.inventory) {
        uiState.inventory.filter {
            it.status in setOf(
                InventoryStatus.AVAILABLE.name,
                InventoryStatus.FROM_MAKER.name,
                InventoryStatus.PURCHASED.name,
                InventoryStatus.RETURNED.name,
            )
        }
    }

    val subtotal = lineItems.fold(BigDecimal.ZERO) { acc, item ->
        acc.add(item.finalPriceInr.toSafeBigDecimal())
    }
    val paidDec = amountPaid.toSafeBigDecimal()
    val pendingDec = subtotal.subtract(paidDec).let { if (it < BigDecimal.ZERO) BigDecimal.ZERO else it }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    GlassIconButton(
                        icon = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        onClick = onBack,
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("Sales & Billing", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                        Text("Multi-item jewellery invoice", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
                GlassIconButton(
                    icon = Icons.Outlined.PersonAdd,
                    contentDescription = "Create new customer",
                    onClick = { showNewCustomerSheet = true },
                )
            }
        }

        // Step 1: Select Customer & Gold Rate
        item {
            GlassCard(contentPadding = PaddingValues(16.dp)) {
                Text("1. Customer & 24K Gold Rate", style = MaterialTheme.typography.titleMedium, color = MintHighlight)
                Spacer(modifier = Modifier.height(10.dp))
                if (uiState.customers.isEmpty()) {
                    GlassButton(
                        text = "Create First Customer",
                        icon = Icons.Outlined.PersonAdd,
                        primary = false,
                        onClick = { showNewCustomerSheet = true },
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        uiState.customers.forEach { cust ->
                            val active = cust.id == selectedCustomerId
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (active) EmeraldAccent.copy(alpha = 0.25f) else GlassSecondary)
                                    .border(1.dp, if (active) EmeraldAccent else GlassBorder.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
                                    .clickable { selectedCustomerId = cust.id; validationError = null }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    text = "${cust.fullName} (${cust.customerCode})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) MintHighlight else TextSecondary,
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                GlassInputField(
                    value = goldRate,
                    onValueChange = { goldRate = sanitizeDecimalInput(it) },
                    label = "Gold Rate at Time of Sale (24K)",
                    prefix = "₹",
                    unitSuffix = "/g",
                    isNumeric = true,
                )
            }
        }

        // Step 2: Add Jewellery Items (from Inventory or Manual)
        item {
            GlassCard(contentPadding = PaddingValues(16.dp)) {
                Text("2. Add Jewellery Item", style = MaterialTheme.typography.titleMedium, color = MintHighlight)
                if (availableInventory.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Pick from Available Inventory", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        availableInventory.forEach { inv ->
                            val active = linkedInventoryId == inv.id
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (active) GoldAccent.copy(alpha = 0.22f) else GlassSecondary)
                                    .border(1.dp, if (active) GoldAccent else GlassBorder.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                                    .clickable {
                                        linkedInventoryId = inv.id
                                        itemName = inv.name
                                        itemCategory = inv.category
                                        grossWeight = inv.grossWeightGrams
                                        netWeight = inv.netWeightGrams
                                        purity = inv.purityTouch
                                        makingCharges = inv.makingChargesInr
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    text = "${inv.itemCode} · ${inv.name}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) GoldAccent else TextSecondary,
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                GlassInputField(
                    value = itemName,
                    onValueChange = { itemName = it; validationError = null },
                    label = "Jewellery Item Name",
                    placeholder = "e.g. 22K Kundan Bangle Pair",
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassInputField(
                        value = netWeight,
                        onValueChange = { netWeight = sanitizeDecimalInput(it) },
                        label = "Net Weight",
                        unitSuffix = "g",
                        isNumeric = true,
                        modifier = Modifier.weight(1f),
                    )
                    GlassInputField(
                        value = purity,
                        onValueChange = { purity = sanitizeDecimalInput(it) },
                        label = "Purity / Touch",
                        unitSuffix = "%",
                        isNumeric = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassInputField(
                        value = makingCharges,
                        onValueChange = { makingCharges = sanitizeDecimalInput(it) },
                        label = "Making Charges",
                        prefix = "₹",
                        isNumeric = true,
                        modifier = Modifier.weight(1f),
                    )
                    GlassInputField(
                        value = stoneCharges,
                        onValueChange = { stoneCharges = sanitizeDecimalInput(it) },
                        label = "Stone Charges",
                        prefix = "₹",
                        isNumeric = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                val previewCalc = BillingCalculator.calculateLineItem(
                    netWeightGrams = netWeight.toSafeBigDecimal(),
                    purityTouchPercent = purity.toSafeBigDecimal(),
                    goldRatePerGramInr = goldRate.toSafeBigDecimal(),
                    makingChargesInr = makingCharges.toSafeBigDecimal(),
                    stoneChargesInr = stoneCharges.toSafeBigDecimal(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Item Price: ${formatInr(previewCalc.finalPriceInr, cfg)}",
                        style = NumericSmallStyle.copy(fontWeight = FontWeight.SemiBold),
                        color = GoldAccent,
                    )
                    GlassButton(
                        text = "Add to Bill",
                        icon = Icons.Outlined.Add,
                        primary = false,
                        onClick = {
                            val nw = netWeight.toSafeBigDecimal()
                            if (itemName.isBlank() || nw <= BigDecimal.ZERO) {
                                validationError = "Enter item name and net weight > 0."
                            } else {
                                val gw = grossWeight.toSafeBigDecimal().let { if (it <= BigDecimal.ZERO) nw else it }
                                lineItems.add(
                                    SaleLineItem(
                                        inventoryItemId = linkedInventoryId,
                                        itemName = itemName.trim(),
                                        category = itemCategory,
                                        grossWeightGrams = gw.toCanonicalString(4),
                                        netWeightGrams = nw.toCanonicalString(4),
                                        purityTouch = purity.toSafeBigDecimal().toCanonicalString(2),
                                        goldRatePerGram = goldRate.toSafeBigDecimal().toCanonicalString(2),
                                        makingChargesInr = makingCharges.toSafeBigDecimal().toCanonicalString(2),
                                        stoneChargesInr = stoneCharges.toSafeBigDecimal().toCanonicalString(2),
                                        finalPriceInr = previewCalc.finalPriceInr.toCanonicalString(2),
                                    )
                                )
                                linkedInventoryId = ""
                                itemName = ""
                                grossWeight = ""
                                netWeight = ""
                                makingCharges = "0"
                                stoneCharges = "0"
                                validationError = null
                            }
                        },
                        modifier = Modifier.testTag("sale_add_item_btn"),
                    )
                }
            }
        }

        // Added Line Items
        if (lineItems.isNotEmpty()) {
            item {
                SectionHeader(title = "Invoice Items (${lineItems.size})")
            }
            itemsIndexed(lineItems) { idx, line ->
                GlassCard(contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${idx + 1}. ${line.itemName}", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(
                                text = "Net ${formatGrams(line.netWeightGrams.toSafeBigDecimal(), cfg)} · ${line.purityTouch}% · Making ${formatInr(line.makingChargesInr.toSafeBigDecimal(), cfg)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                        Text(
                            text = formatInr(line.finalPriceInr.toSafeBigDecimal(), cfg),
                            style = NumericSmallStyle.copy(fontWeight = FontWeight.SemiBold),
                            color = GoldAccent,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        GlassIconButton(
                            icon = Icons.Outlined.DeleteOutline,
                            contentDescription = "Remove line item",
                            size = 34.dp,
                            tint = StatusNegative,
                            onClick = { lineItems.removeAt(idx) },
                        )
                    }
                }
            }
        }

        // Step 3: Payment & Final Bill
        item {
            GlassCard(
                elevated = true,
                accentBorder = GoldAccent.copy(alpha = 0.35f),
                contentPadding = PaddingValues(16.dp),
            ) {
                Text("3. Bill Settlement", style = MaterialTheme.typography.titleMedium, color = GoldAccent)
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Total Bill", style = MaterialTheme.typography.titleMedium, color = TextSecondary)
                    Text(formatInr(subtotal, cfg), style = NumericLargeStyle, color = GoldAccent)
                }
                Spacer(modifier = Modifier.height(12.dp))
                GlassInputField(
                    value = amountPaid,
                    onValueChange = { amountPaid = sanitizeDecimalInput(it) },
                    label = "Amount Paid Now",
                    placeholder = subtotal.toCanonicalString(2),
                    prefix = "₹",
                    isNumeric = true,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Pending Balance", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Text(
                        text = formatInr(pendingDec, cfg),
                        style = NumericMediumStyle,
                        color = if (pendingDec > BigDecimal.ZERO) StatusNegative else StatusPositive,
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PaymentMethod.entries.forEach { pm ->
                        val active = pm == paymentMethod
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) EmeraldAccent.copy(alpha = 0.25f) else GlassSecondary)
                                .border(1.dp, if (active) EmeraldAccent else GlassBorder.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
                                .clickable { paymentMethod = pm }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Text(pm.label, style = MaterialTheme.typography.labelSmall, color = if (active) MintHighlight else TextSecondary)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                GlassInputField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = "Invoice Notes",
                    placeholder = "Hallmark HUID, delivery date, remarks…",
                )
                if (validationError != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(validationError!!, style = MaterialTheme.typography.bodySmall, color = StatusNegative)
                }
                Spacer(modifier = Modifier.height(14.dp))
                GlassButton(
                    text = "Generate & Record Invoice",
                    icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                    goldTone = true,
                    onClick = {
                        val cust = uiState.customers.firstOrNull { it.id == selectedCustomerId }
                        val rateDec = goldRate.toSafeBigDecimal()
                        when {
                            cust == null -> validationError = "Please select or create a customer."
                            rateDec <= BigDecimal.ZERO -> validationError = "Enter a valid gold rate."
                            lineItems.isEmpty() -> validationError = "Add at least one jewellery item to the invoice."
                            else -> {
                                onRecordSale(
                                    cust.id,
                                    cust.fullName,
                                    rateDec,
                                    lineItems.toList(),
                                    paidDec,
                                    paymentMethod,
                                    notes,
                                ) { saved ->
                                    completedInvoice = saved
                                }
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("record_sale_invoice_btn"),
                )
            }
        }
    }

    if (showNewCustomerSheet) {
        AddCustomerSheet(
            onDismiss = { showNewCustomerSheet = false },
            onSave = { fullName, phone, address, custNotes ->
                onCreateInlineCustomer(fullName, phone, address, custNotes) { newId ->
                    selectedCustomerId = newId
                    showNewCustomerSheet = false
                }
            },
        )
    }

    completedInvoice?.let { inv ->
        GlassDialog(
            onDismissRequest = { completedInvoice = null; onBack() },
            title = "Invoice Recorded",
            subtitle = "${inv.invoiceNumber} · ${inv.customerName}",
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Total: ${formatInr(inv.subtotalInr.toSafeBigDecimal(), cfg)} · Paid: ${formatInr(inv.amountPaidInr.toSafeBigDecimal(), cfg)} · Pending: ${formatInr(inv.pendingAmountInr.toSafeBigDecimal(), cfg)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                )
                GlassButton(
                    text = "Share Invoice",
                    icon = Icons.Outlined.Share,
                    onClick = {
                        val txt = onFormatShareInvoice(inv)
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Suvarna Invoice ${inv.invoiceNumber}")
                            putExtra(Intent.EXTRA_TEXT, txt)
                        }
                        context.startActivity(Intent.createChooser(intent, "Share Invoice"))
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                GlassButton(
                    text = "Done",
                    primary = false,
                    onClick = { completedInvoice = null; onBack() },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
fun ReturnExchangeScreen(
    uiState: SuvarnaUiState,
    onBack: () -> Unit,
    onRecordReturn: (
        originalSale: SaleInvoice,
        item: SaleLineItem,
        reason: String,
        refundAmount: BigDecimal,
        exchangeValue: BigDecimal,
        disposition: ReturnDisposition,
        onDone: () -> Unit,
    ) -> Unit,
) {
    BackHandler(onBack = onBack)

    val cfg = uiState.displayConfig
    var selectedSaleId by remember(uiState.sales) {
        mutableStateOf(uiState.sales.firstOrNull()?.id.orEmpty())
    }
    val selectedSale = uiState.sales.firstOrNull { it.id == selectedSaleId }
    var selectedItemIndex by remember(selectedSaleId) { mutableStateOf(0) }
    val selectedItem = selectedSale?.items?.getOrNull(selectedItemIndex)

    var reason by remember { mutableStateOf("") }
    var refundAmount by remember { mutableStateOf("0") }
    var exchangeValue by remember { mutableStateOf("0") }
    var disposition by remember { mutableStateOf(ReturnDisposition.RETURNED_TO_INVENTORY) }
    var error by remember { mutableStateOf<String?>(null) }

    val settlement = BillingCalculator.calculateReturnSettlement(
        refundAmountInr = refundAmount.toSafeBigDecimal(),
        exchangeValueInr = exchangeValue.toSafeBigDecimal(),
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GlassIconButton(
                    icon = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    onClick = onBack,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text("Return & Exchange", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    Text("Linked to original invoice · Original sale preserved", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
        }

        if (uiState.sales.isEmpty()) {
            item {
                EmptyGlassState(
                    icon = Icons.Outlined.SwapHoriz,
                    title = "No sales invoices available",
                    message = "Every return or exchange must reference an original sale invoice to maintain a complete audit trail.",
                    actionLabel = "Go Back",
                    onAction = onBack,
                )
            }
        } else {
            item {
                GlassCard(contentPadding = PaddingValues(16.dp)) {
                    Text("1. Select Original Invoice", style = MaterialTheme.typography.titleMedium, color = MintHighlight)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        uiState.sales.forEach { sale ->
                            val active = sale.id == selectedSaleId
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (active) EmeraldAccent.copy(alpha = 0.25f) else GlassSecondary)
                                    .border(1.dp, if (active) EmeraldAccent else GlassBorder.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
                                    .clickable { selectedSaleId = sale.id; selectedItemIndex = 0 }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    text = "${sale.invoiceNumber} · ${sale.customerName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) MintHighlight else TextSecondary,
                                )
                            }
                        }
                    }

                    if (selectedSale != null && selectedSale.items.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Text("2. Select Returned Item", style = MaterialTheme.typography.titleMedium, color = MintHighlight)
                        Spacer(modifier = Modifier.height(8.dp))
                        selectedSale.items.forEachIndexed { idx, line ->
                            val active = idx == selectedItemIndex
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (active) GoldAccent.copy(alpha = 0.18f) else GlassSecondary)
                                    .border(1.dp, if (active) GoldAccent else GlassBorder.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                                    .clickable { selectedItemIndex = idx }
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(line.itemName, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Text(
                                        text = "${formatGrams(line.netWeightGrams.toSafeBigDecimal(), cfg)} · ${line.purityTouch}%",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                    )
                                }
                                Text(
                                    text = formatInr(line.finalPriceInr.toSafeBigDecimal(), cfg),
                                    style = NumericSmallStyle,
                                    color = GoldAccent,
                                )
                            }
                        }
                    }
                }
            }

            item {
                GlassCard(contentPadding = PaddingValues(16.dp)) {
                    Text("3. Return Settlement & Item Status", style = MaterialTheme.typography.titleMedium, color = MintHighlight)
                    Spacer(modifier = Modifier.height(12.dp))
                    GlassInputField(
                        value = reason,
                        onValueChange = { reason = it; error = null },
                        label = "Reason for Return / Exchange *",
                        placeholder = "Size change, upgrade to bridal set, clasp repair…",
                        errorText = error,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassInputField(
                            value = refundAmount,
                            onValueChange = { refundAmount = sanitizeDecimalInput(it) },
                            label = "Refund Amount",
                            prefix = "₹",
                            isNumeric = true,
                            modifier = Modifier.weight(1f),
                        )
                        GlassInputField(
                            value = exchangeValue,
                            onValueChange = { exchangeValue = sanitizeDecimalInput(it) },
                            label = "Exchange Value",
                            prefix = "₹",
                            isNumeric = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Net Exchange / Refund Settlement", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Text(formatInr(settlement, cfg, includeSign = true), style = NumericMediumStyle, color = GoldAccent)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Item Disposition", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ReturnDisposition.entries.forEach { disp ->
                            val active = disp == disposition
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) EmeraldAccent.copy(alpha = 0.25f) else GlassSecondary)
                                    .border(1.dp, if (active) EmeraldAccent else GlassBorder.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
                                    .clickable { disposition = disp }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                Text(disp.label, style = MaterialTheme.typography.labelSmall, color = if (active) MintHighlight else TextSecondary)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    GlassButton(
                        text = "Record Return / Exchange",
                        icon = Icons.Outlined.SwapHoriz,
                        onClick = {
                            if (selectedSale == null || selectedItem == null) {
                                error = "Select an original sale invoice and item."
                            } else if (reason.isBlank()) {
                                error = "Return reason is required."
                            } else {
                                onRecordReturn(
                                    selectedSale,
                                    selectedItem,
                                    reason,
                                    refundAmount.toSafeBigDecimal(),
                                    exchangeValue.toSafeBigDecimal(),
                                    disposition,
                                ) {
                                    onBack()
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("record_return_btn"),
                    )
                }
            }

            if (uiState.returns.isNotEmpty()) {
                item { SectionHeader(title = "Recorded Returns (${uiState.returns.size})") }
                itemsIndexed(uiState.returns) { _, ret ->
                    GlassCard(contentPadding = PaddingValues(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(ret.itemName, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(ret.returnCode, style = MaterialTheme.typography.labelSmall, color = GoldAccent)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Ref: ${ret.originalInvoiceNumber} · ${ret.customerName} · ${formatDateShort(ret.returnDateMillis)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                        Text(
                            text = "${ReturnDisposition.fromRaw(ret.itemDisposition).label} · Refund ${formatInr(ret.refundAmountInr.toSafeBigDecimal(), cfg)} · Exchange ${formatInr(ret.exchangeValueInr.toSafeBigDecimal(), cfg)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MintHighlight,
                        )
                    }
                }
            }
        }
    }
}
