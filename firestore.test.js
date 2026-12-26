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
const CHARLIE_UID = "charlie_789";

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

function validProfile(uid, extra = {}) {
  const ts = new Date(Date.now() - 2000);
  return {
    userId: uid,
    displayName: "Carlos Méndez",
    email: "carlos@example.com",
    gamesPlayed: 0,
    gamesWon: 0,
    pointsTotal: 0,
    floresCount: 0,
    trucosWon: 0,
    envidosWon: 0,
    createdAt: ts,
    updatedAt: ts,
    ...extra,
  };
}

function validMatch(uid, extra = {}) {
  const ts = new Date(Date.now() - 2000);
  return {
    userId: uid,
    mode: "4P_SCOREKEEPER",
    teamAName: "Nosotros",
    teamBName: "Ellos",
    teamAPlayers: ["Carlos", "Luis"],
    teamBPlayers: ["Pedro", "José"],
    scoreA: 24,
    scoreB: 18,
    targetScore: 24,
    winnerTeam: "A",
    trucoPointsA: 15,
    trucoPointsB: 9,
    envidoPointsA: 6,
    envidoPointsB: 6,
    florPointsA: 3,
    florPointsB: 3,
    handsCount: 9,
    durationSeconds: 720,
    createdAt: ts,
    updatedAt: ts,
    ...extra,
  };
}

function validPlayer(uid, extra = {}) {
  const ts = new Date(Date.now() - 2000);
  return {
    userId: uid,
    name: "Carlos",
    gamesPlayed: 1,
    gamesWon: 1,
    pointsScored: 24,
    trucosWon: 3,
    envidosWon: 1,
    floresCount: 1,
    pericoCount: 1,
    streakCurrent: 1,
    streakBest: 1,
    createdAt: ts,
    updatedAt: ts,
    ...extra,
  };
}

function validRoom(hostUid, extra = {}) {
  const ts = new Date(Date.now() - 2000);
  return {
    hostUid,
    roomCode: "TRU123",
    status: "waiting",
    maxPlayers: 2,
    targetScore: 24,
    withFlor: true,
    playerUids: [hostUid],
    playerNames: ["Carlos"],
    playerTeams: ["A"],
    scoreA: 0,
    scoreB: 0,
    handNumber: 0,
    trickNumber: 1,
    manoIndex: 0,
    turnUid: hostUid,
    viraCode: "",
    tableCards: [],
    trickWinners: [],
    trucoLevel: 0,
    trucoCallerTeam: "",
    envidoState: "",
    envidoStake: 0,
    envidoCallerTeam: "",
    florState: "",
    florCallerTeam: "",
    pendingCall: "",
    pendingFromTeam: "",
    pendingFromUid: "",
    lastEvent: "Sala creada",
    winnerTeam: "",
    createdAt: ts,
    updatedAt: ts,
    ...extra,
  };
}

test("Unauthenticated users cannot access any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("matches").get());
  await assertFails(unauth.collection("rooms").where("status", "==", "waiting").get());
  await assertFails(unauth.collection("rooms").doc("room_1").set(validRoom(ALICE_UID)));
});

test("User profile isolation and schema validation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(alice.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID)));
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).update({
    gamesPlayed: 1,
    gamesWon: 1,
    updatedAt: new Date(Date.now() - 500),
  }));

  // Cross-user read/write denied (PII isolation)
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(bob.collection("users").doc(ALICE_UID).update({ displayName: "Hack" }));

  // Future timestamp rejected
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      displayName: "Future",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Ghost field rejected
  await assertFails(
    bob.collection("users").doc(BOB_UID).set(validProfile(BOB_UID, { isAdmin: true }))
  );
});

test("Matches and players subcollections enforce owner-only access", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("matches").doc("m1").set(validMatch(ALICE_UID))
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("matches").get()
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("players").doc("p_carlos").set(validPlayer(ALICE_UID))
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("players").get()
  );

  // Cross-user denied
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("matches").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("players").doc("p_carlos").get());
  // @DocumentId extra "id" rejected
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("matches").doc("m2").set(validMatch(ALICE_UID, { id: "m2" }))
  );
});

