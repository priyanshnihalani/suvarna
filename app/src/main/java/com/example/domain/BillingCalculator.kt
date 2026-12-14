package com.example.domain

import com.example.data.Customer
import com.example.data.ExchangeOrnamentItem
import com.example.data.InventoryItem
import com.example.data.InventoryStatus
import com.example.data.LedgerEntry
import com.example.data.LedgerEntryType
import com.example.data.LedgerStatus
import com.example.data.Maker
import com.example.data.MakingChargeType
import com.example.data.MetalType
import com.example.data.PricingMode
import com.example.data.ReturnRecord
import com.example.data.SaleInvoice
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.util.Calendar

/**
 * Pure exact-decimal billing, maker ledger, customer ledger, and financial summary engine.
 * Completely independent of UI and Firestore for 100% deterministic unit testing.
 */
object BillingCalculator {

    private val INTERNAL_MC = MathContext(16, RoundingMode.HALF_EVEN)
    private val HUNDRED = BigDecimal("100")

    data class LineItemCalculation(
        val fineWeightGrams: BigDecimal,
        val goldValueInr: BigDecimal,
        val resolvedMakingChargesInr: BigDecimal = BigDecimal.ZERO,
        val finalPriceInr: BigDecimal,
    )

    fun calculateLineItem(
        netWeightGrams: BigDecimal,
        purityTouchPercent: BigDecimal,
        goldRatePerGramInr: BigDecimal,
        makingChargesInr: BigDecimal,
        stoneChargesInr: BigDecimal,
    ): LineItemCalculation {
        val fineWeight = netWeightGrams
            .multiply(purityTouchPercent, INTERNAL_MC)
            .divide(HUNDRED, INTERNAL_MC)
        val goldValue = fineWeight.multiply(goldRatePerGramInr, INTERNAL_MC)
        val finalPrice = goldValue.add(makingChargesInr).add(stoneChargesInr)
        return LineItemCalculation(
            fineWeightGrams = fineWeight,
            goldValueInr = goldValue,
            resolvedMakingChargesInr = makingChargesInr,
            finalPriceInr = finalPrice,
        )
    }

    /**
     * Exact pricing engine for Gold & Silver ornaments supporting both charging modes:
     * 1) TOUCH_PLUS_MAKING_AMOUNT: Net Wt * (Touch% / 100) * Metal Rate + Making Amount (₹) + Stone (₹)
     * 2) CARAT_PLUS_MAKING_PERCENT: Net Wt * (Carat Purity% / 100) * Metal Rate + Making (% of metal value OR fixed ₹) + Stone (₹)
     */
    fun calculateOrnamentPrice(
        netWeightGrams: BigDecimal,
        purityTouchPercent: BigDecimal,
        metalRatePerGramInr: BigDecimal,
        pricingMode: PricingMode,
        makingChargeType: MakingChargeType,
        makingInputValue: BigDecimal,
        stoneChargesInr: BigDecimal = BigDecimal.ZERO,
    ): LineItemCalculation {
        val fineWeight = netWeightGrams
            .multiply(purityTouchPercent, INTERNAL_MC)
            .divide(HUNDRED, INTERNAL_MC)
        val metalValue = fineWeight.multiply(metalRatePerGramInr, INTERNAL_MC)
        val makingInr = if (pricingMode == PricingMode.CARAT_PLUS_MAKING_PERCENT &&
            makingChargeType == MakingChargeType.PERCENT
        ) {
            metalValue.multiply(makingInputValue, INTERNAL_MC).divide(HUNDRED, INTERNAL_MC)
        } else {
            makingInputValue
        }
        val finalPrice = metalValue.add(makingInr).add(stoneChargesInr)
        return LineItemCalculation(
            fineWeightGrams = fineWeight,
            goldValueInr = metalValue,
            resolvedMakingChargesInr = makingInr,
            finalPriceInr = finalPrice,
        )
    }

    fun calculateExchangeValue(
        weightGrams: BigDecimal,
        purityTouchPercent: BigDecimal,
        ratePerGramInr: BigDecimal,
    ): BigDecimal {
        if (weightGrams <= BigDecimal.ZERO || purityTouchPercent <= BigDecimal.ZERO || ratePerGramInr <= BigDecimal.ZERO) {
            return BigDecimal.ZERO
        }
        return weightGrams
            .multiply(purityTouchPercent, INTERNAL_MC)
            .divide(HUNDRED, INTERNAL_MC)
            .multiply(ratePerGramInr, INTERNAL_MC)
    }

