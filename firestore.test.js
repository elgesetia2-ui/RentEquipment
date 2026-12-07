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

test("Unauthenticated user cannot read or write any user workspace data", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("products").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("products")
      .doc("prod_1")
      .set({
        userId: ALICE_UID,
        name: "Sleeping Bag",
        forRent: true,
        forSale: false,
        rentPrice: 4000,
        rentUnit: "Hari",
        salePrice: 0,
        useStock: true,
        stock: 1,
        available: true,
        createdAt: new Date(Date.now() - 1000),
        updatedAt: new Date(Date.now() - 1000),
      })
  );
});

test("Owner can create and update BusinessProfile; cross-user access and ghost fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      businessName: "Garasi Outdoor Solo",
      businessCategory: "Olahraga dan Outdoor",
      phone: "62816243209",
      city: "Kota Surakarta, Jawa Tengah",
      address: "UMS Surakarta",
      defaultRentalUnit: "Hari",
      activePaymentMethods: ["Tunai", "QRIS", "Transfer"],
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      businessName: "Garasi Outdoor Cabang 2",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject cross-user read & write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      businessName: "Hacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can manage categories, products, customers, and employees with Kotlin-aligned payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // Category
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("categories").doc("cat_1").set({
      userId: ALICE_UID,
      name: "Sleeping Bag",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Product (no 'id' field in body!)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("products").doc("prod_1").set({
      userId: ALICE_UID,
      name: "Sleping Bag Polar",
      categoryId: "cat_1",
      categoryName: "Sleeping Bag",
      forRent: true,
      forSale: false,
      rentPrice: 4000,
      rentUnit: "Hari",
      salePrice: 0,
      description: "",
      useStock: true,
      stock: 1,
      available: true,
      imageKey: "gear_sleeping_bag",
      packagePrices: [{ duration: 2, unit: "Hari", price: 7000 }],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject product with forbidden 'id' field in payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("products").doc("prod_2").set({
      id: "prod_2",
      userId: ALICE_UID,
      name: "Illegal ID Field",
      forRent: true,
      forSale: false,
      rentPrice: 5000,
      rentUnit: "Hari",
      salePrice: 0,
      useStock: true,
      stock: 2,
      available: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject future timestamp tampering
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("categories").doc("cat_future").set({
      userId: ALICE_UID,
      name: "Future",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Customer
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("customers").doc("cust_1").set({
      userId: ALICE_UID,
      name: "Naufal",
      phone: "6285712479999",
      address: "Solo",
      notes: "",
      points: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Employee
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("employees").doc("emp_1").set({
      userId: ALICE_UID,
      name: "Garasi",
      phone: "0816243209",
      role: "Kasir",
      permissions: ["cat_view", "prod_view", "trx_view", "trx_add"],
      accessCodeHash: "e3b0c44298fc1c149afbf4c8996fb924",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Subcollection list queries succeed for owner and fail for another user
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("products").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("products").get()
  );

  // Extended Promo with minTransaction & followerRequirement succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("promos").doc("promo_1").set({
      userId: ALICE_UID,
      code: "KONTEN10",
      name: "Promo Konten 10%",
      discountType: "Persentase",
      discountValue: 10,
      minTransaction: 180000,
      followerRequirement: "1K-10K",
      appliesTo: "Konten Saja",
      description: "Upload story tag toko",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // BusinessProfile extended fields update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      businessName: "Garasi Outdoor Solo",
      qrisName: "Garasi QRIS",
      pointsMinRedeem: 100,
      pointsValidityDays: 90,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Transactions enforce schema, immutable fields, and terminal state lock when Dibatalkan", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("trx_1").set({
      userId: ALICE_UID,
      receiptNumber: "TRX/261127/00001",
      saleOnly: false,
      customTimeEnabled: false,
      startMillis: Date.now() - 3600000,
      endMillis: Date.now() + 86400000,
      durationValue: 1,
      rentUnit: "Hari",
      customerId: "cust_1",
      customerName: "Naufal",
      customerPhone: "6285712479999",
      deliveryEnabled: false,
      paymentStatus: "Sebagian",
      transactionStatus: "Aktif",
      paymentMethod: "Tunai",
      paidAmount: 4000,
      cashbookId: "cb_1",
      cashbookName: "Kas Utama",
      collateralUri: "",
      collateralName: "KTP Asli",
      notes: "",
      promoCode: "MEMBER5",
      discountEnabled: false,
      discountType: "Nominal",
      discountValue: 0,
      subtotal: 8000,
      discountAmount: 0,
      totalAmount: 8000,
      items: [
        {
          productId: "prod_1",
          productName: "Headlamp Baterai",
          unitPrice: 2000,
          quantity: 1,
          durationValue: 1,
          rentUnit: "Hari",
          discountAmount: 0,
          notes: "",
          lineTotal: 2000,
          imageKey: "gear_headlamp",
        },
      ],
      extraFees: [],
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update to Lunas succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("trx_1").update({
      paymentStatus: "Lunas",
      paidAmount: 8000,
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Mutating createdAt must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("trx_1").update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Transition to terminal Dibatalkan succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("trx_1").update({
      transactionStatus: "Dibatalkan",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Further updates after Dibatalkan must fail (terminal state lock)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("trx_1").update({
      transactionStatus: "Aktif",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Google sign-in initial workspace seed and all subcollection list queries succeed for owner", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Simulate RentCampRepository.ensureInitialWorkspaceSeeded() batch write
  const batch = aliceDb.batch();
  batch.set(aliceDb.collection("users").doc(ALICE_UID), {
    userId: ALICE_UID,
    ownerAdminId: "primary_admin",
    ownerEmail: "elgesetia2@gmail.com",
    ownerName: "Pemilik",
    businessName: "Usaha Saya",
    businessCategory: "",
    phone: "",
    city: "",
    address: "",
    defaultRentalUnit: "Hari",
    cashbookRequired: false,
    defaultCashbookId: "",
    qrisUri: "",
    qrisName: "",
    businessLogoUri: "",
    receiptBannerUri: "",
    activePaymentMethods: ["Tunai", "QRIS", "Transfer"],
    bankAccounts: [],
    walletAccounts: [],
    rewardTiers: [],
    receiptCustomPrefix: "TRX",
    receiptNote: "",
    receiptFooterMessage: "Terima Kasih Telah Menjadi Bagian Kami :)",
    receiptHideLogo: false,
    receiptHideBusinessName: false,
    receiptHideAddress: false,
    receiptHideCashier: false,
    receiptHideCustomerName: false,
    receiptShowCustomerPhone: true,
    receiptLanguage: "Bahasa Indonesia",
    receiptNumberFormat: "Default",
    invoiceLogoUri: "",
    invoiceNote: "",
    invoiceHideLogo: false,
    invoiceHideBusinessName: false,
    invoiceHideAddress: false,
    invoiceHideCustomerName: false,
    invoiceShowCustomerPhone: false,
    invoiceShowPaidStamp: true,
    printerName: "",
    printerPaperWidth: "58mm",
    pointsEnabled: false,
    pointsPerRupiah: 10000,
    pointsMinRedeem: 100,
    pointsValidityDays: 90,
    operatingHours: "08:00 - 21:00 WIB",
    reminderHoursBefore: 3,
    reminderMessage: "Halo Kak {nama}",
    seededDemoData: true,
    seededDefaultPackages: true,
    createdAt: now,
    updatedAt: now,
  });

  batch.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("admins").doc("primary_admin"),
    {
      userId: ALICE_UID,
      name: "Admin / Pemilik",
      email: "elgesetia2@gmail.com",
      phone: "",
      passwordHash: "",
      primaryWorkspaceId: "default",
      createdAt: now,
      updatedAt: now,
    }
  );
  await assertSucceeds(batch.commit());

  // All 10 subcollection list queries observed in RentTapViewModel must succeed
  const subcollections = [
    "admins",
    "categories",
    "products",
    "packages",
    "customers",
    "employees",
    "promos",
    "cashbooks",
    "cashEntries",
    "transactions",
  ];
  for (const col of subcollections) {
    await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection(col).get());
    await assertFails(bobDb.collection("users").doc(ALICE_UID).collection(col).get());
  }
});

test("Registered active employee with verified Google email can access owner workspace; admins & employee mutations remain owner-only", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "owner@gmail.com",
    email_verified: true,
  }).firestore();
  const empUid = "emp_kasir_789";
  const empEmail = "kasir.toko@gmail.com";
  const empDb = testEnv.authenticatedContext(empUid, {
    email: empEmail,
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "stranger@gmail.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 2000);

  // Seed owner profile, admin, product, and employee + employeeDirectory
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      ownerAdminId: "primary_admin",
      ownerEmail: "owner@gmail.com",
      businessName: "Garasi Outdoor",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("admins").doc("primary_admin").set({
      userId: ALICE_UID,
      name: "Pemilik",
      email: "owner@gmail.com",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("employees").doc("emp_kasir").set({
      userId: ALICE_UID,
      name: "Budi Kasir",
      phone: "08123456789",
      email: empEmail,
      role: "Kasir",
      permissions: ["dashboard_view", "trx_view", "trx_add"],
      accessCodeHash: "hash123",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("employeeDirectory").doc(empEmail).set({
      ownerUid: ALICE_UID,
      employeeId: "emp_kasir",
      email: empEmail,
      name: "Budi Kasir",
      role: "Kasir",
      active: true,
      updatedAt: now,
    })
  );

  // Employee and other owners can get directory doc to check uniqueness/lookup; listing is forbidden
  await assertSucceeds(empDb.collection("employeeDirectory").doc(empEmail).get());
  await assertSucceeds(bobDb.collection("employeeDirectory").doc(empEmail).get());
  await assertFails(bobDb.collection("employeeDirectory").doc(empEmail).update({ active: false }));
  await assertFails(empDb.collection("employeeDirectory").get());

  // Active employee can read owner's workspace, products, and employees list, and create a product
  await assertSucceeds(empDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(empDb.collection("users").doc(ALICE_UID).collection("products").get());
  await assertSucceeds(empDb.collection("users").doc(ALICE_UID).collection("employees").get());
  await assertSucceeds(
    empDb.collection("users").doc(ALICE_UID).collection("products").doc("prod_emp").set({
      userId: ALICE_UID,
      name: "Matras Angin",
      forRent: true,
      forSale: false,
      rentPrice: 15000,
      rentUnit: "Hari",
      salePrice: 0,
      useStock: true,
      stock: 5,
      available: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Employee CANNOT read or write admins, CANNOT modify employees/directory, and CANNOT tamper ownerEmail
  await assertFails(empDb.collection("users").doc(ALICE_UID).collection("admins").get());
  await assertFails(
    empDb.collection("users").doc(ALICE_UID).collection("employees").doc("emp_kasir").update({
      role: "Admin",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    empDb.collection("users").doc(ALICE_UID).update({
      ownerEmail: empEmail,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Stranger (Bob) still denied across everything
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("products").get());

  // When owner deactivates employee in directory, employee access is immediately revoked
  await assertSucceeds(
    aliceDb.collection("employeeDirectory").doc(empEmail).update({
      active: false,
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(empDb.collection("users").doc(ALICE_UID).get());
  await assertFails(empDb.collection("users").doc(ALICE_UID).collection("products").get());
});


