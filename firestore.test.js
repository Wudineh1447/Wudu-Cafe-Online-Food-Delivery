const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const CUSTOMER_UID = "customer_123";
const OTHER_CUSTOMER_UID = "customer_999";
const RIDER_UID = "rider_456";
const ADMIN_EMAIL = "wudinehlakew@gmail.com";
const ADMIN_UID = "admin_owner_001";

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

test("Unauthenticated users cannot read or write any Wudu Cafe collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("products").where("active", "==", true).get());
  await assertFails(unauthDb.collection("orders").where("customerId", "==", CUSTOMER_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(CUSTOMER_UID).set({
      userId: CUSTOMER_UID,
      displayName: "Guest",
      email: "guest@example.com",
      phone: "0911000000",
      role: "CUSTOMER",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Customer profile prevents role self-escalation and protects PII", async () => {
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID, {
    email: "abebe@example.com",
    email_verified: true,
  }).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_CUSTOMER_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Self-escalation to ADMIN must fail
  await assertFails(
    custDb.collection("users").doc(CUSTOMER_UID).set({
      userId: CUSTOMER_UID,
      displayName: "Abebe",
      email: "abebe@example.com",
      phone: "0911223344",
      role: "ADMIN",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid CUSTOMER creation succeeds
  await assertSucceeds(
    custDb.collection("users").doc(CUSTOMER_UID).set({
      userId: CUSTOMER_UID,
      displayName: "Abebe",
      email: "abebe@example.com",
      phone: "0911223344",
      role: "CUSTOMER",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Other customer cannot read Abebe's profile or addresses
  await assertFails(otherDb.collection("users").doc(CUSTOMER_UID).get());
  await assertFails(otherDb.collection("users").doc(CUSTOMER_UID).collection("addresses").get());
});

test("Connected Order Lifecycle: Customer creates -> Admin confirms & marks Ready -> Rider picks up & delivers", async () => {
  const now = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("delivery_personnel").doc(RIDER_UID).set({
      riderId: RIDER_UID,
      name: "Dawit Rider",
      phone: "0912345678",
      vehicleType: "MOTORCYCLE",
      plateNumber: "AA-3-4512",
      dutyStatus: "AVAILABLE",
      activeDeliveriesCount: 0,
      totalCompletedDeliveries: 12,
      approved: true,
      createdAt: now,
      updatedAt: now,
    });
  });

  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_CUSTOMER_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const riderDb = testEnv.authenticatedContext(RIDER_UID).firestore();

  const orderId = "order_1001";
  const orderPayload = {
    orderNumber: "WUDU-1001",
    customerId: CUSTOMER_UID,
    customerName: "Abebe Kebede",
    customerPhone: "0911223344",
    deliveryAddressLabel: "Home",
    deliverySubCity: "Bole",
    deliveryStreetDetails: "Cameroon St, Bldg 4",
    deliveryLandmark: "Near Edna Mall",
    items: [
      {
        productId: "prod_jebena",
        productName: "Jebena Buna",
        unitPriceEtb: 85.0,
        quantity: 2,
        lineTotalEtb: 170.0,
        notes: "Extra cardamom",
      },
    ],
    subtotalEtb: 170.0,
    deliveryFeeEtb: 40.0,
    discountEtb: 0.0,
    promoCode: "",
    totalEtb: 210.0,
    paymentMethod: "TELEBIRR",
    paymentReference: "TB-98431204",
    paymentStatus: "PENDING_VERIFICATION",
    status: "PENDING",
    riderId: "",
    riderName: "",
    riderVehicle: "",
    eligibleRiderUids: [],
    notes: "Call on arrival",
    reviewed: false,
    createdAt: now,
    updatedAt: now,
  };

  // Customer creates order
  await assertSucceeds(custDb.collection("orders").doc(orderId).set(orderPayload));

  // Unfiltered list or another customer reading order fails
  await assertFails(otherDb.collection("orders").doc(orderId).get());
  await assertFails(custDb.collection("orders").get());

  // Customer filtered query succeeds
  await assertSucceeds(custDb.collection("orders").where("customerId", "==", CUSTOMER_UID).get());

  // Admin verifies payment & advances to READY_FOR_PICKUP with eligibleRiderUids
  await assertSucceeds(
    adminDb.collection("orders").doc(orderId).update({
      paymentStatus: "VERIFIED",
      status: "READY_FOR_PICKUP",
      eligibleRiderUids: [RIDER_UID],
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Rider lists available pickups via aligned query
  await assertSucceeds(
    riderDb
      .collection("orders")
      .where("status", "==", "READY_FOR_PICKUP")
      .where("eligibleRiderUids", "array-contains", RIDER_UID)
      .get()
  );

  // Rider picks up order -> OUT_FOR_DELIVERY
  await assertSucceeds(
    riderDb.collection("orders").doc(orderId).update({
      riderId: RIDER_UID,
      riderName: "Dawit Rider",
      riderVehicle: "Motorcycle",
      status: "OUT_FOR_DELIVERY",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Rider delivers order -> DELIVERED
  await assertSucceeds(
    riderDb.collection("orders").doc(orderId).update({
      status: "DELIVERED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Terminal state lock: Rider cannot mutate DELIVERED order
  await assertFails(
    riderDb.collection("orders").doc(orderId).update({
      status: "CANCELLED",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Customer leaves review and marks order reviewed
  await assertSucceeds(
    custDb.collection("reviews").doc("rev_1001").set({
      orderId,
      customerId: CUSTOMER_UID,
      customerName: "Abebe Kebede",
      rating: 5,
      comment: "Fast delivery and hot buna!",
      createdAt: new Date(Date.now() - 100),
    })
  );
  await assertSucceeds(
    custDb.collection("orders").doc(orderId).update({
      reviewed: true,
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Email spoofing test: unverified admin email is rejected", async () => {
  const spoofDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(spoofDb.collection("orders").get());
  await assertFails(spoofDb.collection("admin_notifications").get());
});

test("Multi-role notifications: Customer, Rider, and Admin receive process alerts with zero-trust isolation", async () => {
  const now = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("delivery_personnel").doc(RIDER_UID).set({
      riderId: RIDER_UID,
      name: "Dawit Rider",
      phone: "0912345678",
      vehicleType: "MOTORCYCLE",
      plateNumber: "AA-3-4512",
      dutyStatus: "AVAILABLE",
      activeDeliveriesCount: 0,
      totalCompletedDeliveries: 12,
      approved: true,
      createdAt: now,
      updatedAt: now,
    });
  });

  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_CUSTOMER_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const riderDb = testEnv.authenticatedContext(RIDER_UID).firestore();

  const orderId = "order_2001";
  const batch = custDb.batch();
  batch.set(custDb.collection("orders").doc(orderId), {
    orderNumber: "WUDU-2001",
    customerId: CUSTOMER_UID,
    customerName: "Abebe Kebede",
    customerPhone: "0911223344",
    deliveryAddressLabel: "Home",
    deliverySubCity: "Bole",
    deliveryStreetDetails: "Cameroon St",
    deliveryLandmark: "",
    items: [{ productId: "p1", productName: "Buna", unitPriceEtb: 95.0, quantity: 1, lineTotalEtb: 95.0, notes: "" }],
    subtotalEtb: 95.0,
    deliveryFeeEtb: 45.0,
    discountEtb: 0.0,
    promoCode: "",
    totalEtb: 140.0,
    paymentMethod: "TELEBIRR",
    paymentReference: "TB-2001",
    paymentStatus: "PENDING_VERIFICATION",
    status: "PENDING",
    riderId: "",
    riderName: "",
    riderVehicle: "",
    eligibleRiderUids: [],
    notes: "",
    reviewed: false,
    createdAt: now,
    updatedAt: now,
  });
  batch.set(custDb.collection("users").doc(CUSTOMER_UID).collection("notifications").doc("n_cust_1"), {
    title: "Order WUDU-2001 Received",
    message: "Admin will confirm shortly.",
    orderId,
    orderStatus: "PENDING",
    targetPortal: "CUSTOMER",
    read: false,
    createdAt: now,
  });
  batch.set(custDb.collection("admin_notifications").doc("n_admin_1"), {
    title: "New Order WUDU-2001",
    message: "Abebe Kebede placed an order via Telebirr.",
    orderId,
    orderStatus: "PENDING",
    eventType: "ORDER_PLACED",
    senderId: CUSTOMER_UID,
    senderRole: "CUSTOMER",
    targetPortal: "ADMIN",
    read: false,
    createdAt: now,
  });
  await assertSucceeds(batch.commit());

  // Non-admin cannot read admin_notifications or spoof notifications for other users' orders
  await assertFails(custDb.collection("admin_notifications").get());
  await assertFails(riderDb.collection("admin_notifications").get());
  await assertFails(
    otherDb.collection("admin_notifications").doc("n_spoof").set({
      title: "Fake Alert",
      message: "Spoof",
      orderId,
      orderStatus: "PENDING",
      eventType: "ORDER_PLACED",
      senderId: OTHER_CUSTOMER_UID,
      senderRole: "CUSTOMER",
      targetPortal: "ADMIN",
      read: false,
      createdAt: now,
    })
  );

  // Admin can list and mark admin notification as read
  await assertSucceeds(adminDb.collection("admin_notifications").get());
  await assertSucceeds(adminDb.collection("admin_notifications").doc("n_admin_1").update({ read: true }));

  // Admin notifies Rider when order is READY_FOR_PICKUP
  await assertSucceeds(
    adminDb.collection("users").doc(RIDER_UID).collection("notifications").doc("n_rider_1").set({
      title: "New Pickup Ready: WUDU-2001",
      message: "Order ready for Bole delivery.",
      orderId,
      orderStatus: "READY_FOR_PICKUP",
      targetPortal: "RIDER",
      read: false,
      createdAt: now,
    })
  );

  // Rider reads own notification and notifies Admin on pickup
  await assertSucceeds(riderDb.collection("users").doc(RIDER_UID).collection("notifications").get());
  await assertSucceeds(
    riderDb.collection("admin_notifications").doc("n_admin_2").set({
      title: "Rider Picked Up WUDU-2001",
      message: "Dawit Rider is heading to Bole.",
      orderId,
      orderStatus: "OUT_FOR_DELIVERY",
      eventType: "ORDER_PICKED_UP",
      senderId: RIDER_UID,
      senderRole: "RIDER",
      targetPortal: "ADMIN",
      read: false,
      createdAt: now,
    })
  );
});

test("Admin can upload and update food photos on products while oversized or non-admin uploads fail", async () => {
  const now = new Date(Date.now() - 5000);
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  const validPhotoPayload = {
    categoryId: "cat_coffee",
    categoryName: "Jebena & Coffee",
    name: "Special Buna Photo",
    description: "Freshly brewed traditional coffee",
    priceEtb: 120.0,
    prepTimeMinutes: 8,
    imageKey: "coffee",
    imageBase64: "ZmFrZV9qcGVnX2Jhc2U2NA==",
    active: true,
    featured: true,
    ratingAvg: 4.9,
    ratingCount: 1,
    createdAt: now,
    updatedAt: now,
  };

  await assertFails(custDb.collection("products").doc("prod_photo_1").set(validPhotoPayload));
  await assertSucceeds(adminDb.collection("products").doc("prod_photo_1").set(validPhotoPayload));
  await assertSucceeds(
    adminDb.collection("products").doc("prod_photo_1").update({
      imageBase64: "dXBkYXRlZF9waG90bw==",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    adminDb.collection("products").doc("prod_photo_1").update({
      imageBase64: "a".repeat(450001),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Customer wishlist is isolated per user and supports save/delete", async () => {
  const now = new Date(Date.now() - 2000);
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_CUSTOMER_UID).firestore();

  const item = {
    productId: "prod_jebena_buna",
    productName: "Yirgacheffe Jebena Buna",
    categoryName: "Jebena & Coffee",
    priceEtb: 95.0,
    imageKey: "hero",
    createdAt: now,
  };

  await assertSucceeds(
    custDb.collection("users").doc(CUSTOMER_UID).collection("wishlist").doc("prod_jebena_buna").set(item)
  );
  await assertSucceeds(custDb.collection("users").doc(CUSTOMER_UID).collection("wishlist").get());
  await assertFails(otherDb.collection("users").doc(CUSTOMER_UID).collection("wishlist").get());
  await assertFails(
    otherDb.collection("users").doc(CUSTOMER_UID).collection("wishlist").doc("prod_jebena_buna").set(item)
  );
  await assertSucceeds(
    custDb.collection("users").doc(CUSTOMER_UID).collection("wishlist").doc("prod_jebena_buna").delete()
  );
});

test("Location sharing, Rider live GPS updates, and Customer delivery confirmation work under zero-trust rules", async () => {
  const now = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("delivery_personnel").doc(RIDER_UID).set({
      riderId: RIDER_UID,
      name: "Dawit Rider",
      phone: "0912345678",
      vehicleType: "MOTORCYCLE",
      plateNumber: "AA-3-4512",
      dutyStatus: "AVAILABLE",
      activeDeliveriesCount: 0,
      totalCompletedDeliveries: 5,
      approved: true,
      createdAt: now,
      updatedAt: now,
    });
  });

  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_CUSTOMER_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const riderDb = testEnv.authenticatedContext(RIDER_UID).firestore();

  const orderId = "order_gps_3001";
  await assertSucceeds(
    custDb.collection("orders").doc(orderId).set({
      orderNumber: "WUDU-3001",
      customerId: CUSTOMER_UID,
      customerName: "Abebe Kebede",
      customerPhone: "0911223344",
      deliveryAddressLabel: "Home",
      deliverySubCity: "Bole",
      deliveryStreetDetails: "Cameroon St",
      deliveryLandmark: "Edna Mall",
      items: [{ productId: "p1", productName: "Buna", unitPriceEtb: 95.0, quantity: 1, lineTotalEtb: 95.0, notes: "" }],
      subtotalEtb: 95.0,
      deliveryFeeEtb: 45.0,
      discountEtb: 0.0,
      promoCode: "",
      totalEtb: 140.0,
      paymentMethod: "TELEBIRR",
      paymentReference: "TB-3001",
      paymentStatus: "PENDING_VERIFICATION",
      status: "PENDING",
      riderId: "",
      riderName: "",
      riderVehicle: "",
      eligibleRiderUids: [],
      notes: "",
      reviewed: false,
      cafeLat: 9.005401,
      cafeLng: 38.763611,
      deliveryLat: 8.997,
      deliveryLng: 38.786,
      riderLat: 0.0,
      riderLng: 0.0,
      locationSharedToRider: false,
      customerConfirmedDelivery: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin shares verified delivery pin to Rider and marks READY_FOR_PICKUP
  await assertSucceeds(
    adminDb.collection("orders").doc(orderId).update({
      paymentStatus: "VERIFIED",
      status: "READY_FOR_PICKUP",
      eligibleRiderUids: [RIDER_UID],
      deliveryLat: 8.9975,
      deliveryLng: 38.7865,
      locationSharedToRider: true,
      updatedAt: new Date(Date.now() - 3000),
    })
  );

  // Rider picks up with GPS and updates live location
  await assertSucceeds(
    riderDb.collection("orders").doc(orderId).update({
      riderId: RIDER_UID,
      riderName: "Dawit Rider",
      riderVehicle: "Motorcycle",
      status: "OUT_FOR_DELIVERY",
      riderLat: 9.004,
      riderLng: 38.77,
      updatedAt: new Date(Date.now() - 2000),
    })
  );
  await assertSucceeds(
    riderDb.collection("orders").doc(orderId).update({
      riderLat: 9.001,
      riderLng: 38.778,
      updatedAt: new Date(Date.now() - 1500),
    })
  );
  await assertSucceeds(
    riderDb.collection("delivery_personnel").doc(RIDER_UID).update({
      currentLat: 9.001,
      currentLng: 38.778,
      updatedAt: new Date(Date.now() - 1500),
    })
  );

  // Another customer cannot confirm Abebe's delivery
  await assertFails(
    otherDb.collection("orders").doc(orderId).update({
      status: "DELIVERED",
      customerConfirmedDelivery: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Customer confirms delivery ("Dersognal") and notifies assigned Rider + Admin
  await assertSucceeds(
    custDb.collection("orders").doc(orderId).update({
      status: "DELIVERED",
      customerConfirmedDelivery: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    custDb.collection("users").doc(RIDER_UID).collection("notifications").doc("n_cust_confirm").set({
      title: "Delivery Confirmed (WUDU-3001)",
      message: "Customer confirmed receiving the order.",
      orderId,
      orderStatus: "DELIVERED",
      targetPortal: "RIDER",
      read: false,
      createdAt: new Date(Date.now() - 900),
    })
  );
});

test("Owner-only controls: wlakew5@gmail.com verified manages admins, employees, expenses, and incomes", async () => {
  const OWNER_EMAIL = "wlakew5@gmail.com";
  const OWNER_UID = "owner_001";
  const HIRED_ADMIN_UID = "hired_admin_777";
  const now = new Date(Date.now() - 4000);

  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();
  const unverifiedOwnerDb = testEnv.authenticatedContext("owner_fake", {
    email: OWNER_EMAIL,
    email_verified: false,
  }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID, {
    email: "cust@example.com",
    email_verified: true,
  }).firestore();

  const empPayload = {
    name: "Selamawit Bekele",
    role: "BARISTA",
    phone: "0911998877",
    monthlySalaryEtb: 8500.0,
    active: true,
    notes: "Morning shift head barista",
    createdAt: now,
    updatedAt: now,
  };
  const expPayload = {
    title: "Yirgacheffe Green Coffee Beans (25kg)",
    category: "SUPPLIES",
    amountEtb: 14500.0,
    notes: "Purchased from local roaster",
    recordedByUid: OWNER_UID,
    createdAt: now,
    updatedAt: now,
  };
  const incPayload = {
    title: "Walk-in Morning Cash Register",
    source: "WALK_IN",
    amountEtb: 9200.0,
    notes: "In-cafe counter sales",
    recordedByUid: OWNER_UID,
    createdAt: now,
    updatedAt: now,
  };

  // Unverified owner and customer must be denied on employees, expenses, and incomes
  await assertFails(unverifiedOwnerDb.collection("employees").doc("emp1").set(empPayload));
  await assertFails(adminDb.collection("expenses").doc("exp1").set(expPayload));
  await assertFails(adminDb.collection("incomes").doc("inc1").set(incPayload));
  await assertFails(custDb.collection("employees").get());
  await assertFails(custDb.collection("expenses").get());
  await assertFails(custDb.collection("incomes").get());

  // Admin hires/manages employees; Owner receives live read-only access (cannot write employees)
  await assertSucceeds(adminDb.collection("employees").doc("emp1").set(empPayload));
  await assertSucceeds(adminDb.collection("employees").get());
  await assertSucceeds(adminDb.collection("employees").doc("emp1").update({
    monthlySalaryEtb: 9000.0,
    updatedAt: new Date(Date.now() - 1000),
  }));
  await assertSucceeds(ownerDb.collection("employees").get());
  await assertSucceeds(ownerDb.collection("employees").doc("emp1").get());
  await assertFails(ownerDb.collection("employees").doc("emp_by_owner").set(empPayload));
  await assertFails(ownerDb.collection("employees").doc("emp1").update({
    monthlySalaryEtb: 9500.0,
    updatedAt: new Date(Date.now() - 500),
  }));
  await assertFails(ownerDb.collection("employees").doc("emp1").delete());
  await assertSucceeds(adminDb.collection("employees").doc("emp1").delete());

  // Verified Owner creates, reads, and deletes expenses and manual income
  await assertSucceeds(ownerDb.collection("expenses").doc("exp1").set(expPayload));
  await assertSucceeds(ownerDb.collection("expenses").get());
  await assertSucceeds(ownerDb.collection("expenses").doc("exp1").delete());

  await assertSucceeds(ownerDb.collection("incomes").doc("inc1").set(incPayload));
  await assertSucceeds(ownerDb.collection("incomes").get());
  await assertSucceeds(ownerDb.collection("incomes").doc("inc1").delete());

  // Non-owners (including bootstrapped admin and customer) must NOT hire or fire admins
  await assertFails(adminDb.collection("admins").doc(HIRED_ADMIN_UID).set({
    adminId: HIRED_ADMIN_UID,
    email: "rogue@wuducafe.com",
    displayName: "Rogue Admin",
    createdAt: now,
  }));
  await assertFails(adminDb.collection("admins").get());
  await assertFails(custDb.collection("admins").doc(HIRED_ADMIN_UID).set({
    adminId: HIRED_ADMIN_UID,
    email: "custadmin@wuducafe.com",
    displayName: "Fake Admin",
    createdAt: now,
  }));

  // Owner can hire an Admin and that hired Admin gets full operational list access
  await assertSucceeds(ownerDb.collection("admins").doc(HIRED_ADMIN_UID).set({
    adminId: HIRED_ADMIN_UID,
    email: "manager@wuducafe.com",
    displayName: "Bole Branch Admin",
    createdAt: now,
  }));
  await assertSucceeds(ownerDb.collection("admins").get());
  const hiredAdminDb = testEnv.authenticatedContext(HIRED_ADMIN_UID, {
    email: "manager@wuducafe.com",
    email_verified: true,
  }).firestore();
  await assertSucceeds(hiredAdminDb.collection("orders").get());
  await assertSucceeds(hiredAdminDb.collection("payments").get());
  await assertSucceeds(hiredAdminDb.collection("users").get());
  await assertSucceeds(hiredAdminDb.collection("delivery_personnel").get());
  await assertSucceeds(hiredAdminDb.collection("admin_notifications").get());
  await assertSucceeds(hiredAdminDb.collection("employees").get());
  // Hired admin cannot manage admins or owner finance collections
  await assertFails(hiredAdminDb.collection("admins").get());
  await assertFails(hiredAdminDb.collection("expenses").get());
  await assertFails(hiredAdminDb.collection("incomes").get());

  // Owner fires the hired Admin -> access revoked immediately
  await assertSucceeds(ownerDb.collection("admins").doc(HIRED_ADMIN_UID).delete());
  await assertFails(hiredAdminDb.collection("orders").get());
  await assertFails(hiredAdminDb.collection("employees").get());

  // Owner can fire (revoke) even the initial bootstrapped admin and later re-hire them
  await assertFails(adminDb.collection("revoked_admins").doc("wudinehlakew_gmail_com").set({
    email: ADMIN_EMAIL,
    revokedAt: now,
  }));
  await assertSucceeds(ownerDb.collection("revoked_admins").doc("wudinehlakew_gmail_com").set({
    email: ADMIN_EMAIL,
    revokedAt: now,
  }));
  await assertSucceeds(adminDb.collection("revoked_admins").doc("wudinehlakew_gmail_com").get());
  await assertFails(adminDb.collection("orders").get());
  await assertFails(adminDb.collection("employees").get());
  await assertSucceeds(ownerDb.collection("revoked_admins").doc("wudinehlakew_gmail_com").delete());
  await assertSucceeds(adminDb.collection("orders").get());

  // Owner can list all orders, payments, users, and riders (read-only oversight)
  await assertSucceeds(ownerDb.collection("orders").get());
  await assertSucceeds(ownerDb.collection("payments").get());
  await assertSucceeds(ownerDb.collection("users").get());
  await assertSucceeds(ownerDb.collection("delivery_personnel").get());

  // Owner must NOT hire/create/modify riders (strictly Admin responsibility)
  await assertFails(ownerDb.collection("delivery_personnel").doc("rider_by_owner").set({
    riderId: "rider_by_owner",
    name: "Unauthorized Rider Hire",
    phone: "0911001122",
    vehicleType: "MOTORCYCLE",
    plateNumber: "AA-123",
    dutyStatus: "AVAILABLE",
    activeDeliveriesCount: 0,
    totalCompletedDeliveries: 0,
    approved: true,
    createdAt: now,
    updatedAt: now,
  }));
});
