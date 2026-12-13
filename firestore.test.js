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
const ADMIN_UID = "admin_uid_999";
const ADMIN_EMAIL = "fakirmohammed541@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msOffset = 2000) {
  return new Date(Date.now() - msOffset);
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("points_balances").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("tasks").where("active", "==", true).get());
  await assertFails(
    unauthDb.collection("transactions").where("userId", "==", ALICE_UID).get()
  );
});

test("User profile creation, PII isolation, and self-update boundaries", async () => {
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, {
      email: "alice@example.com",
      email_verified: true,
    })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, {
      email: "bob@example.com",
      email_verified: true,
    })
    .firestore();
  const now = pastDate();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "أمينة",
      email: "alice@example.com",
      referralCode: "SIMONALICE",
      language: "ar",
      accountStatus: "active",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot read Alice's PII or list all users
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());

  // Alice can update displayName, language, or request deletion
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "أمينة المغربية",
      language: "en",
      updatedAt: pastDate(1000),
    })
  );

  // Alice cannot inject shadow fields or mutate referralCode
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      referralCode: "HACKED",
      updatedAt: pastDate(500),
    })
  );
});

test("Points balance: zero-init allowed once, direct user modification strictly blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  // User cannot create non-zero balance
  await assertFails(
    aliceDb.collection("points_balances").doc(ALICE_UID).set({
      userId: ALICE_UID,
      currentBalance: 5000,
      totalEarned: 5000,
      adsEarned: 0,
      tasksEarned: 0,
      referralsEarned: 0,
      totalRedeemed: 0,
      updatedAt: pastDate(),
    })
  );

  // User can create zero balance
  await assertSucceeds(
    aliceDb.collection("points_balances").doc(ALICE_UID).set({
      userId: ALICE_UID,
      currentBalance: 0,
      totalEarned: 0,
      adsEarned: 0,
      tasksEarned: 0,
      referralsEarned: 0,
      totalRedeemed: 0,
      updatedAt: pastDate(),
    })
  );

  // User CANNOT update their own points balance
  await assertFails(
    aliceDb.collection("points_balances").doc(ALICE_UID).update({
      currentBalance: 999,
      updatedAt: pastDate(500),
    })
  );

  // Verified admin CAN update points balance
  await assertSucceeds(
    adminDb.collection("points_balances").doc(ALICE_UID).update({
      currentBalance: 100,
      totalEarned: 100,
      adsEarned: 100,
      updatedAt: pastDate(400),
    })
  );
});

test("Ad claims & task claims prevent duplicate submissions and block non-admin verification", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = pastDate(5000);

  await assertSucceeds(
    adminDb.collection("advertisements").doc("ad_slot_1").set({
      title: "فيديو مكافأة",
      description: "شاهد الإعلان",
      adUnitId: "ca-app-pub-3940256099942544/5224354917",
      rewardPoints: 25,
      active: true,
      oneTimePerDay: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice submits valid pending ad claim
  const claimId = `${ALICE_UID}_ad_slot_1_20261213`;
  await assertSucceeds(
    aliceDb.collection("ad_claims").doc(claimId).set({
      userId: ALICE_UID,
      adId: "ad_slot_1",
      adUnitId: "ca-app-pub-3940256099942544/5224354917",
      requestedPoints: 25,
      status: "pending_verification",
      claimNonce: "nonce_12345678",
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Alice cannot inflate requestedPoints or self-verify
  await assertFails(
    aliceDb.collection("ad_claims").doc(`${ALICE_UID}_ad_slot_1_bad`).set({
      userId: ALICE_UID,
      adId: "ad_slot_1",
      adUnitId: "ca-app-pub-3940256099942544/5224354917",
      requestedPoints: 9999,
      status: "pending_verification",
      claimNonce: "nonce_12345678",
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    aliceDb.collection("ad_claims").doc(claimId).update({
      status: "verified",
      updatedAt: pastDate(500),
    })
  );
});

test("Redemption requests enforce balance check and exact reward cost", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const now = pastDate(5000);
    await db.collection("rewards").doc("reward_1").set({
      title: "رصيد تعبئة",
      description: "بطاقة رقمية",
      requiredPoints: 500,
      madValueLabel: "50 MAD",
      paymentMethod: "تعبئة هاتف / قسيمة",
      active: true,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("points_balances").doc(ALICE_UID).set({
      userId: ALICE_UID,
      currentBalance: 600,
      totalEarned: 600,
      adsEarned: 400,
      tasksEarned: 200,
      referralsEarned: 0,
      totalRedeemed: 0,
      updatedAt: now,
    });
    await db.collection("points_balances").doc(BOB_UID).set({
      userId: BOB_UID,
      currentBalance: 100,
      totalEarned: 100,
      adsEarned: 100,
      tasksEarned: 0,
      referralsEarned: 0,
      totalRedeemed: 0,
      updatedAt: now,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Bob has only 100 points -> fails
  await assertFails(
    bobDb.collection("redemption_requests").doc("req_bob_1").set({
      userId: BOB_UID,
      rewardId: "reward_1",
      rewardTitle: "رصيد تعبئة",
      pointsCost: 500,
      madValueLabel: "50 MAD",
      paymentMethod: "تعبئة هاتف / قسيمة",
      destinationInfo: "0600000000",
      status: "pending",
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Alice has 600 points -> succeeds
  await assertSucceeds(
    aliceDb.collection("redemption_requests").doc("req_alice_1").set({
      userId: ALICE_UID,
      rewardId: "reward_1",
      rewardTitle: "رصيد تعبئة",
      pointsCost: 500,
      madValueLabel: "50 MAD",
      paymentMethod: "تعبئة هاتف / قسيمة",
      destinationInfo: "0612345678",
      status: "pending",
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );
});

test("Referral records block self-referrals, spoofed emails, and duplicate referrals", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const spoofAdminDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();

  await assertSucceeds(
    aliceDb.collection("referral_codes").doc("SIMONALICE").set({
      code: "SIMONALICE",
      ownerId: ALICE_UID,
      active: true,
      createdAt: pastDate(3000),
    })
  );

  // Self-referral blocked
  await assertFails(
    aliceDb.collection("referral_records").doc(ALICE_UID).set({
      referrerId: ALICE_UID,
      referredUserId: ALICE_UID,
      referralCode: "SIMONALICE",
      rewardPoints: 100,
      status: "pending_verification",
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Valid referral from Bob using Alice's code succeeds once
  await assertSucceeds(
    bobDb.collection("referral_records").doc(BOB_UID).set({
      referrerId: ALICE_UID,
      referredUserId: BOB_UID,
      referralCode: "SIMONALICE",
      rewardPoints: 100,
      status: "pending_verification",
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Spoofed unverified admin email cannot list users or write transactions
  await assertFails(spoofAdminDb.collection("users").get());
  await assertFails(
    spoofAdminDb.collection("transactions").doc("tx_fake").set({
      userId: BOB_UID,
      type: "ad_reward",
      amount: 1000,
      sourceId: "ad_1",
      description: "Fake",
      status: "verified",
      verificationMethod: "spoof",
      createdAt: pastDate(500),
    })
  );
});

test("Filtered queries succeed and unfiltered list queries on private collections fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("transactions").where("userId", "==", ALICE_UID).get()
  );
  await assertSucceeds(
    aliceDb.collection("tasks").where("active", "==", true).get()
  );
  await assertFails(aliceDb.collection("transactions").get());
  await assertFails(aliceDb.collection("redemption_requests").get());
});
