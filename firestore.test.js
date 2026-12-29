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

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

test("Unauthenticated users cannot read or write any user collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("pets").get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("pets").doc("p1").set({
      userId: ALICE_UID,
      name: "Luna",
      species: "Cat",
      breed: "British Shorthair",
      gender: "Female",
      weightKg: 3.8,
      avatarKey: "cat_british",
      favorite: true,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("User profile create, partial update, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alex",
      email: "alex@example.com",
      preferredUnit: "metric",
      preferredLanguage: "en",
      themeMode: "system",
      notificationsEnabled: true,
      streakDays: 0,
      favoritePetId: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredUnit: "imperial",
      preferredLanguage: "es",
      updatedAt: pastDate(1000),
    })
  );

  // Immutable createdAt mutation rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Ghost field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );

  // Cross-user read/write rejected
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hacked" }));
});

test("Pets CRUD matches Kotlin repository payload and blocks ghost id field", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("pets").doc("pet_luna").set({
      userId: ALICE_UID,
      name: "Luna",
      species: "Cat",
      breed: "British Shorthair",
      gender: "Female",
      birthDate: "2024-04-12",
      weightKg: 3.8,
      color: "Silver Cream",
      microchip: "",
      allergies: "Chicken treats",
      medicalConditions: "",
      vetName: "Dr. Patel",
      vetPhone: "+1 555 014 8920",
      vetClinic: "Blossom Paws",
      notes: "",
      photoUri: "",
      avatarKey: "cat_british",
      favorite: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Listing own pets succeeds even without document filter
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("pets").get());

  // Cross-user list denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("pets").get());

  // Writing @DocumentId 'id' inside payload is forbidden
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("pets").doc("pet_bad").set({
      id: "pet_bad",
      userId: ALICE_UID,
      name: "Milo",
      species: "Dog",
      breed: "Golden",
      gender: "Male",
      weightKg: 10.0,
      avatarKey: "dog_golden",
      favorite: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("pets").doc("pet_future").set({
      userId: ALICE_UID,
      name: "Future",
      species: "Cat",
      breed: "",
      gender: "Female",
      weightKg: 2.0,
      avatarKey: "cat_british",
      favorite: false,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Care tasks, health records, supplies, and care logs enforce schema & ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(8000);

  // Care task
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("care_tasks").doc("t1").set({
      userId: ALICE_UID,
      petId: "pet_luna",
      petName: "Luna",
      category: "FEEDING",
      title: "Morning Breakfast",
      detail: "Salmon wet food",
      foodType: "Wet Food",
      quantityLabel: "85 g",
      scheduledTime: "08:00",
      repeatLabel: "Daily",
      status: "PENDING",
      lastCompletedDate: "",
      notes: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Complete task update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("care_tasks").doc("t1").update({
      status: "COMPLETED",
      lastCompletedDate: "2026-12-29",
      updatedAt: pastDate(1000),
    })
  );

  // Care log create (updates disabled)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("care_logs").doc("log1").set({
      userId: ALICE_UID,
      petId: "pet_luna",
      taskId: "t1",
      category: "FEEDING",
      title: "Morning Breakfast",
      dateKey: "2026-12-29",
      status: "COMPLETED",
      createdAt: created,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("care_logs").doc("log1").update({
      status: "SKIPPED",
    })
  );

  // Health record
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("health_records").doc("h1").set({
      userId: ALICE_UID,
      petId: "pet_luna",
      petName: "Luna",
      recordType: "VACCINE",
      title: "FVRCP Booster",
      recordDate: "2026-06-15",
      nextDueDate: "2027-06-15",
      description: "Annual shot",
      attachmentUri: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Supply
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("supplies").doc("s1").set({
      userId: ALICE_UID,
      name: "Cat Food",
      category: "Cat Food",
      quantityLabel: "2 kg bag",
      remainingPercent: 30,
      purchaseDate: "2026-12-01",
      replacementDate: "2027-01-05",
      shoppingNeeded: true,
      notes: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Out-of-bounds remainingPercent rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("supplies").doc("s1").update({
      remainingPercent: 150,
      updatedAt: pastDate(1000),
    })
  );
});
