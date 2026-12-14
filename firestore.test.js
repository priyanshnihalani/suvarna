const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_jeweller_01";
const BOB_UID = "bob_jeweller_02";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function nowPast(offsetMs = 2000) {
  return new Date(Date.now() - offsetMs);
}

test("Unauthenticated user cannot read or write any Suvarna collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("makers").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("customers").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("inventory").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("sales").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("ledger").get()
  );
});

test("Shop profile: owner create, partial update, ghost field rejection, cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = nowPast(5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      shopName: "Suvarna Heritage Jewellers",
      ownerName: "Aarav Mehta",
      phone: "+91 98201 11223",
      address: "Zaveri Bazaar, Mumbai",
      defaultGoldRate: "7650.00",
      weightPrecision: 3,
      currencyPrecision: 2,
      roundingMode: "HALF_UP",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Partial update allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      defaultGoldRate: "7725.50",
      updatedAt: nowPast(1000),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      defaultGoldRate: "7800.00",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: nowPast(500),
    })
  );

  // Reject cross-user read and write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      shopName: "Hijacked",
      updatedAt: nowPast(500),
    })
  );
});

test("Makers & Customers: Kotlin-aligned create, list, partial update, and isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = nowPast(5000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("makers")
      .doc("maker_01")
      .set({
        userId: ALICE_UID,
        name: "Ramesh Soni",
        phone: "9820012345",
        address: "Workshop 14, Johari Lane",
        startingGoldGrams: "24.500",
        startingCashInr: "15000.00",
        createdAt: ts,
        updatedAt: ts,
      })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("makers").get()
  );

  // Reject @DocumentId "id" key inside body
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("makers")
      .doc("maker_02")
      .set({
        id: "maker_02",
        userId: ALICE_UID,
        name: "Invalid With Id",
        phone: "9820012346",
        startingGoldGrams: "0",
        startingCashInr: "0",
        createdAt: ts,
        updatedAt: ts,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("customers")
      .doc("cust_01")
      .set({
        userId: ALICE_UID,
        customerCode: "CUST-1001",
        fullName: "Meera Deshmukh",
        phone: "9811122334",
        address: "Bandra West",
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Immutable customerCode cannot be changed on update
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("customers")
      .doc("cust_01")
      .update({
        customerCode: "CUST-9999",
        updatedAt: nowPast(1000),
      })
  );

  // Bob cannot list Alice's customers or makers
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("makers").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("customers").get()
  );
});

