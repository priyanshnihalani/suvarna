package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class MetalType(
    val label: String,
    val fineLabel: String,
    val defaultTouch: String,
) {
    GOLD("Gold", "Fine Gold", "91.60"),
    SILVER("Silver", "Fine Silver", "92.50");

    companion object {
        fun fromRaw(raw: String?): MetalType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: GOLD
    }
}

enum class PricingMode(val label: String, val shortLabel: String) {
    TOUCH_PLUS_MAKING_AMOUNT("Carat + Touch + Making (₹)", "Touch + ₹"),
    CARAT_PLUS_MAKING_PERCENT("Carat + Making (% or ₹)", "Carat + %/₹");

    companion object {
        fun fromRaw(raw: String?): PricingMode =
            entries.firstOrNull { it.name == raw } ?: TOUCH_PLUS_MAKING_AMOUNT
    }
}

enum class MakingChargeType(val label: String) {
    AMOUNT("Fixed ₹"),
    PERCENT("Percentage %");

    companion object {
        fun fromRaw(raw: String?): MakingChargeType =
            entries.firstOrNull { it.name == raw } ?: AMOUNT
    }
}

enum class OrderStatus(
    val label: String,
    val shortLabel: String,
    val nextActionLabel: String?,
) {
    BOOKED("Order Booked", "Booked", "Start Making"),
    IN_MAKING("In Making", "In Making", "Mark Ready"),
    READY_FOR_DELIVERY("Ready for Delivery", "Ready", "Mark Delivered"),
    DELIVERED("Delivered", "Delivered", null),
    CANCELLED("Cancelled", "Cancelled", null);

    fun nextStatus(): OrderStatus? = when (this) {
        BOOKED -> IN_MAKING
        IN_MAKING -> READY_FOR_DELIVERY
        READY_FOR_DELIVERY -> DELIVERED
        DELIVERED, CANCELLED -> null
    }

    val isActive: Boolean
        get() = this != DELIVERED && this != CANCELLED

    companion object {
        fun fromRaw(raw: String?): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: BOOKED
    }
}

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