    data class ExchangeOrnamentCalc(
        val fineWeightGrams: BigDecimal,
        val exchangeValueInr: BigDecimal,
    )

    data class ExchangeSummary(
        val itemCount: Int,
        val goldItemCount: Int,
        val silverItemCount: Int,
        val totalOldGoldWeightGrams: BigDecimal,
        val totalOldFineGoldGrams: BigDecimal,
        val totalOldGoldValueInr: BigDecimal,
        val totalOldSilverWeightGrams: BigDecimal,
        val totalOldFineSilverGrams: BigDecimal,
        val totalOldSilverValueInr: BigDecimal,
        val totalWeightGrams: BigDecimal,
        val totalFineWeightGrams: BigDecimal,
        val totalExchangeValueInr: BigDecimal,
    ) {
        val dominantMetalType: String
            get() = when {
                goldItemCount > 0 && silverItemCount == 0 -> MetalType.GOLD.name
                silverItemCount > 0 && goldItemCount == 0 -> MetalType.SILVER.name
                totalOldGoldValueInr >= totalOldSilverValueInr && goldItemCount > 0 -> MetalType.GOLD.name
                silverItemCount > 0 -> MetalType.SILVER.name
                else -> ""
            }
    }

    fun calculateExchangeOrnament(
        weightGrams: BigDecimal,
        purityTouchPercent: BigDecimal,
        ratePerGramInr: BigDecimal,
    ): ExchangeOrnamentCalc {
        if (weightGrams <= BigDecimal.ZERO || purityTouchPercent <= BigDecimal.ZERO) {
            return ExchangeOrnamentCalc(BigDecimal.ZERO, BigDecimal.ZERO)
        }
        val fineWt = weightGrams
            .multiply(purityTouchPercent, INTERNAL_MC)
            .divide(HUNDRED, INTERNAL_MC)
        val valueInr = if (ratePerGramInr > BigDecimal.ZERO) {
            fineWt.multiply(ratePerGramInr, INTERNAL_MC)
        } else {
            BigDecimal.ZERO
        }
        return ExchangeOrnamentCalc(
            fineWeightGrams = fineWt,
            exchangeValueInr = valueInr,
        )
    }

    fun summarizeExchangeOrnaments(items: List<ExchangeOrnamentItem>): ExchangeSummary {
        var goldCount = 0
        var silverCount = 0
        var goldWt = BigDecimal.ZERO
        var goldFine = BigDecimal.ZERO
        var goldVal = BigDecimal.ZERO
        var silverWt = BigDecimal.ZERO
        var silverFine = BigDecimal.ZERO
        var silverVal = BigDecimal.ZERO

        for (item in items) {
            val wt = item.weightGrams.toSafeBigDecimal()
            val touch = item.purityTouch.toSafeBigDecimal()
            val rate = item.ratePerGram.toSafeBigDecimal()
            val storedFine = item.fineWeightGrams.toSafeBigDecimal()
            val fine = if (storedFine > BigDecimal.ZERO) {
                storedFine
            } else {
                calculateExchangeOrnament(wt, touch, rate).fineWeightGrams
            }
            val storedVal = item.exchangeValueInr.toSafeBigDecimal()
            val value = if (storedVal > BigDecimal.ZERO) {
                storedVal
            } else {
                calculateExchangeOrnament(wt, touch, rate).exchangeValueInr
            }

            if (MetalType.fromRaw(item.metalType) == MetalType.SILVER) {
                silverCount++
                silverWt = silverWt.add(wt)
                silverFine = silverFine.add(fine)
                silverVal = silverVal.add(value)
            } else {
                goldCount++
                goldWt = goldWt.add(wt)
                goldFine = goldFine.add(fine)
                goldVal = goldVal.add(value)
            }
        }

        return ExchangeSummary(
            itemCount = items.size,
            goldItemCount = goldCount,
            silverItemCount = silverCount,
            totalOldGoldWeightGrams = goldWt,
            totalOldFineGoldGrams = goldFine,
            totalOldGoldValueInr = goldVal,
            totalOldSilverWeightGrams = silverWt,
            totalOldFineSilverGrams = silverFine,
            totalOldSilverValueInr = silverVal,
            totalWeightGrams = goldWt.add(silverWt),
            totalFineWeightGrams = goldFine.add(silverFine),
            totalExchangeValueInr = goldVal.add(silverVal),
        )
    }

