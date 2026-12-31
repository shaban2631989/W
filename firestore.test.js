const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_owner_123";
const BOB_UID = "bob_other_456";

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any poultry POS collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).collection("products").get());
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("products").doc("prod_1").set({
      name: "فراخ بيضاء",
      category: "WHITE",
      retailPricePerKg: 92,
      wholesalePricePerKg: 84,
      costPerKg: 79,
      stockBirds: 100,
      stockKg: 200,
      lowStockBirds: 15,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can manage products, settings, and cross-user access is denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("settings").doc("store").set({
      storeName: "محل الأمانة للدواجن",
      phone: "01000000000",
      currency: "ج.م",
      defaultCrateWeightKg: 5.5,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("products").doc("prod_white").set({
      name: "فراخ بيضاء",
      category: "WHITE",
      retailPricePerKg: 95,
      wholesalePricePerKg: 86,
      costPerKg: 80,
      stockBirds: 120,
      stockKg: 264.5,
      lowStockBirds: 20,
      notes: "",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("products").doc("prod_bad").set({
      id: "prod_bad",
      name: "فراخ ساسو",
      category: "SASSO",
      retailPricePerKg: 110,
      wholesalePricePerKg: 102,
      costPerKg: 94,
      stockBirds: 50,
      stockKg: 100,
      lowStockBirds: 10,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Bob cannot list, read, or update Alice's products
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("products").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("products").doc("prod_white").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("products").doc("prod_white").update({
      retailPricePerKg: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Owner partial update succeeds; future timestamp fails
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("products").doc("prod_white").update({
      stockBirds: 110,
      stockKg: 242.5,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("products").doc("prod_white").update({
      stockBirds: 100,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Invoice lifecycle enforces creation schema and terminal VOIDED state lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 10000);
  const invRef = aliceDb.collection("users").doc(ALICE_UID).collection("invoices").doc("inv_001");

  await assertSucceeds(
    invRef.set({
      invoiceNumber: "INV-261227-001",
      saleType: "WHOLESALE",
      customerId: "cust_1",
      customerName: "تاجر السلام",
      paymentMethod: "CREDIT",
      status: "COMPLETED",
      items: [
        {
          productId: "prod_white",
          productName: "فراخ بيضاء",
          birdCount: 40,
          crateCount: 4,
          tarePerCrateKg: 5.5,
          grossWeightKg: 110,
          tareWeightKg: 22,
          netWeightKg: 88,
          pricePerKg: 86,
          costPerKg: 80,
          lineTotal: 7568,
        },
      ],
      totalBirds: 40,
      totalGrossKg: 110,
      totalTareKg: 22,
      totalNetKg: 88,
      subtotal: 7568,
      discount: 68,
      totalAmount: 7500,
      paidAmount: 2500,
      remainingAmount: 5000,
      previousDebt: 1500,
      oldDebtPaid: 0,
      estimatedCost: 7040,
      notes: "توصيل صباحاً",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Negative previousDebt is valid when customer/supplier has credit ("له عندنا")
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("invoices").doc("inv_purchase_1").set({
      invoiceNumber: "PUR-261227-001",
      invoiceKind: "PURCHASE",
      saleType: "WHOLESALE",
      customerId: "sup_1",
      customerName: "مزرعة البركة",
      paymentMethod: "CREDIT",
      status: "COMPLETED",
      items: [{ productId: "p1", productName: "بيضاء", birdCount: 100, netWeightKg: 210, pricePerKg: 78, costPerKg: 78, lineTotal: 16380 }],
      totalBirds: 100,
      totalGrossKg: 210,
      totalTareKg: 0,
      totalNetKg: 210,
      subtotal: 16380,
      discount: 0,
      totalAmount: 16380,
      paidAmount: 10000,
      remainingAmount: 6380,
      previousDebt: -2000,
      oldDebtPaid: 0,
      estimatedCost: 16380,
      sellerUid: ALICE_UID,
      sellerName: "صاحب المحل",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject spoofing another sellerUid on create
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("invoices").doc("inv_spoof").set({
      invoiceNumber: "INV-261227-009",
      invoiceKind: "SALE",
      saleType: "WHOLESALE",
      customerName: "تاجر السلام",
      paymentMethod: "CASH",
      status: "COMPLETED",
      items: [{ productId: "p1", productName: "بيضاء", birdCount: 5, netWeightKg: 10, pricePerKg: 90, lineTotal: 900 }],
      totalBirds: 5,
      totalGrossKg: 10,
      totalTareKg: 0,
      totalNetKg: 10,
      subtotal: 900,
      discount: 0,
      totalAmount: 900,
      paidAmount: 900,
      remainingAmount: 0,
      estimatedCost: 700,
      sellerUid: BOB_UID,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject negative oldDebtPaid
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("invoices").doc("inv_bad_old_paid").set({
      invoiceNumber: "INV-261227-003",
      saleType: "WHOLESALE",
      customerName: "تاجر السلام",
      paymentMethod: "CASH",
      status: "COMPLETED",
      items: [{ productId: "p1", productName: "بيضاء", birdCount: 5, netWeightKg: 10, pricePerKg: 90, lineTotal: 900 }],
      totalBirds: 5,
      totalGrossKg: 10,
      totalTareKg: 0,
      totalNetKg: 10,
      subtotal: 900,
      discount: 0,
      totalAmount: 900,
      paidAmount: 900,
      remainingAmount: 0,
      previousDebt: 500,
      oldDebtPaid: -10,
      estimatedCost: 700,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Can void a COMPLETED invoice
  await assertSucceeds(
    invRef.update({
      status: "VOIDED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cannot update or delete once VOIDED
  await assertFails(
    invRef.update({
      status: "COMPLETED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(invRef.delete());
});

test("Customers, payments, expenses, and backup logs enforce ownership and append-only audit", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("customers").doc("cust_1").set({
      name: "أبو أحمد تاجر الجملة",
      phone: "01012345678",
      customerType: "WHOLESALE",
      debtBalance: 5000,
      totalPurchases: 25000,
      notes: "",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("customers").doc("cust_1").update({
      debtBalance: -1200,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  const payRef = aliceDb.collection("users").doc(ALICE_UID).collection("payments").doc("pay_1");
  await assertSucceeds(
    payRef.set({
      customerId: "cust_1",
      customerName: "أبو أحمد تاجر الجملة",
      amount: 2000,
      paymentMethod: "CASH",
      sellerUid: ALICE_UID,
      sellerName: "صاحب المحل",
      notes: "دفعة على الحساب",
      createdAt: past,
    })
  );
  await assertFails(payRef.update({ amount: 500 }));
  await assertFails(payRef.delete());

  const logRef = aliceDb.collection("users").doc(ALICE_UID).collection("backup_logs").doc("log_1");
  await assertSucceeds(
    logRef.set({
      channel: "LOCAL",
      status: "SUCCESS",
      triggerEvent: "نسخ محلي تلقائي",
      summary: "تم حفظ نسخة محلية JSON",
      createdAt: past,
    })
  );
  await assertFails(logRef.delete());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("customers").doc("sup_1").set({
      name: "مزرعة البركة",
      phone: "01099887766",
      customerType: "SUPPLIER",
      debtBalance: -4000,
      totalPurchases: 12000,
      notes: "مورد فراخ بيضاء",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("payments").doc("pay_sup_1").set({
      customerId: "sup_1",
      customerName: "مزرعة البركة",
      amount: 1500,
      paymentMethod: "TRANSFER",
      paymentKind: "SUPPLIER_PAYOUT",
      sellerUid: ALICE_UID,
      sellerName: "صاحب المحل",
      notes: "دفعة للمورد",
      createdAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("expenses").doc("exp_1").set({
      title: "نافق: فراخ بيضاء",
      category: "MORTALITY",
      amount: 320,
      mortalityBirds: 2,
      mortalityKg: 4,
      sellerUid: ALICE_UID,
      sellerName: "صاحب المحل",
      notes: "حرارة عالية",
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Multi-phone team invite and authorized seller synchronization rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const carolDb = testEnv.authenticatedContext("carol_stranger_789").firestore();
  const past = new Date(Date.now() - 5000);
  const CODE = "CHICK99A";

  // Bob cannot create a store invite on Alice's behalf
  await assertFails(
    bobDb.collection("store_invites").doc(CODE).set({
      ownerUid: ALICE_UID,
      storeName: "محل الأمانة",
      inviteCode: CODE,
      active: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Alice creates store settings & active invite
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("settings").doc("store").set({
      storeName: "محل الأمانة للدواجن",
      currency: "ج.م",
      defaultCrateWeightKg: 5.5,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("store_invites").doc(CODE).set({
      ownerUid: ALICE_UID,
      ownerName: "أحمد",
      storeName: "محل الأمانة للدواجن",
      inviteCode: CODE,
      active: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Unauthorized seller cannot join with invalid code or spoofed role OWNER
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("members").doc(BOB_UID).set({
      uid: BOB_UID,
      displayName: "بائع ١",
      role: "OWNER",
      inviteCode: CODE,
      active: true,
      joinedAt: past,
    })
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("members").doc(BOB_UID).set({
      uid: BOB_UID,
      displayName: "بائع ١",
      role: "SELLER",
      inviteCode: "WRONGCODE",
      active: true,
      joinedAt: past,
    })
  );

  // Bob joins with valid invite code
  await assertSucceeds(
    bobDb.collection("users").doc(ALICE_UID).collection("members").doc(BOB_UID).set({
      uid: BOB_UID,
      displayName: "بائع ١",
      email: "bob@example.com",
      role: "SELLER",
      inviteCode: CODE,
      active: true,
      joinedAt: past,
    })
  );

  // Bob can now read settings, add products/customers, and create invoices under Alice's workspace
  await assertSucceeds(
    bobDb.collection("users").doc(ALICE_UID).collection("settings").doc("store").get()
  );
  // Bob cannot modify Alice's store settings
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("settings").doc("store").update({
      storeName: "تغيير غير مصرح",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    bobDb.collection("users").doc(ALICE_UID).collection("invoices").doc("inv_bob_1").set({
      invoiceNumber: "INV-261227-101",
      invoiceKind: "SALE",
      saleType: "RETAIL",
      customerName: "عميل نقدي",
      paymentMethod: "CASH",
      status: "COMPLETED",
      items: [{ productId: "p1", productName: "بيضاء", birdCount: 2, netWeightKg: 4, pricePerKg: 95, lineTotal: 380 }],
      totalBirds: 2,
      totalGrossKg: 4,
      totalTareKg: 0,
      totalNetKg: 4,
      subtotal: 380,
      discount: 0,
      totalAmount: 380,
      paidAmount: 380,
      remainingAmount: 0,
      estimatedCost: 310,
      sellerUid: BOB_UID,
      sellerName: "بائع ١",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Carol (not a member) is still denied
  await assertFails(carolDb.collection("users").doc(ALICE_UID).collection("invoices").get());

  // Owner Alice can remove Bob; afterward Bob loses access
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("members").doc(BOB_UID).delete()
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("invoices").get());
});

test("Team member granular permissions, self-escalation guard, and suspension enforcement", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 10000);
  const CODE = "TEAM77XY";

  await assertSucceeds(
    aliceDb.collection("store_invites").doc(CODE).set({
      ownerUid: ALICE_UID,
      storeName: "محل النور للدواجن",
      inviteCode: CODE,
      active: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Seed a product under Alice's store
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("products").doc("prod_1").set({
      name: "فراخ بيضاء",
      category: "WHITE",
      retailPricePerKg: 95,
      wholesalePricePerKg: 88,
      costPerKg: 80,
      stockBirds: 50,
      stockKg: 100,
      lowStockBirds: 10,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Joining seller cannot self-assign custom permissions on create
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("members").doc(BOB_UID).set({
      uid: BOB_UID,
      displayName: "بائع ذكي",
      role: "SELLER",
      inviteCode: CODE,
      active: true,
      canEditInvoices: true,
      canManageProducts: true,
      joinedAt: past,
    })
  );

  // Bob joins normally
  const bobMemberRef = aliceDb.collection("users").doc(ALICE_UID).collection("members").doc(BOB_UID);
  await assertSucceeds(
    bobDb.collection("users").doc(ALICE_UID).collection("members").doc(BOB_UID).set({
      uid: BOB_UID,
      displayName: "بائع ١",
      email: "bob@example.com",
      role: "SELLER",
      inviteCode: CODE,
      active: true,
      joinedAt: past,
    })
  );

  // Bob cannot modify his own permissions
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("members").doc(BOB_UID).update({
      role: "MANAGER",
      canManageProducts: true,
    })
  );

  // Owner updates Bob to restricted SELLER (canSell=true, canManageProducts=false, canManageExpenses=false)
  await assertSucceeds(
    bobMemberRef.update({
      role: "SELLER",
      active: true,
      canSell: true,
      canEditInvoices: false,
      canManageProducts: false,
      canManageCustomers: true,
      canManageExpenses: false,
      canCollectPayments: true,
      canViewReports: false,
      requireManagerBiometric: true,
    })
  );

  // Restricted seller CAN decrement stock during a sale
  await assertSucceeds(
    bobDb.collection("users").doc(ALICE_UID).collection("products").doc("prod_1").update({
      stockBirds: 48,
      stockKg: 96,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Restricted seller CANNOT change product price or create expenses
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("products").doc("prod_1").update({
      retailPricePerKg: 50,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("expenses").doc("exp_bob").set({
      title: "مصروف غير مصرح",
      category: "OTHER",
      amount: 100,
      mortalityBirds: 0,
      mortalityKg: 0,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Owner downgrades Bob to VIEWER (read-only)
  await assertSucceeds(
    bobMemberRef.update({
      role: "VIEWER",
      canSell: false,
      canEditInvoices: false,
      canManageProducts: false,
      canManageCustomers: false,
      canManageExpenses: false,
      canCollectPayments: false,
      canViewReports: true,
    })
  );
  await assertSucceeds(bobDb.collection("users").doc(ALICE_UID).collection("products").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("products").doc("prod_1").update({
      stockBirds: 47,
      stockKg: 94,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Owner suspends Bob (active = false); Bob loses read access to store data, can still read own member doc
  await assertSucceeds(bobMemberRef.update({ active: false }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("products").get());
  await assertSucceeds(bobDb.collection("users").doc(ALICE_UID).collection("members").doc(BOB_UID).get());
});

