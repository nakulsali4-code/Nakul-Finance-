const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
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

test("Unauthenticated user: cannot read or write any user finance collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("transactions").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("categories").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("savingsTargets").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("savingsEntries").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("debtEntries").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("notes").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("tasks").get());

  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").set({
      userId: ALICE_UID,
      transactionCode: "EXP-20261212-1001",
      type: "EXPENSE",
      amountPaise: 50000,
      categoryId: "cat_food",
      categoryName: "ભોજન (Food)",
      paymentMode: "UPI",
      dateKey: "2026-12-12",
      timeText: "10:30",
      timestampMillis: Date.now(),
      remark: "Lunch",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Cross-user isolation: Bob cannot read or mutate Alice's transactions, categories, or savings", async () => {
  const past = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_alice").set({
      userId: ALICE_UID,
      transactionCode: "INC-20261212-2001",
      type: "INCOME",
      amountPaise: 2500000,
      categoryId: "cat_salary",
      categoryName: "પગાર (Salary)",
      paymentMode: "BANK_TRANSFER",
      dateKey: "2026-12-12",
      timeText: "09:00",
      timestampMillis: Date.now() - 10000,
      remark: "Monthly salary",
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("users").doc(ALICE_UID).collection("savingsTargets").doc("2026-12").set({
      userId: ALICE_UID,
      yearMonth: "2026-12",
      targetAmountPaise: 1000000,
      note: "Emergency fund",
      createdAt: past,
      updatedAt: past,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("transactions").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_alice").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_alice").update({
      amountPaise: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_alice").delete());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("savingsTargets").doc("2026-12").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("debtEntries").get());
});

test("Transactions: Kotlin-aligned create, list, partial update, and invalid payload rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Valid create (no 'id' field because Kotlin uses @DocumentId)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").set({
      userId: ALICE_UID,
      transactionCode: "EXP-20261212-1234",
      type: "EXPENSE",
      amountPaise: 45000,
      categoryId: "exp_petrol",
      categoryName: "પેટ્રોલ (Petrol)",
      paymentMode: "UPI",
      dateKey: "2026-12-12",
      timeText: "11:15",
      timestampMillis: Date.now() - 5000,
      remark: "Fuel refill",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid list query
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );

  // Valid partial update (preserves createdAt, userId, transactionCode)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").update({
      type: "EXPENSE",
      amountPaise: 50000,
      categoryId: "exp_petrol",
      categoryName: "પેટ્રોલ (Petrol)",
      paymentMode: "CASH",
      dateKey: "2026-12-12",
      timeText: "11:20",
      timestampMillis: Date.now() - 2000,
      remark: "Updated fuel refill",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field 'id'
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_ghost").set({
      id: "tx_ghost",
      userId: ALICE_UID,
      transactionCode: "EXP-20261212-9999",
      type: "EXPENSE",
      amountPaise: 1000,
      categoryId: "exp_food",
      categoryName: "Food",
      paymentMode: "CASH",
      dateKey: "2026-12-12",
      timeText: "12:00",
      timestampMillis: Date.now() - 1000,
      remark: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject negative or zero amountPaise
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_zero").set({
      userId: ALICE_UID,
      transactionCode: "EXP-20261212-0000",
      type: "EXPENSE",
      amountPaise: 0,
      categoryId: "exp_food",
      categoryName: "Food",
      paymentMode: "CASH",
      dateKey: "2026-12-12",
      timeText: "12:00",
      timestampMillis: Date.now() - 1000,
      remark: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject tampering immutable createdAt on update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp > request.time
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_future").set({
      userId: ALICE_UID,
      transactionCode: "EXP-20261212-8888",
      type: "EXPENSE",
      amountPaise: 1000,
      categoryId: "exp_food",
      categoryName: "Food",
      paymentMode: "CASH",
      dateKey: "2026-12-12",
      timeText: "12:00",
      timestampMillis: Date.now(),
      remark: "",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Valid Cash <-> Bank transfer create
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_transfer").set({
      userId: ALICE_UID,
      transactionCode: "TRF-20261212-5555",
      type: "TRANSFER",
      amountPaise: 200000,
      categoryId: "transfer_bank_to_cash",
      categoryName: "બેંક → રોકડ (ઉપાડ)",
      paymentMode: "BANK_TRANSFER",
      dateKey: "2026-12-12",
      timeText: "13:00",
      timestampMillis: Date.now() - 1000,
      remark: "ATM withdrawal",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid delete
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").delete()
  );
});

