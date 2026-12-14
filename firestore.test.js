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

  // Sale invoice create (cannot be deleted!)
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

  // Deleting a sale invoice must be rejected
  await assertFails(saleRef.delete());

  // Return record linked to original sale (cannot be deleted)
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
  await assertFails(retRef.delete());

  // Audit ledger entry: create, mark REVERSED once, terminal lock prevents second update, delete forbidden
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

  // Cannot delete ledger entries
  await assertFails(ledgerRef.delete());

  // Cannot silently edit cashAmountInr or goldWeightGrams
  await assertFails(
    ledgerRef.update({
      goldWeightGrams: "10.000",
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
});
