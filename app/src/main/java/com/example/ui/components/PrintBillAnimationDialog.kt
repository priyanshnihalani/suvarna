package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.Customer
import com.example.data.CustomerOrder
import com.example.data.LedgerEntry
import com.example.data.MetalType
import com.example.data.OrderStatus
import com.example.data.RepairItem
import com.example.data.RepairStatus
import com.example.data.SaleInvoice
import com.example.data.ShopProfile
import com.example.domain.BillingCalculator
import com.example.domain.DisplayPrecisionConfig
import com.example.domain.formatDateShort
import com.example.domain.formatGrams
import com.example.domain.formatInr
import com.example.domain.toSafeBigDecimal
import com.example.pdf.SuvarnaPdfGenerator
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.ChampagneGoldText
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.LavenderInk
import com.example.ui.theme.LavenderSurface
import com.example.ui.theme.MainBackground
import com.example.ui.theme.SecondaryBackground
import com.example.ui.theme.SoftLilac
import com.example.ui.theme.StatusNegative
import com.example.ui.theme.StatusPositive
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmIvory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import java.io.File
import java.math.BigDecimal
import kotlin.math.roundToInt

sealed class PrintDocumentSpec {
    abstract val documentTypeLabel: String
    abstract val documentNumber: String
    abstract val recipientName: String
    abstract val dateLabel: String
    abstract val primaryTotalLabel: String
    abstract val primaryTotalValue: String
    abstract val previewRows: List<Pair<String, String>>
    abstract val shareSubject: String

    data class CustomerInvoiceDoc(
        val invoice: SaleInvoice,
        val customer: Customer?,
        val cfg: DisplayPrecisionConfig,
    ) : PrintDocumentSpec() {
        override val documentTypeLabel = "JEWELLERY INVOICE"
        override val documentNumber = invoice.invoiceNumber
        override val recipientName = invoice.customerName
        override val dateLabel = formatDateShort(invoice.saleDateMillis)
        override val primaryTotalLabel = "Invoice Total"
        override val primaryTotalValue = formatInr(invoice.subtotalInr.toSafeBigDecimal(), cfg)
        override val previewRows = buildList {
            invoice.items.take(3).forEach {
                val tag = if (MetalType.fromRaw(it.metalType) == MetalType.SILVER) "[Silver] " else ""
                add("$tag${it.itemName}" to formatInr(it.finalPriceInr.toSafeBigDecimal(), cfg))
            }
            val exVal = invoice.exchangeValueInr.toSafeBigDecimal()
            if (exVal > BigDecimal.ZERO) {
                val exLabel = if (invoice.exchangeItems.size > 1) {
                    "Old Exchange (${invoice.exchangeItems.size} pcs)"
                } else {
                    "Old ${MetalType.fromRaw(invoice.exchangeMetalType).label} Exchange"
                }
                add(exLabel to "-${formatInr(exVal, cfg)}")
            }
        }
        override val shareSubject = "Invoice ${invoice.invoiceNumber}"
    }

    data class CustomerStatementDoc(
        val summary: BillingCalculator.CustomerAccountSummary,
        val sales: List<SaleInvoice>,
        val cfg: DisplayPrecisionConfig,
    ) : PrintDocumentSpec() {
        override val documentTypeLabel = "CUSTOMER STATEMENT"
        override val documentNumber = summary.customer.customerCode
        override val recipientName = summary.customer.fullName
        override val dateLabel = formatDateShort(System.currentTimeMillis())
        override val primaryTotalLabel = "Pending Balance"
        override val primaryTotalValue = formatInr(summary.outstandingInr, cfg)
        override val previewRows = listOf(
            "Total Purchases" to formatInr(summary.totalPurchasesInr, cfg),
            "Total Paid" to formatInr(summary.totalPaymentsInr, cfg),
            "Invoices" to "${sales.size} bill(s)",
        )
        override val shareSubject = "Statement - ${summary.customer.fullName}"
    }

    data class MakerStatementDoc(
        val summary: BillingCalculator.MakerAccountSummary,
        val entries: List<LedgerEntry>,
        val cfg: DisplayPrecisionConfig,
    ) : PrintDocumentSpec() {
        override val documentTypeLabel = "KARIGAR STATEMENT"
        override val documentNumber = "MK-${summary.maker.id.takeLast(6).uppercase()}"
        override val recipientName = summary.maker.name
        override val dateLabel = formatDateShort(System.currentTimeMillis())
        override val primaryTotalLabel = "Fine Gold Pending"
        override val primaryTotalValue = formatGrams(summary.pendingGoldGrams, cfg)
        override val previewRows = listOf(
            "Gold Issued" to formatGrams(summary.goldIssuedGrams, cfg),
            "Gold Received" to formatGrams(summary.goldReceivedGrams, cfg),
            "Cash Balance" to formatInr(summary.pendingMoneyInr, cfg),
        )
        override val shareSubject = "Karigar Statement - ${summary.maker.name}"
    }

