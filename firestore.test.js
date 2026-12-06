const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_architect_123";
const BOB_UID = "bob_dev_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validBlueprintPayload(uid, timestamp = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    title: "E-Commerce APK + PWA AI Studio Blueprint",
    platform: "HYBRID",
    aiEngine: "GEMINI",
    databaseOption: "Firebase Firestore + Cloud Functions",
    connectivityMode: "HYBRID_SYNC",
    communicationProtocol: "REST API (Retrofit + Fetch JSON)",
    firebaseFeatures: ["Firebase Auth", "FCM Push Notifications", "Firestore Sync"],
    automationTags: ["Natural Language Processing", "Task Automation Workflows"],
    promptLanguage: "BILINGUAL",
    generatedPrompt: "Build a cross-platform APK and PWA integrated with Gemini AI...",
    restApiSpec: "GET /api/v1/sync/status\nPOST /api/v1/prompts/sync",
    starred: false,
    createdAt: timestamp,
    updatedAt: timestamp,
  };
}

function validApiLogPayload(uid, timestamp = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    method: "GET",
    endpointUrl: "https://jsonplaceholder.typicode.com/posts/1",
    statusCode: 200,
    latencyMs: 142,
    responsePreview: "{\"id\": 1, \"title\": \"sync ok\"}",
    succeeded: true,
    createdAt: timestamp,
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

test("Unauthenticated users cannot read or write blueprints or apiLogs", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("blueprints").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("blueprints")
      .doc("bp_1")
      .set(validBlueprintPayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("apiLogs").get()
  );
});

test("Owner can create, list, partially update, and delete valid PromptBlueprint", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bpRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("blueprints")
    .doc("bp_valid_1");

  // Create with full Kotlin-mirrored payload (NO @DocumentId 'id' key)
  await assertSucceeds(bpRef.set(validBlueprintPayload(ALICE_UID)));

  // List subcollection (mirrors Kotlin BlueprintRepository.observeBlueprints)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("blueprints").get()
  );

  // Action 1: Toggle starred partial update
  await assertSucceeds(
    bpRef.update({
      starred: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Action 2: Edit title and prompt partial update
  await assertSucceeds(
    bpRef.update({
      title: "Updated Hybrid Blueprint",
      generatedPrompt: "Updated structured AI Studio prompt...",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Delete owned blueprint
  await assertSucceeds(bpRef.delete());
});

test("Blueprint creation omits optional restApiSpec when absent (null-filtered Kotlin map)", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const payload = validBlueprintPayload(ALICE_UID);
  delete payload.restApiSpec;

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("blueprints")
      .doc("bp_no_rest")
      .set(payload)
  );
});

test("Rejects blueprint ghost fields, @DocumentId id injection, immutable field tampering, and future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const col = aliceDb.collection("users").doc(ALICE_UID).collection("blueprints");

  // Shadow/ghost field injection
  await assertFails(
    col.doc("bp_ghost").set({
      ...validBlueprintPayload(ALICE_UID),
      isAdmin: true,
    })
  );

  // @DocumentId 'id' field in write payload must be rejected
  await assertFails(
    col.doc("bp_id_leak").set({
      ...validBlueprintPayload(ALICE_UID),
      id: "bp_id_leak",
    })
  );

  // Invalid platform enum
  await assertFails(
    col.doc("bp_bad_enum").set({
      ...validBlueprintPayload(ALICE_UID),
      platform: "DESKTOP_ONLY",
    })
  );

  // Tampered future timestamp
  await assertFails(
    col.doc("bp_future").set(
      validBlueprintPayload(ALICE_UID, new Date(Date.now() + 60000))
    )
  );

  // Seed valid doc then attempt to tamper with immutable createdAt and platform
  await assertSucceeds(col.doc("bp_immutable").set(validBlueprintPayload(ALICE_UID)));
  await assertFails(
    col.doc("bp_immutable").update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    col.doc("bp_immutable").update({
      platform: "PWA",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Cross-user isolation blocks Bob from reading, modifying, or deleting Alice's data", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context
      .firestore()
      .collection("users")
      .doc(ALICE_UID)
      .collection("blueprints")
      .doc("alice_bp")
      .set(validBlueprintPayload(ALICE_UID));
    await context
      .firestore()
      .collection("users")
      .doc(ALICE_UID)
      .collection("apiLogs")
      .doc("alice_log")
      .set(validApiLogPayload(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("blueprints").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("blueprints")
      .doc("alice_bp")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("blueprints")
      .doc("alice_bp")
      .update({ starred: true, updatedAt: new Date(Date.now() - 1000) })
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("blueprints")
      .doc("alice_bp")
      .delete()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("apiLogs").get()
  );
});

test("Owner can create, list, and delete ApiSyncLog but cannot update append-only logs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const logRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("apiLogs")
    .doc("log_1");

  await assertSucceeds(logRef.set(validApiLogPayload(ALICE_UID)));
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("apiLogs").get()
  );
  await assertFails(logRef.update({ statusCode: 500 }));
  await assertSucceeds(logRef.delete());
});
