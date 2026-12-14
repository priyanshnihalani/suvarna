package com.example

import com.example.data.Customer
import com.example.data.InventoryItem
import com.example.data.InventoryStatus
import com.example.data.LedgerEntry
import com.example.data.LedgerEntryType
import com.example.data.LedgerStatus
import com.example.data.Maker
import com.example.data.ReturnRecord
import com.example.data.SaleInvoice
import com.example.data.SaleLineItem
import com.example.domain.BillingCalculator
import com.example.domain.DisplayPrecisionConfig
import com.example.domain.GoldCalculatorEngine
import com.example.domain.ShopRoundingMode
import com.example.domain.formatGrams
import com.example.domain.formatInr
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.math.RoundingMode

class SuvarnaCalculationsTest {

    @Test
    fun modeA_goldCalculation_exactDecimalAccuracy() {
        // 25.500g jewellery at 91.60% + 1.40% maker extra = 93.00% effective touch
        // Fine gold = 25.500 * 0.93 = 23.715 g
        // Input gold at 99.90% = 23.715 / 0.999 = 23.7387387387... g
        // Estimated value at ₹7650/g = 23.715 * 7650 = ₹181,419.75
        val res = GoldCalculatorEngine.calculateGold(
            GoldCalculatorEngine.GoldCalculationInput(
                jewelleryWeightGrams = BigDecimal("25.500"),
                jewelleryTouchPercent = BigDecimal("91.60"),
                makerAdditionalTouchPercent = BigDecimal("1.40"),
                requiredOutputTouchPercent = BigDecimal("99.90"),
                goldRatePerGramInr = BigDecimal("7650.00"),
            )
        )
        assertNull(res.validationError)
        assertEquals(0, BigDecimal("93.00").compareTo(res.calculatedTouchPercent))
        assertEquals(0, BigDecimal("23.715").compareTo(res.fineGoldRequirementGrams))
        assertEquals(
            BigDecimal("23.7387"),
            res.requiredInputGoldWeightGrams.setScale(4, RoundingMode.HALF_UP)
        )
        assertEquals(
            BigDecimal("-1.7613"),
            res.goldDifferenceGrams.setScale(4, RoundingMode.HALF_UP)
        )
        assertEquals(
            0,
            BigDecimal("181419.75").compareTo(res.estimatedGoldValueInr.setScale(2, RoundingMode.HALF_UP))
        )
        assertEquals(5, res.steps.size)
    }

    @Test
    fun modeB_moneyToGold_exactDecimalAccuracy() {
        // ₹100,000 at ₹8,000/g (24K) => 12.500g fine gold
        // At 80.00% purity => 12.500 / 0.80 = 15.625g
        val res = GoldCalculatorEngine.calculateMoneyToGold(
            GoldCalculatorEngine.MoneyToGoldInput(
                moneyAmountInr = BigDecimal("100000"),
                goldRatePerGramInr = BigDecimal("8000"),
                purityTouchPercent = BigDecimal("80.00"),
            )
        )
        assertNull(res.validationError)
        assertEquals(0, BigDecimal("12.5").compareTo(res.fineGoldEquivalentGrams))
        assertEquals(0, BigDecimal("15.625").compareTo(res.equivalentGoldWeightGrams))
        assertEquals(0, BigDecimal("100000").compareTo(res.transactionValueInr))
    }

    @Test
    fun indianCurrencyAndRoundingDisplayConfig() {
        val cfgHalfUp = DisplayPrecisionConfig(weightDecimals = 3, currencyDecimals = 2, roundingMode = ShopRoundingMode.HALF_UP)
        val cfgDown = DisplayPrecisionConfig(weightDecimals = 2, currencyDecimals = 0, roundingMode = ShopRoundingMode.DOWN)

        assertEquals("₹1,24,500.56", formatInr(BigDecimal("124500.556"), cfgHalfUp))
        assertEquals("₹1,24,500", formatInr(BigDecimal("124500.99"), cfgDown))
        assertEquals("12.346 g", formatGrams(BigDecimal("12.3456"), cfgHalfUp))
        assertEquals("12.34 g", formatGrams(BigDecimal("12.349"), cfgDown))
    }

    @Test
    fun makerLedger_computesBalancesAndExcludesReversedEntries() {
        val maker = Maker(
            id = "m1",
            name = "Ramesh Soni",
            startingGoldGrams = "10.000",
            startingCashInr = "2000.00",
        )
        val entries = listOf(
            LedgerEntry(
                id = "l1",
                personId = "m1",
                personRole = "MAKER",
                entryType = LedgerEntryType.GOLD_ISSUED_TO_MAKER.name,
                fineGoldGrams = "50.000",
                status = LedgerStatus.POSTED.name,
            ),
            LedgerEntry(
                id = "l2",
                personId = "m1",
                personRole = "MAKER",
                entryType = LedgerEntryType.FINISHED_JEWELLERY_RECEIVED.name,
                fineGoldGrams = "35.500",
                status = LedgerStatus.POSTED.name,
            ),
            LedgerEntry(
                id = "l3",
                personId = "m1",
                personRole = "MAKER",
                entryType = LedgerEntryType.MAKER_MAKING_CHARGES.name,
                cashAmountInr = "12000.00",
                status = LedgerStatus.POSTED.name,
            ),
            LedgerEntry(
                id = "l4",
                personId = "m1",
                personRole = "MAKER",
                entryType = LedgerEntryType.MAKER_CASH_PAID.name,
                cashAmountInr = "8000.00",
                status = LedgerStatus.POSTED.name,
            ),
            // Reversed duplicate entry MUST be ignored
            LedgerEntry(
                id = "l5",
                personId = "m1",
                personRole = "MAKER",
                entryType = LedgerEntryType.GOLD_ISSUED_TO_MAKER.name,
                fineGoldGrams = "99.000",
                status = LedgerStatus.REVERSED.name,
            ),
        )

        val summary = BillingCalculator.summarizeMaker(maker, entries)
        // Pending gold = 10 + 50 - 35.5 = 24.500 g
        assertEquals(0, BigDecimal("24.500").compareTo(summary.pendingGoldGrams))
        // Pending cash payable to maker = 2000 + 12000 - 8000 = ₹6,000
        assertEquals(0, BigDecimal("6000.00").compareTo(summary.pendingMoneyInr))
        assertEquals(4, summary.transactionCount)
    }

