const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_swapnil_001";
const ADMIN_EMAIL = "swapnil.123.8187@gmail.com";
const ALICE_UID = "alice_user_123";
const BOB_UID = "bob_user_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 2000) {
  return new Date(Date.now() - offsetMs);
}

function validUserPayload(uid, email = "alice@example.com") {
  const now = pastDate(3000);
  return {
    userId: uid,
    displayName: "Alice Sharma",
    email,
    deviceModel: "Google Pixel 9 Pro",
    locationText: "Kolkata, West Bengal",
    premiumActive: false,
    banned: false,
    trialSecondsUsed: 0,
    activatedCode: "",
    createdAt: now,
    updatedAt: now,
    lastActiveAt: now,
  };
}

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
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

test("Unauthenticated users are denied all reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(unauthDb.collection("appConfig").doc("main").get());
  await assertFails(unauthDb.collection("promoCodes").doc("123456").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID))
  );
});

test("Email spoofing attack with unverified admin email is rejected", async () => {
  const spoofedDb = testEnv
    .authenticatedContext("attacker_uid", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();

  await assertFails(spoofedDb.collection("users").get());
  await assertFails(
    spoofedDb.collection("appConfig").doc("main").set({
      premiumWebsiteUrl: "https://evil.example.com",
      freeTrialMinutes: 15,
      announcementHindi: "Hacked",
      updatedByUid: "attacker_uid",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("User profile creation, telemetry updates, and self-escalation prevention", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Valid create succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID))
  );

  // Self-assigning premium on create fails
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      ...validUserPayload(BOB_UID, "bob@example.com"),
      premiumActive: true,
    })
  );

  // Shadow field injection fails
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      ...validUserPayload(BOB_UID, "bob@example.com"),
      isAdmin: true,
    })
  );

  // Owner updating telemetry + incrementing trialSecondsUsed succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      deviceModel: "Samsung Galaxy S25 Ultra",
      locationText: "Mumbai, Maharashtra (19.0760, 72.8777)",
      trialSecondsUsed: 120,
      updatedAt: pastDate(1000),
      lastActiveAt: pastDate(1000),
    })
  );

  // Owner trying to decrease trialSecondsUsed fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      trialSecondsUsed: 0,
      updatedAt: pastDate(500),
      lastActiveAt: pastDate(500),
    })
  );

  // Owner trying to grant themselves premium without a valid promo code fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      premiumActive: true,
      activatedCode: "999999",
      updatedAt: pastDate(500),
    })
  );

  // PII isolation: Bob cannot read Alice's profile or list users
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
});

test("Admin can list users, grant premium, ban users, and update appConfig", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = adminContext().firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID))
  );

  // Admin can list all users
  await assertSucceeds(adminDb.collection("users").get());

  // Admin can grant premium & ban Alice
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      premiumActive: true,
      banned: true,
      updatedAt: pastDate(1000),
    })
  );

  // Banned user cannot update their own profile
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      locationText: "New City",
      updatedAt: pastDate(500),
      lastActiveAt: pastDate(500),
    })
  );

  // Admin can create & update appConfig/main
  const created = pastDate(5000);
  await assertSucceeds(
    adminDb.collection("appConfig").doc("main").set({
      premiumWebsiteUrl: "https://zaraai.example.com/premium",
      freeTrialMinutes: 15,
      announcementHindi: "Zara Ai में आपका स्वागत है!",
      updatedByUid: ADMIN_UID,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    adminDb.collection("appConfig").doc("main").update({
      premiumWebsiteUrl: "https://zaraai.example.com/buy",
      freeTrialMinutes: 20,
      updatedByUid: ADMIN_UID,
      updatedAt: pastDate(1000),
    })
  );

  // Normal user can read appConfig/main but cannot modify it
  await assertSucceeds(aliceDb.collection("appConfig").doc("main").get());
  await assertFails(
    aliceDb.collection("appConfig").doc("main").update({
      freeTrialMinutes: 120,
      updatedByUid: ALICE_UID,
      updatedAt: pastDate(500),
    })
  );
});

test("Atomic 6-digit promo code generation by Admin and single-use redemption by User", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID))
  );
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).set(validUserPayload(BOB_UID, "bob@example.com"))
  );

  // Admin creates 6-digit code 482916
  const codeCreated = pastDate(4000);
  await assertSucceeds(
    adminDb.collection("promoCodes").doc("482916").set({
      code: "482916",
      used: false,
      createdByUid: ADMIN_UID,
      usedByUid: "",
      usedByEmail: "",
      note: "Website Buyer #1",
      createdAt: codeCreated,
      updatedAt: codeCreated,
    })
  );

  // Normal user cannot list all codes, nor create codes
  await assertFails(aliceDb.collection("promoCodes").get());
  await assertFails(
    aliceDb.collection("promoCodes").doc("111111").set({
      code: "111111",
      used: false,
      createdByUid: ALICE_UID,
      usedByUid: "",
      usedByEmail: "",
      note: "Fake",
      createdAt: codeCreated,
      updatedAt: codeCreated,
    })
  );

  // Alice atomically redeems 482916 via WriteBatch
  const batch = aliceDb.batch();
  const redeemTime = pastDate(1000);
  batch.update(aliceDb.collection("promoCodes").doc("482916"), {
    used: true,
    usedByUid: ALICE_UID,
    usedByEmail: "alice@example.com",
    updatedAt: redeemTime,
  });
  batch.update(aliceDb.collection("users").doc(ALICE_UID), {
    premiumActive: true,
    activatedCode: "482916",
    updatedAt: redeemTime,
  });
  await assertSucceeds(batch.commit());

  // Bob trying to reuse the already-redeemed code 482916 fails (terminal state lock)
  const bobBatch = bobDb.batch();
  const bobTime = pastDate(500);
  bobBatch.update(bobDb.collection("promoCodes").doc("482916"), {
    used: true,
    usedByUid: BOB_UID,
    usedByEmail: "bob@example.com",
    updatedAt: bobTime,
  });
  bobBatch.update(bobDb.collection("users").doc(BOB_UID), {
    premiumActive: true,
    activatedCode: "482916",
    updatedAt: bobTime,
  });
  await assertFails(bobBatch.commit());
});

test("User-scoped chat messages enforce strict owner isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("messages").doc("msg_1").set({
      sender: "user",
      content: "नमस्ते ज़ारा, आज का दिन कैसा है?",
      createdAt: pastDate(1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("messages").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("messages").get()
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("messages").doc("msg_1").update({
      content: "Edited message",
    })
  );
});