    data class RepairSlipDoc(
        val repair: RepairItem,
        val cfg: DisplayPrecisionConfig,
    ) : PrintDocumentSpec() {
        override val documentTypeLabel = "REPAIR CLAIM SLIP"
        override val documentNumber = repair.repairCode
        override val recipientName = repair.customerName
        override val dateLabel = formatDateShort(repair.receivedDateMillis)
        override val primaryTotalLabel = "Repair Charge"
        override val primaryTotalValue = formatInr(repair.customerChargeInr.toSafeBigDecimal(), cfg)
        override val previewRows = listOf(
            repair.itemName to formatGrams(repair.receivedWeightGrams.toSafeBigDecimal(), cfg),
            "Status" to RepairStatus.fromRaw(repair.status).shortLabel,
            "Balance Due" to formatInr(
                repair.customerChargeInr.toSafeBigDecimal()
                    .subtract(repair.customerPaidInr.toSafeBigDecimal())
                    .max(BigDecimal.ZERO),
                cfg,
            ),
        )
        override val shareSubject = "Repair Slip ${repair.repairCode}"
    }

    data class OrderReceiptDoc(
        val order: CustomerOrder,
        val cfg: DisplayPrecisionConfig,
    ) : PrintDocumentSpec() {
        override val documentTypeLabel = "ORDER RECEIPT"
        override val documentNumber = order.orderNumber
        override val recipientName = order.customerName
        override val dateLabel = formatDateShort(order.orderDateMillis)
        override val primaryTotalLabel = "Balance Payable"
        override val primaryTotalValue = formatInr(order.balancePayableInr.toSafeBigDecimal(), cfg)
        override val previewRows = buildList {
            order.items.take(2).forEach { item ->
                val metal = MetalType.fromRaw(item.metalType).label
                add("[$metal] ${item.itemName}" to formatInr(item.estimatedTotalInr.toSafeBigDecimal(), cfg))
            }
            val exVal = order.exchangeValueInr.toSafeBigDecimal()
            if (exVal > BigDecimal.ZERO) {
                val exLabel = if (order.exchangeItems.size > 1) {
                    "Old Exchange (${order.exchangeItems.size} pcs)"
                } else {
                    "${MetalType.fromRaw(order.exchangeMetalType).label} Exchange"
                }
                add(exLabel to "-${formatInr(exVal, cfg)}")
            }
            val adv = order.advancePaidInr.toSafeBigDecimal()
            if (adv > BigDecimal.ZERO) {
                add("Advance Paid" to formatInr(adv, cfg))
            } else if (isEmpty()) {
                add("Status" to OrderStatus.fromRaw(order.status).shortLabel)
            }
        }
        override val shareSubject = "Order Receipt ${order.orderNumber}"
    }
}

