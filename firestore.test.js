const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 1000) {
  return new Date(Date.now() - msAgo);
}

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

test("Unauthenticated users cannot read or write any Pocketwise documents", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Kasun",
      bankName: "Commercial Bank",
      bankBalance: 10000,
      monthlySalaryBudget: 85000,
      currency: "LKR",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("User profile enforces owner isolation, strict keys, and immutable createdAt/userId", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(5000);

  // Valid create
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Kasun",
      bankName: "Commercial Bank",
      bankBalance: 142500.0,
      monthlySalaryBudget: 85000.0,
      currency: "LKR",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bankBalance: 138000.0,
      updatedAt: pastDate(1000),
    })
  );

  // Reject listing /users collection
  await assertFails(aliceDb.collection("users").get());

  // Reject cross-user read and write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      bankBalance: 0,
      updatedAt: pastDate(1000),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Reject shadow ghost field on create
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      bankName: "HNB",
      bankBalance: 1000,
      monthlySalaryBudget: 0,
      currency: "LKR",
      isAdmin: true,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Transactions subcollection mirrors Kotlin payload, rejects future timestamps, id field, and cross-user access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(8000);
  const aliceTxCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("transactions");

  // Valid create without optional receiptImageUrl and without @DocumentId "id"
  await assertSucceeds(
    aliceTxCol.doc("tx_abc_123").set({
      userId: ALICE_UID,
      title: "Keells Super",
      amount: 8450.0,
      type: "EXPENSE",
      categoryName: "Food",
      paymentMethod: "Debit Card",
      occurredAtMillis: Date.now() - 3600_000,
      notes: "Groceries",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid list query on empty or populated user subcollection
  await assertSucceeds(aliceTxCol.get());

  // Valid partial update adding receiptImageUrl
  await assertSucceeds(
    aliceTxCol.doc("tx_abc_123").update({
      amount: 8500.0,
      receiptImageUrl: "https://example.com/receipt.jpg",
      updatedAt: pastDate(1000),
    })
  );

  // Reject explicit "id" field (breaks @DocumentId)
  await assertFails(
    aliceTxCol.doc("tx_bad_id").set({
      id: "tx_bad_id",
      userId: ALICE_UID,
      title: "Bad ID",
      amount: 100,
      type: "EXPENSE",
      categoryName: "Food",
      paymentMethod: "Cash",
      occurredAtMillis: Date.now() - 1000,
      notes: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceTxCol.doc("tx_future").set({
      userId: ALICE_UID,
      title: "Future",
      amount: 100,
      type: "EXPENSE",
      categoryName: "Food",
      paymentMethod: "Cash",
      occurredAtMillis: Date.now(),
      notes: "",
      createdAt: new Date(Date.now() + 60_000),
      updatedAt: new Date(Date.now() + 60_000),
    })
  );

  // Reject cross-user list/get/delete
  const bobRef = bobDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("transactions");
  await assertFails(bobRef.get());
  await assertFails(bobRef.doc("tx_abc_123").get());
  await assertFails(bobRef.doc("tx_abc_123").delete());
});

test("Goals, Categories, and Installments enforce strict schemas and owner access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(8000);

  // Goal (purchased instead of isPurchased)
  const goalRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("goals")
    .doc("goal_1");
  await assertSucceeds(
    goalRef.set({
      userId: ALICE_UID,
      name: "Headphones",
      targetAmount: 12900.0,
      allocatedAmount: 2000.0,
      storeUrl: "https://www.daraz.lk/",
      storeLabel: "Daraz",
      notes: "",
      purchased: false,
      goalCreatedAtMillis: Date.now() - 10000,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(goalRef.update({ purchased: true, updatedAt: pastDate(1000) }));

  // Category (defaultCategory instead of isDefault)
  const catRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("categories")
    .doc("cat_food");
  await assertSucceeds(
    catRef.set({
      userId: ALICE_UID,
      name: "Food",
      iconKey: "food",
      colorHex: 0xff005048,
      defaultCategory: true,
      budgetBucket: "NEEDS",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    catRef.update({ budgetBucket: "INVALID", updatedAt: pastDate(1000) })
  );

  // Installment (Koko / Mintpay, paid instead of isPaid)
  const instRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("installments")
    .doc("inst_1");
  await assertSucceeds(
    instRef.set({
      userId: ALICE_UID,
      planId: "plan-abc-123",
      provider: "Koko",
      title: "Odel Apparel",
      categoryName: "Shopping",
      installmentNumber: 2,
      totalInstallments: 3,
      amount: 3333.33,
      totalPurchaseAmount: 10000.0,
      feeAmount: 0.0,
      dueDateMillis: Date.now() + 86400_000 * 30,
      paid: false,
      notes: "Koko 3-part plan",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    instRef.update({
      paid: true,
      paidAtMillis: Date.now() - 500,
      linkedTransactionCloudId: "tx_abc_123",
      updatedAt: pastDate(1000),
    })
  );

  // Reject changing immutable provider on installment update
  await assertFails(
    instRef.update({
      provider: "Mintpay",
      updatedAt: pastDate(500),
    })
  );

  // Reject cross-user reads
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("installments").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("goals").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("categories").get()
  );
});

test("Profile email is optional, userId is immutable and cannot be spoofed, and field bounds are enforced", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Chamindu",
      email: "alice@example.com",
      bankName: "Peoples Bank",
      bankBalance: 50000,
      monthlySalaryBudget: 0,
      currency: "LKR",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject mutating userId on profile
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      userId: BOB_UID,
      updatedAt: pastDate(1000),
    })
  );

  // Reject writing another user's userId into own transaction subtree
  const aliceTxCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("transactions");
  await assertFails(
    aliceTxCol.doc("tx_spoof").set({
      userId: BOB_UID,
      title: "Spoof",
      amount: 100,
      type: "EXPENSE",
      categoryName: "Food",
      paymentMethod: "Cash",
      occurredAtMillis: Date.now() - 1000,
      notes: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject zero/negative amount and unknown type
  await assertFails(
    aliceTxCol.doc("tx_zero").set({
      userId: ALICE_UID,
      title: "Zero",
      amount: 0,
      type: "EXPENSE",
      categoryName: "Food",
      paymentMethod: "Cash",
      occurredAtMillis: Date.now() - 1000,
      notes: "",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    aliceTxCol.doc("tx_bad_type").set({
      userId: ALICE_UID,
      title: "Bad type",
      amount: 50,
      type: "TRANSFER",
      categoryName: "Food",
      paymentMethod: "Cash",
      occurredAtMillis: Date.now() - 1000,
      notes: "",
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Client access is strictly denied for apiTokens and server-only OAuth/MCP collections", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  const aliceTokenRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("apiTokens")
    .doc("tok_1");
  await assertFails(aliceTokenRef.get());
  await assertFails(aliceTokenRef.set({ hash: "abc", scopes: ["pocketwise:read"] }));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("apiTokens").get());

  for (const col of [
    "oauthClients",
    "oauthCodes",
    "oauthRefreshTokens",
    "mcpAuditLogs",
    "mcpRateLimits",
  ]) {
    await assertFails(aliceDb.collection(col).doc("doc_1").get());
    await assertFails(aliceDb.collection(col).doc("doc_1").set({ x: 1 }));
    await assertFails(unauthDb.collection(col).doc("doc_1").get());
  }
});

