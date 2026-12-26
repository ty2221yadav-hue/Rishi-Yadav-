const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_rishi_uid";
const OWNER_EMAIL = "rishiyada490@gmail.com";
const USER_UID = "public_user_123";
const OTHER_UID = "other_user_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function ownerDb() {
  return testEnv
    .authenticatedContext(OWNER_UID, {
      email: OWNER_EMAIL,
      email_verified: true,
    })
    .firestore();
}

function spoofedOwnerDb() {
  return testEnv
    .authenticatedContext("spoof_uid", {
      email: OWNER_EMAIL,
      email_verified: false,
    })
    .firestore();
}

function publicDb(uid = USER_UID) {
  return testEnv
    .authenticatedContext(uid, {
      email: "visitor@example.com",
      email_verified: true,
    })
    .firestore();
}

function validItemPayload(overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    ownerId: OWNER_UID,
    titleEn: "Cyber Varanasi Midnight Ghats",
    titleHi: "साइबर वाराणसी मध्यरात्रि घाट",
    promptText: "Cinematic photorealistic river ghat temple with orange lanterns",
    promptHi: "नदी घाट और केसरिया दियों का रात्रि दृश्य",
    mediaType: "PHOTO",
    category: "Heritage",
    aiModel: "Midjourney v6.1",
    aspectRatio: 0.75,
    mediaSource: "res:img_gallery_cyber_temple_1798214638686",
    published: true,
    allowDownload: true,
    featured: true,
    likesCount: 0,
    copiesCount: 0,
    createdAt: past,
    updatedAt: past,
    ...overrides,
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

test("Unauthenticated user: denied all reads and writes", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("gallery_items").where("published", "==", true).get());
  await assertFails(db.collection("gallery_items").doc("item_1").set(validItemPayload()));
  await assertFails(db.collection("users").doc(USER_UID).get());
});

test("Verified owner admin: can create, read drafts, update, and delete gallery items", async () => {
  const db = ownerDb();
  const past = new Date(Date.now() - 2000);

  await assertSucceeds(db.collection("gallery_items").doc("item_1").set(validItemPayload()));
  await assertSucceeds(
    db.collection("gallery_items").doc("draft_1").set(validItemPayload({ published: false }))
  );

  // Owner can list all items including drafts
  await assertSucceeds(db.collection("gallery_items").get());

  // Owner can publish/edit item while preserving immutable createdAt & ownerId
  await assertSucceeds(
    db.collection("gallery_items").doc("draft_1").update({
      titleEn: "Updated Draft",
      published: true,
      updatedAt: past,
    })
  );

  // Reject ghost/shadow field
  await assertFails(
    db.collection("gallery_items").doc("item_1").update({
      isVerified: true,
      updatedAt: past,
    })
  );

  // Reject @DocumentId 'id' inside write payload
  await assertFails(
    db.collection("gallery_items").doc("item_2").set(validItemPayload({ id: "item_2" }))
  );

  // Reject unsafe javascript: URL
  await assertFails(
    db.collection("gallery_items").doc("bad_url").set(
      validItemPayload({ mediaSource: "javascript:alert(1)" })
    )
  );

  // Reject future timestamp
  await assertFails(
    db.collection("gallery_items").doc("future_ts").set(
      validItemPayload({ createdAt: new Date(Date.now() + 60000) })
    )
  );

  // Owner can delete
  await assertSucceeds(db.collection("gallery_items").doc("draft_1").delete());
});

test("Spoofed unverified owner email: denied all admin privileges", async () => {
  const db = spoofedOwnerDb();
  await assertFails(db.collection("gallery_items").doc("item_spoof").set(validItemPayload({ ownerId: "spoof_uid" })));
  await assertFails(db.collection("gallery_items").get());
});

test("Public signed-in user: filtered published query succeeds; unfiltered query and drafts fail", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("gallery_items").doc("pub_1").set(validItemPayload({ published: true }));
    await ctx.firestore().collection("gallery_items").doc("draft_1").set(validItemPayload({ published: false }));
  });

  const db = publicDb();
  // Matches Kotlin public query: whereEqualTo("published", true)
  await assertSucceeds(db.collection("gallery_items").where("published", "==", true).get());
  await assertSucceeds(db.collection("gallery_items").doc("pub_1").get());

  // Unfiltered list or direct draft get MUST fail
  await assertFails(db.collection("gallery_items").get());
  await assertFails(db.collection("gallery_items").doc("draft_1").get());

  // Public cannot create, edit content, or delete
  await assertFails(db.collection("gallery_items").doc("hack_1").set(validItemPayload({ ownerId: USER_UID })));
  await assertFails(
    db.collection("gallery_items").doc("pub_1").update({
      titleEn: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(db.collection("gallery_items").doc("pub_1").delete());
});

test("Public signed-in user: can increment copiesCount by +1 and toggle likesCount by +/-1 only", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("gallery_items").doc("pub_1").set(validItemPayload({ likesCount: 5, copiesCount: 10 }));
  });

  const db = publicDb();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    db.collection("gallery_items").doc("pub_1").update({ copiesCount: 11, updatedAt: now })
  );
  await assertFails(
    db.collection("gallery_items").doc("pub_1").update({ copiesCount: 999, updatedAt: now })
  );
  await assertSucceeds(
    db.collection("gallery_items").doc("pub_1").update({ likesCount: 6, updatedAt: now })
  );
  await assertSucceeds(
    db.collection("gallery_items").doc("pub_1").update({ likesCount: 5, updatedAt: now })
  );
  await assertFails(
    db.collection("gallery_items").doc("pub_1").update({ likesCount: 10, updatedAt: now })
  );
});

test("Per-user preferences and likes subcollection: strictly isolated by UID", async () => {
  const alice = publicDb(USER_UID);
  const bob = publicDb(OTHER_UID);
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    alice.collection("users").doc(USER_UID).set({
      userId: USER_UID,
      language: "hi",
      updatedAt: now,
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(USER_UID).collection("likes").doc("pub_1").set({
      itemId: "pub_1",
      createdAt: now,
    })
  );
  await assertSucceeds(alice.collection("users").doc(USER_UID).collection("likes").get());

  // Cross-user access denied
  await assertFails(bob.collection("users").doc(USER_UID).get());
  await assertFails(bob.collection("users").doc(USER_UID).collection("likes").get());
  await assertFails(
    bob.collection("users").doc(USER_UID).collection("likes").doc("pub_2").set({
      itemId: "pub_2",
      createdAt: now,
    })
  );
});