    /**
     * Converts pure/fine metal weight (from one or multiple old ornaments at varying touches)
     * into the equivalent weight of a new ornament at a chosen target purity/touch %.
     * E.g., 12.750g Fine Gold at 91.6% (22K) => 13.9192g of new 22K ornament weight.
     */
    fun equivalentNewMetalWeight(
        fineMetalGrams: BigDecimal,
        targetTouchPercent: BigDecimal,
    ): BigDecimal {
        if (fineMetalGrams <= BigDecimal.ZERO || targetTouchPercent <= BigDecimal.ZERO) {
            return BigDecimal.ZERO
        }
        return fineMetalGrams
            .multiply(HUNDRED, INTERNAL_MC)
            .divide(targetTouchPercent, INTERNAL_MC)
    }

    fun effectiveAverageTouch(
        totalFineGrams: BigDecimal,
        totalWeightGrams: BigDecimal,
    ): BigDecimal {
        if (totalFineGrams <= BigDecimal.ZERO || totalWeightGrams <= BigDecimal.ZERO) {
            return BigDecimal.ZERO
        }
        return totalFineGrams
            .multiply(HUNDRED, INTERNAL_MC)
            .divide(totalWeightGrams, INTERNAL_MC)
    }

    fun calculateReturnSettlement(
        refundAmountInr: BigDecimal,
        exchangeValueInr: BigDecimal,
    ): BigDecimal = exchangeValueInr.subtract(refundAmountInr)

    data class MakerAccountSummary(
        val maker: Maker,
        val goldIssuedGrams: BigDecimal,
        val goldReceivedGrams: BigDecimal,
        val pendingGoldGrams: BigDecimal,
        val cashPaidInr: BigDecimal,
        val cashReceivedInr: BigDecimal,
        val makingChargesInr: BigDecimal,
        val pendingMoneyInr: BigDecimal, // positive => shop owes maker; negative => maker owes shop
        val transactionCount: Int,
    )

    fun summarizeMaker(maker: Maker, allLedger: List<LedgerEntry>): MakerAccountSummary {
        val entries = allLedger.filter {
            it.personId == maker.id &&
                it.personRole == "MAKER" &&
                it.status != LedgerStatus.REVERSED.name &&
                it.entryType != LedgerEntryType.REVERSAL.name
        }

        var goldIssued = BigDecimal.ZERO
        var goldReceived = BigDecimal.ZERO
        var cashPaid = BigDecimal.ZERO
        var cashReceived = BigDecimal.ZERO
        var makingCharges = BigDecimal.ZERO
        var goldAdjustment = BigDecimal.ZERO
        var cashAdjustment = BigDecimal.ZERO

        for (e in entries) {
            val fine = e.fineGoldGrams.toSafeBigDecimal()
            val cash = e.cashAmountInr.toSafeBigDecimal()
            when (LedgerEntryType.fromRaw(e.entryType)) {
                LedgerEntryType.GOLD_ISSUED_TO_MAKER -> goldIssued = goldIssued.add(fine)
                LedgerEntryType.FINISHED_JEWELLERY_RECEIVED,
                LedgerEntryType.UNUSED_GOLD_RECEIVED -> goldReceived = goldReceived.add(fine)
                LedgerEntryType.MAKER_CASH_PAID -> cashPaid = cashPaid.add(cash)
                LedgerEntryType.MAKER_CASH_RECEIVED -> cashReceived = cashReceived.add(cash)
                LedgerEntryType.MAKER_MAKING_CHARGES -> makingCharges = makingCharges.add(cash)
                LedgerEntryType.MAKER_ADJUSTMENT -> {
                    goldAdjustment = goldAdjustment.add(fine)
                    cashAdjustment = cashAdjustment.add(cash)
                }
                else -> Unit
            }
        }

        val startGold = maker.startingGoldGrams.toSafeBigDecimal()
        val startCash = maker.startingCashInr.toSafeBigDecimal()
        // Pending gold held by maker = startingGold + goldIssued - goldReceived + goldAdjustment
        val pendingGold = startGold.add(goldIssued).subtract(goldReceived).add(goldAdjustment)
        // Pending money payable TO maker = startingCash + makingCharges + cashReceived - cashPaid + cashAdjustment
        val pendingMoney = startCash.add(makingCharges).add(cashReceived).subtract(cashPaid).add(cashAdjustment)

        return MakerAccountSummary(
            maker = maker,
            goldIssuedGrams = goldIssued,
            goldReceivedGrams = goldReceived,
            pendingGoldGrams = pendingGold,
            cashPaidInr = cashPaid,
            cashReceivedInr = cashReceived,
            makingChargesInr = makingCharges,
            pendingMoneyInr = pendingMoney,
            transactionCount = entries.size,
        )
    }

