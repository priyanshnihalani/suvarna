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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AddShoppingCart
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SwapHoriz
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Customer
import com.example.data.PaymentMethod
import com.example.data.SaleInvoice
import com.example.domain.formatDateShort
import com.example.domain.formatGrams
import com.example.domain.formatInr
import com.example.domain.toSafeBigDecimal
import com.example.ui.components.EmptyGlassState
import com.example.ui.components.GlassBottomSheet
import com.example.ui.components.GlassButton
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassIconButton
import com.example.ui.components.GlassInputField
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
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
fun CustomerDetailScreen(
    customerId: String,
    uiState: SuvarnaUiState,
    onBack: () -> Unit,
    onNewSaleForCustomer: (String) -> Unit,
    onOpenReturnExchange: () -> Unit,
    onRecordPayment: (Customer, Boolean, String, PaymentMethod, String, () -> Unit) -> Unit,
    onFormatInvoiceShareText: (SaleInvoice) -> String,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val cfg = uiState.displayConfig
    val summary = uiState.customerSummaries.firstOrNull { it.customer.id == customerId }
    val customerSales = remember(uiState.sales, customerId) {
        uiState.sales.filter { it.customerId == customerId }
    }
    var showPaymentSheet by remember { mutableStateOf(false) }

    if (summary == null) {
        Box(modifier = Modifier.fillMaxSize().statusBarsPadding().padding(20.dp)) {
            EmptyGlassState(
                icon = Icons.Outlined.Person,
                title = "Customer not found",
                message = "This customer profile could not be loaded.",
                actionLabel = "Go Back",
                onAction = onBack,
            )
        }
        return
    }

    val customer = summary.customer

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
            ) {
                GlassIconButton(
                    icon = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    onClick = onBack,
                    modifier = Modifier.testTag("customer_detail_back"),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = customer.fullName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                    )
                    Text(
                        text = "${customer.customerCode} · ${customer.phone.ifBlank { "No phone" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MintHighlight,
                    )
                }
            }
        }

        // Balance Summary Card
        item {
            GlassCard(
                elevated = true,
                accentBorder = EmeraldAccent.copy(alpha = 0.35f),
                contentPadding = PaddingValues(18.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text("OUTSTANDING BALANCE", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = formatInr(summary.outstandingInr, cfg),
                            style = NumericLargeStyle,
                            color = if (summary.outstandingInr > BigDecimal.ZERO) StatusNegative else StatusPositive,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("ADVANCE CREDIT", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = formatInr(summary.advanceInr, cfg),
                            style = NumericMediumStyle,
                            color = MintHighlight,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = GlassBorder.copy(alpha = 0.14f))
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text("Total Purchases", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Text(formatInr(summary.totalPurchasesInr, cfg), style = NumericSmallStyle, color = TextPrimary)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Total Payments", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Text(formatInr(summary.totalPaymentsInr, cfg), style = NumericSmallStyle, color = StatusPositive)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Invoices", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Text("${summary.invoiceCount}", style = NumericSmallStyle, color = GoldAccent)
                    }
                }
                if (customer.address.isNotBlank() || customer.notes.isNotBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    if (customer.address.isNotBlank()) {
                        Text("Address: ${customer.address}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    if (customer.notes.isNotBlank()) {
                        Text("Notes: ${customer.notes}", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    }
                }
            }
        }

        // Action Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                GlassButton(
                    text = "New Sale",
                    icon = Icons.Outlined.AddShoppingCart,
                    onClick = { onNewSaleForCustomer(customer.id) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("customer_new_sale_btn"),
                )
                GlassButton(
                    text = "Payment",
                    icon = Icons.Outlined.Payments,
                    primary = false,
                    onClick = { showPaymentSheet = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("customer_payment_btn"),
                )
            }
        }

        // Itemized Purchase History (Every item displayed individually per spec!)
        item {
            SectionHeader(
                title = "Purchase History (${customerSales.sumOf { it.items.size }} items)",
                actionLabel = "Return / Exchange",
                onAction = onOpenReturnExchange,
            )
        }

        if (customerSales.isEmpty()) {
            item {
                EmptyGlassState(
                    icon = Icons.Outlined.AddShoppingCart,
                    title = "No purchases yet",
                    message = "Create a sale invoice to record itemized gold weights, purities, making & stone charges, and payments.",
                    actionLabel = "Create First Invoice",
                    onAction = { onNewSaleForCustomer(customer.id) },
                )
            }
        } else {
            items(customerSales, key = { it.id.ifBlank { it.invoiceNumber } }) { invoice ->
                GlassCard(contentPadding = PaddingValues(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = invoice.invoiceNumber,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = GoldAccent,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                StatusBadge(label = invoice.status)
                            }
                            Text(
                                text = "${formatDateShort(invoice.saleDateMillis)} · Rate ${formatInr(invoice.goldRatePerGram.toSafeBigDecimal(), cfg)}/g",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                        GlassIconButton(
                            icon = Icons.Outlined.Share,
                            contentDescription = "Share invoice",
                            size = 38.dp,
                            onClick = {
                                val shareText = onFormatInvoiceShareText(invoice)
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Suvarna Invoice ${invoice.invoiceNumber}")
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share Invoice"))
                            },
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = GlassBorder.copy(alpha = 0.14f))

                    // Each purchased item shown individually with full breakdown
                    invoice.items.forEachIndexed { idx, line ->
                        Column(modifier = Modifier.padding(vertical = 10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "${idx + 1}. ${line.itemName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = formatInr(line.finalPriceInr.toSafeBigDecimal(), cfg),
                                    style = NumericSmallStyle.copy(fontWeight = FontWeight.SemiBold),
                                    color = GoldAccent,
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${line.category} · Gross ${formatGrams(line.grossWeightGrams.toSafeBigDecimal(), cfg)} · Net ${formatGrams(line.netWeightGrams.toSafeBigDecimal(), cfg)} · ${line.purityTouch}%",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                            Text(
                                text = "Making ${formatInr(line.makingChargesInr.toSafeBigDecimal(), cfg)} · Stone ${formatInr(line.stoneChargesInr.toSafeBigDecimal(), cfg)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted,
                            )
                        }
                        if (idx < invoice.items.lastIndex) {
                            HorizontalDivider(color = GlassBorder.copy(alpha = 0.08f))
                        }
                    }

                    HorizontalDivider(color = GlassBorder.copy(alpha = 0.14f))
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Paid: ${formatInr(invoice.amountPaidInr.toSafeBigDecimal(), cfg)}",
                            style = NumericSmallStyle,
                            color = StatusPositive,
                        )
                        Text(
                            text = "Pending: ${formatInr(invoice.pendingAmountInr.toSafeBigDecimal(), cfg)}",
                            style = NumericSmallStyle,
                            color = if (invoice.pendingAmountInr.toSafeBigDecimal() > BigDecimal.ZERO) StatusNegative else TextMuted,
                        )
                    }
                }
            }
        }
    }

    if (showPaymentSheet) {
        CustomerPaymentSheet(
            customer = customer,
            onDismiss = { showPaymentSheet = false },
            onSave = { isAdvance, amount, method, notes ->
                onRecordPayment(customer, isAdvance, amount, method, notes) {
                    showPaymentSheet = false
                }
            },
        )
    }
}

