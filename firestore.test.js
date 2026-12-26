const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_aura_2027";
const BOB_UID = "bob_aura_2027";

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

function validProfilePayload(uid, ts) {
  return {
    userId: uid,
    name: "Aria Chen",
    phone: "+14155550199",
    email: "aria@example.com",
    country: "United States",
    vibe: "Soft Discipline",
    quizCompleted: true,
    subscriptionStatus: "FREE",
    streakCount: 1,
    longestStreak: 1,
    lastCheckInDate: "2026-12-26",
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated users cannot read or write any Aura 2027 collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 2000);
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, ts)));
  await assertFails(db.collection("users").doc(ALICE_UID).collection("goals").get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("habits").get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("bucket_items").get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("vision_boards").get());
});

test("User profile supports valid create, partial update, and rejects spoofing or extra keys", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, ts))
  );

  // Cross-user isolation
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ name: "Hijacked" }));

  // Listing /users root collection denied (PII protection)
  await assertFails(aliceDb.collection("users").get());

  // Valid Cashfree unlock partial update preserving createdAt and userId
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      subscriptionStatus: "ACTIVE",
      cashfreeOrderId: "aura_order_12345",
      cashfreeCurrency: "USD",
      paidAmount: 4.99,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      name: "Future Aria",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject shadow field / ghost @DocumentId key on create
  await assertFails(
    aliceDb.collection("users").doc("another_doc").set({
      ...validProfilePayload(ALICE_UID, ts),
      id: "another_doc",
    })
  );
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      ...validProfilePayload(BOB_UID, ts),
      isAdmin: true,
    })
  );
});

test("Goals CRUD matches Kotlin model and enforces user ownership and bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // Empty subcollection list succeeds
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("goals").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("goals").get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("goals").doc("goal_1").set({
      userId: ALICE_UID,
      title: "Hit $10k side income",
      category: "WEALTH",
      targetValue: 10000,
      currentValue: 1200,
      unit: "USD",
      notes: "Ship 2 micro-products",
      archived: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("goals").doc("goal_1").update({
      currentValue: 2500,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject invalid category or ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("goals").doc("goal_2").set({
      userId: ALICE_UID,
      title: "Bad category",
      category: "UNKNOWN",
      targetValue: 10,
      currentValue: 0,
      unit: "hrs",
      archived: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject cross-user write
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("goals").doc("goal_1").update({
      currentValue: 99999,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Habits, Bucket Items, and Vision Boards mirror Kotlin writes and reject unauthorized access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // Habits
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("habits").doc("habit_1").set({
      userId: ALICE_UID,
      title: "Morning gym lift",
      goalId: "goal_1",
      goalTitle: "Glow Up 2027",
      timeOfDay: "MORNING",
      completedDates: ["2026-12-26"],
      streak: 1,
      aiSuggested: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("habits").doc("habit_1").update({
      completedDates: ["2026-12-25", "2026-12-26"],
      streak: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("habits").get());

  // Bucket List
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bucket_items").doc("bucket_1").set({
      userId: ALICE_UID,
      title: "Solo trip to Kyoto in autumn",
      category: "TRAVEL",
      quarter: "Q4 2027",
      notes: "Pack film camera",
      completed: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bucket_items").doc("bucket_1").update({
      completed: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("bucket_items").get());

  // Vision Boards metadata
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("vision_boards").doc("board_1").set({
      userId: ALICE_UID,
      title: "2027 Dream Life",
      templateId: "COQUETTE_PASTEL",
      affirmations: ["Discipline.", "11:11", "Consistency"],
      photoCount: 6,
      localImagePath: "/data/user/0/com.aistudio.aura2027.vbxqkn/files/vision_boards/board_1.png",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("vision_boards").doc("board_2").set({
      userId: ALICE_UID,
      title: "Bad Template",
      templateId: "FAKE_TEMPLATE",
      affirmations: [],
      photoCount: 2,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("vision_boards").get());
});