    data class CustomerAccountSummary(
        val customer: Customer,
        val totalPurchasesInr: BigDecimal,
        val totalPaymentsInr: BigDecimal,
        val totalReturnsCreditInr: BigDecimal,
        val outstandingInr: BigDecimal,
        val advanceInr: BigDecimal,
        val invoiceCount: Int,
    )

    fun summarizeCustomer(
        customer: Customer,
        allSales: List<SaleInvoice>,
        allReturns: List<ReturnRecord>,
        allLedger: List<LedgerEntry>,
    ): CustomerAccountSummary {
        val custSales = allSales.filter { it.customerId == customer.id }
        val custReturns = allReturns.filter { it.customerId == customer.id }
        val custPayments = allLedger.filter {
            it.personId == customer.id &&
                it.personRole == "CUSTOMER" &&
                it.status != LedgerStatus.REVERSED.name &&
                (it.entryType == LedgerEntryType.CUSTOMER_PAYMENT.name ||
                    it.entryType == LedgerEntryType.CUSTOMER_ADVANCE.name)
        }

        var totalPurchases = BigDecimal.ZERO
        var paidOnInvoices = BigDecimal.ZERO
        var saleExchangeCredits = BigDecimal.ZERO
        for (sale in custSales) {
            totalPurchases = totalPurchases.add(sale.subtotalInr.toSafeBigDecimal())
            paidOnInvoices = paidOnInvoices.add(sale.amountPaidInr.toSafeBigDecimal())
            saleExchangeCredits = saleExchangeCredits.add(sale.exchangeValueInr.toSafeBigDecimal())
        }

        var extraPayments = BigDecimal.ZERO
        for (entry in custPayments) {
            // Avoid double-counting payments that were already linked directly to initial invoice creation
            if (entry.linkedRecordId.isBlank() || entry.entryType == LedgerEntryType.CUSTOMER_ADVANCE.name) {
                extraPayments = extraPayments.add(entry.cashAmountInr.toSafeBigDecimal())
            } else {
                // Settlement payments recorded after initial invoice sale
                extraPayments = extraPayments.add(entry.cashAmountInr.toSafeBigDecimal())
            }
        }

        var returnsCredit = saleExchangeCredits
        for (ret in custReturns) {
            returnsCredit = returnsCredit.add(ret.exchangeValueInr.toSafeBigDecimal())
        }

        val totalPayments = paidOnInvoices.add(extraPayments)
        val netBalance = totalPurchases.subtract(totalPayments).subtract(returnsCredit)
        val outstanding = if (netBalance > BigDecimal.ZERO) netBalance else BigDecimal.ZERO
        val advance = if (netBalance < BigDecimal.ZERO) netBalance.abs() else BigDecimal.ZERO

        return CustomerAccountSummary(
            customer = customer,
            totalPurchasesInr = totalPurchases,
            totalPaymentsInr = totalPayments,
            totalReturnsCreditInr = returnsCredit,
            outstandingInr = outstanding,
            advanceInr = advance,
            invoiceCount = custSales.size,
        )
    }