@Composable
private fun CustomerPaymentSheet(
    customer: Customer,
    onDismiss: () -> Unit,
    onSave: (Boolean, String, PaymentMethod, String) -> Unit,
) {
    var isAdvance by remember { mutableStateOf(false) }
    var amount by remember { mutableStateOf("") }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    var notes by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    GlassBottomSheet(
        onDismissRequest = onDismiss,
        title = "Record Customer Payment",
        subtitle = "${customer.fullName} (${customer.customerCode})",
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(false to "Outstanding Settlement", true to "Advance Payment").forEach { (adv, lbl) ->
                    val active = isAdvance == adv
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) EmeraldAccent.copy(alpha = 0.25f) else GlassSecondary)
                            .border(1.dp, if (active) EmeraldAccent else GlassBorder.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
                            .clickable { isAdvance = adv }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(lbl, style = MaterialTheme.typography.labelSmall, color = if (active) MintHighlight else TextSecondary)
                    }
                }
            }

            GlassInputField(
                value = amount,
                onValueChange = { amount = sanitizeDecimalInput(it); error = null },
                label = "Amount Received *",
                placeholder = "0.00",
                prefix = "₹",
                isNumeric = true,
                errorText = error,
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PaymentMethod.entries.forEach { pm ->
                    val active = pm == method
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) EmeraldAccent.copy(alpha = 0.22f) else GlassSecondary)
                            .border(1.dp, if (active) EmeraldAccent else GlassBorder.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                            .clickable { method = pm }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                    ) {
                        Text(pm.label, style = MaterialTheme.typography.labelSmall, color = if (active) MintHighlight else TextSecondary)
                    }
                }
            }

            GlassInputField(
                value = notes,
                onValueChange = { notes = it },
                label = "Notes / Reference",
                placeholder = "UPI ref, receipt number…",
            )

            GlassButton(
                text = if (isAdvance) "Record Advance" else "Record Settlement",
                onClick = {
                    if (amount.toSafeBigDecimal() <= BigDecimal.ZERO) {
                        error = "Enter a valid amount greater than zero."
                    } else {
                        onSave(isAdvance, amount, method, notes)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
