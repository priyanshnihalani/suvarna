package com.example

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

    @Test
    fun ornamentPricing_supportsBothTouchPlusAmountAndCaratPlusPercentOrAmount() {
        // Mode 1: Carat + Touch + Fixed Making Amount (Gold 22K: 10g @ 91.6% * ₹7,500 = ₹68,700 + ₹4,500 making + ₹1,000 stone = ₹74,200)
        val mode1 = BillingCalculator.calculateOrnamentPrice(
            netWeightGrams = BigDecimal("10.000"),
            purityTouchPercent = BigDecimal("91.60"),
            metalRatePerGramInr = BigDecimal("7500.00"),
            pricingMode = PricingMode.TOUCH_PLUS_MAKING_AMOUNT,
            makingChargeType = MakingChargeType.AMOUNT,
            makingInputValue = BigDecimal("4500.00"),
            stoneChargesInr = BigDecimal("1000.00"),
        )
        assertEquals(0, BigDecimal("68700.00").compareTo(mode1.goldValueInr.setScale(2, RoundingMode.HALF_UP)))
        assertEquals(0, BigDecimal("4500.00").compareTo(mode1.resolvedMakingChargesInr.setScale(2, RoundingMode.HALF_UP)))
        assertEquals(0, BigDecimal("74200.00").compareTo(mode1.finalPriceInr.setScale(2, RoundingMode.HALF_UP)))

        // Mode 2A: Carat + Making in % (Silver 925: 100g @ 92.5% * ₹100 = ₹9,250 + 12% making (₹1,110) = ₹10,360)
        val mode2Pct = BillingCalculator.calculateOrnamentPrice(
            netWeightGrams = BigDecimal("100.000"),
            purityTouchPercent = BigDecimal("92.50"),
            metalRatePerGramInr = BigDecimal("100.00"),
            pricingMode = PricingMode.CARAT_PLUS_MAKING_PERCENT,
            makingChargeType = MakingChargeType.PERCENT,
            makingInputValue = BigDecimal("12.00"),
            stoneChargesInr = BigDecimal.ZERO,
        )
        assertEquals(0, BigDecimal("9250.00").compareTo(mode2Pct.goldValueInr.setScale(2, RoundingMode.HALF_UP)))
        assertEquals(0, BigDecimal("1110.00").compareTo(mode2Pct.resolvedMakingChargesInr.setScale(2, RoundingMode.HALF_UP)))
        assertEquals(0, BigDecimal("10360.00").compareTo(mode2Pct.finalPriceInr.setScale(2, RoundingMode.HALF_UP)))

        // Mode 2B: Carat + Making in fixed ₹ amount
        val mode2Amt = BillingCalculator.calculateOrnamentPrice(
            netWeightGrams = BigDecimal("100.000"),
            purityTouchPercent = BigDecimal("92.50"),
            metalRatePerGramInr = BigDecimal("100.00"),
            pricingMode = PricingMode.CARAT_PLUS_MAKING_PERCENT,
            makingChargeType = MakingChargeType.AMOUNT,
            makingInputValue = BigDecimal("850.00"),
        )
        assertEquals(0, BigDecimal("10100.00").compareTo(mode2Amt.finalPriceInr.setScale(2, RoundingMode.HALF_UP)))
    }

    @Test
    fun exchangeValuation_andSilverInventorySeparation() {
        // Old Gold exchange: 5g @ 90% * ₹7,600 = ₹34,200
        val goldEx = BillingCalculator.calculateExchangeValue(
            weightGrams = BigDecimal("5.000"),
            purityTouchPercent = BigDecimal("90.00"),
            ratePerGramInr = BigDecimal("7600.00"),
        )
        assertEquals(0, BigDecimal("34200.00").compareTo(goldEx.setScale(2, RoundingMode.HALF_UP)))

        // Old Silver exchange: 80g @ 80% * ₹95 = ₹6,080
        val silverEx = BillingCalculator.calculateExchangeValue(
            weightGrams = BigDecimal("80.000"),
            purityTouchPercent = BigDecimal("80.00"),
            ratePerGramInr = BigDecimal("95.00"),
        )
        assertEquals(0, BigDecimal("6080.00").compareTo(silverEx.setScale(2, RoundingMode.HALF_UP)))

        // Overview separates Gold vs Silver stock
        val overview = BillingCalculator.computeBusinessOverview(
            makers = emptyList(),
            customers = emptyList(),
            inventory = listOf(
                InventoryItem(id = "g1", metalType = MetalType.GOLD.name, fineGoldGrams = "15.250", status = InventoryStatus.AVAILABLE.name),
                InventoryItem(id = "s1", metalType = MetalType.SILVER.name, fineGoldGrams = "240.500", status = InventoryStatus.AVAILABLE.name),
            ),
            sales = emptyList(),
            returns = emptyList(),
            ledger = emptyList(),
        )
        assertEquals(0, BigDecimal("15.250").compareTo(overview.goldAvailableGrams))
        assertEquals(0, BigDecimal("240.500").compareTo(overview.silverAvailableGrams))
    }

    @Test
    fun multiOrnamentExchange_differentTouchesPerOrnament_cashAndNewMetalEquivalence() {
        // 1) Old Gold Bangle: 10.000g @ 90.00% touch, rate ₹7,600/g -> 9.000g fine, ₹68,400
        val bangleCalc = BillingCalculator.calculateExchangeOrnament(
            weightGrams = BigDecimal("10.000"),
            purityTouchPercent = BigDecimal("90.00"),
            ratePerGramInr = BigDecimal("7600.00"),
        )
        assertEquals(0, BigDecimal("9.000").compareTo(bangleCalc.fineWeightGrams.setScale(3, RoundingMode.HALF_UP)))
        assertEquals(0, BigDecimal("68400.00").compareTo(bangleCalc.exchangeValueInr.setScale(2, RoundingMode.HALF_UP)))

        // 2) Old Gold Ring: 5.000g @ 75.00% touch, rate ₹7,600/g -> 3.750g fine, ₹28,500
        val ringCalc = BillingCalculator.calculateExchangeOrnament(
            weightGrams = BigDecimal("5.000"),
            purityTouchPercent = BigDecimal("75.00"),
            ratePerGramInr = BigDecimal("7600.00"),
        )
        assertEquals(0, BigDecimal("3.750").compareTo(ringCalc.fineWeightGrams.setScale(3, RoundingMode.HALF_UP)))
        assertEquals(0, BigDecimal("28500.00").compareTo(ringCalc.exchangeValueInr.setScale(2, RoundingMode.HALF_UP)))

        // 3) Old Silver Payal: 50.000g @ 70.00% touch, rate ₹95/g -> 35.000g fine, ₹3,325
        val payalCalc = BillingCalculator.calculateExchangeOrnament(
            weightGrams = BigDecimal("50.000"),
            purityTouchPercent = BigDecimal("70.00"),
            ratePerGramInr = BigDecimal("95.00"),
        )
        assertEquals(0, BigDecimal("35.000").compareTo(payalCalc.fineWeightGrams.setScale(3, RoundingMode.HALF_UP)))
        assertEquals(0, BigDecimal("3325.00").compareTo(payalCalc.exchangeValueInr.setScale(2, RoundingMode.HALF_UP)))

        // Combined mixed-metal multi-ornament summary
        val items = listOf(
            ExchangeOrnamentItem(
                ornamentName = "Old Bangle",
                category = "Bangles",
                metalType = MetalType.GOLD.name,
                weightGrams = "10.000",
                purityTouch = "90.00",
                fineWeightGrams = "9.000",
                ratePerGram = "7600.00",
                exchangeValueInr = "68400.00",
            ),
            ExchangeOrnamentItem(
                ornamentName = "Old Ring",
                category = "Ring",
                metalType = MetalType.GOLD.name,
                weightGrams = "5.000",
                purityTouch = "75.00",
                fineWeightGrams = "3.750",
                ratePerGram = "7600.00",
                exchangeValueInr = "28500.00",
            ),
            ExchangeOrnamentItem(
                ornamentName = "Old Payal",
                category = "Payal",
                metalType = MetalType.SILVER.name,
                weightGrams = "50.000",
                purityTouch = "70.00",
                fineWeightGrams = "35.000",
                ratePerGram = "95.00",
                exchangeValueInr = "3325.00",
            ),
        )
        val summary = BillingCalculator.summarizeExchangeOrnaments(items)
        assertEquals(3, summary.itemCount)
        assertEquals(2, summary.goldItemCount)
        assertEquals(1, summary.silverItemCount)
        assertEquals(0, BigDecimal("15.000").compareTo(summary.totalOldGoldWeightGrams))
        assertEquals(0, BigDecimal("12.750").compareTo(summary.totalOldFineGoldGrams))
        assertEquals(0, BigDecimal("96900.00").compareTo(summary.totalOldGoldValueInr))
        assertEquals(0, BigDecimal("50.000").compareTo(summary.totalOldSilverWeightGrams))
        assertEquals(0, BigDecimal("35.000").compareTo(summary.totalOldFineSilverGrams))
        assertEquals(0, BigDecimal("3325.00").compareTo(summary.totalOldSilverValueInr))
        assertEquals(0, BigDecimal("100225.00").compareTo(summary.totalExchangeValueInr))
        assertEquals(MetalType.GOLD.name, summary.dominantMetalType)

        // Effective weighted average touch across the 2 old gold ornaments: 12.750 / 15.000 * 100 = 85.00%
        val avgGoldTouch = BillingCalculator.effectiveAverageTouch(
            totalFineGrams = summary.totalOldFineGoldGrams,
            totalWeightGrams = summary.totalOldGoldWeightGrams,
        )
        assertEquals(0, BigDecimal("85.00").compareTo(avgGoldTouch.setScale(2, RoundingMode.HALF_UP)))

        // Equivalent new 22K (91.60%) Gold weight from 12.750g fine gold = 13.9192g
        val equiv22kGold = BillingCalculator.equivalentNewMetalWeight(
            fineMetalGrams = summary.totalOldFineGoldGrams,
            targetTouchPercent = BigDecimal("91.60"),
        )
        assertEquals(BigDecimal("13.9192"), equiv22kGold.setScale(4, RoundingMode.HALF_UP))

        // Equivalent new 925 Sterling (92.50%) Silver weight from 35.000g fine silver = 37.8378g
        val equiv925Silver = BillingCalculator.equivalentNewMetalWeight(
            fineMetalGrams = summary.totalOldFineSilverGrams,
            targetTouchPercent = BigDecimal("92.50"),
        )
        assertEquals(BigDecimal("37.8378"), equiv925Silver.setScale(4, RoundingMode.HALF_UP))
    }
}

