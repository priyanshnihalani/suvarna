package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import com.example.data.ExchangeOrnamentItem
import com.example.data.InventoryStatus
import com.example.data.JEWELLERY_CATEGORIES
import com.example.data.MakingChargeType
import com.example.data.MetalType
import com.example.data.PaymentMethod
import com.example.data.PricingMode
import com.example.data.ReturnDisposition
import com.example.data.SaleInvoice
import com.example.data.SaleLineItem
import com.example.data.purityPresetsFor
import com.example.domain.BillingCalculator
import com.example.domain.GoldCalculatorEngine
import com.example.domain.formatDateShort
import com.example.domain.formatGrams
import com.example.domain.formatInr
import com.example.domain.toCanonicalString
import com.example.domain.toSafeBigDecimal
import com.example.ui.components.EditorialButton
import com.example.ui.components.EditorialButtonStyle
import com.example.ui.components.EditorialCard
import com.example.ui.components.EditorialDialog
import com.example.ui.components.EditorialIconButton
import com.example.ui.components.EditorialInputField
import com.example.ui.components.EditorialSegmentedTabs
import com.example.ui.components.EditorialSelectableChip
import com.example.ui.components.EmptyEditorialState
import com.example.ui.components.MultiOrnamentExchangeEditor
import com.example.ui.components.PrintBillAnimationDialog
import com.example.ui.components.PrintDocumentSpec
import com.example.ui.components.ProgressiveDisclosureSection
import com.example.ui.components.SectionHeader
import com.example.ui.components.SoftLuxuryTopBar
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldText
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.LavenderInk
import com.example.ui.theme.LavenderSurface
import com.example.ui.theme.NumericLargeStyle
import com.example.ui.theme.NumericMediumStyle
import com.example.ui.theme.NumericSmallStyle
import com.example.ui.theme.PureSurface
import com.example.ui.theme.SecondaryBackground
import com.example.ui.theme.SoftLilac
import com.example.ui.theme.StatusNegative
import com.example.ui.theme.StatusPositive
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmIvory
import com.example.ui.theme.WarmIvoryBorder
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
        silverRate: BigDecimal,
        items: List<SaleLineItem>,
        amountPaid: BigDecimal,
        method: PaymentMethod,
        notes: String,
        exchangeMetalType: String,
        exchangeDescription: String,
        exchangeWeightGrams: BigDecimal,
        exchangePurityTouch: BigDecimal,
        exchangeRatePerGram: BigDecimal,
        exchangeValueInr: BigDecimal,
        exchangeItems: List<ExchangeOrnamentItem>,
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
    var silverRate by remember(uiState.profile.defaultSilverRate) {
        mutableStateOf(uiState.profile.defaultSilverRate)
    }
    val lineItems = remember { mutableStateListOf<SaleLineItem>() }

    var itemMetal by remember { mutableStateOf(MetalType.GOLD) }
    var itemName by remember { mutableStateOf("") }
    var itemCategory by remember { mutableStateOf(JEWELLERY_CATEGORIES.first()) }
    var linkedInventoryId by remember { mutableStateOf("") }
    var grossWeight by remember { mutableStateOf("") }
    var netWeight by remember { mutableStateOf("") }
    var caratLabel by remember { mutableStateOf("22K (91.6%)") }
    var purity by remember { mutableStateOf("91.60") }
    var pricingMode by remember { mutableStateOf(PricingMode.TOUCH_PLUS_MAKING_AMOUNT) }
    var makingChargeType by remember { mutableStateOf(MakingChargeType.PERCENT) }
    var makingCharges by remember { mutableStateOf("0") }
    var stoneCharges by remember { mutableStateOf("0") }
    var showExtraItemCharges by remember { mutableStateOf(false) }

    // Optional Multi-Ornament Old Gold / Silver Exchange (different touches per ornament)
    var hasExchange by remember { mutableStateOf(false) }
    val exchangeItems = remember { mutableStateListOf<ExchangeOrnamentItem>() }

    var amountPaid by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var notes by remember { mutableStateOf("") }
    var showInvoiceNotes by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    var showNewCustomerSheet by remember { mutableStateOf(false) }
    var completedInvoice by remember { mutableStateOf<SaleInvoice?>(null) }
    var printingInvoice by remember { mutableStateOf<SaleInvoice?>(null) }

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
    val newFineGoldTotal = lineItems
        .filter { MetalType.fromRaw(it.metalType) == MetalType.GOLD }
        .fold(BigDecimal.ZERO) { acc, item ->
            acc.add(GoldCalculatorEngine.calculateFineGold(item.netWeightGrams.toSafeBigDecimal(), item.purityTouch.toSafeBigDecimal()))
        }
    val newFineSilverTotal = lineItems
        .filter { MetalType.fromRaw(it.metalType) == MetalType.SILVER }
        .fold(BigDecimal.ZERO) { acc, item ->
            acc.add(GoldCalculatorEngine.calculateFineGold(item.netWeightGrams.toSafeBigDecimal(), item.purityTouch.toSafeBigDecimal()))
        }
    val activeExchangeList = if (hasExchange) exchangeItems.toList() else emptyList()
    val exchangeSummary = BillingCalculator.summarizeExchangeOrnaments(activeExchangeList)
    val exchangeCredit = exchangeSummary.totalExchangeValueInr
    val netAfterExchange = subtotal.subtract(exchangeCredit).max(BigDecimal.ZERO)
    val paidDec = amountPaid.toSafeBigDecimal()
    val pendingDec = netAfterExchange.subtract(paidDec).max(BigDecimal.ZERO)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            SoftLuxuryTopBar(
                title = "Sales & Billing",
                subtitle = "Multi-item jewellery invoice",
                onBack = onBack,
                trailingActions = {
                    EditorialIconButton(
                        icon = Icons.Outlined.PersonAdd,
                        contentDescription = "Create new customer",
                        onClick = { showNewCustomerSheet = true },
                    )
                },
            )
        }

        // Step 1: Select Customer & Metal Rates
        item {
            EditorialCard(containerColor = PureSurface, contentPadding = PaddingValues(18.dp)) {
                Text("1. Client & Metal Rates", style = MaterialTheme.typography.titleMedium, color = LavenderInk)
                Spacer(modifier = Modifier.height(12.dp))
                if (uiState.customers.isEmpty()) {
                    EditorialButton(
                        text = "Create First Customer",
                        icon = Icons.Outlined.PersonAdd,
                        style = EditorialButtonStyle.OUTLINED_SECONDARY,
                        onClick = { showNewCustomerSheet = true },
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        uiState.customers.forEach { cust ->
                            EditorialSelectableChip(
                                label = "${cust.fullName} (${cust.customerCode})",
                                selected = cust.id == selectedCustomerId,
                                onClick = { selectedCustomerId = cust.id; validationError = null },
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    EditorialInputField(
                        value = goldRate,
                        onValueChange = { goldRate = sanitizeDecimalInput(it) },
                        label = "24K Gold Rate",
                        prefix = "₹",
                        unitSuffix = "/g",
                        isNumeric = true,
                        modifier = Modifier.weight(1f),
                    )
                    EditorialInputField(
                        value = silverRate,
                        onValueChange = { silverRate = sanitizeDecimalInput(it) },
                        label = "999 Silver Rate",
                        prefix = "₹",
                        unitSuffix = "/g",
                        isNumeric = true,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Step 2: Add Jewellery Items (Gold or Silver + Dual Pricing Modes)
        item {
            EditorialCard(containerColor = PureSurface, contentPadding = PaddingValues(18.dp)) {
                Text("2. Add Gold or Silver Ornament", style = MaterialTheme.typography.titleMedium, color = LavenderInk)
                if (availableInventory.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Select from Available Stock", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        availableInventory.forEach { inv ->
                            val invMetal = MetalType.fromRaw(inv.metalType)
                            EditorialSelectableChip(
                                label = "[${invMetal.label}] ${inv.itemCode} · ${inv.name}",
                                selected = linkedInventoryId == inv.id,
                                goldTone = invMetal == MetalType.GOLD,
                                onClick = {
                                    linkedInventoryId = inv.id
                                    itemMetal = invMetal
                                    itemName = inv.name
                                    itemCategory = inv.category
                                    grossWeight = inv.grossWeightGrams
                                    netWeight = inv.netWeightGrams
                                    purity = inv.purityTouch
                                    caratLabel = purityPresetsFor(invMetal).firstOrNull { it.second == inv.purityTouch }?.first ?: "${inv.purityTouch}%"
                                    makingCharges = inv.makingChargesInr
                                    pricingMode = PricingMode.TOUCH_PLUS_MAKING_AMOUNT
                                },
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                EditorialSegmentedTabs(
                    tabs = listOf("Gold" to "sale_metal_gold", "Silver" to "sale_metal_silver"),
                    selectedIndex = if (itemMetal == MetalType.GOLD) 0 else 1,
                    onSelect = { idx ->
                        itemMetal = if (idx == 0) MetalType.GOLD else MetalType.SILVER
                        val firstPreset = purityPresetsFor(itemMetal).first()
                        caratLabel = firstPreset.first
                        purity = firstPreset.second
                    },
                )
                Spacer(modifier = Modifier.height(12.dp))
                EditorialInputField(
                    value = itemName,
                    onValueChange = { itemName = it; validationError = null },
                    label = "Ornament Name",
                    placeholder = if (itemMetal == MetalType.SILVER) "e.g. 925 Bridal Silver Payal" else "e.g. 22K Kundan Bangle Pair",
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    JEWELLERY_CATEGORIES.forEach { cat ->
                        EditorialSelectableChip(
                            label = cat,
                            selected = itemCategory == cat,
                            onClick = { itemCategory = cat },
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EditorialSelectableChip(
                        label = "Carat + Touch + Making ₹",
                        selected = pricingMode == PricingMode.TOUCH_PLUS_MAKING_AMOUNT,
                        onClick = { pricingMode = PricingMode.TOUCH_PLUS_MAKING_AMOUNT },
                        modifier = Modifier.weight(1f),
                    )
                    EditorialSelectableChip(
                        label = "Carat + Making % / ₹",
                        selected = pricingMode == PricingMode.CARAT_PLUS_MAKING_PERCENT,
                        onClick = { pricingMode = PricingMode.CARAT_PLUS_MAKING_PERCENT },
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    purityPresetsFor(itemMetal).forEach { (lbl, pct) ->
                        EditorialSelectableChip(
                            label = lbl,
                            selected = caratLabel == lbl,
                            goldTone = itemMetal == MetalType.GOLD,
                            onClick = {
                                caratLabel = lbl
                                purity = pct
                            },
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    EditorialInputField(
                        value = netWeight,
                        onValueChange = { netWeight = sanitizeDecimalInput(it) },
                        label = "Net Weight",
                        unitSuffix = "g",
                        isNumeric = true,
                        modifier = Modifier.weight(1f),
                    )
                    EditorialInputField(
                        value = purity,
                        onValueChange = { purity = sanitizeDecimalInput(it) },
                        label = if (pricingMode == PricingMode.TOUCH_PLUS_MAKING_AMOUNT) "Touch %" else "Purity %",
                        unitSuffix = "%",
                        isNumeric = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (pricingMode == PricingMode.CARAT_PLUS_MAKING_PERCENT) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EditorialSelectableChip(
                            label = "Making in %",
                            selected = makingChargeType == MakingChargeType.PERCENT,
                            onClick = { makingChargeType = MakingChargeType.PERCENT },
                            modifier = Modifier.weight(1f),
                        )
                        EditorialSelectableChip(
                            label = "Making in ₹",
                            selected = makingChargeType == MakingChargeType.AMOUNT,
                            onClick = { makingChargeType = MakingChargeType.AMOUNT },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                val isPercentMaking = pricingMode == PricingMode.CARAT_PLUS_MAKING_PERCENT &&
                    makingChargeType == MakingChargeType.PERCENT
                Spacer(modifier = Modifier.height(12.dp))
                EditorialInputField(
                    value = makingCharges,
                    onValueChange = { makingCharges = sanitizeDecimalInput(it) },
                    label = if (isPercentMaking) "Making Charges (%)" else "Making Charges (₹)",
                    prefix = if (isPercentMaking) null else "₹",
                    unitSuffix = if (isPercentMaking) "%" else null,
                    isNumeric = true,
                )
                Spacer(modifier = Modifier.height(12.dp))
                ProgressiveDisclosureSection(
                    expanded = showExtraItemCharges,
                    onToggle = { showExtraItemCharges = !showExtraItemCharges },
                    collapsedLabel = "Add stone charges & gross weight (optional)",
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        EditorialInputField(
                            value = stoneCharges,
                            onValueChange = { stoneCharges = sanitizeDecimalInput(it) },
                            label = "Stone Charges",
                            prefix = "₹",
                            isNumeric = true,
                            modifier = Modifier.weight(1f),
                        )
                        EditorialInputField(
                            value = grossWeight,
                            onValueChange = { grossWeight = sanitizeDecimalInput(it) },
                            label = "Gross Weight",
                            unitSuffix = "g",
                            isNumeric = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                val activeMetalRate = if (itemMetal == MetalType.SILVER) silverRate.toSafeBigDecimal() else goldRate.toSafeBigDecimal()
                val effectiveChargeType = if (pricingMode == PricingMode.TOUCH_PLUS_MAKING_AMOUNT) MakingChargeType.AMOUNT else makingChargeType
                val previewCalc = BillingCalculator.calculateOrnamentPrice(
                    netWeightGrams = netWeight.toSafeBigDecimal(),
                    purityTouchPercent = purity.toSafeBigDecimal(),
                    metalRatePerGramInr = activeMetalRate,
                    pricingMode = pricingMode,
                    makingChargeType = effectiveChargeType,
                    makingInputValue = makingCharges.toSafeBigDecimal(),
                    stoneChargesInr = stoneCharges.toSafeBigDecimal(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("${itemMetal.label} Item Price", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Text(
                            text = formatInr(previewCalc.finalPriceInr, cfg),
                            style = NumericMediumStyle,
                            color = ChampagneGoldText,
                        )
                    }
                    EditorialButton(
                        text = "Add to Bill",
                        icon = Icons.Outlined.Add,
                        style = EditorialButtonStyle.OUTLINED_SECONDARY,
                        onClick = {
                            val nw = netWeight.toSafeBigDecimal()
                            if (itemName.isBlank() || nw <= BigDecimal.ZERO) {
                                validationError = "Enter item name and net weight > 0."
                            } else {
                                val gw = grossWeight.toSafeBigDecimal().let { if (it <= BigDecimal.ZERO) nw else it }
                                lineItems.add(
                                    SaleLineItem(
                                        inventoryItemId = linkedInventoryId,
                                        metalType = itemMetal.name,
                                        itemName = itemName.trim(),
                                        category = itemCategory,
                                        grossWeightGrams = gw.toCanonicalString(4),
                                        netWeightGrams = nw.toCanonicalString(4),
                                        caratLabel = caratLabel,
                                        purityTouch = purity.toSafeBigDecimal().toCanonicalString(2),
                                        goldRatePerGram = activeMetalRate.toCanonicalString(2),
                                        pricingMode = pricingMode.name,
                                        makingChargeType = effectiveChargeType.name,
                                        makingPercent = if (effectiveChargeType == MakingChargeType.PERCENT) {
                                            makingCharges.toSafeBigDecimal().toCanonicalString(2)
                                        } else {
                                            "0"
                                        },
                                        makingChargesInr = previewCalc.resolvedMakingChargesInr.toCanonicalString(2),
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
                val metalLbl = MetalType.fromRaw(line.metalType).label
                EditorialCard(containerColor = PureSurface, contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${idx + 1}. [$metalLbl] ${line.itemName}", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(
                                text = "Net ${formatGrams(line.netWeightGrams.toSafeBigDecimal(), cfg)} · ${line.purityTouch}% · Making ${formatInr(line.makingChargesInr.toSafeBigDecimal(), cfg)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                        Text(
                            text = formatInr(line.finalPriceInr.toSafeBigDecimal(), cfg),
                            style = NumericSmallStyle.copy(fontWeight = FontWeight.SemiBold),
                            color = ChampagneGoldText,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        EditorialIconButton(
                            icon = Icons.Outlined.DeleteOutline,
                            contentDescription = "Remove line item",
                            size = 36.dp,
                            tint = StatusNegative,
                            onClick = { lineItems.removeAt(idx) },
                        )
                    }
                }
            }
        }

        // Step 3: Payment, Optional Exchange & Final Bill
        item {
            EditorialCard(
                containerColor = LavenderSurface,
                borderColor = SoftLilac,
                contentPadding = PaddingValues(20.dp),
            ) {
                Text("3. Bill Settlement & Exchange", style = MaterialTheme.typography.titleMedium, color = LavenderInk)
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Total Bill", style = MaterialTheme.typography.titleMedium, color = TextSecondary)
                    Text(formatInr(subtotal, cfg), style = NumericLargeStyle, color = ChampagneGoldText)
                }
                Spacer(modifier = Modifier.height(12.dp))

                // Optional Multi-Ornament Old Gold / Silver Exchange (different touches per ornament)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(PureSurface)
                        .border(1.dp, HairlineBorder, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Old Gold / Silver Exchange", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Text("Add old ornaments with individual touch % each", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    Switch(
                        checked = hasExchange,
                        onCheckedChange = { enabled -> hasExchange = enabled },
                        colors = SwitchDefaults.colors(checkedThumbColor = PureSurface, checkedTrackColor = LavenderInk),
                    )
                }

                if (hasExchange) {
                    Spacer(modifier = Modifier.height(10.dp))
                    MultiOrnamentExchangeEditor(
                        exchangeItems = exchangeItems,
                        onAddExchangeItem = { exchangeItems.add(it) },
                        onRemoveExchangeItem = { idx -> exchangeItems.removeAt(idx) },
                        goldRatePerGram = goldRate,
                        silverRatePerGram = silverRate,
                        cfg = cfg,
                        newFineGoldGrams = newFineGoldTotal,
                        newFineSilverGrams = newFineSilverTotal,
                        testTagPrefix = "sale_exch",
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                EditorialInputField(
                    value = amountPaid,
                    onValueChange = { amountPaid = sanitizeDecimalInput(it) },
                    label = "Amount Paid Now",
                    placeholder = netAfterExchange.toCanonicalString(2),
                    prefix = "₹",
                    isNumeric = true,
                )
                Spacer(modifier = Modifier.height(10.dp))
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
                        EditorialSelectableChip(
                            label = pm.label,
                            selected = pm == paymentMethod,
                            onClick = { paymentMethod = pm },
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                ProgressiveDisclosureSection(
                    expanded = showInvoiceNotes,
                    onToggle = { showInvoiceNotes = !showInvoiceNotes },
                    collapsedLabel = "Add hallmark HUID or invoice notes (optional)",
                ) {
                    EditorialInputField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = "Invoice Notes",
                        placeholder = "Hallmark HUID, delivery date, remarks…",
                    )
                }
                if (validationError != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(validationError!!, style = MaterialTheme.typography.bodySmall, color = StatusNegative)
                }
                Spacer(modifier = Modifier.height(16.dp))
                EditorialButton(
                    text = "Generate & Record Invoice",
                    icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                    style = EditorialButtonStyle.IVORY_GOLD,
                    onClick = {
                        val cust = uiState.customers.firstOrNull { it.id == selectedCustomerId }
                        val goldRateDec = goldRate.toSafeBigDecimal()
                        val silverRateDec = silverRate.toSafeBigDecimal()
                        when {
                            cust == null -> validationError = "Please select or create a customer."
                            goldRateDec <= BigDecimal.ZERO && silverRateDec <= BigDecimal.ZERO -> validationError = "Enter a valid metal rate."
                            lineItems.isEmpty() -> validationError = "Add at least one Gold or Silver item to the invoice."
                            else -> {
                                val avgTouch = BillingCalculator.effectiveAverageTouch(
                                    exchangeSummary.totalFineWeightGrams,
                                    exchangeSummary.totalWeightGrams,
                                )
                                val dominantMetal = exchangeSummary.dominantMetalType
                                val fallbackRate = if (dominantMetal == MetalType.SILVER.name) silverRateDec else goldRateDec
                                val descSummary = activeExchangeList.joinToString(", ") {
                                    "${it.ornamentName.ifBlank { it.category }} (${it.purityTouch}%)"
                                }
                                onRecordSale(
                                    cust.id,
                                    cust.fullName,
                                    goldRateDec,
                                    silverRateDec,
                                    lineItems.toList(),
                                    paidDec,
                                    paymentMethod,
                                    notes,
                                    dominantMetal,
                                    descSummary,
                                    exchangeSummary.totalWeightGrams,
                                    avgTouch,
                                    if (activeExchangeList.isNotEmpty()) fallbackRate else BigDecimal.ZERO,
                                    exchangeCredit,
                                    activeExchangeList,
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
        EditorialDialog(
            onDismissRequest = { completedInvoice = null; onBack() },
            title = "Invoice Recorded",
            subtitle = "${inv.invoiceNumber} · ${inv.customerName}",
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Total: ${formatInr(inv.subtotalInr.toSafeBigDecimal(), cfg)} · Paid: ${formatInr(inv.amountPaidInr.toSafeBigDecimal(), cfg)} · Pending: ${formatInr(inv.pendingAmountInr.toSafeBigDecimal(), cfg)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                )
                EditorialButton(
                    text = "Print / PDF Bill",
                    icon = Icons.Outlined.Print,
                    style = EditorialButtonStyle.IVORY_GOLD,
                    onClick = {
                        printingInvoice = inv
                        completedInvoice = null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sale_print_pdf_btn"),
                )
                EditorialButton(
                    text = "Share Text Summary",
                    icon = Icons.Outlined.Share,
                    style = EditorialButtonStyle.LAVENDER_PRIMARY,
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
                EditorialButton(
                    text = "Done",
                    style = EditorialButtonStyle.OUTLINED_SECONDARY,
                    onClick = { completedInvoice = null; onBack() },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    printingInvoice?.let { inv ->
        val customerObj = uiState.customers.firstOrNull { it.id == inv.customerId }
        PrintBillAnimationDialog(
            profile = uiState.profile,
            spec = PrintDocumentSpec.CustomerInvoiceDoc(
                invoice = inv,
                customer = customerObj,
                cfg = cfg,
            ),
            onDismiss = {
                printingInvoice = null
                onBack()
            },
        )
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
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                EditorialIconButton(
                    icon = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    onClick = onBack,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text("Return & Exchange", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                    Text("Linked to original invoice · Original sale preserved", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
        }

        if (uiState.sales.isEmpty()) {
            item {
                EmptyEditorialState(
                    icon = Icons.Outlined.SwapHoriz,
                    title = "No sales invoices available",
                    message = "Every return or exchange must reference an original sale invoice to maintain a complete audit trail.",
                    actionLabel = "Go Back",
                    onAction = onBack,
                )
            }
        } else {
            item {
                EditorialCard(containerColor = PureSurface, contentPadding = PaddingValues(18.dp)) {
                    Text("1. Select Original Invoice", style = MaterialTheme.typography.titleMedium, color = LavenderInk)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        uiState.sales.forEach { sale ->
                            EditorialSelectableChip(
                                label = "${sale.invoiceNumber} · ${sale.customerName}",
                                selected = sale.id == selectedSaleId,
                                onClick = { selectedSaleId = sale.id; selectedItemIndex = 0 },
                            )
                        }
                    }

                    if (selectedSale != null && selectedSale.items.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("2. Select Returned Item", style = MaterialTheme.typography.titleMedium, color = LavenderInk)
                        Spacer(modifier = Modifier.height(8.dp))
                        selectedSale.items.forEachIndexed { idx, line ->
                            val active = idx == selectedItemIndex
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) WarmIvory else SecondaryBackground)
                                    .border(1.dp, if (active) ChampagneGold else HairlineBorder, RoundedCornerShape(10.dp))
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
                                    color = ChampagneGoldText,
                                )
                            }
                        }
                    }
                }
            }

            item {
                EditorialCard(containerColor = PureSurface, contentPadding = PaddingValues(18.dp)) {
                    Text("3. Return Settlement & Item Status", style = MaterialTheme.typography.titleMedium, color = LavenderInk)
                    Spacer(modifier = Modifier.height(14.dp))
                    EditorialInputField(
                        value = reason,
                        onValueChange = { reason = it; error = null },
                        label = "Reason for Return / Exchange *",
                        placeholder = "Size change, upgrade to bridal set, clasp repair…",
                        errorText = error,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        EditorialInputField(
                            value = refundAmount,
                            onValueChange = { refundAmount = sanitizeDecimalInput(it) },
                            label = "Refund Amount",
                            prefix = "₹",
                            isNumeric = true,
                            modifier = Modifier.weight(1f),
                        )
                        EditorialInputField(
                            value = exchangeValue,
                            onValueChange = { exchangeValue = sanitizeDecimalInput(it) },
                            label = "Exchange Value",
                            prefix = "₹",
                            isNumeric = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Net Exchange / Refund Settlement", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Text(formatInr(settlement, cfg, includeSign = true), style = NumericMediumStyle, color = ChampagneGoldText)
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Item Disposition", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ReturnDisposition.entries.forEach { disp ->
                            EditorialSelectableChip(
                                label = disp.label,
                                selected = disp == disposition,
                                onClick = { disposition = disp },
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(18.dp))
                    EditorialButton(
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
                    EditorialCard(containerColor = PureSurface, contentPadding = PaddingValues(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(ret.itemName, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(ret.returnCode, style = MaterialTheme.typography.labelSmall, color = ChampagneGoldText)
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
                            color = LavenderInk,
                        )
                    }
                }
            }
        }
    }
}
