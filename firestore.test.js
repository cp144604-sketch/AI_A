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

function validSettingsPayload(uid, now) {
  return {
    userId: uid,
    channelHandle: "@mr_parmar_2007-ch",
    watermarkHandle: "@mr_parmar_2007_",
    youtubeConnected: false,
    dailyReelCount: 2,
    defaultDurationSec: 30,
    notificationsEnabled: true,
    notificationHour: 9,
    notificationMinute: 0,
    createdAt: now,
    updatedAt: now,
  };
}

function validReelPayload(uid, now, status = "PENDING_APPROVAL") {
  return {
    userId: uid,
    categoryId: "radha_krishna",
    shayariText: "રાધાની ભક્તિમાં શ્યામની બાંસુરી ગૂંજે છે,\nપ્રેમના આ સંગમમાં દરેક હૃદય પૂજે છે.",
    title: "રાધા કૃષ્ણ ગુજરાતી શાયરી #Shorts",
    description: "દૈનિક ગુજરાતી શાયરી રીલ્સ - @mr_parmar_2007-ch",
    hashtags: ["#GujaratiShayari", "#RadhaKrishna", "#Shorts"],
    trendingTopic: "Radha Krishna Bhakti",
    durationSec: 30,
    backgroundTheme: "RADHA_KRISHNA",
    animationStyle: "FADE_STAGGER",
    musicTrackId: "music_flute_devotional",
    musicVolume: 0.75,
    watermarkText: "@mr_parmar_2007_",
    subscribeOutro: true,
    status,
    viewsCount: 0,
    likesCount: 0,
    commentsCount: 0,
    watchTimeMinutes: 0.0,
    avgRetentionPercent: 0.0,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user cannot read or write settings, reels, or logs", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("reels").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("reels").doc("reel_1").set(validReelPayload(ALICE_UID, now))
  );
});

test("Owner can create & update settings and reels; immutable fields & approval gate enforced", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Settings create + partial update
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validSettingsPayload(ALICE_UID, created)));
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      dailyReelCount: 3,
      defaultDurationSec: 60,
      notificationsEnabled: true,
      notificationHour: 10,
      notificationMinute: 30,
      channelHandle: "@mr_parmar_2007-ch",
      watermarkHandle: "@mr_parmar_2007_",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reel create with new mood, hook, titleVariations, bestPostingTime, and festivalTag
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("reels").doc("reel_1").set({
      ...validReelPayload(ALICE_UID, created),
      moodId: "radha_krishna_bhakti",
      hookLine: "દિલને સ્પર્શી જાય એવી કૃષ્ણ શાયરી",
      titleVariations: [
        "રાધા કૃષ્ણ ગુજરાતી શાયરી #Shorts",
        "કાનાની બાંસુરી અને પ્રેમ ❤️ #Shorts",
        "હૃદય સ્પર્શી ગુજરાતી ભક્તિ શાયરી #Shorts"
      ],
      bestPostingTime: "07:00 AM – 09:00 AM IST (Morning Bhakti)",
      festivalTag: "janmashtami",
    })
  );

  // Custom background path attach succeeds without bypassing approval gate
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("reels").doc("reel_1").update({
      customBackgroundPath: "/data/user/0/com.example/files/backgrounds/bg_1.jpg",
      updatedAt: new Date(Date.now() - 600),
    })
  );

  // Mandatory Approval Gate: CANNOT publish directly from PENDING_APPROVAL without APPROVED first
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("reels").doc("reel_1").update({
      status: "PUBLISHED",
      youtubeVideoId: "yt_abc123",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Approve first
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("reels").doc("reel_1").update({
      status: "APPROVED",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Now Publish succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("reels").doc("reel_1").update({
      status: "PUBLISHED",
      youtubeVideoId: "yt_abc123",
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Analytics update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("reels").doc("reel_1").update({
      viewsCount: 1520,
      likesCount: 148,
      commentsCount: 12,
      watchTimeMinutes: 640.5,
      avgRetentionPercent: 84.2,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Duplicate upload blocked by rules once youtubeVideoId is set
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("reels").doc("reel_1").update({
      status: "PUBLISHED",
      youtubeVideoId: "yt_duplicate",
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Shadow update with extra id field fails on create
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("reels").doc("reel_2").set({
      ...validReelPayload(ALICE_UID, created),
      id: "reel_2",
    })
  );

  // Upload log create succeeds, update fails
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("uploadLogs").doc("log_1").set({
      userId: ALICE_UID,
      reelId: "reel_1",
      reelTitle: "રાધા કૃષ્ણ ગુજરાતી શાયરી #Shorts",
      action: "UPLOAD_SUCCESS",
      youtubeVideoId: "yt_abc123",
      message: "Uploaded Short to @mr_parmar_2007-ch",
      createdAt: new Date(Date.now() - 150),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("uploadLogs").doc("log_1").update({
      message: "tampered",
    })
  );
});

test("Cross-user isolation: Alice cannot access or modify Bob's reels or settings", async () => {
  const now = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).set(validSettingsPayload(BOB_UID, now));
    await db.collection("users").doc(BOB_UID).collection("reels").doc("bob_reel").set(validReelPayload(BOB_UID, now));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("reels").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("reels").doc("bob_reel").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("reels").doc("bob_reel").update({
      status: "REJECTED",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});