enum class RepairStatus(
    val label: String,
    val shortLabel: String,
    val nextActionLabel: String?,
) {
    RECEIVED_FROM_CUSTOMER(
        label = "Received from Customer",
        shortLabel = "From Customer",
        nextActionLabel = "Give to Maker",
    ),
    GIVEN_TO_MAKER(
        label = "Given to Maker",
        shortLabel = "With Maker",
        nextActionLabel = "Take from Maker",
    ),
    RECEIVED_FROM_MAKER(
        label = "Received from Maker",
        shortLabel = "From Maker",
        nextActionLabel = "Return to Customer",
    ),
    RETURNED_TO_CUSTOMER(
        label = "Returned to Customer",
        shortLabel = "Returned",
        nextActionLabel = null,
    ),
    CANCELLED_RETURNED(
        label = "Returned Unrepaired",
        shortLabel = "Unrepaired",
        nextActionLabel = null,
    );

    fun nextStatus(): RepairStatus? = when (this) {
        RECEIVED_FROM_CUSTOMER -> GIVEN_TO_MAKER
        GIVEN_TO_MAKER -> RECEIVED_FROM_MAKER
        RECEIVED_FROM_MAKER -> RETURNED_TO_CUSTOMER
        RETURNED_TO_CUSTOMER, CANCELLED_RETURNED -> null
    }

    val isActive: Boolean
        get() = this != RETURNED_TO_CUSTOMER && this != CANCELLED_RETURNED

    companion object {
        fun fromRaw(raw: String?): RepairStatus =
            entries.firstOrNull { it.name == raw } ?: RECEIVED_FROM_CUSTOMER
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
    "Mangalsutra", "Bracelet", "Pendant", "Payal / Anklet",
    "Toe Ring / Bichhiya", "Silver Utensil", "Idol / Murti",
    "Coin / Bar", "Old Gold / Silver", "Other"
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

val SILVER_PURITY_PRESETS = listOf(
    "999 Fine (99.9%)" to "99.90",
    "925 Sterling (92.5%)" to "92.50",
    "800 Silver (80.0%)" to "80.00",
    "700 Silver (70.0%)" to "70.00",
)

fun purityPresetsFor(metal: MetalType): List<Pair<String, String>> =
    if (metal == MetalType.SILVER) SILVER_PURITY_PRESETS else PURITY_PRESETS

@Keep
@IgnoreExtraProperties
data class ShopProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val shopName: String = "Suvarna Jewellers",
    val ownerName: String = "Shop Owner",
    val phone: String = "",
    val address: String = "",
    val logoUri: String = "",
    val defaultGoldRate: String = "7650.00",
    val defaultSilverRate: String = "96.00",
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
    val metalType: String = MetalType.GOLD.name,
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
data class RepairItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val repairCode: String = "",
    val itemName: String = "",
    val category: String = "Chain",
    val customerId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val makerId: String = "",
    val makerName: String = "",
    val receivedWeightGrams: String = "0",
    val returnedWeightGrams: String = "0",
    val purityTouch: String = "91.60",
    val customerChargeInr: String = "0",
    val customerPaidInr: String = "0",
    val makerChargeInr: String = "0",
    val makerPaidInr: String = "0",
    val status: String = RepairStatus.RECEIVED_FROM_CUSTOMER.name,
    val issueDescription: String = "",
    val notes: String = "",
    val imageUri: String = "",
    val receivedDateMillis: Long = 0L,
    val givenToMakerMillis: Long = 0L,
    val receivedFromMakerMillis: Long = 0L,
    val returnedToCustomerMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SaleLineItem(
    val inventoryItemId: String = "",
    val metalType: String = MetalType.GOLD.name,
    val itemName: String = "",
    val category: String = "",
    val grossWeightGrams: String = "0",
    val netWeightGrams: String = "0",
    val caratLabel: String = "",
    val purityTouch: String = "91.60",
    val goldRatePerGram: String = "0",
    val pricingMode: String = PricingMode.TOUCH_PLUS_MAKING_AMOUNT.name,
    val makingChargeType: String = MakingChargeType.AMOUNT.name,
    val makingPercent: String = "0",
    val makingChargesInr: String = "0",
    val stoneChargesInr: String = "0",
    val finalPriceInr: String = "0",
) {
    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "inventoryItemId" to inventoryItemId,
        "metalType" to metalType,
        "itemName" to itemName,
        "category" to category,
        "grossWeightGrams" to grossWeightGrams,
        "netWeightGrams" to netWeightGrams,
        "caratLabel" to caratLabel,
        "purityTouch" to purityTouch,
        "goldRatePerGram" to goldRatePerGram,
        "pricingMode" to pricingMode,
        "makingChargeType" to makingChargeType,
        "makingPercent" to makingPercent,
        "makingChargesInr" to makingChargesInr,
        "stoneChargesInr" to stoneChargesInr,
        "finalPriceInr" to finalPriceInr,
    )
}

@Keep
@IgnoreExtraProperties
data class ExchangeOrnamentItem(
    val metalType: String = MetalType.GOLD.name,
    val ornamentName: String = "",
    val category: String = "Bangles",
    val weightGrams: String = "0",
    val purityTouch: String = "90.00",
    val fineWeightGrams: String = "0",
    val ratePerGram: String = "0",
    val exchangeValueInr: String = "0",
) {
    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "metalType" to metalType,
        "ornamentName" to ornamentName,
        "category" to category,
        "weightGrams" to weightGrams,
        "purityTouch" to purityTouch,
        "fineWeightGrams" to fineWeightGrams,
        "ratePerGram" to ratePerGram,
        "exchangeValueInr" to exchangeValueInr,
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
    val silverRatePerGram: String = "0",
    val items: List<SaleLineItem> = emptyList(),
    val subtotalInr: String = "0",
    val exchangeMetalType: String = "",
    val exchangeDescription: String = "",
    val exchangeWeightGrams: String = "0",
    val exchangePurityTouch: String = "0",
    val exchangeRatePerGram: String = "0",
    val exchangeValueInr: String = "0",
    val exchangeItems: List<ExchangeOrnamentItem> = emptyList(),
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
data class OrderLineItem(
    val metalType: String = MetalType.GOLD.name,
    val itemName: String = "",
    val category: String = "Necklace",
    val estimatedWeightGrams: String = "0",
    val caratLabel: String = "22K (91.6%)",
    val purityTouch: String = "91.60",
    val ratePerGram: String = "0",
    val pricingMode: String = PricingMode.TOUCH_PLUS_MAKING_AMOUNT.name,
    val makingChargeType: String = MakingChargeType.AMOUNT.name,
    val makingPercent: String = "0",
    val makingChargesInr: String = "0",
    val stoneChargesInr: String = "0",
    val estimatedTotalInr: String = "0",
) {
    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "metalType" to metalType,
        "itemName" to itemName,
        "category" to category,
        "estimatedWeightGrams" to estimatedWeightGrams,
        "caratLabel" to caratLabel,
        "purityTouch" to purityTouch,
        "ratePerGram" to ratePerGram,
        "pricingMode" to pricingMode,
        "makingChargeType" to makingChargeType,
        "makingPercent" to makingPercent,
        "makingChargesInr" to makingChargesInr,
        "stoneChargesInr" to stoneChargesInr,
        "estimatedTotalInr" to estimatedTotalInr,
    )
}

@Keep
@IgnoreExtraProperties
data class CustomerOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val orderNumber: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val orderDateMillis: Long = 0L,
    val expectedDeliveryMillis: Long = 0L,
    val goldRatePerGram: String = "0",
    val silverRatePerGram: String = "0",
    val items: List<OrderLineItem> = emptyList(),
    val estimatedSubtotalInr: String = "0",
    val advancePaidInr: String = "0",
    val advancePaymentMethod: String = PaymentMethod.CASH.name,
    val exchangeMetalType: String = "",
    val exchangeDescription: String = "",
    val exchangeWeightGrams: String = "0",
    val exchangePurityTouch: String = "0",
    val exchangeRatePerGram: String = "0",
    val exchangeValueInr: String = "0",
    val exchangeItems: List<ExchangeOrnamentItem> = emptyList(),
    val balancePayableInr: String = "0",
    val status: String = OrderStatus.BOOKED.name,
    val assignedMakerName: String = "",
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
