const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_uid_1";
const ADMIN_EMAIL = "omor446511@gmail.com";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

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

test("Unauthenticated users cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("notices").get());
  await assertFails(db.collection("villages").get());
  await assertFails(db.collection("public_profiles").get());
  await assertFails(db.collection("products").get());
  await assertFails(db.collection("chat_threads").where("memberUids", "array-contains", ALICE_UID).get());
});

test("Verified admin can write union notices/villages; normal users and unverified email spoofers cannot", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const spoofDb = testEnv.authenticatedContext("spoof_999", { email: ADMIN_EMAIL, email_verified: false }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    adminDb.collection("notices").doc("nt_1").set({
      title: "ইউনিয়ন সভা",
      body: "আগামীকাল সকাল ১০টায়",
      dateLabel: "আজ",
      tag: "জরুরি",
      urgent: true,
      updatedAt: now,
    })
  );

  await assertFails(
    spoofDb.collection("notices").doc("nt_2").set({
      title: "Spoof",
      body: "No",
      dateLabel: "আজ",
      tag: "নোটিশ",
      urgent: false,
      updatedAt: now,
    })
  );

  await assertFails(
    aliceDb.collection("notices").doc("nt_3").set({
      title: "User hack",
      body: "Blocked",
      dateLabel: "আজ",
      tag: "নোটিশ",
      urgent: false,
      updatedAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("notices").get());
});

test("Single profile per UID & private PII isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      name: "করিম মিয়া",
      villageOrWard: "পোটকাখালী",
      bio: "কৃষক",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cannot create profile under another UID
  await assertFails(
    aliceDb.collection("public_profiles").doc(BOB_UID).set({
      userId: BOB_UID,
      name: "Fake",
      villageOrWard: "নলী",
      bio: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Private PII doc strictly owner-only
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("info").set({
      userId: ALICE_UID,
      phoneNumber: "01700000000",
      favoriteContactIds: ["c1"],
      updatedAt: now,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("private").doc("info").get()
  );
});

test("Marketplace ownership and scoped orders", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("products").doc("p_1").set({
      ownerUid: ALICE_UID,
      title: "তাজা লাউ",
      description: "বাগান থেকে",
      priceTaka: 60,
      unit: "পিস",
      category: "PRODUCE",
      sellerName: "করিম",
      sellerPhone: "01711111111",
      sellerLocation: "খাজুরা",
      postedLabel: "এইমাত্র",
      sold: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot edit Alice's listing
  await assertFails(
    bobDb.collection("products").doc("p_1").update({ sold: true, updatedAt: now })
  );

  // Bob can place order
  await assertSucceeds(
    bobDb.collection("orders").doc("o_1").set({
      buyerUid: BOB_UID,
      sellerUid: ALICE_UID,
      productId: "p_1",
      productTitle: "তাজা লাউ",
      quantity: 2,
      totalTaka: 160,
      status: "অর্ডার গৃহীত",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Scoped queries succeed; unfiltered orders list fails
  await assertSucceeds(bobDb.collection("orders").where("buyerUid", "==", BOB_UID).get());
  await assertSucceeds(aliceDb.collection("orders").where("sellerUid", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("orders").get());
});

test("Real-time 1-to-1 chat threads restrict access strictly to memberUids", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const eveDb = testEnv.authenticatedContext("eve_789").firestore();
  const now = new Date(Date.now() - 1000);

  const threadId = `${ALICE_UID}_${BOB_UID}`;
  // Regression test: sendChatMessage calls get() before creating the thread
  await assertSucceeds(aliceDb.collection("chat_threads").doc(threadId).get());
  await assertFails(eveDb.collection("chat_threads").doc(threadId).get());

  await assertSucceeds(
    aliceDb.collection("chat_threads").doc(threadId).set({
      memberUids: [ALICE_UID, BOB_UID],
      memberNames: { [ALICE_UID]: "করিম", [BOB_UID]: "রহিম" },
      lastMessage: "আসসালামু আলাইকুম",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("chat_threads").doc(threadId).collection("messages").doc("m_1").set({
      memberUids: [ALICE_UID, BOB_UID],
      senderUid: ALICE_UID,
      senderName: "করিম",
      text: "আসসালামু আলাইকুম",
      createdAt: now,
    })
  );

  await assertSucceeds(bobDb.collection("chat_threads").where("memberUids", "array-contains", BOB_UID).get());
  await assertSucceeds(
    bobDb.collection("chat_threads").doc(threadId).collection("messages").where("memberUids", "array-contains", BOB_UID).get()
  );
  await assertFails(eveDb.collection("chat_threads").doc(threadId).get());
  await assertFails(eveDb.collection("chat_threads").doc(threadId).collection("messages").doc("m_1").get());
});
