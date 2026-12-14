package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class InventoryStatus(val label: String) {
    AVAILABLE("Available"),
    FROM_MAKER("From Maker"),
    PURCHASED("Purchased"),
    SOLD("Sold"),
    RESERVED("Reserved"),
    RETURNED("Returned"),
    OLD_GOLD("Old Gold"),
    REPAIR("Repair"),
    MELTED("Melted"),
    PENDING_INSPECTION("Pending Inspection");

    companion object {
        fun fromRaw(raw: String?): InventoryStatus =
            entries.firstOrNull { it.name == raw } ?: AVAILABLE
    }
}

enum class PaymentMethod(val label: String) {
    CASH("Cash"),
    UPI("UPI"),
    BANK_TRANSFER("Bank Transfer"),
    OTHER("Other");

    companion object {
        fun fromRaw(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: CASH
    }
}

enum class ReturnDisposition(val label: String, val mappedInventoryStatus: InventoryStatus) {
    RETURNED_TO_INVENTORY("Returned to Inventory", InventoryStatus.RETURNED),
    SENT_FOR_REPAIR("Sent for Repair", InventoryStatus.REPAIR),
    SENT_FOR_MELTING("Sent for Melting", InventoryStatus.MELTED),
    PENDING_INSPECTION("Pending Inspection", InventoryStatus.PENDING_INSPECTION);

    companion object {
        fun fromRaw(raw: String?): ReturnDisposition =
            entries.firstOrNull { it.name == raw } ?: PENDING_INSPECTION
    }
}

enum class LedgerEntryType(val label: String, val defaultCategory: String) {
    GOLD_ISSUED_TO_MAKER("Gold Issued to Maker", "MAKER"),
    FINISHED_JEWELLERY_RECEIVED("Finished Jewellery Received", "MAKER"),
    UNUSED_GOLD_RECEIVED("Unused Gold Received", "MAKER"),
    MAKER_CASH_PAID("Cash Paid to Maker", "MAKER"),
    MAKER_CASH_RECEIVED("Cash Received from Maker", "MAKER"),
    MAKER_MAKING_CHARGES("Making Charges Recorded", "MAKER"),
    MAKER_ADJUSTMENT("Maker Adjustment", "MAKER"),
    CUSTOMER_SALE("Jewellery Sale", "SALE"),
    CUSTOMER_PAYMENT("Customer Payment", "CUSTOMER"),
    CUSTOMER_ADVANCE("Customer Advance", "CUSTOMER"),
    CUSTOMER_RETURN("Return / Exchange", "RETURN"),
    EXPENSE("Shop Expense", "EXPENSE"),
    OTHER_INCOME("Other Income", "INCOME"),
    REVERSAL("Reversal Entry", "MONEY");

    companion object {
        fun fromRaw(raw: String?): LedgerEntryType =
            entries.firstOrNull { it.name == raw } ?: EXPENSE
    }
}

enum class LedgerStatus {
    POSTED,
    REVERSED;

    companion object {
        fun fromRaw(raw: String?): LedgerStatus =
            entries.firstOrNull { it.name == raw } ?: POSTED
    }
}

val JEWELLERY_CATEGORIES = listOf(
    "Necklace", "Bangles", "Ring", "Earrings", "Chain",
    "Mangalsutra", "Bracelet", "Pendant", "Anklet", "Coin / Bar", "Old Gold", "Other"
)

val EXPENSE_CATEGORIES = listOf(
    "Shop Rent", "Electricity", "Salaries", "Transport", "Repairs", "Other"
)

val PURITY_PRESETS = listOf(
    "24K (99.9%)" to "99.90",
    "22K (91.6%)" to "91.60",
    "20K (83.3%)" to "83.30",
    "18K (75.0%)" to "75.00",
    "14K (58.5%)" to "58.50",
)

@Keep
@IgnoreExtraProperties
data class ShopProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val shopName: String = "Suvarna Jewellers",
    val ownerName: String = "Shop Owner",
    val phone: String = "",
    val address: String = "",
    val defaultGoldRate: String = "7650.00",
    val weightPrecision: Long = 3L,
    val currencyPrecision: Long = 2L,
    val roundingMode: String = "HALF_UP",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Maker(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val phone: String = "",
    val address: String = "",
    val startingGoldGrams: String = "0",
    val startingCashInr: String = "0",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Customer(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerCode: String = "",
    val fullName: String = "",
    val phone: String = "",
    val address: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class InventoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val itemCode: String = "",
    val name: String = "",
    val category: String = "Necklace",
    val imageUri: String = "",
    val grossWeightGrams: String = "0",
    val netWeightGrams: String = "0",
    val purityTouch: String = "91.60",
    val fineGoldGrams: String = "0",
    val makingChargesInr: String = "0",
    val purchaseCostInr: String = "0",
    val status: String = InventoryStatus.AVAILABLE.name,
    val makerOrSupplierRef: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SaleLineItem(
    val inventoryItemId: String = "",
    val itemName: String = "",
    val category: String = "",
    val grossWeightGrams: String = "0",
    val netWeightGrams: String = "0",
    val purityTouch: String = "91.60",
    val goldRatePerGram: String = "0",
    val makingChargesInr: String = "0",
    val stoneChargesInr: String = "0",
    val finalPriceInr: String = "0",
) {
    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "inventoryItemId" to inventoryItemId,
        "itemName" to itemName,
        "category" to category,
        "grossWeightGrams" to grossWeightGrams,
        "netWeightGrams" to netWeightGrams,
        "purityTouch" to purityTouch,
        "goldRatePerGram" to goldRatePerGram,
        "makingChargesInr" to makingChargesInr,
        "stoneChargesInr" to stoneChargesInr,
        "finalPriceInr" to finalPriceInr,
    )
}

@Keep
@IgnoreExtraProperties
data class SaleInvoice(
    @DocumentId val id: String = "",
    val userId: String = "",
    val invoiceNumber: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val saleDateMillis: Long = 0L,
    val goldRatePerGram: String = "0",
    val items: List<SaleLineItem> = emptyList(),
    val subtotalInr: String = "0",
    val amountPaidInr: String = "0",
    val pendingAmountInr: String = "0",
    val paymentMethod: String = PaymentMethod.CASH.name,
    val status: String = "PAID",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ReturnRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val returnCode: String = "",
    val originalSaleId: String = "",
    val originalInvoiceNumber: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val itemName: String = "",
    val inventoryItemId: String = "",
    val originalWeightGrams: String = "0",
    val originalPurityTouch: String = "91.60",
    val returnDateMillis: Long = 0L,
    val reason: String = "",
    val refundAmountInr: String = "0",
    val exchangeValueInr: String = "0",
    val finalSettlementInr: String = "0",
    val itemDisposition: String = ReturnDisposition.RETURNED_TO_INVENTORY.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LedgerEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val referenceCode: String = "",
    val category: String = "MONEY",
    val entryType: String = LedgerEntryType.EXPENSE.name,
    val personId: String = "",
    val personName: String = "",
    val personRole: String = "SHOP",
    val jobReference: String = "",
    val goldWeightGrams: String = "0",
    val purityTouch: String = "0",
    val fineGoldGrams: String = "0",
    val cashAmountInr: String = "0",
    val paymentMethod: String = "CASH",
    val expenseCategory: String = "",
    val status: String = LedgerStatus.POSTED.name,
    val notes: String = "",
    val linkedRecordId: String = "",
    val reversedEntryId: String = "",
    val entryDateMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)