@Composable
fun PrintBillAnimationDialog(
    profile: ShopProfile,
    spec: PrintDocumentSpec,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var runKey by remember { mutableIntStateOf(0) }
    var generatedFile by remember { mutableStateOf<File?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isReady by remember { mutableStateOf(false) }

    val logoBitmap: Bitmap? = remember(profile.logoUri) {
        SuvarnaPdfGenerator.loadShopLogoBitmap(context, profile.logoUri)
    }

    val paperFeed = remember { Animatable(0f) }

    LaunchedEffect(spec, runKey) {
        isReady = false
        errorMessage = null
        generatedFile = null
        paperFeed.snapTo(0.08f)

        val pdfDeferred = async(Dispatchers.IO) {
            runCatching {
                when (spec) {
                    is PrintDocumentSpec.CustomerInvoiceDoc ->
                        SuvarnaPdfGenerator.generateCustomerInvoicePdf(context, profile, spec.customer, spec.invoice, spec.cfg)
                    is PrintDocumentSpec.CustomerStatementDoc ->
                        SuvarnaPdfGenerator.generateCustomerStatementPdf(context, profile, spec.summary, spec.sales, spec.cfg)
                    is PrintDocumentSpec.MakerStatementDoc ->
                        SuvarnaPdfGenerator.generateMakerStatementPdf(context, profile, spec.summary, spec.entries, spec.cfg)
                    is PrintDocumentSpec.RepairSlipDoc ->
                        SuvarnaPdfGenerator.generateRepairSlipPdf(context, profile, spec.repair, spec.cfg)
                    is PrintDocumentSpec.OrderReceiptDoc ->
                        SuvarnaPdfGenerator.generateOrderReceiptPdf(context, profile, spec.order, spec.cfg)
                }
            }
        }

        paperFeed.animateTo(0.55f, animationSpec = tween(550, easing = FastOutSlowInEasing))
        delay(180)
        paperFeed.animateTo(1f, animationSpec = tween(650, easing = FastOutSlowInEasing))

        val result = pdfDeferred.await()
        result.onSuccess { file ->
            generatedFile = file
            isReady = true
        }.onFailure { err ->
            errorMessage = err.localizedMessage ?: "Unable to generate PDF bill."
        }
    }

    val scanTransition = rememberInfiniteTransition(label = "pdfScan")
    val scanProgress by scanTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "scanY",
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(18.dp),
            color = MainBackground,
            border = BorderStroke(1.dp, HairlineBorder),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(LavenderSurface)
                                .border(1.dp, SoftLilac, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isReady) Icons.Outlined.CheckCircle else Icons.Outlined.PictureAsPdf,
                                contentDescription = null,
                                tint = if (isReady) StatusPositive else LavenderInk,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Column {
                            Text(
                                text = if (isReady) "Structured PDF Ready" else "Formatting Luxury Bill...",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                            )
                            Text(
                                text = "${spec.documentTypeLabel} · ${spec.documentNumber}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                    }
                    EditorialIconButton(
                        icon = Icons.Outlined.Close,
                        contentDescription = "Close print dialog",
                        onClick = onDismiss,
                        size = 40.dp,
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(TextPrimary)
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(ChampagneGold.copy(alpha = 0.85f)),
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp)
                            .clipToBounds(),
                    ) {
                        val slideOffsetY = ((1f - paperFeed.value) * -230f).roundToInt()
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .offset { IntOffset(0, slideOffsetY) },
                            shape = RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.55f)),
                        ) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            if (logoBitmap != null) {
                                                Image(
                                                    bitmap = logoBitmap.asImageBitmap(),
                                                    contentDescription = "Shop logo preview",
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .border(1.dp, ChampagneGold.copy(alpha = 0.5f), RoundedCornerShape(6.dp)),
                                                    contentScale = ContentScale.Fit,
                                                )
                                            } else {
                                                Box(
                                                    modifier = Modifier
                                                        .size(32.dp)
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(LavenderSurface)
                                                        .border(1.dp, ChampagneGold.copy(alpha = 0.5f), RoundedCornerShape(6.dp)),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Text(
                                                        text = profile.shopName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "S",
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = LavenderInk,
                                                    )
                                                }
                                            }
                                            Column {
                                                Text(
                                                    text = profile.shopName,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = TextPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = spec.recipientName,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = TextSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = spec.documentNumber,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = ChampagneGoldText,
                                            )
                                            Text(
                                                text = spec.dateLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextMuted,
                                            )
                                        }
                                    }

                                    HorizontalDivider(color = ChampagneGold.copy(alpha = 0.45f), thickness = 1.dp)

                                    spec.previewRows.forEach { (left, right) ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = left,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = right,
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontWeight = FontWeight.Medium,
                                                    fontFeatureSettings = "tnum",
                                                ),
                                                color = TextPrimary,
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(WarmIvory)
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = spec.primaryTotalLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextPrimary,
                                        )
                                        Text(
                                            text = spec.primaryTotalValue,
                                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                            color = ChampagneGoldText,
                                        )
                                    }

                                    if (logoBitmap == null) {
                                        Text(
                                            text = "Tip: Upload your shop logo in Settings to print it on every PDF.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted,
                                        )
                                    }
                                }

                                if (!isReady && errorMessage == null) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(3.dp)
                                            .offset { IntOffset(0, (scanProgress * 190f).roundToInt()) }
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(
                                                        Color.Transparent,
                                                        ChampagneGold,
                                                        LavenderInk,
                                                        ChampagneGold,
                                                        Color.Transparent,
                                                    )
                                                )
                                            ),
                                    )
                                }
                            }
                        }
                    }
                }

                AnimatedContent(targetState = Triple(isReady, errorMessage, generatedFile), label = "pdfActions") { (ready, err, file) ->
                    when {
                        err != null -> {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(err, style = MaterialTheme.typography.bodySmall, color = StatusNegative)
                                EditorialButton(
                                    text = "Retry PDF Generation",
                                    onClick = { runKey++ },
                                    icon = Icons.Outlined.Refresh,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                        ready && file != null -> {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(SecondaryBackground)
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(StatusPositive),
                                        )
                                        Text(
                                            text = "A4 PDF · ${(file.length() / 1024L).coerceAtLeast(1L)} KB",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextPrimary,
                                        )
                                    }
                                    Text(
                                        text = if (logoBitmap != null) "Custom Logo Applied" else "Monogram Header",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ChampagneGoldText,
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    EditorialButton(
                                        text = "Print Bill",
                                        onClick = {
                                            SuvarnaPdfGenerator.printPdfDocument(context, file, spec.shareSubject)
                                        },
                                        icon = Icons.Outlined.Print,
                                        style = EditorialButtonStyle.LAVENDER_PRIMARY,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("print_pdf_button"),
                                    )
                                    EditorialButton(
                                        text = "Share PDF",
                                        onClick = {
                                            SuvarnaPdfGenerator.sharePdfDocument(context, file, spec.shareSubject)
                                        },
                                        icon = Icons.Outlined.Share,
                                        style = EditorialButtonStyle.OUTLINED_SECONDARY,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("share_pdf_button"),
                                    )
                                }
                            }
                        }
                        else -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Building structured A4 PDF document…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
