const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_racer_1";
const BOB_UID = "bob_racer_2";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfile(uid) {
  const past = new Date(Date.now() - 5000);
  return {
    userId: uid,
    displayName: "أحمد السريع",
    coins: 45000,
    tokens: 150,
    level: 1,
    xp: 0,
    selectedCarId: "bmw_m3_gtr",
    controlMode: "BUTTONS",
    controlScale: 1.0,
    controlOpacity: 0.85,
    soundEnabled: true,
    musicEnabled: true,
    hapticsEnabled: true,
    bestScore: 0,
    totalTakedowns: 0,
    totalRaces: 0,
    totalWins: 0,
    createdAt: past,
    updatedAt: past,
  };
}

function validCar(uid, carId) {
  const past = new Date(Date.now() - 5000);
  return {
    userId: uid,
    carId,
    unlocked: true,
    topSpeedLvl: 3,
    accelLvl: 2,
    handlingLvl: 2,
    nitroLvl: 2,
    paintHex: "#E6EBF5",
    finishType: "CLEARCOAT",
    underglowHex: "#00E5FF",
    underglowEnabled: true,
    rimStyle: "FORGED_SPLIT",
    caliperHex: "#FF6D00",
    gtWingEnabled: true,
    widebodyEnabled: true,
    exhaustTone: "V8_MUSCLE",
    createdAt: past,
    updatedAt: past,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user cannot read or write profiles or cars", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID)));
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("cars").get());
});

test("Owner can create, read, and partially update profile while blocking ghost/immutable mutations", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ref = alice.collection("users").doc(ALICE_UID);

  await assertSucceeds(ref.set(validProfile(ALICE_UID)));
  await assertSucceeds(ref.get());
  await assertSucceeds(
    ref.update({
      coins: 55000,
      selectedCarId: "bugatti_chiron_ss",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt edit
  await assertFails(
    ref.update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject future timestamp
  await assertFails(
    ref.update({
      coins: 56000,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject ghost field
  await assertFails(
    ref.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject cross-user profile read/write
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bob.collection("users").doc(ALICE_UID).update({ coins: 0, updatedAt: new Date(Date.now() - 1000) })
  );
});

test("Owned cars subcollection enforces owner isolation and schema bounds", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const carsCol = alice.collection("users").doc(ALICE_UID).collection("cars");

  await assertSucceeds(carsCol.doc("bmw_m3_gtr").set(validCar(ALICE_UID, "bmw_m3_gtr")));
  await assertSucceeds(carsCol.get());
  await assertSucceeds(
    carsCol.doc("bmw_m3_gtr").update({
      topSpeedLvl: 5,
      paintHex: "#00E5FF",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Out-of-bounds level
  await assertFails(
    carsCol.doc("bmw_m3_gtr").update({
      topSpeedLvl: 99,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user list denied
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("cars").get());
});

test("Race records and AI notes are append-only for owner", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const recRef = alice.collection("users").doc(ALICE_UID).collection("raceRecords").doc("rec_1");
  const past = new Date(Date.now() - 2000);

  await assertSucceeds(
    recRef.set({
      userId: ALICE_UID,
      trackId: "tokyo_rain",
      eventMode: "CLASSIC",
      carId: "bmw_m3_gtr",
      position: 1,
      timeMs: 68420,
      topSpeedKmh: 382,
      takedowns: 3,
      driftMeters: 1420,
      airTimeMs: 4200,
      coinsEarned: 12500,
      createdAt: past,
    })
  );
  await assertFails(recRef.update({ position: 2 }));

  const noteRef = alice.collection("users").doc(ALICE_UID).collection("aiNotes").doc("note_1");
  await assertSucceeds(
    noteRef.set({
      userId: ALICE_UID,
      category: "TUNING",
      title: "إعداد حلبة طوكيو الممطرة",
      body: "ارفع التماسك ومستوى النيترو للتعافي بعد الانزلاق.",
      carId: "bmw_m3_gtr",
      createdAt: past,
    })
  );
  await assertFails(noteRef.update({ title: "Modified" }));
});
