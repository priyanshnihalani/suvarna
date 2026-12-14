package com.example.domain

import com.example.data.Customer
import com.example.data.InventoryItem
import com.example.data.InventoryStatus
import com.example.data.LedgerEntry
import com.example.data.LedgerEntryType
import com.example.data.LedgerStatus
import com.example.data.Maker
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
            finalPriceInr = finalPrice,
        )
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
        for (sale in custSales) {
            totalPurchases = totalPurchases.add(sale.subtotalInr.toSafeBigDecimal())
            paidOnInvoices = paidOnInvoices.add(sale.amountPaidInr.toSafeBigDecimal())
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

        var returnsCredit = BigDecimal.ZERO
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
        val goldAvailable = inventory
            .filter { it.status in activeStatuses }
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
            goldIssuedToMakersGrams = goldWithMakers,
            customerOutstandingInr = customerOutstanding,
            makerOutstandingInr = makerOutstanding,
            monthlySalesInr = monthlySales,
            monthlyExpensesInr = monthlyExpenses,
            totalInventoryCount = inventory.count { it.status in activeStatuses },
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
