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
const ADMIN_EMAIL = "mumodaniel46@gmail.com";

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("problems").where("visibility", "==", "PUBLIC").get());
  await assertFails(db.collection("guides").where("visibility", "==", "PUBLIC").get());
  await assertFails(db.collection("payment_intents").where("userId", "==", ALICE_UID).get());
});

test("User account PII isolation & anti-privilege-escalation", async () => {
  const now = new Date(Date.now() - 1000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice M",
      email: "alice@example.com",
      languageCode: "en",
      darkThemeEnabled: true,
      membershipTier: "FREE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Self-upgrade to PRO must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      membershipTier: "PRO",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot read Alice's private account doc
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
});

test("Problems: public filtered list works; unfiltered fails; shadow updates fail", async () => {
  const now = new Date(Date.now() - 1000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("problems").doc("prob_1").set({
      authorId: ALICE_UID,
      authorName: "Alice M",
      title: "How to set up solar drip irrigation?",
      description: "Looking for practical guidance for a half-acre farm.",
      category: "Agriculture",
      language: "en",
      urgency: "NORMAL",
      status: "OPEN",
      visibility: "PUBLIC",
      answersCount: 0,
      upvotesCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Aligned filtered query succeeds
  await assertSucceeds(
    bobDb.collection("problems").where("visibility", "==", "PUBLIC").get()
  );

  // Unfiltered query fails
  await assertFails(bobDb.collection("problems").get());

  // Bob cannot inject ghost fields or change Alice's status
  await assertFails(
    bobDb.collection("problems").doc("prob_1").update({
      status: "REMOVED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Payment intents: clients cannot simulate VERIFIED_PAID status", async () => {
  const now = new Date(Date.now() - 1000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Attempting to create VERIFIED_PAID must fail
  await assertFails(
    aliceDb.collection("payment_intents").doc("pi_fake").set({
      userId: ALICE_UID,
      userName: "Alice M",
      itemType: "GUIDE",
      itemId: "guide_1",
      itemTitle: "Test Guide",
      grossAmountCents: 1900,
      commissionRatePercent: 15,
      commissionAmountCents: 285,
      creatorNetCents: 1615,
      creatorUid: BOB_UID,
      currency: "USD",
      providerHint: "GOOGLE_PLAY_BILLING",
      status: "VERIFIED_PAID",
      referenceCode: "SLV-FAKE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Creating PENDING_PAYMENT succeeds
  await assertSucceeds(
    aliceDb.collection("payment_intents").doc("pi_ok").set({
      userId: ALICE_UID,
      userName: "Alice M",
      itemType: "GUIDE",
      itemId: "guide_1",
      itemTitle: "Test Guide",
      grossAmountCents: 1900,
      commissionRatePercent: 15,
      commissionAmountCents: 285,
      creatorNetCents: 1615,
      creatorUid: BOB_UID,
      currency: "USD",
      providerHint: "GOOGLE_PLAY_BILLING",
      status: "PENDING_PAYMENT",
      referenceCode: "SLV-1001",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Verified email admin can confirm after real settlement
  const adminDb = testEnv.authenticatedContext("admin_1", {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  await assertSucceeds(
    adminDb.collection("payment_intents").doc("pi_ok").update({
      status: "VERIFIED_PAID",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Unverified spoofed admin email must fail
  const spoofDb = testEnv.authenticatedContext("spoof_1", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(
    spoofDb.collection("platform_config").doc("global").set({
      guideCommissionPercent: 10,
      consultationCommissionPercent: 15,
      proMonthlyPriceCents: 999,
      sponsoredListingPriceCents: 4900,
      updatedAt: now,
    })
  );
});

test("Locked guide content blocked without verified entitlement", async () => {
  const now = new Date(Date.now() - 1000);
  const authorDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const buyerDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    authorDb.collection("guides").doc("g_paid").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      title: "International SaaS Pricing Playbook",
      summary: "Actionable frameworks for global software pricing.",
      previewContent: "Chapter 1 covers PPP pricing basics.",
      category: "Business",
      language: "en",
      readTimeMinutes: 18,
      priceCents: 2900,
      currency: "USD",
      status: "PUBLISHED",
      visibility: "PUBLIC",
      ratingSum: 0,
      ratingCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    authorDb.collection("guides").doc("g_paid").collection("locked").doc("content").set({
      authorId: ALICE_UID,
      bodyContent: "Full premium playbook content only for paying learners.",
      updatedAt: now,
    })
  );

  // Non-buyer denied
  await assertFails(
    buyerDb.collection("guides").doc("g_paid").collection("locked").doc("content").get()
  );

  // Author allowed
  await assertSucceeds(
    authorDb.collection("guides").doc("g_paid").collection("locked").doc("content").get()
  );
});
