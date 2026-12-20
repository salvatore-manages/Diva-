const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_blue_1";
const BOB_UID = "bob_blue_2";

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

test("Unauthenticated users are denied everywhere", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.doc(`users/${ALICE_UID}`).get());
  await assertFails(db.collection(`users/${ALICE_UID}/tasks`).get());
  await assertFails(
    db.doc(`users/${ALICE_UID}/tasks/t1`).set({
      userId: ALICE_UID,
      title: "Nope",
      sticker: "heart",
      category: "Code",
      completed: false,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create and update profile with Kotlin-aligned fields", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);
  await assertSucceeds(
    db.doc(`users/${ALICE_UID}`).set({
      userId: ALICE_UID,
      appName: "BLUE",
      displayName: "Bestie",
      streakCount: 3,
      bestStreak: 7,
      lastActiveDate: "2026-12-20",
      totalTasksCompleted: 10,
      totalFocusMinutes: 120,
      notificationIntensity: "sassy",
      reminderTimes: ["09:00", "20:00"],
      selectedTopics: ["coding", "design"],
      wallpaperPreset: "blue_grain",
      sfxMuted: false,
      themeMuted: false,
      themeVolume: 0.7,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    db.doc(`users/${ALICE_UID}`).update({
      appName: "BLUESKY",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field
  await assertFails(
    db.doc(`users/${ALICE_UID}`).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt change
  await assertFails(
    db.doc(`users/${ALICE_UID}`).update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    db.doc(`users/${ALICE_UID}`).update({
      appName: "BADTIME",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Cross-user isolation on profile and subcollections", async () => {
  const past = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().doc(`users/${BOB_UID}/tasks/t1`).set({
      userId: BOB_UID,
      title: "Secret task",
      sticker: "tulip",
      category: "Study",
      completed: false,
      createdAt: past,
      updatedAt: past,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.doc(`users/${BOB_UID}`).get());
  await assertFails(aliceDb.collection(`users/${BOB_UID}/tasks`).get());
  await assertFails(aliceDb.doc(`users/${BOB_UID}/tasks/t1`).update({ completed: true, updatedAt: new Date(Date.now() - 500) }));
});

test("Owner CRUD works for tasks, goals, reminders, learnCards, and styleSaves", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);

  // Tasks
  await assertSucceeds(
    db.doc(`users/${ALICE_UID}/tasks/task1`).set({
      userId: ALICE_UID,
      title: "Finish JS loop",
      startTime: "18:00",
      endTime: "20:00",
      sticker: "star",
      category: "Code",
      completed: false,
      completedDate: "",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(db.collection(`users/${ALICE_UID}/tasks`).get());
  await assertSucceeds(
    db.doc(`users/${ALICE_UID}/tasks/task1`).update({
      completed: true,
      completedDate: "2026-12-20",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Reject @DocumentId `id` field
  await assertFails(
    db.doc(`users/${ALICE_UID}/tasks/task_bad`).set({
      id: "task_bad",
      userId: ALICE_UID,
      title: "Bad ID",
      sticker: "star",
      category: "Code",
      completed: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Goals
  await assertSucceeds(
    db.doc(`users/${ALICE_UID}/goals/goal1`).set({
      userId: ALICE_UID,
      title: "Learn to code 2 hours",
      targetMinutes: 120,
      elapsedSeconds: 300,
      goalDate: "2026-12-20",
      sticker: "heart",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reminders
  await assertSucceeds(
    db.doc(`users/${ALICE_UID}/reminders/rem1`).set({
      userId: ALICE_UID,
      message: "BABEEE... JUST GET ON WORK.",
      intensity: "chaos",
      enabled: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Learn cards
  await assertSucceeds(
    db.doc(`users/${ALICE_UID}/learnCards/card1`).set({
      userId: ALICE_UID,
      topic: "coding",
      headline: "Closures are just memory backpacks",
      tldr: "Functions remember the scope where they were born.",
      funFact: "JS ships closures everywhere.",
      tryThis: "Write a counter function!",
      saved: false,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    db.doc(`users/${ALICE_UID}/learnCards/card1`).update({
      saved: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Style saves
  await assertSucceeds(
    db.doc(`users/${ALICE_UID}/styleSaves/style1`).set({
      userId: ALICE_UID,
      category: "Outfit",
      title: "Baggy Cobalt + Baby Tee",
      description: "Effortless Y2K street energy.",
      paletteNote: "Electric blue, cream, chrome silver",
      sticker: "lips",
      createdAt: past,
      updatedAt: past,
    })
  );
});