test("Categories: Kotlin-aligned create, update, and delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("categories").doc("exp_petrol").set({
      userId: ALICE_UID,
      name: "પેટ્રોલ (Petrol)",
      type: "EXPENSE",
      iconKey: "petrol",
      colorHex: 0xFFEA580C,
      systemDefault: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("categories").doc("exp_petrol").update({
      name: "પેટ્રોલ અને ડીઝલ",
      type: "EXPENSE",
      iconKey: "petrol",
      colorHex: 0xFFDC2626,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("categories").doc("exp_petrol").delete()
  );
});

test("SavingsTargets & SavingsEntries: Kotlin-aligned CRUD", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("savingsTargets").doc("2026-12").set({
      userId: ALICE_UID,
      yearMonth: "2026-12",
      targetAmountPaise: 1500000,
      note: "ડિસેમ્બર બચત લક્ષ્ય",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("savingsTargets").doc("2026-12").update({
      targetAmountPaise: 2000000,
      note: "વધારેલ લક્ષ્ય",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("savingsEntries").doc("sav_1").set({
      userId: ALICE_UID,
      title: "SIP રોકાણ",
      amountPaise: 500000,
      dateKey: "2026-12-12",
      timestampMillis: Date.now() - 2000,
      note: "Monthly SIP",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("savingsEntries").doc("sav_1").delete()
  );
});

test("DebtEntries: Kotlin-aligned CRUD, partial settlement, and invalid payload rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("debtEntries").doc("debt_1").set({
      userId: ALICE_UID,
      type: "PAYABLE",
      personName: "રમેશભાઈ",
      amountPaise: 500000,
      paidPaise: 0,
      status: "PENDING",
      dateKey: "2026-12-15",
      dueDateKey: "2026-12-30",
      timestampMillis: Date.now() - 5000,
      note: "ઉધાર લીધેલ",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("debtEntries").doc("debt_2").set({
      userId: ALICE_UID,
      type: "RECEIVABLE",
      personName: "મહેશભાઈ",
      amountPaise: 300000,
      paidPaise: 100000,
      status: "PENDING",
      dateKey: "2026-12-15",
      dueDateKey: "",
      timestampMillis: Date.now() - 3000,
      note: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid list (matches Kotlin ordered query)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("debtEntries")
      .orderBy("timestampMillis", "desc")
      .get()
  );

  // Cross-user read/write blocked
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("debtEntries").doc("debt_1").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("debtEntries").doc("debt_1").update({
      paidPaise: 500000,
      status: "SETTLED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Partial settlement update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("debtEntries").doc("debt_1").update({
      paidPaise: 200000,
      status: "PENDING",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject paidPaise > amountPaise
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("debtEntries").doc("debt_1").update({
      paidPaise: 600000,
      status: "SETTLED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field 'id'
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("debtEntries").doc("debt_bad").set({
      id: "debt_bad",
      userId: ALICE_UID,
      type: "PAYABLE",
      personName: "ટેસ્ટ",
      amountPaise: 1000,
      paidPaise: 0,
      status: "PENDING",
      dateKey: "2026-12-15",
      dueDateKey: "",
      timestampMillis: Date.now() - 1000,
      note: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("debtEntries").doc("debt_1").delete()
  );
});

test("Notes: Kotlin-aligned CRUD, reminder updates, cross-user denial, and invalid payload rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const reminderTime = Date.now() + 3600000;

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").set({
      userId: ALICE_UID,
      title: "લાઇટ બિલ ભરવાનું",
      content: "૧૮ તારીખ પહેલાં ઓનલાઇન બિલ ભરવું",
      pinned: true,
      completed: false,
      reminderEnabled: true,
      reminderAtMillis: reminderTime,
      reminderDateKey: "2026-12-18",
      reminderTimeText: "10:00",
      updatedMillis: Date.now() - 5000,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Ordered query parity
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes")
      .orderBy("updatedMillis", "desc")
      .get()
  );

  // Cross-user isolation
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").update({
      completed: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Valid partial update (toggle completed / update reminder)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").update({
      title: "લાઇટ બિલ ભરવાનું",
      content: "ભરાઈ ગયું",
      pinned: true,
      completed: true,
      reminderEnabled: false,
      reminderAtMillis: 0,
      reminderDateKey: "",
      reminderTimeText: "",
      updatedMillis: Date.now() - 1000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject empty title
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_bad").set({
      userId: ALICE_UID,
      title: "",
      content: "Body",
      pinned: false,
      completed: false,
      reminderEnabled: false,
      reminderAtMillis: 0,
      reminderDateKey: "",
      reminderTimeText: "",
      updatedMillis: Date.now() - 1000,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject ghost field 'id'
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_ghost").set({
      id: "note_ghost",
      userId: ALICE_UID,
      title: "Ghost",
      content: "",
      pinned: false,
      completed: false,
      reminderEnabled: false,
      reminderAtMillis: 0,
      reminderDateKey: "",
      reminderTimeText: "",
      updatedMillis: Date.now() - 1000,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").delete()
  );
});

test("Tasks: Kotlin-aligned CRUD, ordered query parity, cross-user denial, and invalid payload rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const dueAt = Date.now() + 7200000;

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").set({
      userId: ALICE_UID,
      title: "બેંકમાં ચેક જમા કરાવવો",
      description: "બપોરે 3 વાગ્યા પહેલાં HDFC બ્રાન્ચમાં જવું",
      priority: "HIGH",
      completed: false,
      dueDateKey: "2026-12-22",
      dueTimeText: "14:30",
      dueAtMillis: dueAt,
      reminderEnabled: true,
      updatedMillis: Date.now() - 5000,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Ordered query parity (matches Kotlin observeTasks)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks")
      .orderBy("dueAtMillis", "asc")
      .get()
  );

  // Cross-user isolation
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").update({
      completed: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Valid partial update (mark completed)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").update({
      title: "બેંકમાં ચેક જમા કરાવવો",
      description: "જમા થઈ ગયો",
      priority: "MEDIUM",
      completed: true,
      dueDateKey: "2026-12-22",
      dueTimeText: "14:30",
      dueAtMillis: dueAt,
      reminderEnabled: false,
      updatedMillis: Date.now() - 1000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject invalid priority
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_bad_prio").set({
      userId: ALICE_UID,
      title: "Invalid Priority",
      description: "",
      priority: "URGENT",
      completed: false,
      dueDateKey: "2026-12-22",
      dueTimeText: "10:00",
      dueAtMillis: dueAt,
      reminderEnabled: true,
      updatedMillis: Date.now() - 1000,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject empty dueDateKey or ghost field 'id'
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_ghost").set({
      id: "task_ghost",
      userId: ALICE_UID,
      title: "Ghost",
      description: "",
      priority: "LOW",
      completed: false,
      dueDateKey: "2026-12-22",
      dueTimeText: "10:00",
      dueAtMillis: dueAt,
      reminderEnabled: true,
      updatedMillis: Date.now() - 1000,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid daily repeating task create and update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_daily").set({
      userId: ALICE_UID,
      title: "સવારે પાણી પીવું",
      description: "દરરોજ સવારે 8 વાગ્યે યાદ અપાવવું",
      priority: "MEDIUM",
      completed: false,
      dueDateKey: "2026-12-22",
      dueTimeText: "08:00",
      dueAtMillis: dueAt,
      reminderEnabled: true,
      repeatDaily: true,
      updatedMillis: Date.now() - 2000,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_daily").update({
      repeatDaily: false,
      updatedMillis: Date.now() - 1000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject non-boolean repeatDaily
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_bad_repeat").set({
      userId: ALICE_UID,
      title: "Bad Repeat",
      description: "",
      priority: "LOW",
      completed: false,
      dueDateKey: "2026-12-22",
      dueTimeText: "10:00",
      dueAtMillis: dueAt,
      reminderEnabled: true,
      repeatDaily: "daily",
      updatedMillis: Date.now() - 1000,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").delete()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_daily").delete()
  );
});
