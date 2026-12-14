package com.example.pdf

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.example.data.Customer
import com.example.data.CustomerOrder
import com.example.data.ExchangeOrnamentItem
import com.example.data.LedgerEntry
import com.example.data.LedgerEntryType
import com.example.data.LedgerStatus
import com.example.data.MakingChargeType
import com.example.data.MetalType
import com.example.data.OrderStatus
import com.example.data.PaymentMethod
import com.example.data.PricingMode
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
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.math.BigDecimal
import kotlin.math.min

object SuvarnaPdfGenerator {

    private const val PAGE_WIDTH = 595 // A4 width at 72 dpi
    private const val PAGE_HEIGHT = 842 // A4 height at 72 dpi
    private const val MARGIN = 36f
    private const val CONTENT_WIDTH = PAGE_WIDTH - 2 * MARGIN
    private const val SHOP_LOGO_FILENAME = "suvarna_shop_logo.png"

    // Light Luxury Editorial PDF palette
    private val COLOR_INK = Color.parseColor("#292532")
    private val COLOR_SECONDARY = Color.parseColor("#6D6875")
    private val COLOR_GOLD = Color.parseColor("#B59352")
    private val COLOR_GOLD_LIGHT = Color.parseColor("#F5EBDD")
    private val COLOR_LAVENDER = Color.parseColor("#F0EBF8")
    private val COLOR_LAVENDER_INK = Color.parseColor("#5D4A73")
    private val COLOR_BORDER = Color.parseColor("#E3DCE6")
    private val COLOR_PAPER = Color.parseColor("#FCFBF9")
    private val COLOR_WHITE = Color.WHITE

    /**
     * Copies and downscales a user-selected image URI into app-private storage so
     * Compose UI and PDF generation can always load the shop logo without extra permissions.
     */
    fun saveShopLogoToInternalStorage(context: Context, uri: Uri): String? {
        return try {
            val rawBitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: return null

            val maxDim = 512
            val scale = min(1f, maxDim.toFloat() / maxOf(rawBitmap.width, rawBitmap.height).coerceAtLeast(1))
            val scaled = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    rawBitmap,
                    (rawBitmap.width * scale).toInt().coerceAtLeast(1),
                    (rawBitmap.height * scale).toInt().coerceAtLeast(1),
                    true,
                ).also { if (it !== rawBitmap) rawBitmap.recycle() }
            } else {
                rawBitmap
            }