test("Multiplayer room lobby, join, gameplay, hands, and chat", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlie = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  // Host creates waiting room
  await assertSucceeds(alice.collection("rooms").doc("room_1").set(validRoom(ALICE_UID)));

  // Waiting lobby query matches rules
  await assertSucceeds(bob.collection("rooms").where("status", "==", "waiting").get());
  // Join-by-code query filtered by status == waiting matches rules
  await assertSucceeds(
    bob.collection("rooms")
      .where("status", "==", "waiting")
      .where("roomCode", "==", "TRU123")
      .limit(5)
      .get()
  );
  // Unfiltered rooms query rejected
  await assertFails(bob.collection("rooms").get());

  // Bob joins waiting room
  await assertSucceeds(
    bob.collection("rooms").doc("room_1").update({
      playerUids: [ALICE_UID, BOB_UID],
      playerNames: ["Carlos", "Ana"],
      playerTeams: ["A", "B"],
      status: "playing",
      lastEvent: "Ana entró a la sala",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Online counter-raise (Retruco) update matches rules
  await assertSucceeds(
    alice.collection("rooms").doc("room_1").update({
      trucoLevel: 1,
      trucoCallerTeam: "B",
      pendingCall: "retruco",
      pendingFromTeam: "A",
      pendingFromUid: ALICE_UID,
      pendingReturnTurnUid: BOB_UID,
      turnUid: BOB_UID,
      turnStartedAt: new Date(Date.now() - 400),
      turnDurationSec: 30,
      lastEvent: "Carlos subió la apuesta: ¡Retruco!",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // My active rooms query succeeds
  await assertSucceeds(
    alice.collection("rooms").where("playerUids", "array-contains", ALICE_UID).get()
  );

  // Charlie (non-member) cannot read playing room
  await assertFails(charlie.collection("rooms").doc("room_1").get());

  // Host deals hands
  const ts = new Date(Date.now() - 500);
  await assertSucceeds(
    alice.collection("rooms").doc("room_1").collection("hands").doc(ALICE_UID).set({
      hostUid: ALICE_UID,
      ownerUid: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      cards: ["E1", "O7", "B11"],
      handNumber: 1,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    alice.collection("rooms").doc("room_1").collection("hands").doc(BOB_UID).set({
      hostUid: ALICE_UID,
      ownerUid: BOB_UID,
      memberUids: [ALICE_UID, BOB_UID],
      cards: ["C1", "E3", "O2"],
      handNumber: 1,
      updatedAt: ts,
    })
  );

  // Bob can read his own hand, NOT Alice's hand
  await assertSucceeds(bob.collection("rooms").doc("room_1").collection("hands").doc(BOB_UID).get());
  await assertFails(bob.collection("rooms").doc("room_1").collection("hands").doc(ALICE_UID).get());

  // Chat messages with denormalized memberUids
  await assertSucceeds(
    bob.collection("rooms").doc("room_1").collection("messages").doc("msg1").set({
      senderUid: BOB_UID,
      senderName: "Ana",
      text: "¡Truco!",
      memberUids: [ALICE_UID, BOB_UID],
      kind: "chant",
      createdAt: ts,
    })
  );
  await assertSucceeds(
    alice.collection("rooms").doc("room_1").collection("messages")
      .where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(
    charlie.collection("rooms").doc("room_1").collection("messages").get()
  );
  await assertFails(
    charlie.collection("rooms").doc("room_1").collection("messages").doc("msg1").get()
  );
  await assertFails(
    charlie.collection("rooms").doc("room_1").collection("messages")
      .where("memberUids", "array-contains", ALICE_UID).get()
  );
  const charlieSnap = await assertSucceeds(
    charlie.collection("rooms").doc("room_1").collection("messages")
      .where("memberUids", "array-contains", CHARLIE_UID).get()
  );
  if (!charlieSnap.empty) {
    throw new Error("Expected zero messages visible to non-member Charlie");
  }
  // Messages are immutable
  await assertFails(
    bob.collection("rooms").doc("room_1").collection("messages").doc("msg1").update({ text: "edit" })
  );

  // Terminal state lock: finish room, then reject subsequent updates
  await assertSucceeds(
    alice.collection("rooms").doc("room_1").update({
      status: "finished",
      winnerTeam: "A",
      scoreA: 24,
      lastEvent: "Victoria de Nosotros",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    alice.collection("rooms").doc("room_1").update({
      scoreA: 30,
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Room turn timer, reveals, reactions, and private 2v2 team signals", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlie = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const dave = testEnv.authenticatedContext("dave_000").firestore();
  const ts = new Date(Date.now() - 1000);

  await assertSucceeds(
    alice.collection("rooms").doc("room_4p").set(
      validRoom(ALICE_UID, {
        maxPlayers: 4,
        playerUids: [ALICE_UID],
        playerNames: ["Alice"],
        playerTeams: ["A"],
        pendingReturnTurnUid: "",
        handFinished: false,
        turnStartedAt: ts,
        turnDurationSec: 30,
        envidoReveals: [],
        florReveals: [],
        showdownSummary: "",
        quickReactionUid: "",
        quickReactionText: "",
      })
    )
  );

  await assertSucceeds(
    bob.collection("rooms").doc("room_4p").update({
      playerUids: [ALICE_UID, BOB_UID],
      playerNames: ["Alice", "Bob"],
      playerTeams: ["A", "B"],
      status: "waiting",
      lastEvent: "Bob entró (2/4)",
      turnStartedAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    charlie.collection("rooms").doc("room_4p").update({
      playerUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      playerNames: ["Alice", "Bob", "Charlie"],
      playerTeams: ["A", "B", "A"],
      status: "waiting",
      lastEvent: "Charlie entró (3/4)",
      turnStartedAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    dave.collection("rooms").doc("room_4p").update({
      playerUids: [ALICE_UID, BOB_UID, CHARLIE_UID, "dave_000"],
      playerNames: ["Alice", "Bob", "Charlie", "Dave"],
      playerTeams: ["A", "B", "A", "B"],
      status: "playing",
      lastEvent: "Dave entró (4/4)",
      turnStartedAt: ts,
      updatedAt: ts,
    })
  );

  // Valid gameplay update with reveals, handFinished, return turn, and quick reaction
  await assertSucceeds(
    alice.collection("rooms").doc("room_4p").update({
      pendingReturnTurnUid: BOB_UID,
      handFinished: true,
      turnStartedAt: ts,
      turnDurationSec: 30,
      envidoReveals: [`${ALICE_UID}:Alice:31`, `${BOB_UID}:Bob:27`],
      showdownSummary: "Envido: Alice (31) venció a Bob (27)",
      quickReactionUid: ALICE_UID,
      quickReactionText: "¡Buena esa!",
      quickReactionAt: ts,
      updatedAt: ts,
    })
  );

  // Alice sends private signal to Team A teammate Charlie ONLY
  await assertSucceeds(
    alice.collection("rooms").doc("room_4p").collection("signals").doc("sig1").set({
      senderUid: ALICE_UID,
      senderName: "Alice",
      team: "A",
      partnerUids: [ALICE_UID, CHARLIE_UID],
      signalCode: "perico",
      signalTitle: "Perico",
      gesture: "Levantar ambas cejas",
      createdAt: ts,
    })
  );

  // Teammate Charlie can read the signal
  await assertSucceeds(
    charlie.collection("rooms").doc("room_4p").collection("signals").doc("sig1").get()
  );
  await assertSucceeds(
    charlie.collection("rooms").doc("room_4p").collection("signals")
      .where("partnerUids", "array-contains", CHARLIE_UID).get()
  );

  // Rival Bob CANNOT read Alice/Charlie's signal directly or via query
  await assertFails(
    bob.collection("rooms").doc("room_4p").collection("signals").doc("sig1").get()
  );
  await assertFails(
    bob.collection("rooms").doc("room_4p").collection("signals")
      .where("partnerUids", "array-contains", ALICE_UID).get()
  );
  const bobSnap = await assertSucceeds(
    bob.collection("rooms").doc("room_4p").collection("signals")
      .where("partnerUids", "array-contains", BOB_UID).get()
  );
  if (!bobSnap.empty) {
    throw new Error("Expected zero Team A signals visible to rival Bob");
  }

  // Signal cannot be edited or spoofed as another sender
  await assertFails(
    charlie.collection("rooms").doc("room_4p").collection("signals").doc("sig1").update({
      signalTitle: "Fake",
    })
  );
  await assertFails(
    bob.collection("rooms").doc("room_4p").collection("signals").doc("sig2").set({
      senderUid: ALICE_UID,
      senderName: "Alice",
      team: "A",
      partnerUids: [ALICE_UID, CHARLIE_UID],
      signalCode: "perico",
      signalTitle: "Perico",
      gesture: "Spoof",
      createdAt: ts,
    })
  );
});

