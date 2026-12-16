const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const CHILD_UID = "child_uid_1";
const OTHER_CHILD_UID = "child_uid_2";
const PARENT_UID = "parent_uid_1";
const OTHER_PARENT_UID = "parent_uid_2";
const CHILD_CODE = "AS-482917";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msOffset = 10000) {
  return new Date(Date.now() - msOffset);
}

function makeChildProfilePayload(parentUids = []) {
  const ts = pastDate(5000);
  return {
    childCode: CHILD_CODE,
    childUid: CHILD_UID,
    childName: "Aarav Sharma",
    initials: "AS",
    parentUids,
    usageAccessEnabled: true,
    contentMonitorEnabled: true,
    totalScreenMinutesToday: 85,
    socialMediaMinutesToday: 40,
    videoMinutesToday: 30,
    searchBrowserMinutesToday: 15,
    topAppsSummary: ["Instagram|Social Media|40|6", "YouTube|Video & Streaming|30|4"],
    recentWatchedItems: ["YouTube|Science Experiments for Kids|1734300000000"],
    recentSearchQueries: ["Google|solar system facts|1734300100000"],
    behaviorSummary: "Balanced screen habits with educational video interests.",
    behaviorRiskLevel: "LOW",
    behaviorSignals: ["Curious science searches"],
    parentTips: ["Ask what experiments looked coolest today."],
    createdAt: ts,
    updatedAt: ts,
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

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(CHILD_UID).get());
  await assertFails(unauthDb.collection("child_profiles").doc(CHILD_CODE).get());
  await assertFails(unauthDb.collection("child_profiles").get());
  await assertFails(
    unauthDb.collection("users").doc(CHILD_UID).set({
      userId: CHILD_UID,
      role: "CHILD",
      displayName: "Aarav",
      estimatedAge: 12,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("User profile enforces single-login immutable role and user isolation", async () => {
  const childDb = testEnv.authenticatedContext(CHILD_UID).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID).firestore();
  const ts = pastDate();

  await assertSucceeds(
    childDb.collection("users").doc(CHILD_UID).set({
      userId: CHILD_UID,
      role: "CHILD",
      displayName: "Aarav Sharma",
      estimatedAge: 12,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Child can set childCode once when entering name
  await assertSucceeds(
    childDb.collection("users").doc(CHILD_UID).update({
      childCode: CHILD_CODE,
      displayName: "Aarav Sharma",
      updatedAt: pastDate(1000),
    })
  );

  // Role escalation or changing scanned role is strictly rejected
  await assertFails(
    childDb.collection("users").doc(CHILD_UID).update({
      role: "PARENT",
      updatedAt: pastDate(500),
    })
  );

  // Future timestamp spoofing fails
  await assertFails(
    parentDb.collection("users").doc(PARENT_UID).set({
      userId: PARENT_UID,
      role: "PARENT",
      displayName: "Parent User",
      estimatedAge: 38,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: pastDate(),
    })
  );

  // Cross-user read rejected
  await assertFails(parentDb.collection("users").doc(CHILD_UID).get());
});

test("Child creates profile, parent links by ID, and unlinked users cannot scrape", async () => {
  const childDb = testEnv.authenticatedContext(CHILD_UID).firestore();
  const otherChildDb = testEnv.authenticatedContext(OTHER_CHILD_UID).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID).firestore();
  const otherParentDb = testEnv.authenticatedContext(OTHER_PARENT_UID).firestore();
  const ts = pastDate();

  await assertSucceeds(
    childDb.collection("users").doc(CHILD_UID).set({
      userId: CHILD_UID,
      role: "CHILD",
      displayName: "Aarav Sharma",
      estimatedAge: 12,
      childCode: CHILD_CODE,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    parentDb.collection("users").doc(PARENT_UID).set({
      userId: PARENT_UID,
      role: "PARENT",
      displayName: "Parent",
      estimatedAge: 36,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    otherChildDb.collection("users").doc(OTHER_CHILD_UID).set({
      userId: OTHER_CHILD_UID,
      role: "CHILD",
      displayName: "Other Kid",
      estimatedAge: 11,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Child creates profile
  await assertSucceeds(
    childDb.collection("child_profiles").doc(CHILD_CODE).set(makeChildProfilePayload([]))
  );

  // Reject extra @DocumentId 'id' field
  await assertFails(
    childDb.collection("child_profiles").doc("XX-123456").set({
      ...makeChildProfilePayload([]),
      id: "XX-123456",
      childCode: "XX-123456",
    })
  );

  // Unfiltered collection list rejected
  await assertFails(parentDb.collection("child_profiles").get());

  // Other child cannot read this child's profile
  await assertFails(otherChildDb.collection("child_profiles").doc(CHILD_CODE).get());

  // Verified parent can look up by exact childCode and link themselves
  await assertSucceeds(parentDb.collection("child_profiles").doc(CHILD_CODE).get());
  await assertSucceeds(
    parentDb.collection("child_profiles").doc(CHILD_CODE).update({
      parentUids: [PARENT_UID],
      updatedAt: pastDate(1000),
    })
  );

  // Parent creates linked_children subcollection doc (supports unlimited children)
  await assertSucceeds(
    parentDb
      .collection("users")
      .doc(PARENT_UID)
      .collection("linked_children")
      .doc(CHILD_CODE)
      .set({
        parentUid: PARENT_UID,
        childCode: CHILD_CODE,
        childName: "Aarav Sharma",
        linkedAt: pastDate(1000),
      })
  );

  // Child cannot create a parent link under parent's subcollection
  await assertFails(
    childDb
      .collection("users")
      .doc(PARENT_UID)
      .collection("linked_children")
      .doc("ZZ-999999")
      .set({
        parentUid: PARENT_UID,
        childCode: "ZZ-999999",
        childName: "Fake",
        linkedAt: pastDate(1000),
      })
  );

  // Linked parent can query child_profiles using array-contains filter
  await assertSucceeds(
    parentDb.collection("child_profiles").where("parentUids", "array-contains", PARENT_UID).get()
  );

  // Unlinked parent trying to filter for PARENT_UID's children fails
  await assertFails(
    otherParentDb
      .collection("child_profiles")
      .where("parentUids", "array-contains", PARENT_UID)
      .get()
  );
});

test("Daily usage reports enforce ownership and query filter alignment", async () => {
  const childDb = testEnv.authenticatedContext(CHILD_UID).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID).firestore();
  const otherParentDb = testEnv.authenticatedContext(OTHER_PARENT_UID).firestore();
  const ts = pastDate();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.collection("users").doc(CHILD_UID).set({
      userId: CHILD_UID,
      role: "CHILD",
      displayName: "Aarav Sharma",
      estimatedAge: 12,
      childCode: CHILD_CODE,
      createdAt: ts,
      updatedAt: ts,
    });
    await adminDb.collection("users").doc(PARENT_UID).set({
      userId: PARENT_UID,
      role: "PARENT",
      displayName: "Parent",
      estimatedAge: 36,
      createdAt: ts,
      updatedAt: ts,
    });
    await adminDb.collection("child_profiles").doc(CHILD_CODE).set(makeChildProfilePayload([PARENT_UID]));
  });

  const reportPayload = {
    childCode: CHILD_CODE,
    childUid: CHILD_UID,
    parentUids: [PARENT_UID],
    reportDate: "2026-12-16",
    totalScreenMinutes: 90,
    socialMediaMinutes: 45,
    videoMinutes: 30,
    searchBrowserMinutes: 15,
    topAppsSummary: ["Instagram|Social Media|45|8"],
    watchedItems: ["YouTube|Robotics Tutorial|1734300000000"],
    searchQueries: ["Chrome|learn kotlin|1734300100000"],
    behaviorSummary: "High interest in STEM tutorials.",
    behaviorRiskLevel: "LOW",
    createdAt: ts,
    updatedAt: ts,
  };

  await assertSucceeds(
    childDb
      .collection("child_profiles")
      .doc(CHILD_CODE)
      .collection("reports")
      .doc("2026-12-16")
      .set(reportPayload)
  );

  // Linked parent can list filtered reports
  await assertSucceeds(
    parentDb
      .collection("child_profiles")
      .doc(CHILD_CODE)
      .collection("reports")
      .where("parentUids", "array-contains", PARENT_UID)
      .get()
  );

  // Unlinked parent cannot read or query reports
  await assertFails(
    otherParentDb
      .collection("child_profiles")
      .doc(CHILD_CODE)
      .collection("reports")
      .doc("2026-12-16")
      .get()
  );
  await assertFails(
    otherParentDb.collection("child_profiles").doc(CHILD_CODE).collection("reports").get()
  );
});
