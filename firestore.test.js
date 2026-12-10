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

function validProfile(uid, now) {
  return {
    userId: uid,
    minutes: 25,
    goalMinutes: 60,
    companion: "bunny",
    ownedItems: [],
    extraCoins: 0,
    claimedQuests: [],
    soundMode: "off",
    createdAt: now,
    updatedAt: now,
  };
}

function validSession(uid, now) {
  return {
    userId: uid,
    startTimeMs: Date.now() - 1500000,
    endTimeMs: Date.now(),
    seconds: 1500,
    intent: "Read chapter 3",
    note: "Felt very calm.",
    mood: 2,
    harvested: false,
    createdAt: now,
    updatedAt: now,
  };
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

test("Unauthenticated user: cannot read or write profile or sessions", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, now)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("sessions").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("sessions").doc("sess_1").set(validSession(ALICE_UID, now)));
});

test("Owner: can create and update UserProfile with action-scoped fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, created))
  );

  // Update minutes
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      minutes: 45,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Buy pet & equip
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      ownedItems: ["cat"],
      companion: "cat",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Claim quest
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      claimedQuests: ["1700000000:s5"],
      extraCoins: 10,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      minutes: 30,
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt overwrite
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject out-of-range minutes
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      minutes: 999,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Owner: can create, list, update (edit & harvest), and delete FocusSession", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const sessionsRef = aliceDb.collection("users").doc(ALICE_UID).collection("sessions");

  // Empty list must succeed
  await assertSucceeds(sessionsRef.get());

  // Create session (no id field)
  await assertSucceeds(sessionsRef.doc("sess_1").set(validSession(ALICE_UID, created)));

  // Reject extra id field
  await assertFails(sessionsRef.doc("sess_2").set({
    id: "sess_2",
    ...validSession(ALICE_UID, created),
  }));

  // Update reflection note and mood
  await assertSucceeds(sessionsRef.doc("sess_1").update({
    note: "Updated reflection",
    mood: 3,
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Harvest apple
  await assertSucceeds(sessionsRef.doc("sess_1").update({
    harvested: true,
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Reject changing seconds or endTimeMs
  await assertFails(sessionsRef.doc("sess_1").update({
    seconds: 9999,
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Reject future timestamp
  await assertFails(sessionsRef.doc("sess_3").set(validSession(ALICE_UID, new Date(Date.now() + 60000))));

  // Delete session
  await assertSucceeds(sessionsRef.doc("sess_1").delete());
});

test("Cross-user isolation: Bob cannot read or write Alice's profile or sessions", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const now = new Date(Date.now() - 10000);
    await context.firestore().collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, now));
    await context.firestore().collection("users").doc(ALICE_UID).collection("sessions").doc("sess_1").set(validSession(ALICE_UID, now));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ minutes: 15, updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("sessions").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("sessions").doc("sess_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("sessions").doc("sess_1").delete());
});