    data class BusinessOverview(
        val goldAvailableGrams: BigDecimal,
        val silverAvailableGrams: BigDecimal = BigDecimal.ZERO,
        val goldIssuedToMakersGrams: BigDecimal,
        val customerOutstandingInr: BigDecimal,
        val makerOutstandingInr: BigDecimal,
        val monthlySalesInr: BigDecimal,
        val monthlyExpensesInr: BigDecimal,
        val totalInventoryCount: Int,
        val activeMakersCount: Int,
        val totalCustomersCount: Int,
    )

    fun computeBusinessOverview(
        makers: List<Maker>,
        customers: List<Customer>,
        inventory: List<InventoryItem>,
        sales: List<SaleInvoice>,
        returns: List<ReturnRecord>,
        ledger: List<LedgerEntry>,
        nowMillis: Long = System.currentTimeMillis(),
    ): BusinessOverview {
        val activeStatuses = setOf(
            InventoryStatus.AVAILABLE.name,
            InventoryStatus.FROM_MAKER.name,
            InventoryStatus.PURCHASED.name,
            InventoryStatus.RESERVED.name,
            InventoryStatus.RETURNED.name,
            InventoryStatus.OLD_GOLD.name,
            InventoryStatus.PENDING_INSPECTION.name,
        )
        val activeInventory = inventory.filter { it.status in activeStatuses }
        val goldAvailable = activeInventory
            .filter { MetalType.fromRaw(it.metalType) == MetalType.GOLD }
            .fold(BigDecimal.ZERO) { acc, item -> acc.add(item.fineGoldGrams.toSafeBigDecimal()) }
        val silverAvailable = activeInventory
            .filter { MetalType.fromRaw(it.metalType) == MetalType.SILVER }
            .fold(BigDecimal.ZERO) { acc, item -> acc.add(item.fineGoldGrams.toSafeBigDecimal()) }

        val makerSummaries = makers.map { summarizeMaker(it, ledger) }
        val goldWithMakers = makerSummaries.fold(BigDecimal.ZERO) { acc, s ->
            if (s.pendingGoldGrams > BigDecimal.ZERO) acc.add(s.pendingGoldGrams) else acc
        }
        val makerOutstanding = makerSummaries.fold(BigDecimal.ZERO) { acc, s ->
            if (s.pendingMoneyInr > BigDecimal.ZERO) acc.add(s.pendingMoneyInr) else acc
        }

        val customerSummaries = customers.map { summarizeCustomer(it, sales, returns, ledger) }
        val customerOutstanding = customerSummaries.fold(BigDecimal.ZERO) { acc, s ->
            acc.add(s.outstandingInr)
        }

        val monthStart = startOfCurrentMonthMillis(nowMillis)
        val monthlySales = sales
            .filter { it.saleDateMillis >= monthStart }
            .fold(BigDecimal.ZERO) { acc, sale -> acc.add(sale.subtotalInr.toSafeBigDecimal()) }

        val monthlyExpenses = ledger
            .filter {
                it.status != LedgerStatus.REVERSED.name &&
                    it.entryType == LedgerEntryType.EXPENSE.name &&
                    it.entryDateMillis >= monthStart
            }
            .fold(BigDecimal.ZERO) { acc, e -> acc.add(e.cashAmountInr.toSafeBigDecimal()) }

        return BusinessOverview(
            goldAvailableGrams = goldAvailable,
            silverAvailableGrams = silverAvailable,
            goldIssuedToMakersGrams = goldWithMakers,
            customerOutstandingInr = customerOutstanding,
            makerOutstandingInr = makerOutstanding,
            monthlySalesInr = monthlySales,
            monthlyExpensesInr = monthlyExpenses,
            totalInventoryCount = activeInventory.size,
            activeMakersCount = makers.size,
            totalCustomersCount = customers.size,
        )
    }

    data class FinancialPeriodSummary(
        val salesIncomeInr: BigDecimal,
        val advancePaymentsInr: BigDecimal,
        val customerSettlementsInr: BigDecimal,
        val otherIncomeInr: BigDecimal,
        val totalIncomeInr: BigDecimal,
        val expensesByCategory: Map<String, BigDecimal>,
        val totalExpensesInr: BigDecimal,
        val netCashFlowInr: BigDecimal,
        val customerReceivableInr: BigDecimal,
        val makerPayableInr: BigDecimal,
        val makerReceivableInr: BigDecimal,
        val customerAdvancesInr: BigDecimal,
        val filteredEntries: List<LedgerEntry>,
    )