            val outFile = File(context.filesDir, SHOP_LOGO_FILENAME)
            FileOutputStream(outFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.PNG, 95, fos)
            }
            scaled.recycle()
            SHOP_LOGO_FILENAME
        } catch (_: Exception) {
            null
        }
    }

    fun deleteShopLogo(context: Context) {
        runCatching {
            val file = File(context.filesDir, SHOP_LOGO_FILENAME)
            if (file.exists()) file.delete()
        }
    }

    fun loadShopLogoBitmap(context: Context, logoUri: String): Bitmap? {
        if (logoUri.isBlank()) return null
        return try {
            val internalFile = File(context.filesDir, SHOP_LOGO_FILENAME)
            if (logoUri == SHOP_LOGO_FILENAME && internalFile.exists()) {
                BitmapFactory.decodeFile(internalFile.absolutePath)
            } else if (File(logoUri).exists()) {
                BitmapFactory.decodeFile(logoUri)
            } else {
                context.contentResolver.openInputStream(Uri.parse(logoUri))?.use {
                    BitmapFactory.decodeStream(it)
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun preparePdfFile(context: Context, baseName: String): File {
        val pdfDir = File(context.cacheDir, "pdfs").apply { if (!exists()) mkdirs() }
        val safeName = baseName.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return File(pdfDir, "${safeName}.pdf")
    }

    // -------------------------------------------------------------------------
    // 1. CUSTOMER TAX / SALE INVOICE PDF
    // -------------------------------------------------------------------------
    fun generateCustomerInvoicePdf(
        context: Context,
        profile: ShopProfile,
        customer: Customer?,
        invoice: SaleInvoice,
        cfg: DisplayPrecisionConfig,
    ): File {
        val doc = PdfDocument()
        val logo = loadShopLogoBitmap(context, profile.logoUri)
        val helper = PdfPageCursor(doc)

        var y = drawLuxuryHeader(
            canvas = helper.canvas,
            profile = profile,
            logo = logo,
            docTitle = "JEWELLERY INVOICE",
            docNumber = invoice.invoiceNumber,
            dateText = formatDateShort(invoice.saleDateMillis),
        )

        val hasSilverItems = invoice.items.any { MetalType.fromRaw(it.metalType) == MetalType.SILVER }
        val silverRate = invoice.silverRatePerGram.toSafeBigDecimal()
        val billDetailsLines = buildList {
            add("24K Gold Rate: ${formatInr(invoice.goldRatePerGram.toSafeBigDecimal(), cfg)}/g")
            if (hasSilverItems || silverRate > BigDecimal.ZERO) {
                add("999 Silver Rate: ${formatInr(silverRate, cfg)}/g")
            }
            add("Payment Mode: ${PaymentMethod.fromRaw(invoice.paymentMethod).label}")
            add("Invoice Status: ${invoice.status}")
        }

        // Recipient & Rate info strip
        y = drawInfoCardsRow(
            canvas = helper.canvas,
            startY = y,
            leftTitle = "BILLED TO",
            leftLines = listOfNotNull(
                invoice.customerName,
                customer?.phone?.takeIf { it.isNotBlank() }?.let { "Ph: $it" },
                customer?.address?.takeIf { it.isNotBlank() },
            ),
            rightTitle = "BILL DETAILS",
            rightLines = billDetailsLines,
        )

        // Table Header
        val cols = listOf(
            TableCol("#", 22f, Paint.Align.LEFT),
            TableCol("ITEM & METAL", 162f, Paint.Align.LEFT),
            TableCol("NET WT", 64f, Paint.Align.RIGHT),
            TableCol("CARAT/TCH", 60f, Paint.Align.RIGHT),
            TableCol("MAKING", 80f, Paint.Align.RIGHT),
            TableCol("STONE", 58f, Paint.Align.RIGHT),
            TableCol("AMOUNT", 77f, Paint.Align.RIGHT),
        )
        y = drawTableHeader(helper.canvas, y, cols)

        invoice.items.forEachIndexed { idx, item ->
            if (y > PAGE_HEIGHT - 160f) {
                y = helper.nextPage(profile, "JEWELLERY INVOICE (CONT.)")
                y = drawTableHeader(helper.canvas, y, cols)
            }
            val metal = MetalType.fromRaw(item.metalType)
            val makingLabel = if (
                PricingMode.fromRaw(item.pricingMode) == PricingMode.CARAT_PLUS_MAKING_PERCENT &&
                MakingChargeType.fromRaw(item.makingChargeType) == MakingChargeType.PERCENT &&
                item.makingPercent.toSafeBigDecimal() > BigDecimal.ZERO
            ) {
                "${item.makingPercent}% (${formatInr(item.makingChargesInr.toSafeBigDecimal(), cfg)})"
            } else {
                formatInr(item.makingChargesInr.toSafeBigDecimal(), cfg)
            }
            val purityDisplay = item.caratLabel.substringBefore(" ").ifBlank { "${item.purityTouch}%" } +
                if (item.caratLabel.isNotBlank()) " ${item.purityTouch}%" else ""
            val rowValues = listOf(
                "${idx + 1}",
                "[${metal.label}] ${item.itemName} (${item.category})",
                formatGrams(item.netWeightGrams.toSafeBigDecimal(), cfg),
                purityDisplay,
                makingLabel,
                formatInr(item.stoneChargesInr.toSafeBigDecimal(), cfg),
                formatInr(item.finalPriceInr.toSafeBigDecimal(), cfg),
            )
            y = drawTableRow(helper.canvas, y, cols, rowValues, shaded = idx % 2 == 1)
        }

        val exchangeVal = invoice.exchangeValueInr.toSafeBigDecimal()
        if (invoice.exchangeItems.isNotEmpty()) {
            y = drawExchangeItemsTable(
                helper = helper,
                profile = profile,
                startY = y + 12f,
                exchangeItems = invoice.exchangeItems,
                cfg = cfg,
                contTitle = "JEWELLERY INVOICE (EXCHANGE)",
            )
        } else if (exchangeVal > BigDecimal.ZERO) {
            if (y > PAGE_HEIGHT - 220f) {
                y = helper.nextPage(profile, "JEWELLERY INVOICE (EXCHANGE)")
            }
            y = drawExchangeStrip(
                canvas = helper.canvas,
                startY = y + 10f,
                metalType = invoice.exchangeMetalType,
                description = invoice.exchangeDescription,
                weightGrams = invoice.exchangeWeightGrams,
                purityTouch = invoice.exchangePurityTouch,
                ratePerGram = invoice.exchangeRatePerGram,
                creditValue = exchangeVal,
                cfg = cfg,
            )
        }

        if (y > PAGE_HEIGHT - 200f) {
            y = helper.nextPage(profile, "JEWELLERY INVOICE (SUMMARY)")
        }

        y += 14f
        val totals = buildList {
            add(Triple("Subtotal Bill", formatInr(invoice.subtotalInr.toSafeBigDecimal(), cfg), false))
            if (exchangeVal > BigDecimal.ZERO) {
                val exLabel = if (invoice.exchangeItems.size > 1) {
                    "Less: Old Exchange (${invoice.exchangeItems.size} pcs)"
                } else {
                    "Less: Old ${MetalType.fromRaw(invoice.exchangeMetalType).label} Exchange"
                }
                add(Triple(exLabel, "- ${formatInr(exchangeVal, cfg)}", false))
            }
            add(Triple("Amount Paid (${PaymentMethod.fromRaw(invoice.paymentMethod).label})", formatInr(invoice.amountPaidInr.toSafeBigDecimal(), cfg), false))
            add(Triple("Pending Balance", formatInr(invoice.pendingAmountInr.toSafeBigDecimal(), cfg), true))
        }
        y = drawTotalsBox(helper.canvas, y, totals, invoice.notes)
        drawSignaturesAndFooter(helper.canvas, profile.shopName, "Customer Signature", "Authorized Signatory")

        logo?.recycle()
        val file = preparePdfFile(context, "Suvarna_Invoice_${invoice.invoiceNumber}")
        helper.finishAndSave(file)
        return file
    }

    // -------------------------------------------------------------------------
    // 2. CUSTOMER ACCOUNT STATEMENT PDF
    // -------------------------------------------------------------------------
    fun generateCustomerStatementPdf(
        context: Context,
        profile: ShopProfile,
        summary: BillingCalculator.CustomerAccountSummary,
        sales: List<SaleInvoice>,
        cfg: DisplayPrecisionConfig,
    ): File {
        val doc = PdfDocument()
        val logo = loadShopLogoBitmap(context, profile.logoUri)
        val helper = PdfPageCursor(doc)

        var y = drawLuxuryHeader(
            canvas = helper.canvas,
            profile = profile,
            logo = logo,
            docTitle = "CUSTOMER STATEMENT",
            docNumber = summary.customer.customerCode,
            dateText = formatDateShort(System.currentTimeMillis()),
        )

        y = drawInfoCardsRow(
            canvas = helper.canvas,
            startY = y,
            leftTitle = "CUSTOMER ACCOUNT",
            leftLines = listOfNotNull(
                summary.customer.fullName,
                summary.customer.phone.takeIf { it.isNotBlank() }?.let { "Ph: $it" },
                summary.customer.address.takeIf { it.isNotBlank() },
            ),
            rightTitle = "BALANCE SUMMARY",
            rightLines = listOf(
                "Total Purchases: ${formatInr(summary.totalPurchasesInr, cfg)}",
                "Total Paid: ${formatInr(summary.totalPaymentsInr, cfg)}",
                "Pending Due: ${formatInr(summary.outstandingInr, cfg)}",
                if (summary.advanceInr > BigDecimal.ZERO) {
                    "Advance Credit: ${formatInr(summary.advanceInr, cfg)}"
                } else {
                    "Invoices Recorded: ${sales.size}"
                },
            ),
        )

        val cols = listOf(
            TableCol("DATE", 74f, Paint.Align.LEFT),
            TableCol("INVOICE", 92f, Paint.Align.LEFT),
            TableCol("ITEMS", 115f, Paint.Align.LEFT),
            TableCol("TOTAL", 82f, Paint.Align.RIGHT),
            TableCol("PAID", 80f, Paint.Align.RIGHT),
            TableCol("PENDING", 80f, Paint.Align.RIGHT),
        )
        y = drawTableHeader(helper.canvas, y, cols)

        if (sales.isEmpty()) {
            y = drawEmptyRow(helper.canvas, y, "No sales invoices recorded for this customer yet.")
        } else {
            sales.forEachIndexed { idx, inv ->
                if (y > PAGE_HEIGHT - 150f) {
                    y = helper.nextPage(profile, "CUSTOMER STATEMENT (CONT.)")
                    y = drawTableHeader(helper.canvas, y, cols)
                }
                val itemLabel = inv.items.firstOrNull()?.itemName?.let { first ->
                    if (inv.items.size > 1) "$first +${inv.items.size - 1}" else first
                } ?: "${inv.items.size} item(s)"
                y = drawTableRow(
                    canvas = helper.canvas,
                    y = y,
                    cols = cols,
                    values = listOf(
                        formatDateShort(inv.saleDateMillis),
                        inv.invoiceNumber,
                        itemLabel,
                        formatInr(inv.subtotalInr.toSafeBigDecimal(), cfg),
                        formatInr(inv.amountPaidInr.toSafeBigDecimal(), cfg),
                        formatInr(inv.pendingAmountInr.toSafeBigDecimal(), cfg),
                    ),
                    shaded = idx % 2 == 1,
                )
            }
        }

        if (y > PAGE_HEIGHT - 190f) {
            y = helper.nextPage(profile, "CUSTOMER STATEMENT (SUMMARY)")
        }
        y += 14f
        y = drawTotalsBox(
            canvas = helper.canvas,
            startY = y,
            rows = listOf(
                Triple("Total Purchases", formatInr(summary.totalPurchasesInr, cfg), false),
                Triple("Total Payments & Returns", formatInr(summary.totalPaymentsInr.add(summary.totalReturnsCreditInr), cfg), false),
                Triple("Net Pending Balance", formatInr(summary.outstandingInr, cfg), true),
            ),
            notes = summary.customer.notes,
        )
        drawSignaturesAndFooter(helper.canvas, profile.shopName, "Customer Acknowledgment", "Authorized Signatory")

        logo?.recycle()
        val file = preparePdfFile(context, "Suvarna_Customer_${summary.customer.customerCode}")
        helper.finishAndSave(file)
        return file
    }

    // -------------------------------------------------------------------------
    // 3. MAKER / KARIGAR STATEMENT & BILL PDF
    // -------------------------------------------------------------------------
    fun generateMakerStatementPdf(
        context: Context,
        profile: ShopProfile,
        summary: BillingCalculator.MakerAccountSummary,
        entries: List<LedgerEntry>,
        cfg: DisplayPrecisionConfig,
    ): File {
        val doc = PdfDocument()
        val logo = loadShopLogoBitmap(context, profile.logoUri)
        val helper = PdfPageCursor(doc)

        var y = drawLuxuryHeader(
            canvas = helper.canvas,
            profile = profile,
            logo = logo,
            docTitle = "KARIGAR STATEMENT",
            docNumber = "MK-${summary.maker.id.takeLast(6).uppercase()}",
            dateText = formatDateShort(System.currentTimeMillis()),
        )

        y = drawInfoCardsRow(
            canvas = helper.canvas,
            startY = y,
            leftTitle = "MAKER / KARIGAR",
            leftLines = listOfNotNull(
                summary.maker.name,
                summary.maker.phone.takeIf { it.isNotBlank() }?.let { "Ph: $it" },
                summary.maker.address.takeIf { it.isNotBlank() },
            ),
            rightTitle = "GOLD & CASH POSITION",
            rightLines = listOf(
                "Gold Pending with Maker: ${formatGrams(summary.pendingGoldGrams, cfg)}",
                "Gold Issued: ${formatGrams(summary.goldIssuedGrams, cfg)} | Recv: ${formatGrams(summary.goldReceivedGrams, cfg)}",
                "Cash Balance: ${formatInr(summary.pendingMoneyInr, cfg)}",
                "Making Charges: ${formatInr(summary.makingChargesInr, cfg)}",
            ),
        )

        val cols = listOf(
            TableCol("DATE", 70f, Paint.Align.LEFT),
            TableCol("TRANSACTION", 140f, Paint.Align.LEFT),
            TableCol("JOB / REF", 76f, Paint.Align.LEFT),
            TableCol("GROSS WT", 66f, Paint.Align.RIGHT),
            TableCol("FINE 24K", 74f, Paint.Align.RIGHT),
            TableCol("CASH (INR)", 97f, Paint.Align.RIGHT),
        )
        y = drawTableHeader(helper.canvas, y, cols)

        val activeEntries = entries.filter { it.status == LedgerStatus.POSTED.name }
        if (activeEntries.isEmpty()) {
            y = drawEmptyRow(helper.canvas, y, "No active maker ledger entries recorded yet.")
        } else {
            activeEntries.forEachIndexed { idx, entry ->
                if (y > PAGE_HEIGHT - 150f) {
                    y = helper.nextPage(profile, "KARIGAR STATEMENT (CONT.)")
                    y = drawTableHeader(helper.canvas, y, cols)
                }
                val wt = entry.goldWeightGrams.toSafeBigDecimal()
                val fine = entry.fineGoldGrams.toSafeBigDecimal()
                val cash = entry.cashAmountInr.toSafeBigDecimal()
                y = drawTableRow(
                    canvas = helper.canvas,
                    y = y,
                    cols = cols,
                    values = listOf(
                        formatDateShort(entry.entryDateMillis),
                        LedgerEntryType.fromRaw(entry.entryType).label,
                        entry.jobReference.ifBlank { entry.referenceCode },
                        if (wt.compareTo(BigDecimal.ZERO) != 0) formatGrams(wt, cfg) else "—",
                        if (fine.compareTo(BigDecimal.ZERO) != 0) formatGrams(fine, cfg) else "—",
                        if (cash.compareTo(BigDecimal.ZERO) != 0) formatInr(cash, cfg) else "—",
                    ),
                    shaded = idx % 2 == 1,
                )
            }
        }

        if (y > PAGE_HEIGHT - 200f) {
            y = helper.nextPage(profile, "KARIGAR STATEMENT (SUMMARY)")
        }
        y += 14f
        val cashLabel = if (summary.pendingMoneyInr >= BigDecimal.ZERO) {
            "Cash Payable to Maker"
        } else {
            "Cash Receivable from Maker"
        }
        y = drawTotalsBox(
            canvas = helper.canvas,
            startY = y,
            rows = listOf(
                Triple("Starting Fine Gold", formatGrams(summary.maker.startingGoldGrams.toSafeBigDecimal(), cfg), false),
                Triple("Net Fine Gold with Maker", formatGrams(summary.pendingGoldGrams, cfg), true),
                Triple(cashLabel, formatInr(summary.pendingMoneyInr.abs(), cfg), true),
            ),
            notes = summary.maker.notes,
        )
        drawSignaturesAndFooter(helper.canvas, profile.shopName, "Karigar Signature", "Authorized Signatory")

        logo?.recycle()
        val file = preparePdfFile(context, "Suvarna_Maker_${summary.maker.name}")
        helper.finishAndSave(file)
        return file
    }

    // -------------------------------------------------------------------------
    // 4. REPAIR JOB CLAIM SLIP / BILL PDF
    // -------------------------------------------------------------------------
    fun generateRepairSlipPdf(
        context: Context,
        profile: ShopProfile,
        repair: RepairItem,
        cfg: DisplayPrecisionConfig,
    ): File {
        val doc = PdfDocument()
        val logo = loadShopLogoBitmap(context, profile.logoUri)
        val helper = PdfPageCursor(doc)

        val status = RepairStatus.fromRaw(repair.status)
        var y = drawLuxuryHeader(
            canvas = helper.canvas,
            profile = profile,
            logo = logo,
            docTitle = "JEWELLERY REPAIR SLIP",
            docNumber = repair.repairCode,
            dateText = formatDateShort(repair.receivedDateMillis),
        )

        y = drawInfoCardsRow(
            canvas = helper.canvas,
            startY = y,
            leftTitle = "CUSTOMER DETAILS",
            leftLines = listOfNotNull(
                repair.customerName,
                repair.customerPhone.takeIf { it.isNotBlank() }?.let { "Ph: $it" },
                "Status: ${status.label}",
            ),
            rightTitle = "WORKSHOP / MAKER",
            rightLines = listOf(
                "Assigned Maker: ${repair.makerName.ifBlank { "In-House / Pending" }}",
                "Received Date: ${formatDateShort(repair.receivedDateMillis)}",
                if (repair.returnedToCustomerMillis > 0L) {
                    "Returned Date: ${formatDateShort(repair.returnedToCustomerMillis)}"
                } else {
                    "Purity / Touch: ${repair.purityTouch}%"
                },
            ),
        )

        val cols = listOf(
            TableCol("ITEM & REPAIR WORK", 205f, Paint.Align.LEFT),
            TableCol("RECV WT", 76f, Paint.Align.RIGHT),
            TableCol("RET WT", 76f, Paint.Align.RIGHT),
            TableCol("TOUCH", 66f, Paint.Align.RIGHT),
            TableCol("CHARGE", 100f, Paint.Align.RIGHT),
        )
        y = drawTableHeader(helper.canvas, y, cols)

        val retWt = repair.returnedWeightGrams.toSafeBigDecimal()
        y = drawTableRow(
            canvas = helper.canvas,
            y = y,
            cols = cols,
            values = listOf(
                "${repair.itemName} (${repair.category})",
                formatGrams(repair.receivedWeightGrams.toSafeBigDecimal(), cfg),
                if (retWt > BigDecimal.ZERO) formatGrams(retWt, cfg) else "Pending",
                "${repair.purityTouch}%",
                formatInr(repair.customerChargeInr.toSafeBigDecimal(), cfg),
            ),
            shaded = false,
        )

        if (repair.issueDescription.isNotBlank()) {
            y += 10f
            val boxPaint = Paint().apply { color = COLOR_LAVENDER; style = Paint.Style.FILL }
            val rect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 46f)
            helper.canvas.drawRoundRect(rect, 6f, 6f, boxPaint)
            val labelPaint = textPaint(8.5f, COLOR_LAVENDER_INK, Typeface.DEFAULT_BOLD)
            val bodyPaint = textPaint(10f, COLOR_INK, Typeface.DEFAULT)
            helper.canvas.drawText("REPAIR INSTRUCTIONS / ISSUE", MARGIN + 12f, y + 16f, labelPaint)
            helper.canvas.drawText(ellipsize(repair.issueDescription, bodyPaint, CONTENT_WIDTH - 24f), MARGIN + 12f, y + 34f, bodyPaint)
            y += 58f
        } else {
            y += 14f
        }

        val custCharge = repair.customerChargeInr.toSafeBigDecimal()
        val custPaid = repair.customerPaidInr.toSafeBigDecimal()
        val custDue = custCharge.subtract(custPaid).max(BigDecimal.ZERO)
        val makerCharge = repair.makerChargeInr.toSafeBigDecimal()

        val totals = buildList {
            add(Triple("Customer Repair Charge", formatInr(custCharge, cfg), false))
            add(Triple("Advance / Paid by Customer", formatInr(custPaid, cfg), false))
            add(Triple("Balance Due from Customer", formatInr(custDue, cfg), true))
            if (makerCharge > BigDecimal.ZERO) {
                add(Triple("Workshop / Maker Charge (Internal)", formatInr(makerCharge, cfg), false))
            }
        }
        y = drawTotalsBox(helper.canvas, y, totals, repair.notes)
        drawSignaturesAndFooter(helper.canvas, profile.shopName, "Customer Signature", "Authorized Signatory")

        logo?.recycle()
        val file = preparePdfFile(context, "Suvarna_Repair_${repair.repairCode}")
        helper.finishAndSave(file)
        return file
    }

    // -------------------------------------------------------------------------
    // 5. CUSTOMER ORNAMENT ORDER RECEIPT PDF (GOLD / SILVER + ADVANCE + EXCHANGE)
    // -------------------------------------------------------------------------
    fun generateOrderReceiptPdf(
        context: Context,
        profile: ShopProfile,
        order: CustomerOrder,
        cfg: DisplayPrecisionConfig,
    ): File {
        val doc = PdfDocument()
        val logo = loadShopLogoBitmap(context, profile.logoUri)
        val helper = PdfPageCursor(doc)

        val status = OrderStatus.fromRaw(order.status)
        var y = drawLuxuryHeader(
            canvas = helper.canvas,
            profile = profile,
            logo = logo,
            docTitle = "ORNAMENT ORDER RECEIPT",
            docNumber = order.orderNumber,
            dateText = formatDateShort(order.orderDateMillis),
        )

        val hasGold = order.items.any { MetalType.fromRaw(it.metalType) == MetalType.GOLD }
        val hasSilver = order.items.any { MetalType.fromRaw(it.metalType) == MetalType.SILVER }
        val rightLines = buildList {
            if (hasGold || order.goldRatePerGram.toSafeBigDecimal() > BigDecimal.ZERO) {
                add("24K Gold Rate: ${formatInr(order.goldRatePerGram.toSafeBigDecimal(), cfg)}/g")
            }
            if (hasSilver || order.silverRatePerGram.toSafeBigDecimal() > BigDecimal.ZERO) {
                add("999 Silver Rate: ${formatInr(order.silverRatePerGram.toSafeBigDecimal(), cfg)}/g")
            }
            if (order.expectedDeliveryMillis > 0L) {
                add("Expected Delivery: ${formatDateShort(order.expectedDeliveryMillis)}")
            }
            add("Order Status: ${status.label}")
        }

        y = drawInfoCardsRow(
            canvas = helper.canvas,
            startY = y,
            leftTitle = "CUSTOMER & BOOKING",
            leftLines = listOfNotNull(
                order.customerName,
                order.customerPhone.takeIf { it.isNotBlank() }?.let { "Ph: $it" },
                order.assignedMakerName.takeIf { it.isNotBlank() }?.let { "Karigar: $it" },
                "Advance Mode: ${PaymentMethod.fromRaw(order.advancePaymentMethod).label}",
            ),
            rightTitle = "RATE & DELIVERY",
            rightLines = rightLines,
        )

        val cols = listOf(
            TableCol("#", 22f, Paint.Align.LEFT),
            TableCol("ORDERED ORNAMENT", 156f, Paint.Align.LEFT),
            TableCol("EST. WT", 62f, Paint.Align.RIGHT),
            TableCol("CARAT/TCH", 66f, Paint.Align.RIGHT),
            TableCol("MAKING", 82f, Paint.Align.RIGHT),
            TableCol("STONE", 56f, Paint.Align.RIGHT),
            TableCol("EST. TOTAL", 79f, Paint.Align.RIGHT),
        )
        y = drawTableHeader(helper.canvas, y, cols)

        order.items.forEachIndexed { idx, item ->
            if (y > PAGE_HEIGHT - 170f) {
                y = helper.nextPage(profile, "ORDER RECEIPT (CONT.)")
                y = drawTableHeader(helper.canvas, y, cols)
            }
            val metal = MetalType.fromRaw(item.metalType)
            val mode = PricingMode.fromRaw(item.pricingMode)
            val chargeType = MakingChargeType.fromRaw(item.makingChargeType)
            val makingDisplay = if (mode == PricingMode.CARAT_PLUS_MAKING_PERCENT &&
                chargeType == MakingChargeType.PERCENT &&
                item.makingPercent.toSafeBigDecimal() > BigDecimal.ZERO
            ) {
                "${item.makingPercent}% (${formatInr(item.makingChargesInr.toSafeBigDecimal(), cfg)})"
            } else {
                formatInr(item.makingChargesInr.toSafeBigDecimal(), cfg)
            }
            val caratShort = item.caratLabel.substringBefore(" ").ifBlank { "${item.purityTouch}%" }
            val purityCell = "$caratShort (${item.purityTouch}%)"
            y = drawTableRow(
                canvas = helper.canvas,
                y = y,
                cols = cols,
                values = listOf(
                    "${idx + 1}",
                    "[${metal.label}] ${item.itemName} (${item.category})",
                    formatGrams(item.estimatedWeightGrams.toSafeBigDecimal(), cfg),
                    purityCell,
                    makingDisplay,
                    formatInr(item.stoneChargesInr.toSafeBigDecimal(), cfg),
                    formatInr(item.estimatedTotalInr.toSafeBigDecimal(), cfg),
                ),
                shaded = idx % 2 == 1,
            )
        }

        val exchangeVal = order.exchangeValueInr.toSafeBigDecimal()
        if (order.exchangeItems.isNotEmpty()) {
            y = drawExchangeItemsTable(
                helper = helper,
                profile = profile,
                startY = y + 12f,
                exchangeItems = order.exchangeItems,
                cfg = cfg,
                contTitle = "ORDER RECEIPT (EXCHANGE)",
            )
        } else if (exchangeVal > BigDecimal.ZERO) {
            if (y > PAGE_HEIGHT - 220f) {
                y = helper.nextPage(profile, "ORDER RECEIPT (EXCHANGE)")
            }
            y = drawExchangeStrip(
                canvas = helper.canvas,
                startY = y + 10f,
                metalType = order.exchangeMetalType,
                description = order.exchangeDescription,
                weightGrams = order.exchangeWeightGrams,
                purityTouch = order.exchangePurityTouch,
                ratePerGram = order.exchangeRatePerGram,
                creditValue = exchangeVal,
                cfg = cfg,
            )
        }

        if (y > PAGE_HEIGHT - 210f) {
            y = helper.nextPage(profile, "ORDER RECEIPT (SUMMARY)")
        }
        y += 14f
        val advancePaid = order.advancePaidInr.toSafeBigDecimal()
        val totals = buildList {
            add(Triple("Estimated Order Total", formatInr(order.estimatedSubtotalInr.toSafeBigDecimal(), cfg), false))
            if (exchangeVal > BigDecimal.ZERO) {
                val exLabel = if (order.exchangeItems.size > 1) {
                    "Less: Old Exchange (${order.exchangeItems.size} pcs)"
                } else {
                    "Less: Old ${MetalType.fromRaw(order.exchangeMetalType).label} Exchange"
                }
                add(Triple(exLabel, "- ${formatInr(exchangeVal, cfg)}", false))
            }
            add(Triple("Advance Paid (${PaymentMethod.fromRaw(order.advancePaymentMethod).label})", formatInr(advancePaid, cfg), false))
            add(Triple("Est. Balance on Delivery", formatInr(order.balancePayableInr.toSafeBigDecimal(), cfg), true))
        }
        y = drawTotalsBox(helper.canvas, y, totals, order.notes)
        drawSignaturesAndFooter(helper.canvas, profile.shopName, "Customer Signature", "Authorized Signatory")

        logo?.recycle()
        val file = preparePdfFile(context, "Suvarna_Order_${order.orderNumber}")
        helper.finishAndSave(file)
        return file
    }

    private fun drawExchangeItemsTable(
        helper: PdfPageCursor,
        profile: ShopProfile,
        startY: Float,
        exchangeItems: List<ExchangeOrnamentItem>,
        cfg: DisplayPrecisionConfig,
        contTitle: String,
    ): Float {
        var y = startY
        if (y > PAGE_HEIGHT - 220f) {
            y = helper.nextPage(profile, contTitle)
        }

        val labelPaint = textPaint(8.5f, COLOR_GOLD, Typeface.DEFAULT_BOLD).apply { letterSpacing = 0.08f }
        helper.canvas.drawText(
            "OLD GOLD / SILVER EXCHANGE BREAKDOWN (PER-ORNAMENT TOUCH %)",
            MARGIN,
            y + 10f,
            labelPaint,
        )
        y += 16f

        val cols = listOf(
            TableCol("#", 22f, Paint.Align.LEFT),
            TableCol("EXCHANGE ORNAMENT", 174f, Paint.Align.LEFT),
            TableCol("WEIGHT", 66f, Paint.Align.RIGHT),
            TableCol("TOUCH %", 58f, Paint.Align.RIGHT),
            TableCol("FINE WT", 66f, Paint.Align.RIGHT),
            TableCol("RATE/G", 60f, Paint.Align.RIGHT),
            TableCol("CREDIT ₹", 77f, Paint.Align.RIGHT),
        )
        y = drawTableHeader(helper.canvas, y, cols)

        exchangeItems.forEachIndexed { idx, ex ->
            if (y > PAGE_HEIGHT - 160f) {
                y = helper.nextPage(profile, contTitle)
                y = drawTableHeader(helper.canvas, y, cols)
            }
            val metal = MetalType.fromRaw(ex.metalType)
            val rowValues = listOf(
                "${idx + 1}",
                "[${metal.label}] ${ex.ornamentName.ifBlank { ex.category }}",
                formatGrams(ex.weightGrams.toSafeBigDecimal(), cfg),
                "${ex.purityTouch}%",
                formatGrams(ex.fineWeightGrams.toSafeBigDecimal(), cfg),
                formatInr(ex.ratePerGram.toSafeBigDecimal(), cfg),
                formatInr(ex.exchangeValueInr.toSafeBigDecimal(), cfg),
            )
            y = drawTableRow(helper.canvas, y, cols, rowValues, shaded = idx % 2 == 1)
        }

        val summary = BillingCalculator.summarizeExchangeOrnaments(exchangeItems)
        val stripRect = RectF(MARGIN, y + 4f, PAGE_WIDTH - MARGIN, y + 26f)
        val bg = Paint().apply { color = COLOR_GOLD_LIGHT; style = Paint.Style.FILL }
        val stroke = Paint().apply { color = COLOR_BORDER; style = Paint.Style.STROKE; strokeWidth = 0.8f }
        helper.canvas.drawRoundRect(stripRect, 4f, 4f, bg)
        helper.canvas.drawRoundRect(stripRect, 4f, 4f, stroke)

        val fineParts = buildList {
            if (summary.totalOldFineGoldGrams > BigDecimal.ZERO) {
                add("Total Old Fine Gold: ${formatGrams(summary.totalOldFineGoldGrams, cfg)}")
            }
            if (summary.totalOldFineSilverGrams > BigDecimal.ZERO) {
                add("Total Old Fine Silver: ${formatGrams(summary.totalOldFineSilverGrams, cfg)}")
            }
        }
        val leftSummaryPaint = textPaint(8.8f, COLOR_INK, Typeface.DEFAULT_BOLD)
        val rightSummaryPaint = textPaint(9.5f, COLOR_GOLD, Typeface.DEFAULT_BOLD).apply { textAlign = Paint.Align.RIGHT }
        helper.canvas.drawText(
            ellipsize(fineParts.joinToString("  |  "), leftSummaryPaint, CONTENT_WIDTH - 140f),
            MARGIN + 8f,
            y + 18f,
            leftSummaryPaint,
        )
        helper.canvas.drawText(
            "Total Credit: ${formatInr(summary.totalExchangeValueInr, cfg)}",
            PAGE_WIDTH - MARGIN - 8f,
            y + 18f,
            rightSummaryPaint,
        )
        return y + 32f
    }

    private fun drawExchangeStrip(
        canvas: Canvas,
        startY: Float,
        metalType: String,
        description: String,
        weightGrams: String,
        purityTouch: String,
        ratePerGram: String,
        creditValue: BigDecimal,
        cfg: DisplayPrecisionConfig,
    ): Float {
        val metal = MetalType.fromRaw(metalType)
        val rect = RectF(MARGIN, startY, PAGE_WIDTH - MARGIN, startY + 46f)
        val bg = Paint().apply { color = COLOR_LAVENDER; style = Paint.Style.FILL }
        val stroke = Paint().apply { color = COLOR_BORDER; style = Paint.Style.STROKE; strokeWidth = 0.9f }
        canvas.drawRoundRect(rect, 6f, 6f, bg)
        canvas.drawRoundRect(rect, 6f, 6f, stroke)

        val titlePaint = textPaint(8.5f, COLOR_LAVENDER_INK, Typeface.DEFAULT_BOLD).apply { letterSpacing = 0.06f }
        val bodyPaint = textPaint(9.5f, COLOR_INK, Typeface.DEFAULT)
        val valuePaint = textPaint(10.5f, COLOR_GOLD, Typeface.DEFAULT_BOLD).apply { textAlign = Paint.Align.RIGHT }

        canvas.drawText("OLD ${metal.label.uppercase()} EXCHANGE RECEIVED", MARGIN + 12f, startY + 16f, titlePaint)
        val details = buildString {
            append(description.ifBlank { "Old ${metal.label} Ornament" })
            append(" · Wt: ${formatGrams(weightGrams.toSafeBigDecimal(), cfg)}")
            append(" · Touch: ${purityTouch}%")
            append(" @ ${formatInr(ratePerGram.toSafeBigDecimal(), cfg)}/g")
        }
        canvas.drawText(ellipsize(details, bodyPaint, CONTENT_WIDTH - 130f), MARGIN + 12f, startY + 34f, bodyPaint)
        canvas.drawText("Credit: ${formatInr(creditValue, cfg)}", PAGE_WIDTH - MARGIN - 12f, startY + 28f, valuePaint)
        return startY + 52f
    }

    // -------------------------------------------------------------------------
    // ANDROID SYSTEM PRINT & SHARE HELPERS
    // -------------------------------------------------------------------------
    fun printPdfDocument(context: Context, pdfFile: File, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?,
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(pdfFile.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback,
            ) {
                try {
                    FileInputStream(pdfFile).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.localizedMessage ?: "Unable to print PDF")
                }
            }
        }
        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
    }

    fun sharePdfDocument(context: Context, pdfFile: File, subject: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile,
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share $subject"))
    }

    // -------------------------------------------------------------------------
    // DRAWING PRIMITIVES (LIGHT LUXURY EDITORIAL PDF LAYOUT)
    // -------------------------------------------------------------------------
    private class PdfPageCursor(private val doc: PdfDocument) {
        private var pageNumber = 1
        var page: PdfDocument.Page = startNewPage()
            private set

        val canvas: Canvas
            get() = page.canvas

        private fun startNewPage(): PdfDocument.Page {
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            val p = doc.startPage(pageInfo)
            val bg = Paint().apply { color = COLOR_PAPER; style = Paint.Style.FILL }
            p.canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), bg)
            // Subtle outer luxury frame
            val border = Paint().apply {
                color = COLOR_BORDER
                style = Paint.Style.STROKE
                strokeWidth = 1f
            }
            p.canvas.drawRect(18f, 18f, PAGE_WIDTH - 18f, PAGE_HEIGHT - 18f, border)
            return p
        }

        fun nextPage(profile: ShopProfile, contTitle: String): Float {
            doc.finishPage(page)
            pageNumber++
            page = startNewPage()
            val titlePaint = textPaint(11f, COLOR_INK, Typeface.SERIF, bold = true)
            val subPaint = textPaint(9f, COLOR_SECONDARY, Typeface.DEFAULT)
            canvas.drawText(profile.shopName, MARGIN, MARGIN + 16f, titlePaint)
            subPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText("$contTitle · Page $pageNumber", PAGE_WIDTH - MARGIN, MARGIN + 16f, subPaint)
            val goldLine = Paint().apply { color = COLOR_GOLD; strokeWidth = 1.2f }
            canvas.drawLine(MARGIN, MARGIN + 26f, PAGE_WIDTH - MARGIN, MARGIN + 26f, goldLine)
            return MARGIN + 40f
        }

        fun finishAndSave(file: File) {
            doc.finishPage(page)
            FileOutputStream(file).use { fos ->
                doc.writeTo(fos)
            }
            doc.close()
        }
    }

    private data class TableCol(val title: String, val width: Float, val align: Paint.Align)

    private fun drawLuxuryHeader(
        canvas: Canvas,
        profile: ShopProfile,
        logo: Bitmap?,
        docTitle: String,
        docNumber: String,
        dateText: String,
    ): Float {
        var textStartX = MARGIN
        val topY = MARGIN + 8f

        // Uploaded Shop Logo (left)
        if (logo != null) {
            val logoBoxSize = 54f
            val logoRect = RectF(MARGIN, topY, MARGIN + logoBoxSize, topY + logoBoxSize)
            val frameBg = Paint().apply { color = COLOR_WHITE; style = Paint.Style.FILL }
            val frameStroke = Paint().apply { color = COLOR_GOLD; style = Paint.Style.STROKE; strokeWidth = 1f }
            canvas.drawRoundRect(logoRect, 8f, 8f, frameBg)
            canvas.drawRoundRect(logoRect, 8f, 8f, frameStroke)

            val pad = 4f
            val innerSize = logoBoxSize - 2 * pad
            val aspect = logo.width.toFloat() / logo.height.coerceAtLeast(1).toFloat()
            val drawW: Float
            val drawH: Float
            if (aspect >= 1f) {
                drawW = innerSize
                drawH = innerSize / aspect
            } else {
                drawH = innerSize
                drawW = innerSize * aspect
            }
            val left = logoRect.left + (logoBoxSize - drawW) / 2f
            val top = logoRect.top + (logoBoxSize - drawH) / 2f
            canvas.drawBitmap(
                logo,
                Rect(0, 0, logo.width, logo.height),
                RectF(left, top, left + drawW, top + drawH),
                Paint(Paint.FILTER_BITMAP_FLAG),
            )
            textStartX = MARGIN + logoBoxSize + 14f
        } else {
            // Refined monogram badge when no logo uploaded yet
            val badgeSize = 46f
            val badgeRect = RectF(MARGIN, topY + 2f, MARGIN + badgeSize, topY + 2f + badgeSize)
            val bg = Paint().apply { color = COLOR_LAVENDER; style = Paint.Style.FILL }
            val stroke = Paint().apply { color = COLOR_GOLD; style = Paint.Style.STROKE; strokeWidth = 1f }
            canvas.drawRoundRect(badgeRect, 8f, 8f, bg)
            canvas.drawRoundRect(badgeRect, 8f, 8f, stroke)
            val monoPaint = textPaint(18f, COLOR_LAVENDER_INK, Typeface.SERIF, bold = true).apply {
                textAlign = Paint.Align.CENTER
            }
            val initial = profile.shopName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "S"
            canvas.drawText(initial, badgeRect.centerX(), badgeRect.centerY() + 6f, monoPaint)
            textStartX = MARGIN + badgeSize + 14f
        }

        // Shop Title & Contact
        val shopNamePaint = textPaint(17f, COLOR_INK, Typeface.SERIF, bold = true)
        val subPaint = textPaint(9.5f, COLOR_SECONDARY, Typeface.DEFAULT)
        canvas.drawText(ellipsize(profile.shopName, shopNamePaint, 260f), textStartX, topY + 18f, shopNamePaint)
        var contactY = topY + 33f
        if (profile.phone.isNotBlank()) {
            canvas.drawText("Ph: ${profile.phone}", textStartX, contactY, subPaint)
            contactY += 13f
        }
        if (profile.address.isNotBlank()) {
            canvas.drawText(ellipsize(profile.address, subPaint, 260f), textStartX, contactY, subPaint)
        }

        // Right-aligned Document Type Badge
        val rightX = PAGE_WIDTH - MARGIN
        val docTitlePaint = textPaint(12f, COLOR_GOLD, Typeface.DEFAULT_BOLD).apply {
            textAlign = Paint.Align.RIGHT
            letterSpacing = 0.08f
        }
        val docNumPaint = textPaint(13f, COLOR_INK, Typeface.DEFAULT_BOLD).apply {
            textAlign = Paint.Align.RIGHT
        }
        val datePaint = textPaint(9.5f, COLOR_SECONDARY, Typeface.DEFAULT).apply {
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(docTitle, rightX, topY + 16f, docTitlePaint)
        canvas.drawText(docNumber, rightX, topY + 34f, docNumPaint)
        canvas.drawText("Date: $dateText", rightX, topY + 49f, datePaint)

        // Champagne Gold Rule
        val dividerY = topY + 68f
        val goldLine = Paint().apply { color = COLOR_GOLD; strokeWidth = 1.5f }
        canvas.drawLine(MARGIN, dividerY, PAGE_WIDTH - MARGIN, dividerY, goldLine)
        return dividerY + 14f
    }

    private fun drawInfoCardsRow(
        canvas: Canvas,
        startY: Float,
        leftTitle: String,
        leftLines: List<String>,
        rightTitle: String,
        rightLines: List<String>,
    ): Float {
        val gap = 12f
        val cardW = (CONTENT_WIDTH - gap) / 2f
        val maxLines = maxOf(leftLines.size, rightLines.size).coerceAtLeast(2)
        val cardH = 26f + maxLines * 14f + 10f

        val leftRect = RectF(MARGIN, startY, MARGIN + cardW, startY + cardH)
        val rightRect = RectF(MARGIN + cardW + gap, startY, PAGE_WIDTH - MARGIN, startY + cardH)

        val bgPaint = Paint().apply { color = COLOR_WHITE; style = Paint.Style.FILL }
        val borderPaint = Paint().apply { color = COLOR_BORDER; style = Paint.Style.STROKE; strokeWidth = 0.9f }
        canvas.drawRoundRect(leftRect, 6f, 6f, bgPaint)
        canvas.drawRoundRect(leftRect, 6f, 6f, borderPaint)
        canvas.drawRoundRect(rightRect, 6f, 6f, bgPaint)
        canvas.drawRoundRect(rightRect, 6f, 6f, borderPaint)

        val headerPaint = textPaint(8f, COLOR_GOLD, Typeface.DEFAULT_BOLD).apply { letterSpacing = 0.08f }
        val primaryPaint = textPaint(10.5f, COLOR_INK, Typeface.DEFAULT_BOLD)
        val bodyPaint = textPaint(9.5f, COLOR_SECONDARY, Typeface.DEFAULT)

        canvas.drawText(leftTitle, leftRect.left + 10f, leftRect.top + 16f, headerPaint)
        leftLines.forEachIndexed { idx, line ->
            val p = if (idx == 0) primaryPaint else bodyPaint
            canvas.drawText(ellipsize(line, p, cardW - 20f), leftRect.left + 10f, leftRect.top + 32f + idx * 14f, p)
        }

        canvas.drawText(rightTitle, rightRect.left + 10f, rightRect.top + 16f, headerPaint)
        rightLines.forEachIndexed { idx, line ->
            val p = if (idx == 0) primaryPaint else bodyPaint
            canvas.drawText(ellipsize(line, p, cardW - 20f), rightRect.left + 10f, rightRect.top + 32f + idx * 14f, p)
        }

        return startY + cardH + 14f
    }

    private fun drawTableHeader(canvas: Canvas, startY: Float, cols: List<TableCol>): Float {
        val headerH = 24f
        val rect = RectF(MARGIN, startY, PAGE_WIDTH - MARGIN, startY + headerH)
        val bg = Paint().apply { color = COLOR_LAVENDER; style = Paint.Style.FILL }
        val border = Paint().apply { color = COLOR_BORDER; style = Paint.Style.STROKE; strokeWidth = 0.8f }
        canvas.drawRoundRect(rect, 4f, 4f, bg)
        canvas.drawRoundRect(rect, 4f, 4f, border)

        var x = MARGIN
        cols.forEach { col ->
            val p = textPaint(8.2f, COLOR_LAVENDER_INK, Typeface.DEFAULT_BOLD).apply {
                textAlign = col.align
            }
            val textX = if (col.align == Paint.Align.RIGHT) x + col.width - 6f else x + 6f
            canvas.drawText(col.title, textX, startY + 15.5f, p)
            x += col.width
        }
        return startY + headerH
    }

    private fun drawTableRow(
        canvas: Canvas,
        y: Float,
        cols: List<TableCol>,
        values: List<String>,
        shaded: Boolean,
    ): Float {
        val rowH = 24f
        if (shaded) {
            val bg = Paint().apply { color = Color.parseColor("#F8F6FA"); style = Paint.Style.FILL }
            canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + rowH, bg)
        }
        val line = Paint().apply { color = COLOR_BORDER; strokeWidth = 0.6f }
        canvas.drawLine(MARGIN, y + rowH, PAGE_WIDTH - MARGIN, y + rowH, line)

        var x = MARGIN
        cols.forEachIndexed { idx, col ->
            val value = values.getOrElse(idx) { "" }
            val p = textPaint(9.2f, COLOR_INK, Typeface.DEFAULT).apply { textAlign = col.align }
            val textX = if (col.align == Paint.Align.RIGHT) x + col.width - 6f else x + 6f
            canvas.drawText(ellipsize(value, p, col.width - 10f), textX, y + 15.5f, p)
            x += col.width
        }
        return y + rowH
    }

    private fun drawEmptyRow(canvas: Canvas, y: Float, message: String): Float {
        val rowH = 34f
        val p = textPaint(9.5f, COLOR_SECONDARY, Typeface.DEFAULT).apply { textAlign = Paint.Align.CENTER }
        canvas.drawText(message, PAGE_WIDTH / 2f, y + 21f, p)
        val line = Paint().apply { color = COLOR_BORDER; strokeWidth = 0.7f }
        canvas.drawLine(MARGIN, y + rowH, PAGE_WIDTH - MARGIN, y + rowH, line)
        return y + rowH
    }

    private fun drawTotalsBox(
        canvas: Canvas,
        startY: Float,
        rows: List<Triple<String, String, Boolean>>,
        notes: String,
    ): Float {
        val boxW = 246f
        val boxLeft = PAGE_WIDTH - MARGIN - boxW
        val boxH = 16f + rows.size * 22f

        // Optional notes on the left side
        if (notes.isNotBlank()) {
            val noteTitle = textPaint(8.5f, COLOR_GOLD, Typeface.DEFAULT_BOLD)
            val noteBody = textPaint(9f, COLOR_SECONDARY, Typeface.DEFAULT)
            canvas.drawText("NOTES", MARGIN, startY + 12f, noteTitle)
            val maxW = boxLeft - MARGIN - 16f
            canvas.drawText(ellipsize(notes, noteBody, maxW), MARGIN, startY + 28f, noteBody)
        }

        val rect = RectF(boxLeft, startY, PAGE_WIDTH - MARGIN, startY + boxH)
        val bg = Paint().apply { color = COLOR_GOLD_LIGHT; style = Paint.Style.FILL }
        val stroke = Paint().apply { color = COLOR_GOLD; style = Paint.Style.STROKE; strokeWidth = 1f }
        canvas.drawRoundRect(rect, 6f, 6f, bg)
        canvas.drawRoundRect(rect, 6f, 6f, stroke)

        var rowY = startY + 21f
        rows.forEach { (label, amount, highlight) ->
            val lPaint = textPaint(
                size = if (highlight) 10.5f else 9.5f,
                color = if (highlight) COLOR_INK else COLOR_SECONDARY,
                tf = if (highlight) Typeface.DEFAULT_BOLD else Typeface.DEFAULT,
            )
            val vPaint = textPaint(
                size = if (highlight) 11f else 9.8f,
                color = if (highlight) COLOR_INK else COLOR_INK,
                tf = if (highlight) Typeface.DEFAULT_BOLD else Typeface.DEFAULT,
            ).apply { textAlign = Paint.Align.RIGHT }

            canvas.drawText(label, boxLeft + 12f, rowY, lPaint)
            canvas.drawText(amount, PAGE_WIDTH - MARGIN - 12f, rowY, vPaint)
            rowY += 22f
        }

        return startY + boxH + 18f
    }

    private fun drawSignaturesAndFooter(
        canvas: Canvas,
        shopName: String,
        leftSig: String,
        rightSig: String,
    ) {
        val sigY = PAGE_HEIGHT - 84f
        val linePaint = Paint().apply { color = COLOR_BORDER; strokeWidth = 1f }
        val sigPaint = textPaint(9f, COLOR_SECONDARY, Typeface.DEFAULT)

        canvas.drawLine(MARGIN, sigY, MARGIN + 150f, sigY, linePaint)
        canvas.drawText(leftSig, MARGIN, sigY + 14f, sigPaint)

        val rightStart = PAGE_WIDTH - MARGIN - 150f
        canvas.drawLine(rightStart, sigY, PAGE_WIDTH - MARGIN, sigY, linePaint)
        sigPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("$rightSig · $shopName", PAGE_WIDTH - MARGIN, sigY + 14f, sigPaint)

        val footerPaint = textPaint(8f, COLOR_SECONDARY, Typeface.DEFAULT).apply {
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "Generated with $shopName · Thank you for your patronage",
            PAGE_WIDTH / 2f,
            PAGE_HEIGHT - 30f,
            footerPaint,
        )
    }

    private fun textPaint(
        size: Float,
        color: Int,
        tf: Typeface,
        bold: Boolean = false,
    ): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size
        this.color = color
        typeface = if (bold) Typeface.create(tf, Typeface.BOLD) else tf
    }

    private fun ellipsize(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
            end--
        }
        return text.substring(0, end) + "…"
    }
}