test("Inventory, Sales, Returns, and Audit Ledger immutability & terminal state locks", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = nowPast(6000);

  // Inventory item create + status transition
  const invRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("inventory")
    .doc("item_01");
  await assertSucceeds(
    invRef.set({
      userId: ALICE_UID,
      itemCode: "SUV-001",
      name: "22K Temple Haar",
      category: "Necklace",
      grossWeightGrams: "32.450",
      netWeightGrams: "31.200",
      purityTouch: "91.60",
      fineGoldGrams: "28.5792",
      makingChargesInr: "18500.00",
      purchaseCostInr: "224000.00",
      status: "AVAILABLE",
      makerOrSupplierRef: "Ramesh Soni",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    invRef.update({
      status: "SOLD",
      updatedAt: nowPast(3000),
    })
  );

  // Sale invoice create, payment update, and owner delete
  const saleRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("sales")
    .doc("sale_01");
  await assertSucceeds(
    saleRef.set({
      userId: ALICE_UID,
      invoiceNumber: "INV-2026-001",
      customerId: "cust_01",
      customerName: "Meera Deshmukh",
      saleDateMillis: Date.now() - 5000,
      goldRatePerGram: "7650.00",
      items: [
        {
          inventoryItemId: "item_01",
          itemName: "22K Temple Haar",
          category: "Necklace",
          grossWeightGrams: "32.450",
          netWeightGrams: "31.200",
          purityTouch: "91.60",
          goldRatePerGram: "7650.00",
          makingChargesInr: "18500.00",
          stoneChargesInr: "2500.00",
          finalPriceInr: "239630.88",
        },
      ],
      subtotalInr: "239630.88",
      amountPaidInr: "200000.00",
      pendingAmountInr: "39630.88",
      paymentMethod: "UPI",
      status: "PARTIAL",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    saleRef.update({
      amountPaidInr: "239630.88",
      pendingAmountInr: "0.00",
      status: "PAID",
      notes: "Full settlement received",
      updatedAt: nowPast(2000),
    })
  );

  // Cross-user delete must fail; owner delete succeeds
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("sales").doc("sale_01").delete()
  );

  // Return record linked to original sale
  const retRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("returns")
    .doc("ret_01");
  await assertSucceeds(
    retRef.set({
      userId: ALICE_UID,
      returnCode: "RET-2026-001",
      originalSaleId: "sale_01",
      originalInvoiceNumber: "INV-2026-001",
      customerId: "cust_01",
      customerName: "Meera Deshmukh",
      itemName: "22K Temple Haar",
      inventoryItemId: "item_01",
      originalWeightGrams: "31.200",
      originalPurityTouch: "91.60",
      returnDateMillis: Date.now() - 2000,
      reason: "Exchanging for heavier bridal set",
      refundAmountInr: "0.00",
      exchangeValueInr: "218630.88",
      finalSettlementInr: "218630.88",
      itemDisposition: "RETURNED_TO_INVENTORY",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(retRef.delete());
  await assertSucceeds(saleRef.delete());

  // Audit ledger entry: create, edit while POSTED, mark REVERSED once, terminal lock prevents second update, owner delete allowed
  const ledgerRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("ledger")
    .doc("led_01");
  await assertSucceeds(
    ledgerRef.set({
      userId: ALICE_UID,
      referenceCode: "TXN-1001",
      category: "MAKER",
      entryType: "GOLD_ISSUED_TO_MAKER",
      personId: "maker_01",
      personName: "Ramesh Soni",
      personRole: "MAKER",
      jobReference: "JOB-44",
      goldWeightGrams: "50.000",
      purityTouch: "99.90",
      fineGoldGrams: "49.950",
      cashAmountInr: "0.00",
      paymentMethod: "GOLD",
      status: "POSTED",
      entryDateMillis: Date.now() - 3000,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Owner can edit POSTED entry values & notes
  await assertSucceeds(
    ledgerRef.update({
      goldWeightGrams: "48.000",
      fineGoldGrams: "47.952",
      notes: "Corrected scale weight",
      updatedAt: nowPast(1500),
    })
  );

  // Can transition POSTED -> REVERSED
  await assertSucceeds(
    ledgerRef.update({
      status: "REVERSED",
      updatedAt: nowPast(1000),
    })
  );

  // Once REVERSED, terminal lock rejects any further modification
  await assertFails(
    ledgerRef.update({
      status: "POSTED",
      updatedAt: nowPast(500),
    })
  );

  // Owner delete allowed, cross-user delete rejected
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("ledger").doc("led_01").delete()
  );
  await assertSucceeds(ledgerRef.delete());
});

test("ShopProfile logoUri & Repair Items lifecycle CRUD, status validation, and isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = nowPast(5000);

  // ShopProfile with logoUri
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      shopName: "Suvarna Atelier",
      ownerName: "Aarav Mehta",
      logoUri: "suvarna_shop_logo.png",
      defaultGoldRate: "7650.00",
      weightPrecision: 3,
      currencyPrecision: 2,
      roundingMode: "HALF_UP",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  const repairRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("repairs")
    .doc("rep_01");

  await assertSucceeds(
    repairRef.set({
      userId: ALICE_UID,
      repairCode: "REP-1001",
      itemName: "22K Gold Chain Clasp Repair",
      category: "Chain",
      customerId: "cust_01",
      customerName: "Meera Deshmukh",
      customerPhone: "9811122334",
      makerId: "",
      makerName: "",
      receivedWeightGrams: "18.450",
      returnedWeightGrams: "0",
      purityTouch: "91.60",
      customerChargeInr: "1200.00",
      customerPaidInr: "500.00",
      makerChargeInr: "600.00",
      makerPaidInr: "0.00",
      status: "RECEIVED_FROM_CUSTOMER",
      issueDescription: "Broken S-hook clasp and polish",
      notes: "Customer requested delivery by Friday",
      imageUri: "",
      receivedDateMillis: Date.now() - 4000,
      givenToMakerMillis: 0,
      receivedFromMakerMillis: 0,
      returnedToCustomerMillis: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Transition: give to maker
  await assertSucceeds(
    repairRef.update({
      makerId: "maker_01",
      makerName: "Ramesh Soni",
      status: "GIVEN_TO_MAKER",
      givenToMakerMillis: Date.now() - 2000,
      updatedAt: nowPast(1500),
    })
  );

  // Reject invalid status
  await assertFails(
    repairRef.update({
      status: "UNKNOWN_STATUS",
      updatedAt: nowPast(1000),
    })
  );

  // Cross-user read/update/delete denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("repairs").doc("rep_01").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("repairs").doc("rep_01").delete()
  );

  // Owner delete succeeds
  await assertSucceeds(repairRef.delete());
});

test("Silver ornaments, Silver rate, and CustomerOrder CRUD with advance, exchange, and isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = nowPast(5000);

  // ShopProfile with defaultSilverRate
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      shopName: "Suvarna Jewellers",
      ownerName: "Aarav Mehta",
      defaultGoldRate: "7650.00",
      defaultSilverRate: "96.50",
      weightPrecision: 3,
      currencyPrecision: 2,
      roundingMode: "HALF_UP",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Silver inventory item
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("inventory").doc("silver_01").set({
      userId: ALICE_UID,
      itemCode: "SLV-001",
      name: "925 Sterling Payal Pair",
      category: "Payal / Anklet",
      metalType: "SILVER",
      grossWeightGrams: "68.500",
      netWeightGrams: "66.000",
      purityTouch: "92.50",
      fineGoldGrams: "61.0500",
      makingChargesInr: "1200.00",
      purchaseCostInr: "6800.00",
      status: "AVAILABLE",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Customer order with both Gold and Silver items, advance payment, and Silver exchange
  const orderRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("orders")
    .doc("ord_01");

  await assertSucceeds(
    orderRef.set({
      userId: ALICE_UID,
      orderNumber: "ORD-2026-01",
      customerId: "cust_01",
      customerName: "Meera Deshmukh",
      customerPhone: "9811122334",
      orderDateMillis: Date.now() - 3000,
      expectedDeliveryMillis: Date.now() + 86400000 * 7,
      goldRatePerGram: "7650.00",
      silverRatePerGram: "96.50",
      items: [
        {
          metalType: "GOLD",
          itemName: "22K Bridal Bangle",
          category: "Bangles",
          estimatedWeightGrams: "24.000",
          caratLabel: "22K (91.6%)",
          purityTouch: "91.60",
          ratePerGram: "7650.00",
          pricingMode: "CARAT_PLUS_MAKING_PERCENT",
          makingChargeType: "PERCENT",
          makingPercent: "12.00",
          makingChargesInr: "20181.31",
          stoneChargesInr: "0.00",
          estimatedTotalInr: "188358.91",
        },
        {
          metalType: "SILVER",
          itemName: "925 Antique Payal",
          category: "Payal / Anklet",
          estimatedWeightGrams: "80.000",
          caratLabel: "925 Sterling",
          purityTouch: "92.50",
          ratePerGram: "96.50",
          pricingMode: "TOUCH_PLUS_MAKING_AMOUNT",
          makingChargeType: "AMOUNT",
          makingPercent: "0.00",
          makingChargesInr: "1500.00",
          stoneChargesInr: "0.00",
          estimatedTotalInr: "8641.00",
        },
      ],
      estimatedSubtotalInr: "196999.91",
      advancePaidInr: "50000.00",
      advancePaymentMethod: "UPI",
      exchangeMetalType: "SILVER",
      exchangeDescription: "Old Silver Anklets",
      exchangeWeightGrams: "120.000",
      exchangePurityTouch: "80.00",
      exchangeRatePerGram: "96.50",
      exchangeValueInr: "9264.00",
      balancePayableInr: "137735.91",
      status: "BOOKED",
      assignedMakerName: "Ramesh Soni",
      notes: "Custom engraving inside bangle",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Owner updates order status
  await assertSucceeds(
    orderRef.update({
      status: "IN_MAKING",
      updatedAt: nowPast(1000),
    })
  );

  // Reject invalid order status
  await assertFails(
    orderRef.update({
      status: "SHIPPED_OUT",
      updatedAt: nowPast(800),
    })
  );

  // Cross-user read/delete denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("orders").doc("ord_01").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("orders").doc("ord_01").delete()
  );

  // Owner delete succeeds
  await assertSucceeds(orderRef.delete());
});

test("Multi-ornament per-touch old gold & silver exchangeItems on sales and orders", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = nowPast(4000);

  const multiExchange = [
    {
      metalType: "GOLD",
      ornamentName: "Old Bangle",
      category: "Bangles",
      weightGrams: "10.000",
      purityTouch: "90.00",
      fineWeightGrams: "9.0000",
      ratePerGram: "7650.00",
      exchangeValueInr: "68850.00",
    },
    {
      metalType: "GOLD",
      ornamentName: "Old Ring",
      category: "Ring",
      weightGrams: "5.000",
      purityTouch: "75.00",
      fineWeightGrams: "3.7500",
      ratePerGram: "7650.00",
      exchangeValueInr: "28687.50",
    },
    {
      metalType: "SILVER",
      ornamentName: "Old Payal",
      category: "Payal / Anklet",
      weightGrams: "50.000",
      purityTouch: "70.00",
      fineWeightGrams: "35.0000",
      ratePerGram: "96.00",
      exchangeValueInr: "3360.00",
    },
  ];

  // Sale with multi-ornament exchangeItems
  const saleRef = aliceDb.collection("users").doc(ALICE_UID).collection("sales").doc("sale_exch_01");
  await assertSucceeds(
    saleRef.set({
      userId: ALICE_UID,
      invoiceNumber: "INV-EXCH-01",
      customerId: "cust_01",
      customerName: "Meera Deshmukh",
      saleDateMillis: Date.now() - 2000,
      goldRatePerGram: "7650.00",
      silverRatePerGram: "96.00",
      items: [
        {
          metalType: "GOLD",
          itemName: "22K Necklace",
          category: "Necklace",
          grossWeightGrams: "20.000",
          netWeightGrams: "20.000",
          purityTouch: "91.60",
          goldRatePerGram: "7650.00",
          makingChargesInr: "12000.00",
          stoneChargesInr: "0.00",
          finalPriceInr: "152148.00",
        },
      ],
      subtotalInr: "152148.00",
      exchangeMetalType: "GOLD",
      exchangeDescription: "3 old ornaments (different touches)",
      exchangeWeightGrams: "65.0000",
      exchangePurityTouch: "73.46",
      exchangeRatePerGram: "7650.00",
      exchangeValueInr: "100897.50",
      exchangeItems: multiExchange,
      amountPaidInr: "51250.50",
      pendingAmountInr: "0.00",
      paymentMethod: "CASH",
      status: "PAID",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Order with multi-ornament exchangeItems
  const orderRef = aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("ord_exch_01");
  await assertSucceeds(
    orderRef.set({
      userId: ALICE_UID,
      orderNumber: "ORD-EXCH-01",
      customerId: "cust_01",
      customerName: "Meera Deshmukh",
      customerPhone: "9811122334",
      orderDateMillis: Date.now() - 2000,
      expectedDeliveryMillis: Date.now() + 86400000 * 5,
      goldRatePerGram: "7650.00",
      silverRatePerGram: "96.00",
      items: [
        {
          metalType: "GOLD",
          itemName: "22K Bridal Chain",
          category: "Chain",
          estimatedWeightGrams: "20.000",
          caratLabel: "22K (91.6%)",
          purityTouch: "91.60",
          ratePerGram: "7650.00",
          pricingMode: "TOUCH_PLUS_MAKING_AMOUNT",
          makingChargeType: "AMOUNT",
          makingPercent: "0.00",
          makingChargesInr: "9000.00",
          stoneChargesInr: "0.00",
          estimatedTotalInr: "149148.00",
        },
      ],
      estimatedSubtotalInr: "149148.00",
      advancePaidInr: "10000.00",
      advancePaymentMethod: "UPI",
      exchangeMetalType: "GOLD",
      exchangeDescription: "3 old ornaments (different touches)",
      exchangeWeightGrams: "65.0000",
      exchangePurityTouch: "73.46",
      exchangeRatePerGram: "7650.00",
      exchangeValueInr: "100897.50",
      exchangeItems: multiExchange,
      balancePayableInr: "38250.50",
      status: "BOOKED",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Update exchangeItems on order
  await assertSucceeds(
    orderRef.update({
      exchangeItems: multiExchange.slice(0, 2),
      exchangeValueInr: "97537.50",
      balancePayableInr: "41610.50",
      updatedAt: nowPast(1000),
    })
  );

  await assertSucceeds(saleRef.delete());
  await assertSucceeds(orderRef.delete());
});