    fun computeFinancialSummary(
        startMillis: Long,
        endMillis: Long,
        makers: List<Maker>,
        customers: List<Customer>,
        sales: List<SaleInvoice>,
        returns: List<ReturnRecord>,
        ledger: List<LedgerEntry>,
    ): FinancialPeriodSummary {
        val periodEntries = ledger.filter {
            it.entryDateMillis in startMillis..endMillis &&
                it.status != LedgerStatus.REVERSED.name &&
                it.entryType != LedgerEntryType.REVERSAL.name
        }

        val salesIncome = sales
            .filter { it.saleDateMillis in startMillis..endMillis }
            .fold(BigDecimal.ZERO) { acc, s -> acc.add(s.amountPaidInr.toSafeBigDecimal()) }

        var advancePayments = BigDecimal.ZERO
        var settlements = BigDecimal.ZERO
        var otherIncome = BigDecimal.ZERO
        val expensesMap = linkedMapOf<String, BigDecimal>()
        var totalExpenses = BigDecimal.ZERO

        for (e in periodEntries) {
            val amount = e.cashAmountInr.toSafeBigDecimal()
            when (LedgerEntryType.fromRaw(e.entryType)) {
                LedgerEntryType.CUSTOMER_ADVANCE -> advancePayments = advancePayments.add(amount)
                LedgerEntryType.CUSTOMER_PAYMENT -> settlements = settlements.add(amount)
                LedgerEntryType.OTHER_INCOME,
                LedgerEntryType.MAKER_CASH_RECEIVED -> otherIncome = otherIncome.add(amount)
                LedgerEntryType.EXPENSE -> {
                    val cat = e.expenseCategory.ifBlank { "Other" }
                    expensesMap[cat] = (expensesMap[cat] ?: BigDecimal.ZERO).add(amount)
                    totalExpenses = totalExpenses.add(amount)
                }
                else -> Unit
            }
        }

        val totalIncome = salesIncome.add(advancePayments).add(settlements).add(otherIncome)
        val netCashFlow = totalIncome.subtract(totalExpenses)

        val custSummaries = customers.map { summarizeCustomer(it, sales, returns, ledger) }
        val customerReceivable = custSummaries.fold(BigDecimal.ZERO) { acc, c -> acc.add(c.outstandingInr) }
        val customerAdvances = custSummaries.fold(BigDecimal.ZERO) { acc, c -> acc.add(c.advanceInr) }

        val makerSummaries = makers.map { summarizeMaker(it, ledger) }
        val makerPayable = makerSummaries.fold(BigDecimal.ZERO) { acc, m ->
            if (m.pendingMoneyInr > BigDecimal.ZERO) acc.add(m.pendingMoneyInr) else acc
        }
        val makerReceivable = makerSummaries.fold(BigDecimal.ZERO) { acc, m ->
            if (m.pendingMoneyInr < BigDecimal.ZERO) acc.add(m.pendingMoneyInr.abs()) else acc
        }

        return FinancialPeriodSummary(
            salesIncomeInr = salesIncome,
            advancePaymentsInr = advancePayments,
            customerSettlementsInr = settlements,
            otherIncomeInr = otherIncome,
            totalIncomeInr = totalIncome,
            expensesByCategory = expensesMap,
            totalExpensesInr = totalExpenses,
            netCashFlowInr = netCashFlow,
            customerReceivableInr = customerReceivable,
            makerPayableInr = makerPayable,
            makerReceivableInr = makerReceivable,
            customerAdvancesInr = customerAdvances,
            filteredEntries = ledger.filter { it.entryDateMillis in startMillis..endMillis }
                .sortedByDescending { it.entryDateMillis },
        )
    }

    fun startOfCurrentMonthMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun rangeForPeriod(period: String, nowMillis: Long = System.currentTimeMillis()): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val end = nowMillis + 86_400_000L
        when (period) {
            "Daily" -> {
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
            }
            "Weekly" -> {
                cal.add(Calendar.DAY_OF_YEAR, -6)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
            }
            "Monthly" -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
            }
            "Yearly" -> {
                cal.set(Calendar.MONTH, Calendar.JANUARY)
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
            }
        }
        return cal.timeInMillis to end
    }
}