    @Test
    fun customerLedger_salesPaymentsReturnsAndFinancialSummary() {
        val now = System.currentTimeMillis()
        val cust = Customer(id = "c1", customerCode = "CUST-1", fullName = "Meera")
        val line = BillingCalculator.calculateLineItem(
            netWeightGrams = BigDecimal("20.000"),
            purityTouchPercent = BigDecimal("91.60"),
            goldRatePerGramInr = BigDecimal("7500.00"),
            makingChargesInr = BigDecimal("10000.00"),
            stoneChargesInr = BigDecimal("2500.00"),
        )
        // Fine = 18.32 g, Gold Value = 137,400, Total = 149,900
        assertEquals(0, BigDecimal("149900.00").compareTo(line.finalPriceInr.setScale(2, RoundingMode.HALF_UP)))

        val sale = SaleInvoice(
            id = "s1",
            invoiceNumber = "INV-1",
            customerId = "c1",
            customerName = "Meera",
            saleDateMillis = now,
            goldRatePerGram = "7500.00",
            items = listOf(
                SaleLineItem(
                    itemName = "Necklace",
                    netWeightGrams = "20.000",
                    purityTouch = "91.60",
                    finalPriceInr = "149900.00",
                )
            ),
            subtotalInr = "149900.00",
            amountPaidInr = "100000.00",
            pendingAmountInr = "49900.00",
        )
        val ret = ReturnRecord(
            id = "r1",
            originalSaleId = "s1",
            customerId = "c1",
            refundAmountInr = "0",
            exchangeValueInr = "20000.00",
            finalSettlementInr = "20000.00",
        )
        val ledger = listOf(
            LedgerEntry(
                id = "p1",
                personId = "c1",
                personRole = "CUSTOMER",
                entryType = LedgerEntryType.CUSTOMER_PAYMENT.name,
                cashAmountInr = "15000.00",
                entryDateMillis = now,
                status = LedgerStatus.POSTED.name,
            ),
            LedgerEntry(
                id = "e1",
                personRole = "SHOP",
                entryType = LedgerEntryType.EXPENSE.name,
                expenseCategory = "Shop Rent",
                cashAmountInr = "25000.00",
                entryDateMillis = now,
                status = LedgerStatus.POSTED.name,
            ),
        )

        val custSummary = BillingCalculator.summarizeCustomer(cust, listOf(sale), listOf(ret), ledger)
        // Purchases 149,900 - Paid 115,000 - Exchange Credit 20,000 = 14,900 outstanding
        assertEquals(0, BigDecimal("14900.00").compareTo(custSummary.outstandingInr))
        assertEquals(0, BigDecimal.ZERO.compareTo(custSummary.advanceInr))

        val overview = BillingCalculator.computeBusinessOverview(
            makers = emptyList(),
            customers = listOf(cust),
            inventory = listOf(
                InventoryItem(id = "i1", fineGoldGrams = "18.32", status = InventoryStatus.AVAILABLE.name),
                InventoryItem(id = "i2", fineGoldGrams = "10.00", status = InventoryStatus.SOLD.name),
            ),
            sales = listOf(sale),
            returns = listOf(ret),
            ledger = ledger,
            nowMillis = now,
        )
        assertEquals(0, BigDecimal("18.32").compareTo(overview.goldAvailableGrams))
        assertEquals(1, overview.totalInventoryCount)
        assertEquals(0, BigDecimal("14900.00").compareTo(overview.customerOutstandingInr))
        assertEquals(0, BigDecimal("25000.00").compareTo(overview.monthlyExpensesInr))

        val fin = BillingCalculator.computeFinancialSummary(
            startMillis = now - 86_400_000L,
            endMillis = now + 86_400_000L,
            makers = emptyList(),
            customers = listOf(cust),
            sales = listOf(sale),
            returns = listOf(ret),
            ledger = ledger,
        )
        // Total income = 100,000 (sale paid) + 15,000 (settlement) = 115,000; Expense = 25,000; Net = 90,000
        assertEquals(0, BigDecimal("115000.00").compareTo(fin.totalIncomeInr))
        assertEquals(0, BigDecimal("25000.00").compareTo(fin.totalExpensesInr))
        assertEquals(0, BigDecimal("90000.00").compareTo(fin.netCashFlowInr))
        assertTrue(fin.expensesByCategory.containsKey("Shop Rent"))
    }
}
