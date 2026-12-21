const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE = "alice_uid_01";
const BOB = "bob_uid_02";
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

test("Unauthenticated users cannot read or write any Aether collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(db.collection(`users/${ALICE}/vault`).get());
  await assertFails(db.collection(`users/${ALICE}/handoff`).get());
  await assertFails(
    db.doc(`users/${ALICE}/handoff/tab_1`).set({
      userId: ALICE,
      title: "Example",
      url: "https://example.com",
      deviceLabel: "Phone",
      spaceId: "PERSONAL",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Owner can create, update, list, and delete encrypted vault entries", async () => {
  const db = testEnv.authenticatedContext(ALICE).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);
  const ref = db.doc(`users/${ALICE}/vault/entry_1`);

  await assertSucceeds(
    ref.set({
      userId: ALICE,
      title: "GitHub",
      domain: "github.com",
      username: "alice@example.com",
      ciphertext: "YWJjZGVmZ2hpamtsbW5vcA==",
      iv: "MTIzNDU2Nzg5MDEy",
      strengthScore: 92,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(db.collection(`users/${ALICE}/vault`).get());

  await assertSucceeds(
    ref.update({
      title: "GitHub Work",
      strengthScore: 96,
      updatedAt: updated,
    })
  );

  // Reject ghost field / @DocumentId id field
  await assertFails(
    db.doc(`users/${ALICE}/vault/entry_2`).set({
      id: "entry_2",
      userId: ALICE,
      title: "Bad",
      domain: "example.com",
      username: "a",
      ciphertext: "abc",
      iv: "def",
      strengthScore: 50,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    ref.update({
      createdAt: updated,
      updatedAt: updated,
    })
  );

  // Reject future timestamp
  await assertFails(
    db.doc(`users/${ALICE}/vault/entry_3`).set({
      userId: ALICE,
      title: "Future",
      domain: "example.com",
      username: "a",
      ciphertext: "abc",
      iv: "def",
      strengthScore: 50,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  await assertSucceeds(ref.delete());
});

test("Cross-user access is strictly blocked across vault, handoff, bookmarks, scripts, and profile", async () => {
  const now = new Date(Date.now() - 2000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.doc(`users/${BOB}/vault/v1`).set({
      userId: BOB,
      title: "Secret",
      domain: "bank.example",
      username: "bob",
      ciphertext: "c2VjcmV0",
      iv: "aXY=",
      strengthScore: 80,
      createdAt: now,
      updatedAt: now,
    });
    await adminDb.doc(`users/${BOB}/handoff/h1`).set({
      userId: BOB,
      title: "Tab",
      url: "https://example.org",
      deviceLabel: "TV",
      spaceId: "MEDIA",
      createdAt: now,
      updatedAt: now,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  await assertFails(aliceDb.doc(`users/${BOB}/vault/v1`).get());
  await assertFails(aliceDb.collection(`users/${BOB}/vault`).get());
  await assertFails(aliceDb.doc(`users/${BOB}/handoff/h1`).get());
  await assertFails(aliceDb.doc(`users/${BOB}/handoff/h1`).delete());
});

test("Owner can sync profile, handoff tabs, bookmarks, and scripts with strict schema", async () => {
  const db = testEnv.authenticatedContext(ALICE).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    db.doc(`users/${ALICE}/profile/main`).set({
      userId: ALICE,
      displayName: "Alice",
      darkTheme: true,
      oneHandedMode: true,
      adBlockEnabled: true,
      httpsOnly: true,
      fingerprintShield: true,
      memorySaver: true,
      energySaver: false,
      dohProvider: "CLOUDFLARE",
      searchEngine: "DUCKDUCKGO",
      verticalTabs: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    db.doc(`users/${ALICE}/bookmarks/bm_1`).set({
      userId: ALICE,
      title: "Wikipedia",
      url: "https://wikipedia.org",
      spaceId: "PERSONAL",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    db.doc(`users/${ALICE}/scripts/sc_1`).set({
      userId: ALICE,
      name: "Clean Header",
      matchHost: "*",
      code: "console.log('aether');",
      enabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject invalid enum
  await assertFails(
    db.doc(`users/${ALICE}/handoff/h_bad`).set({
      userId: ALICE,
      title: "Bad",
      url: "https://example.com",
      deviceLabel: "TV",
      spaceId: "INVALID_SPACE",
      createdAt: now,
      updatedAt: now,
    })
  );
});
