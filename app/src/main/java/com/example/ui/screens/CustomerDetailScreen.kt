package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AddShoppingCart
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Share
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
import com.example.ui.components.PrintBillAnimationDialog
import com.example.ui.components.PrintDocumentSpec
import com.example.ui.components.SectionHeader
import com.example.ui.components.SoftLuxuryTopBar
import com.example.ui.components.StatusBadge
import com.example.ui.theme.ChampagneGoldText
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.LavenderInk
import com.example.ui.theme.LavenderSurface
import com.example.ui.theme.NumericLargeStyle
import com.example.ui.theme.NumericMediumStyle
import com.example.ui.theme.NumericSmallStyle
import com.example.ui.theme.PureSurface
import com.example.ui.theme.SoftLilac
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
    onUpdateCustomer: (String, String, String, String, String, () -> Unit) -> Unit,
    onDeleteCustomer: (String, () -> Unit) -> Unit,
    onUpdateInvoice: (SaleInvoice, BigDecimal, PaymentMethod, String, () -> Unit) -> Unit,
    onDeleteInvoice: (String, () -> Unit) -> Unit,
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
    var showEditCustomerSheet by remember { mutableStateOf(false) }
    var showDeleteCustomerDialog by remember { mutableStateOf(false) }
    var editingInvoice by remember { mutableStateOf<SaleInvoice?>(null) }
    var deletingInvoice by remember { mutableStateOf<SaleInvoice?>(null) }
    var activePrintSpec by remember { mutableStateOf<PrintDocumentSpec?>(null) }

    if (summary == null) {
        Box(modifier = Modifier.fillMaxSize().statusBarsPadding().padding(20.dp)) {
            EmptyEditorialState(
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
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            SoftLuxuryTopBar(
                title = customer.fullName,
                subtitle = "${customer.customerCode} · ${customer.phone.ifBlank { "No phone" }}",
                onBack = onBack,
                backTestTag = "customer_detail_back",
                trailingActions = {
                    EditorialIconButton(
                        icon = Icons.Outlined.Edit,
                        contentDescription = "Edit customer",
                        size = 40.dp,
                        onClick = { showEditCustomerSheet = true },
                        modifier = Modifier.testTag("customer_edit_btn"),
                    )
                    EditorialIconButton(
                        icon = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete customer",
                        size = 40.dp,
                        tint = StatusNegative,
                        onClick = { showDeleteCustomerDialog = true },
                        modifier = Modifier.testTag("customer_delete_btn"),
                    )
                },
            )
        }

        // Lavender Highlighted Balance Summary Card
        item {
            EditorialCard(
                containerColor = LavenderSurface,
                borderColor = SoftLilac,
                contentPadding = PaddingValues(20.dp),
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
                            color = LavenderInk,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = SoftLilac.copy(alpha = 0.7f))
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text("Total Purchases", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Text(formatInr(summary.totalPurchasesInr, cfg), style = NumericSmallStyle, color = TextPrimary)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Total Payments", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Text(formatInr(summary.totalPaymentsInr, cfg), style = NumericSmallStyle, color = StatusPositive)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Invoices", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Text("${summary.invoiceCount}", style = NumericSmallStyle, color = ChampagneGoldText)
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
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    EditorialButton(
                        text = "New Sale",
                        icon = Icons.Outlined.AddShoppingCart,
                        style = EditorialButtonStyle.CHAMPAGNE_PRIMARY,
                        onClick = { onNewSaleForCustomer(customer.id) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("customer_new_sale_btn"),
                    )
                    EditorialButton(
                        text = "Payment",
                        icon = Icons.Outlined.Payments,
                        style = EditorialButtonStyle.OUTLINED_SECONDARY,
                        onClick = { showPaymentSheet = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("customer_payment_btn"),
                    )
                }
                EditorialButton(
                    text = "Print Customer PDF Statement",
                    icon = Icons.Outlined.Print,
                    style = EditorialButtonStyle.OUTLINED_SECONDARY,
                    onClick = {
                        activePrintSpec = PrintDocumentSpec.CustomerStatementDoc(summary, customerSales, cfg)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_print_statement_btn"),
                )
            }
        }

        // Itemized Purchase History
        item {
            SectionHeader(
                title = "Purchase History (${customerSales.sumOf { it.items.size }} items)",
                actionLabel = "Return / Exchange",
                onAction = onOpenReturnExchange,
            )
        }

        if (customerSales.isEmpty()) {
            item {
                EmptyEditorialState(
                    icon = Icons.Outlined.AddShoppingCart,
                    title = "No purchases yet",
                    message = "Create a sale invoice to record itemized gold weights, purities, making & stone charges, and payments.",
                    actionLabel = "Create First Invoice",
                    onAction = { onNewSaleForCustomer(customer.id) },
                )
            }
        } else {
            items(customerSales, key = { it.id.ifBlank { it.invoiceNumber } }) { invoice ->
                EditorialCard(
                    containerColor = PureSurface,
                    contentPadding = PaddingValues(18.dp),
                ) {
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
                                    color = ChampagneGoldText,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                StatusBadge(label = invoice.status)
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${formatDateShort(invoice.saleDateMillis)} · Rate ${formatInr(invoice.goldRatePerGram.toSafeBigDecimal(), cfg)}/g",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            EditorialIconButton(
                                icon = Icons.Outlined.Print,
                                contentDescription = "Print invoice PDF",
                                size = 36.dp,
                                onClick = {
                                    activePrintSpec = PrintDocumentSpec.CustomerInvoiceDoc(invoice, customer, cfg)
                                },
                            )
                            EditorialIconButton(
                                icon = Icons.Outlined.Edit,
                                contentDescription = "Edit invoice payment or notes",
                                size = 36.dp,
                                onClick = { editingInvoice = invoice },
                            )
                            EditorialIconButton(
                                icon = Icons.Outlined.DeleteOutline,
                                contentDescription = "Delete invoice",
                                size = 36.dp,
                                tint = StatusNegative,
                                onClick = { deletingInvoice = invoice },
                            )
                            EditorialIconButton(
                                icon = Icons.Outlined.Share,
                                contentDescription = "Share invoice text",
                                size = 36.dp,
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
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = HairlineBorder)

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
                                    color = ChampagneGoldText,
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
                            HorizontalDivider(color = HairlineBorder)
                        }
                    }

                    HorizontalDivider(color = HairlineBorder)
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

    if (showEditCustomerSheet) {
        EditCustomerSheet(
            customer = customer,
            onDismiss = { showEditCustomerSheet = false },
            onSave = { fullName, phone, address, notes ->
                onUpdateCustomer(customer.id, fullName, phone, address, notes) {
                    showEditCustomerSheet = false
                }
            },
        )
    }

    if (showDeleteCustomerDialog) {
        EditorialDialog(
            onDismissRequest = { showDeleteCustomerDialog = false },
            title = "Delete Customer Profile?",
            subtitle = "${customer.fullName} · ${customer.customerCode}",
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "This permanently removes ${customer.fullName} from your customer directory.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    EditorialButton(
                        text = "Cancel",
                        style = EditorialButtonStyle.OUTLINED_SECONDARY,
                        onClick = { showDeleteCustomerDialog = false },
                        modifier = Modifier.weight(1f),
                    )
                    EditorialButton(
                        text = "Delete",
                        icon = Icons.Outlined.DeleteOutline,
                        style = EditorialButtonStyle.LAVENDER_PRIMARY,
                        onClick = {
                            onDeleteCustomer(customer.id) {
                                showDeleteCustomerDialog = false
                                onBack()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("confirm_delete_customer_btn"),
                    )
                }
            }
        }
    }

    editingInvoice?.let { inv ->
        EditInvoiceDialog(
            invoice = inv,
            onDismiss = { editingInvoice = null },
            onSave = { paid, method, notes ->
                onUpdateInvoice(inv, paid, method, notes) {
                    editingInvoice = null
                }
            },
        )
    }

    deletingInvoice?.let { inv ->
        EditorialDialog(
            onDismissRequest = { deletingInvoice = null },
            title = "Delete Sales Invoice?",
            subtitle = "${inv.invoiceNumber} · ${formatInr(inv.subtotalInr.toSafeBigDecimal(), cfg)}",
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "This permanently removes invoice ${inv.invoiceNumber}. This action cannot be undone.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    EditorialButton(
                        text = "Cancel",
                        style = EditorialButtonStyle.OUTLINED_SECONDARY,
                        onClick = { deletingInvoice = null },
                        modifier = Modifier.weight(1f),
                    )
                    EditorialButton(
                        text = "Delete",
                        icon = Icons.Outlined.DeleteOutline,
                        style = EditorialButtonStyle.LAVENDER_PRIMARY,
                        onClick = {
                            onDeleteInvoice(inv.id) { deletingInvoice = null }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    activePrintSpec?.let { spec ->
        PrintBillAnimationDialog(
            profile = uiState.profile,
            spec = spec,
            onDismiss = { activePrintSpec = null },
        )
    }
}

@Composable
private fun EditCustomerSheet(
    customer: Customer,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit,
) {
    var fullName by remember { mutableStateOf(customer.fullName) }
    var phone by remember { mutableStateOf(customer.phone) }
    var address by remember { mutableStateOf(customer.address) }
    var notes by remember { mutableStateOf(customer.notes) }
    var error by remember { mutableStateOf<String?>(null) }

    EditorialBottomSheet(
        onDismissRequest = onDismiss,
        title = "Edit Customer Profile",
        subtitle = customer.customerCode,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            EditorialInputField(
                value = fullName,
                onValueChange = { fullName = it; error = null },
                label = "Full Name *",
                errorText = error,
            )
            EditorialInputField(
                value = phone,
                onValueChange = { phone = it },
                label = "Phone",
            )
            EditorialInputField(
                value = address,
                onValueChange = { address = it },
                label = "Address",
            )
            EditorialInputField(
                value = notes,
                onValueChange = { notes = it },
                label = "Notes",
                singleLine = false,
            )
            EditorialButton(
                text = "Save Customer Changes",
                onClick = {
                    if (fullName.isBlank()) {
                        error = "Customer name is required."
                    } else {
                        onSave(fullName, phone, address, notes)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_edit_customer_btn"),
            )
        }
    }
}

@Composable
private fun EditInvoiceDialog(
    invoice: SaleInvoice,
    onDismiss: () -> Unit,
    onSave: (BigDecimal, PaymentMethod, String) -> Unit,
) {
    var paidStr by remember { mutableStateOf(invoice.amountPaidInr) }
    var method by remember { mutableStateOf(PaymentMethod.fromRaw(invoice.paymentMethod)) }
    var notes by remember { mutableStateOf(invoice.notes) }

    EditorialDialog(
        onDismissRequest = onDismiss,
        title = "Update Invoice",
        subtitle = "${invoice.invoiceNumber} · Total ₹${invoice.subtotalInr}",
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            EditorialInputField(
                value = paidStr,
                onValueChange = { paidStr = sanitizeDecimalInput(it) },
                label = "Total Amount Paid",
                prefix = "₹",
                isNumeric = true,
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PaymentMethod.entries.forEach { pm ->
                    EditorialSelectableChip(
                        label = pm.label,
                        selected = pm == method,
                        onClick = { method = pm },
                    )
                }
            }
            EditorialInputField(
                value = notes,
                onValueChange = { notes = it },
                label = "Invoice Notes",
                singleLine = false,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                EditorialButton(
                    text = "Cancel",
                    style = EditorialButtonStyle.OUTLINED_SECONDARY,
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                EditorialButton(
                    text = "Save",
                    style = EditorialButtonStyle.LAVENDER_PRIMARY,
                    onClick = { onSave(paidStr.toSafeBigDecimal(), method, notes) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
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

    EditorialBottomSheet(
        onDismissRequest = onDismiss,
        title = "Record Customer Payment",
        subtitle = "${customer.fullName} (${customer.customerCode})",
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            EditorialSegmentedTabs(
                tabs = listOf(
                    "Settlement" to "payment_settlement_tab",
                    "Advance" to "payment_advance_tab",
                ),
                selectedIndex = if (isAdvance) 1 else 0,
                onSelect = { isAdvance = it == 1 },
            )

            EditorialInputField(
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
                    EditorialSelectableChip(
                        label = pm.label,
                        selected = pm == method,
                        onClick = { method = pm },
                    )
                }
            }

            EditorialInputField(
                value = notes,
                onValueChange = { notes = it },
                label = "Notes / Reference",
                placeholder = "UPI ref, receipt number…",
            )

            EditorialButton(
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
