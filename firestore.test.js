const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_101";
const BOB_UID = "bob_uid_202";
const CHARLIE_UID = "charlie_uid_303";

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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users are denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("player_profiles").where("discoverable", "==", true).get());
  await assertFails(unauthDb.collection("challenges").where("openLobby", "==", true).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("training_sessions").doc("s1").set({
      userId: ALICE_UID,
      moduleType: "SHOOTING",
      moveName: "Jump Shot",
      durationSeconds: 120,
      repetitions: 20,
      overallScore: 88,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("UserAccount PII isolation: owner CRUD succeeds, cross-user get/list/write fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Hoops",
      email: "alice@example.com",
      language: "en",
      notificationsEnabled: true,
      publicProfile: true,
      onboardingCompleted: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Partial update allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      language: "fr",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user PII read/write rejected
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ language: "ar", updatedAt: new Date(Date.now() - 1000) }));

  // Ghost field & future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      language: "ar",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("PlayerProfile discovery and Leaderboard query alignment", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("player_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "AliceBuckets",
      position: "PG",
      skillLevel: "Advanced",
      dominantHand: "Right",
      heightCm: 182,
      weightKg: 75,
      trainingGoal: "Improve 3PT release",
      overallRating: 87,
      shootingRating: 89,
      dribblingRating: 85,
      totalSessions: 12,
      totalReps: 640,
      totalMinutes: 180,
      streakDays: 4,
      discoverable: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Filtered discoverable query succeeds
  await assertSucceeds(bobDb.collection("player_profiles").where("discoverable", "==", true).get());

  // Unfiltered list fails
  await assertFails(bobDb.collection("player_profiles").get());

  // Bob cannot overwrite Alice's profile
  await assertFails(
    bobDb.collection("player_profiles").doc(ALICE_UID).update({
      overallRating: 99,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("TrainingSessions, ExerciseHistory, and AiAnalysis user-scoped subcollections", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("training_sessions").doc("sess_1").set({
      userId: ALICE_UID,
      moduleType: "SHOOTING",
      moveName: "Catch & Shoot",
      durationSeconds: 300,
      repetitions: 40,
      overallScore: 91,
      balanceScore: 90,
      kneeScore: 88,
      elbowScore: 94,
      releaseScore: 92,
      followThroughScore: 91,
      feedbackSummary: "Clean high release and balanced base.",
      strengths: ["Consistent elbow tuck"],
      improvements: ["Deeper knee flexion"],
      modelVersion: "mlkit-pose-18",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject @DocumentId 'id' inside write body
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("training_sessions").doc("sess_2").set({
      id: "sess_2",
      userId: ALICE_UID,
      moduleType: "DRIBBLING",
      moveName: "Crossover",
      durationSeconds: 180,
      repetitions: 120,
      overallScore: 84,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("exercise_history").doc("hist_1").set({
      userId: ALICE_UID,
      programId: "prog_shooter",
      programTitle: "Elite Shooter Blueprint",
      category: "Shooting",
      difficulty: "Intermediate",
      drillTitle: "Form Shooting 1-Hand",
      durationMinutes: 15,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("ai_analysis").doc("ai_1").set({
      userId: ALICE_UID,
      analysisType: "SESSION_REVIEW",
      title: "Jump Shot Mechanics Breakdown",
      summary: "Maintain 125-degree knee load before upward impulse.",
      recommendations: ["Add 3x20 one-hand form shots"],
      focusAreas: ["Knee Flexion", "Follow-Through"],
      modelUsed: "gemini-4-hydrogen",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("training_sessions").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("training_sessions").get());
});

test("Friend requests: sender creates, recipient accepts, terminal state locked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("friend_requests").doc("req_1").set({
      fromUid: ALICE_UID,
      toUid: BOB_UID,
      fromName: "Alice",
      toName: "Bob",
      fromPosition: "PG",
      status: "pending",
      participantUids: [ALICE_UID, BOB_UID],
      createdAt: past,
      updatedAt: past,
    })
  );

  // Alice cannot self-accept her own outgoing request
  await assertFails(
    aliceDb.collection("friend_requests").doc("req_1").update({
      status: "accepted",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob accepts
  await assertSucceeds(
    bobDb.collection("friend_requests").doc("req_1").update({
      status: "accepted",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Terminal lock: cannot revert to pending or declined
  await assertFails(
    bobDb.collection("friend_requests").doc("req_1").update({
      status: "declined",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Charlie cannot read
  await assertFails(charlieDb.collection("friend_requests").doc("req_1").get());
  await assertSucceeds(aliceDb.collection("friend_requests").where("participantUids", "array-contains", ALICE_UID).get());
});

test("Teams: create, join via discoverable code, leave, owner-only delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("teams").doc("team_1").set({
      name: "Apex Court",
      tag: "APEX",
      ownerId: ALICE_UID,
      joinCode: "BM2026",
      memberUids: [ALICE_UID],
      memberNames: ["Alice"],
      wins: 3,
      losses: 1,
      discoverable: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Query by joinCode + discoverable
  await assertSucceeds(
    bobDb.collection("teams").where("discoverable", "==", true).where("joinCode", "==", "BM2026").get()
  );

  // Bob joins team
  await assertSucceeds(
    bobDb.collection("teams").doc("team_1").update({
      memberUids: [ALICE_UID, BOB_UID],
      memberNames: ["Alice", "Bob"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot delete team
  await assertFails(bobDb.collection("teams").doc("team_1").delete());

  // Bob leaves team
  await assertSucceeds(
    bobDb.collection("teams").doc("team_1").update({
      memberUids: [ALICE_UID],
      memberNames: ["Alice"],
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Challenges: 1v1 lobby join, score submission, terminal state locking", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("challenges").doc("ch_1").set({
      creatorId: ALICE_UID,
      creatorName: "Alice",
      title: "Midnight 1v1 Shootout",
      mode: "1v1",
      category: "SHOOTING",
      targetReps: 25,
      status: "open",
      participantUids: [ALICE_UID],
      participantScores: { [ALICE_UID]: 0 },
      openLobby: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Bob joins open lobby
  await assertSucceeds(
    bobDb.collection("challenges").doc("ch_1").update({
      participantUids: [ALICE_UID, BOB_UID],
      status: "active",
      openLobby: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Alice submits final score and completes challenge
  await assertSucceeds(
    aliceDb.collection("challenges").doc("ch_1").update({
      participantScores: { [ALICE_UID]: 92, [BOB_UID]: 85 },
      status: "completed",
      winnerId: ALICE_UID,
      openLobby: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Terminal state lock: Bob cannot alter completed match
  await assertFails(
    bobDb.collection("challenges").doc("ch_1").update({
      winnerId: BOB_UID,
      updatedAt: new Date(Date.now() - 200),
    })
  );
});
