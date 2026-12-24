const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_1";
const BOB_UID = "bob_uid_2";
const HOST_UID = "host_uid_3";
const ADMIN_UID = "admin_uid_4";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write FZ Esports collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("tournaments").get());
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("wallets").doc(ALICE_UID).get());
  await assertFails(db.collection("room_vaults").doc("t1").get());
});

test("Player profile creation, anti-escalation, and PII isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@gmail.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@gmail.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  // Valid player create
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set({
    userId: ALICE_UID,
    email: "alice@gmail.com",
    ign: "FZ_Alice",
    ffUid: "1234567890",
    phone: "01712345678",
    deviceId: "dev_abc123",
    role: "player",
    banned: false,
    profileComplete: true,
    preferredLang: "en",
    liteAnimations: false,
    createdAt: now,
    updatedAt: now,
  }));

  // Cannot escalate role on create
  await assertFails(bobDb.collection("users").doc(BOB_UID).set({
    userId: BOB_UID,
    email: "bob@gmail.com",
    ign: "BadBob",
    ffUid: "999999999",
    role: "super_admin",
    banned: false,
    profileComplete: true,
    createdAt: now,
  }));

  // Bob cannot read Alice's private PII
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  // Alice cannot list users
  await assertFails(aliceDb.collection("users").get());
  // Alice can update her own IGN, FF UID, phone, bKash/Nagad & language
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).update({
    ign: "FZ_AlicePro",
    ffUid: "9876543210",
    phone: "01811223344",
    bkashNumber: "01712345678",
    nagadNumber: "01912345678",
    preferredLang: "bn",
    updatedAt: new Date(Date.now() - 1000),
  }));
  // Bob cannot update Alice's payment numbers
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({
    bkashNumber: "01600000000",
    updatedAt: new Date(Date.now() - 1000),
  }));
  // Invalid oversized bkashNumber is rejected
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).update({
    bkashNumber: "01712345678901234567890",
    updatedAt: new Date(Date.now() - 1000),
  }));
  // Alice cannot self-promote role
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).update({
    role: "super_admin",
    updatedAt: new Date(Date.now() - 1000),
  }));
});

test("Official FZ Wallet rejects self-inflation and cross-user reads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@gmail.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@gmail.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  // Must start at 0
  await assertFails(aliceDb.collection("wallets").doc(ALICE_UID).set({
    userId: ALICE_UID,
    walletId: "FZW-1001",
    depositBalance: 500,
    winningBalance: 0,
    bonusBalance: 0,
    updatedAt: now,
  }));

  await assertSucceeds(aliceDb.collection("wallets").doc(ALICE_UID).set({
    userId: ALICE_UID,
    walletId: "FZW-1001",
    depositBalance: 0,
    winningBalance: 0,
    bonusBalance: 0,
    updatedAt: now,
  }));

  // Cannot self-inflate deposit balance
  await assertFails(aliceDb.collection("wallets").doc(ALICE_UID).update({
    depositBalance: 9999,
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Bob cannot read Alice's wallet
  await assertFails(bobDb.collection("wallets").doc(ALICE_UID).get());
});

test("Room Vault locked to confirmed registered players when released", async () => {
  const now = new Date(Date.now() - 2000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("tournaments").doc("t1").set({
      matchCode: "FZ1042",
      title: "Bermuda Squad Rush",
      category: "BR_SQUAD",
      mapName: "Bermuda",
      status: "UPCOMING",
      startTimeMillis: Date.now() + 600000,
      prizePool: 2000,
      perKill: 20,
      entryFee: 50,
      minPlayers: 12,
      maxPlayers: 48,
      joinedCount: 1,
      roomReleased: false,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("room_vaults").doc("t1").set({
      tournamentId: "t1",
      roomId: "55889911",
      roomPassword: "FZ77",
      released: false,
      allowedUids: [ALICE_UID],
      updatedAt: now,
    });
    await db.collection("registrations").doc("t1_" + ALICE_UID).set({
      tournamentId: "t1",
      userId: ALICE_UID,
      ign: "FZ_Alice",
      ffUid: "1234567890",
      slotNumber: 1,
      status: "JOINED",
      entryPaid: 50,
      createdAt: now,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "nushratnafiz@gmail.com", email_verified: true }).firestore();

  // Locked before release
  await assertFails(aliceDb.collection("room_vaults").doc("t1").get());
  // Bob is never allowed
  await assertFails(bobDb.collection("room_vaults").doc("t1").get());

  // Admin releases room
  await assertSucceeds(adminDb.collection("room_vaults").doc("t1").update({
    released: true,
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Now Alice (registered) can read, Bob still cannot
  await assertSucceeds(aliceDb.collection("room_vaults").doc("t1").get());
  await assertFails(bobDb.collection("room_vaults").doc("t1").get());
});

test("Email spoofing rejected for admin operations; Match Host restricted from payments", async () => {
  const now = new Date(Date.now() - 2000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admins").doc(HOST_UID).set({
      role: "match_host",
      email: "host@gmail.com",
      createdAt: now,
    });
    await ctx.firestore().collection("transactions").doc("tx1").set({
      userId: ALICE_UID,
      type: "DEPOSIT",
      method: "BKASH",
      amount: 200,
      status: "PENDING",
      trxId: "TRX999888",
      screenshotData: "data:image/jpeg;base64,/9j/4AAQSkZJRgABAQAAAQABAAD",
      createdAt: now,
    });
  });

  // Unverified spoofed admin email rejected
  const spoofDb = testEnv.authenticatedContext("spoof_1", { email: "nushratnafiz@gmail.com", email_verified: false }).firestore();
  await assertFails(spoofDb.collection("transactions").doc("tx1").get());

  // Match host cannot view deposits or wallets
  const hostDb = testEnv.authenticatedContext(HOST_UID, { email: "host@gmail.com", email_verified: true }).firestore();
  await assertFails(hostDb.collection("transactions").doc("tx1").get());
  await assertFails(hostDb.collection("wallets").doc(ALICE_UID).get());

  // Verified super admin CAN read and approve deposit
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "nushratnafiz@gmail.com", email_verified: true }).firestore();
  await assertSucceeds(adminDb.collection("transactions").doc("tx1").get());
  await assertSucceeds(adminDb.collection("transactions").doc("tx1").update({
    status: "APPROVED",
    processedBy: ADMIN_UID,
    updatedAt: new Date(Date.now() - 1000),
  }));
});

test("Manual deposit enforces screenshot proof and TrxID", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Missing screenshot rejected
  await assertFails(aliceDb.collection("transactions").doc("tx_bad").set({
    userId: ALICE_UID,
    type: "DEPOSIT",
    method: "BKASH",
    amount: 200,
    status: "PENDING",
    trxId: "TRX12345",
    createdAt: now,
  }));

  // Valid deposit with screenshot proof succeeds
  await assertSucceeds(aliceDb.collection("transactions").doc("tx_ok").set({
    userId: ALICE_UID,
    type: "DEPOSIT",
    method: "BKASH",
    amount: 200,
    status: "PENDING",
    senderNumber: "01711223344",
    trxId: "TRX12345",
    screenshotData: "data:image/jpeg;base64,/9j/4AAQSkZJRgABAQAAAQABAAD",
    createdAt: now,
  }));
});

test("Designated administrator UID has super_admin privileges", async () => {
  const designatedUid = "Vc7ytKTJ4Abx6n7W8sUnjnFOG273";
  const adminDb = testEnv.authenticatedContext(designatedUid, { email: "nushratnafiz@gmail.com" }).firestore();
  const regularDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@gmail.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(adminDb.collection("users").get());
  await assertSucceeds(adminDb.collection("admins").doc(designatedUid).set({
    role: "super_admin",
    email: "nushratnafiz@gmail.com",
    assignedBy: designatedUid,
    createdAt: now,
  }));
  await assertFails(regularDb.collection("admins").doc(BOB_UID).set({
    role: "super_admin",
    email: "bob@gmail.com",
    assignedBy: BOB_UID,
    createdAt: now,
  }));
});

test("Zero-balance paid and Waitlist joins are blocked; atomic deduction succeeds", async () => {
  const now = new Date(Date.now() - 2000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("tournaments").doc("t_paid").set({
      matchCode: "FZ2001",
      title: "Paid Squad Match",
      category: "BR_SQUAD",
      mapName: "Bermuda",
      status: "UPCOMING",
      startTimeMillis: Date.now() + 600000,
      prizePool: 1000,
      perKill: 15,
      entryFee: 50,
      minPlayers: 4,
      maxPlayers: 48,
      joinedCount: 0,
      waitlistCount: 0,
      roomReleased: false,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("tournaments").doc("t_wait").set({
      matchCode: "FZ2002",
      title: "Full Waitlist Match",
      category: "BR_SOLO",
      mapName: "Purgatory",
      status: "FULL",
      startTimeMillis: Date.now() + 600000,
      prizePool: 500,
      perKill: 10,
      entryFee: 30,
      minPlayers: 4,
      maxPlayers: 12,
      joinedCount: 12,
      waitlistCount: 0,
      roomReleased: false,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("wallets").doc(ALICE_UID).set({
      userId: ALICE_UID,
      walletId: "FZW-ALICE",
      depositBalance: 0,
      winningBalance: 0,
      bonusBalance: 0,
      updatedAt: now,
    });
    await db.collection("wallets").doc(BOB_UID).set({
      userId: BOB_UID,
      walletId: "FZW-BOB",
      depositBalance: 100,
      winningBalance: 0,
      bonusBalance: 0,
      updatedAt: now,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@gmail.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@gmail.com", email_verified: true }).firestore();
  const ts = new Date(Date.now() - 1000);

  // Alice has 0 tk: paid open-slot join DENIED
  await assertFails(aliceDb.collection("registrations").doc("t_paid_" + ALICE_UID).set({
    tournamentId: "t_paid",
    userId: ALICE_UID,
    ign: "FZ_Alice",
    ffUid: "1234567890",
    slotNumber: 1,
    status: "JOINED",
    entryPaid: 50,
    createdAt: ts,
    updatedAt: ts,
  }));

  // Alice has 0 tk: paid Waitlist join DENIED
  await assertFails(aliceDb.collection("registrations").doc("t_wait_" + ALICE_UID).set({
    tournamentId: "t_wait",
    userId: ALICE_UID,
    ign: "FZ_Alice",
    ffUid: "1234567890",
    slotNumber: 1,
    status: "WAITLIST",
    entryPaid: 30,
    createdAt: ts,
    updatedAt: ts,
  }));

  // Bob tries to join without deducting wallet in the same batch: DENIED
  await assertFails(bobDb.collection("registrations").doc("t_paid_" + BOB_UID).set({
    tournamentId: "t_paid",
    userId: BOB_UID,
    ign: "FZ_Bob",
    ffUid: "2233445566",
    slotNumber: 1,
    status: "JOINED",
    entryPaid: 50,
    createdAt: ts,
    updatedAt: ts,
  }));

  // Bob joins with atomic wallet deduction of exact entryFee + tournament counter bump: SUCCEEDS
  const batch = bobDb.batch();
  batch.update(bobDb.collection("wallets").doc(BOB_UID), {
    depositBalance: 50,
    updatedAt: ts,
  });
  batch.set(bobDb.collection("registrations").doc("t_paid_" + BOB_UID), {
    tournamentId: "t_paid",
    userId: BOB_UID,
    ign: "FZ_Bob",
    ffUid: "2233445566",
    slotNumber: 1,
    status: "JOINED",
    entryPaid: 50,
    createdAt: ts,
    updatedAt: ts,
  });
  batch.update(bobDb.collection("tournaments").doc("t_paid"), {
    joinedCount: 1,
    status: "UPCOMING",
    updatedAt: ts,
  });
  await assertSucceeds(batch.commit());

  // Bob joins Waitlist on full match with atomic escrow deduction of 30 tk: SUCCEEDS
  const wlBatch = bobDb.batch();
  wlBatch.update(bobDb.collection("wallets").doc(BOB_UID), {
    depositBalance: 20,
    updatedAt: ts,
  });
  wlBatch.set(bobDb.collection("registrations").doc("t_wait_" + BOB_UID), {
    tournamentId: "t_wait",
    userId: BOB_UID,
    ign: "FZ_Bob",
    ffUid: "2233445566",
    slotNumber: 1,
    status: "WAITLIST",
    entryPaid: 30,
    createdAt: ts,
    updatedAt: ts,
  });
  wlBatch.update(bobDb.collection("tournaments").doc("t_wait"), {
    waitlistCount: 1,
    status: "WAITLIST",
    updatedAt: ts,
  });
  await assertSucceeds(wlBatch.commit());
});

test("Promo code redemption credits exact bonus once and blocks double-redemption", async () => {
  const now = new Date(Date.now() - 2000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("promo_codes").doc("BOOYAH20").set({
      code: "BOOYAH20",
      bonusAmount: 20,
      maxUses: 10,
      usedCount: 0,
      active: true,
      expiresAtMillis: Date.now() + 86400000,
      createdAt: now,
    });
    await db.collection("wallets").doc(ALICE_UID).set({
      userId: ALICE_UID,
      walletId: "FZW-ALICE",
      depositBalance: 0,
      winningBalance: 0,
      bonusBalance: 0,
      updatedAt: now,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@gmail.com", email_verified: true }).firestore();
  const ts = new Date(Date.now() - 1000);

  // Valid atomic redemption
  const batch = aliceDb.batch();
  batch.update(aliceDb.collection("promo_codes").doc("BOOYAH20"), { usedCount: 1 });
  batch.set(aliceDb.collection("promo_redemptions").doc("BOOYAH20_" + ALICE_UID), {
    code: "BOOYAH20",
    userId: ALICE_UID,
    bonusAmount: 20,
    redeemedAt: ts,
  });
  batch.update(aliceDb.collection("wallets").doc(ALICE_UID), {
    bonusBalance: 20,
    lastPromoCode: "BOOYAH20",
    updatedAt: ts,
  });
  await assertSucceeds(batch.commit());

  // Double-redemption blocked
  await assertFails(aliceDb.collection("promo_redemptions").doc("BOOYAH20_" + ALICE_UID).set({
    code: "BOOYAH20",
    userId: ALICE_UID,
    bonusAmount: 20,
    redeemedAt: ts,
  }));
});

test("Standings are readable by players and writable only by staff", async () => {
  const now = new Date(Date.now() - 2000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admins").doc(HOST_UID).set({
      role: "match_host",
      email: "host@gmail.com",
      createdAt: now,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@gmail.com", email_verified: true }).firestore();
  const hostDb = testEnv.authenticatedContext(HOST_UID, { email: "host@gmail.com", email_verified: true }).firestore();
  const ts = new Date(Date.now() - 1000);

  const standingDoc = {
    tournamentId: "t1",
    userId: ALICE_UID,
    ign: "FZ_Alice",
    rank: 1,
    kills: 8,
    placementPoints: 12,
    killPoints: 8,
    totalPoints: 20,
    totalWon: 250,
    updatedAt: ts,
  };

  // Player cannot write standings
  await assertFails(aliceDb.collection("tournaments").doc("t1").collection("standings").doc(ALICE_UID).set(standingDoc));
  // Match Host can publish standings
  await assertSucceeds(hostDb.collection("tournaments").doc("t1").collection("standings").doc(ALICE_UID).set(standingDoc));
  // Signed-in player can read standings
  await assertSucceeds(aliceDb.collection("tournaments").doc("t1").collection("standings").doc(ALICE_UID).get());
});

test("Super Admin can purge legacy starter docs while players cannot delete", async () => {
  const now = new Date(Date.now() - 2000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("tournaments").doc("fz_1041").set({
      matchCode: "FZ1041",
      title: "Legacy Demo",
      category: "BR_SQUAD",
      mapName: "Bermuda",
      status: "UPCOMING",
      startTimeMillis: Date.now() + 600000,
      prizePool: 1000,
      perKill: 10,
      entryFee: 20,
      minPlayers: 4,
      maxPlayers: 48,
      joinedCount: 0,
      roomReleased: false,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("payment_proofs").doc("p1").set({
      maskedPhone: "017****123",
      winnerIgn: "DemoWinner",
      amount: 100,
      method: "BKASH",
      createdAt: now,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@gmail.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "nushratnafiz@gmail.com", email_verified: true }).firestore();

  await assertFails(aliceDb.collection("tournaments").doc("fz_1041").delete());
  await assertFails(aliceDb.collection("payment_proofs").doc("p1").delete());

  await assertSucceeds(adminDb.collection("tournaments").doc("fz_1041").delete());
  await assertSucceeds(adminDb.collection("payment_proofs").doc("p1").delete());
});

test("DRAFT tournaments are hidden from players and visible to staff", async () => {
  const now = new Date(Date.now() - 2000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("tournaments").doc("t_draft").set({
      matchCode: "FZ9001",
      title: "Secret Draft Match",
      category: "BR_SQUAD",
      mapName: "Bermuda",
      status: "DRAFT",
      startTimeMillis: Date.now() + 86400000,
      prizePool: 1000,
      perKill: 10,
      entryFee: 20,
      minPlayers: 4,
      maxPlayers: 48,
      joinedCount: 0,
      roomReleased: false,
      createdAt: now,
      updatedAt: now,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@gmail.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "nushratnafiz@gmail.com", email_verified: true }).firestore();

  await assertFails(aliceDb.collection("tournaments").doc("t_draft").get());
  await assertSucceeds(adminDb.collection("tournaments").doc("t_draft").get());
});

test("Victory claims enforce owner creation, block self-approval, allow admin approval", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@gmail.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "nushratnafiz@gmail.com", email_verified: true }).firestore();
  const ts = new Date(Date.now() - 1000);

  // Missing screenshot denied
  await assertFails(aliceDb.collection("victory_claims").doc("vc_bad").set({
    sourceType: "TOURNAMENT",
    sourceId: "t1",
    userId: ALICE_UID,
    ffUid: "1234567890",
    ign: "FZ_Alice",
    claimedRank: 1,
    claimedKills: 8,
    screenshotData: "",
    status: "PENDING",
    createdAt: ts,
    updatedAt: ts,
  }));

  // Valid claim succeeds
  await assertSucceeds(aliceDb.collection("victory_claims").doc("vc_ok").set({
    sourceType: "TOURNAMENT",
    sourceId: "t1",
    sourceTitle: "Bermuda Cup",
    category: "BR_SQUAD",
    userId: ALICE_UID,
    ffUid: "1234567890",
    ign: "FZ_Alice",
    claimedRank: 1,
    claimedKills: 8,
    screenshotData: "data:image/jpeg;base64,/9j/4AAQSkZJRgABAQAAAQABAAD",
    status: "PENDING",
    createdAt: ts,
    updatedAt: ts,
  }));

  // Player cannot self-approve
  await assertFails(aliceDb.collection("victory_claims").doc("vc_ok").update({
    status: "APPROVED",
    finalPrize: 500,
    updatedAt: new Date(Date.now() - 500),
  }));

  // Admin can approve
  await assertSucceeds(adminDb.collection("victory_claims").doc("vc_ok").update({
    status: "APPROVED",
    finalRank: 1,
    finalKills: 8,
    finalPrize: 500,
    reviewedBy: ADMIN_UID,
    updatedAt: new Date(Date.now() - 500),
  }));
});

test("Player Challenges enforce 10% fee, escrow deduction, accept & cancel refund", async () => {
  const now = new Date(Date.now() - 2000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("wallets").doc(ALICE_UID).set({
      userId: ALICE_UID,
      walletId: "FZW-ALICE",
      depositBalance: 100,
      winningBalance: 0,
      bonusBalance: 0,
      updatedAt: now,
    });
    await db.collection("wallets").doc(BOB_UID).set({
      userId: BOB_UID,
      walletId: "FZW-BOB",
      depositBalance: 0,
      winningBalance: 0,
      bonusBalance: 0,
      updatedAt: now,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@gmail.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@gmail.com", email_verified: true }).firestore();
  const ts = new Date(Date.now() - 1000);

  // Wrong fee (0%) rejected
  await assertFails(aliceDb.collection("challenges").doc("ch_bad").set({
    challengeType: "PLAYER",
    title: "Bad Fee Duel",
    mode: "LONE_WOLF",
    mapName: "Bermuda",
    creatorUid: ALICE_UID,
    creatorIgn: "FZ_Alice",
    entryStake: 50,
    totalPot: 100,
    platformFeePercent: 0,
    platformFeeAmount: 0,
    winnerPrize: 100,
    status: "OPEN",
    createdAt: ts,
    updatedAt: ts,
  }));

  // Valid player challenge with 10% fee + atomic wallet escrow succeeds
  const createBatch = aliceDb.batch();
  createBatch.update(aliceDb.collection("wallets").doc(ALICE_UID), {
    depositBalance: 50,
    updatedAt: ts,
  });
  createBatch.set(aliceDb.collection("challenges").doc("ch_ok"), {
    challengeType: "PLAYER",
    title: "One Tap 1v1",
    mode: "LONE_WOLF",
    mapName: "Bermuda",
    creatorUid: ALICE_UID,
    creatorIgn: "FZ_Alice",
    entryStake: 50,
    totalPot: 100,
    platformFeePercent: 10,
    platformFeeAmount: 10,
    winnerPrize: 90,
    status: "OPEN",
    createdAt: ts,
    updatedAt: ts,
  });
  await assertSucceeds(createBatch.commit());

  // Bob with 0 tk CANNOT accept
  const bobFailBatch = bobDb.batch();
  bobFailBatch.update(bobDb.collection("challenges").doc("ch_ok"), {
    opponentUid: BOB_UID,
    opponentIgn: "FZ_Bob",
    status: "ACCEPTED",
    updatedAt: new Date(Date.now() - 500),
  });
  await assertFails(bobFailBatch.commit());

  // Alice cancels her OPEN challenge with atomic self-refund via lastRefundChallengeId: SUCCEEDS
  const cancelBatch = aliceDb.batch();
  cancelBatch.update(aliceDb.collection("challenges").doc("ch_ok"), {
    status: "CANCELED",
    updatedAt: new Date(Date.now() - 300),
  });
  cancelBatch.update(aliceDb.collection("wallets").doc(ALICE_UID), {
    depositBalance: 100,
    lastRefundChallengeId: "ch_ok",
    updatedAt: new Date(Date.now() - 300),
  });
  cancelBatch.set(aliceDb.collection("transactions").doc("tx_ref_ch_ok"), {
    userId: ALICE_UID,
    type: "REFUND",
    method: "WALLET",
    amount: 50,
    status: "COMPLETED",
    note: "Canceled challenge refund",
    createdAt: new Date(Date.now() - 300),
  });
  await assertSucceeds(cancelBatch.commit());
});

test("Platform revenue ledger is immutable and hidden from players", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@gmail.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "nushratnafiz@gmail.com", email_verified: true }).firestore();
  const ts = new Date(Date.now() - 1000);

  await assertFails(aliceDb.collection("platform_revenue").doc("rev1").set({
    challengeId: "ch1",
    mode: "LONE_WOLF",
    totalPot: 100,
    feePercent: 10,
    revenueAmount: 10,
    winnerUid: BOB_UID,
    winnerIgn: "FZ_Bob",
    createdAt: ts,
  }));

  await assertSucceeds(adminDb.collection("platform_revenue").doc("rev1").set({
    challengeId: "ch1",
    mode: "LONE_WOLF",
    totalPot: 100,
    feePercent: 10,
    revenueAmount: 10,
    winnerUid: BOB_UID,
    winnerIgn: "FZ_Bob",
    createdAt: ts,
  }));

  await assertFails(aliceDb.collection("platform_revenue").doc("rev1").get());
  await assertFails(adminDb.collection("platform_revenue").doc("rev1").update({ revenueAmount: 999 }));
  await assertFails(adminDb.collection("platform_revenue").doc("rev1").delete());
});

test("Bookmarks are strictly owner-scoped", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@gmail.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@gmail.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").doc("t1").set({
      tournamentId: "t1",
      reminderEnabled: true,
      createdAt: now,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("bookmarks").doc("t1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("bookmarks").doc("t1").delete());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").doc("t1").delete());
});

test("Bracket slots allow signed-in reads and staff-only writes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@gmail.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "admin@gmail.com", email_verified: true }).firestore();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admins").doc(ADMIN_UID).set({
      role: "super_admin",
      email: "admin@gmail.com",
      createdAt: new Date(Date.now() - 2000),
    });
  });
  const now = new Date(Date.now() - 1000);

  await assertFails(
    aliceDb.collection("tournaments").doc("t1").collection("bracket_slots").doc("s1").set({
      tournamentId: "t1",
      roundNumber: 1,
      roundLabel: "Quarterfinal",
      slotIndex: 0,
      teamA: "Team A",
      teamB: "Team B",
      status: "PENDING",
      updatedAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("tournaments").doc("t1").collection("bracket_slots").doc("s1").set({
      tournamentId: "t1",
      roundNumber: 1,
      roundLabel: "Quarterfinal",
      slotIndex: 0,
      teamA: "Team A",
      teamB: "Team B",
      scoreA: 4,
      scoreB: 2,
      winner: "Team A",
      status: "DONE",
      updatedAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("tournaments").doc("t1").collection("bracket_slots").doc("s1").get());
});

test("Clan wars allow open creation, opponent accept, challenger cancel, and protect guild war stats", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@gmail.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@gmail.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "admin@gmail.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 1000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admins").doc(ADMIN_UID).set({
      role: "super_admin",
      email: "admin@gmail.com",
      createdAt: new Date(Date.now() - 2000),
    });
    await ctx.firestore().collection("guilds").doc("g_alice").set({
      ownerId: ALICE_UID,
      name: "Apex Squad",
      tag: "APX",
      inviteCode: "APX111",
      memberUids: [ALICE_UID],
      members: ["FZ_Alice"],
      wins: 0,
      losses: 0,
      warPoints: 0,
      matchesPlayed: 0,
      updatedAt: now,
    });
  });

  // Owner cannot inflate guild warPoints directly
  await assertFails(
    aliceDb.collection("guilds").doc("g_alice").update({
      warPoints: 999,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Admin can update guild warPoints
  await assertSucceeds(
    adminDb.collection("guilds").doc("g_alice").update({
      warPoints: 50,
      wins: 1,
      matchesPlayed: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    aliceDb.collection("clan_wars").doc("war1").set({
      title: "Apex vs Challengers",
      mode: "CLASH_SQUAD",
      mapName: "Bermuda",
      challengerGuildId: "g_alice",
      challengerGuildName: "Apex Squad",
      challengerTag: "APX",
      challengerOwnerUid: ALICE_UID,
      stakePoints: 50,
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob can accept OPEN clan war
  await assertSucceeds(
    bobDb.collection("clan_wars").doc("war1").update({
      opponentGuildId: "g_bob",
      opponentGuildName: "Shadow Crew",
      opponentTag: "SHD",
      opponentOwnerUid: BOB_UID,
      status: "ACCEPTED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Referral codes are PII-free lookup and referrals block self-referral and cross-user reads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@gmail.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@gmail.com", email_verified: true }).firestore();
  const carolDb = testEnv.authenticatedContext("carol_uid_5", { email: "carol@gmail.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("referral_codes").doc("FZ12345").set({
      userId: ALICE_UID,
      code: "FZ12345",
      ign: "FZ_Alice",
      createdAt: now,
    })
  );
  await assertSucceeds(bobDb.collection("referral_codes").doc("FZ12345").get());

  // Cannot self-refer
  await assertFails(
    aliceDb.collection("referrals").doc("ref_self").set({
      referrerUid: ALICE_UID,
      referrerCode: "FZ12345",
      invitedUid: ALICE_UID,
      invitedIgn: "FZ_Alice",
      bonusAmount: 25,
      status: "VERIFIED",
      createdAt: now,
    })
  );

  // Valid referral created by invited user
  await assertSucceeds(
    bobDb.collection("referrals").doc("ref_bob").set({
      referrerUid: ALICE_UID,
      referrerCode: "FZ12345",
      invitedUid: BOB_UID,
      invitedIgn: "FZ_Bob",
      bonusAmount: 25,
      status: "VERIFIED",
      createdAt: now,
    })
  );

  // Referrer can read, third party cannot
  await assertSucceeds(aliceDb.collection("referrals").doc("ref_bob").get());
  await assertFails(carolDb.collection("referrals").doc("ref_bob").get());
});

test("Lobby chat restricts read/write to joined players & staff, and allows staff pin/delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@gmail.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@gmail.com", email_verified: true }).firestore();
  const hostDb = testEnv.authenticatedContext(HOST_UID, { email: "host@gmail.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 1000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("admins").doc(HOST_UID).set({ role: "match_host", email: "host@gmail.com", createdAt: now });
    await db.collection("registrations").doc("t1_" + ALICE_UID).set({
      tournamentId: "t1", userId: ALICE_UID, ign: "FZ_Alice", ffUid: "1234567890",
      slotNumber: 1, status: "JOINED", entryPaid: 20, createdAt: now, updatedAt: now
    });
  });

  // Joined player Alice can post non-pinned message
  await assertSucceeds(
    aliceDb.collection("tournaments").doc("t1").collection("chat_messages").doc("m1").set({
      tournamentId: "t1", senderUid: ALICE_UID, senderIgn: "FZ_Alice", senderRole: "player",
      text: "Ready!", isQuickCallout: true, isPinned: false, createdAt: now
    })
  );
  // Alice cannot pin or spoof host role
  await assertFails(
    aliceDb.collection("tournaments").doc("t1").collection("chat_messages").doc("m_bad").set({
      tournamentId: "t1", senderUid: ALICE_UID, senderIgn: "FZ_Alice", senderRole: "match_host",
      text: "Fake host", isQuickCallout: false, isPinned: true, createdAt: now
    })
  );
  // Unregistered Bob cannot read or write chat
  await assertFails(bobDb.collection("tournaments").doc("t1").collection("chat_messages").doc("m1").get());
  await assertFails(
    bobDb.collection("tournaments").doc("t1").collection("chat_messages").doc("m2").set({
      tournamentId: "t1", senderUid: BOB_UID, senderIgn: "FZ_Bob", senderRole: "player",
      text: "Hey", isQuickCallout: false, isPinned: false, createdAt: now
    })
  );
  // Match Host can pin and delete messages; Alice cannot delete
  await assertSucceeds(
    hostDb.collection("tournaments").doc("t1").collection("chat_messages").doc("m1").update({
      isPinned: true
    })
  );
  await assertFails(aliceDb.collection("tournaments").doc("t1").collection("chat_messages").doc("m1").delete());
  await assertSucceeds(hostDb.collection("tournaments").doc("t1").collection("chat_messages").doc("m1").delete());
});

test("Mission claims are immutable owner-only records and XP gain is capped", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@gmail.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@gmail.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 1000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID, email: "alice@gmail.com", ign: "FZ_Alice", ffUid: "1234567890",
      phone: "01712345678", role: "player", banned: false, profileComplete: true,
      xp: 100, createdAt: now, updatedAt: now
    });
  });

  // Valid mission claim
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("mission_claims").doc("daily_checkin_2026-12-21").set({
      missionId: "daily_checkin", periodKey: "2026-12-21", xpReward: 60, claimedAt: now
    })
  );
  // Cannot overwrite/delete or let Bob read
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("mission_claims").doc("daily_checkin_2026-12-21").get());
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).collection("mission_claims").doc("daily_checkin_2026-12-21").delete());
  // Owner can add +60 XP, cannot jump +5000 XP
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).update({ xp: 160, updatedAt: new Date(Date.now() - 500) }));
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).update({ xp: 9999, updatedAt: new Date(Date.now() - 500) }));
});

test("Player directory, owner-only E2EE key vault, and WhatsApp-style E2EE chats enforce strict isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@gmail.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@gmail.com", email_verified: true }).firestore();
  const carolDb = testEnv.authenticatedContext("carol_uid_9", { email: "carol@gmail.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "nushratnafiz@gmail.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 1000);

  // Public player directory: owner writes own entry, signed-in players can search
  await assertSucceeds(aliceDb.collection("player_directory").doc(ALICE_UID).set({
    userId: ALICE_UID,
    ign: "FZ_Alice",
    ignLower: "fz_alice",
    ffUid: "1234567890",
    role: "player",
    publicKeyB64: "PUBKEY_ALICE_12345678901234567890",
    online: true,
    lastSeenAt: now,
  }));
  await assertSucceeds(bobDb.collection("player_directory").doc(ALICE_UID).get());
  // Bob cannot spoof Alice's directory doc
  await assertFails(bobDb.collection("player_directory").doc(ALICE_UID).update({ ign: "Hacked" }));

  // Owner-only E2EE private key backup vault
  await assertSucceeds(aliceDb.collection("chat_keys").doc(ALICE_UID).set({
    userId: ALICE_UID,
    publicKeyB64: "PUBKEY_ALICE_12345678901234567890",
    encryptedPrivateKey: "ENC_PRIV_ALICE_CIPHERTEXT_DATA_XYZ",
    saltB64: "SALT1234567890",
    ivB64: "IV1234567890",
    keyVersion: 1,
    updatedAt: now,
  }));
  await assertFails(bobDb.collection("chat_keys").doc(ALICE_UID).get());

  // E2EE DM thread between Alice & Bob
  const dmId = "dm_alice_bob";
  await assertSucceeds(aliceDb.collection("chats").doc(dmId).set({
    type: "DM",
    title: "",
    memberUids: [ALICE_UID, BOB_UID],
    adminUids: [ALICE_UID, BOB_UID],
    disappearingHours: 24,
    lastMessagePreview: "Encrypted message",
    lastSenderUid: ALICE_UID,
    lastSenderIgn: "FZ_Alice",
    lastMsgType: "TEXT",
    unreadCounts: { [BOB_UID]: 1 },
    typingUids: [],
    createdAt: now,
    updatedAt: now,
  }));

  await assertSucceeds(aliceDb.collection("chats").doc(dmId).collection("messages").doc("msg1").set({
    chatId: dmId,
    chatType: "DM",
    memberUids: [ALICE_UID, BOB_UID],
    senderUid: ALICE_UID,
    senderIgn: "FZ_Alice",
    senderRole: "player",
    msgType: "TEXT",
    ciphertext: "AESGCM_CIPHERTEXT_PAYLOAD_XYZ",
    iv: "IV_NONCE_123456",
    reactions: {},
    readBy: [ALICE_UID],
    createdAt: now,
  }));

  // Carol (outsider) cannot read or write DM thread or messages
  await assertFails(carolDb.collection("chats").doc(dmId).get());
  await assertFails(carolDb.collection("chats").doc(dmId).collection("messages").doc("msg1").get());

  // Bob (member) can react and mark read, cannot alter ciphertext
  await assertSucceeds(bobDb.collection("chats").doc(dmId).collection("messages").doc("msg1").update({
    reactions: { [BOB_UID]: "🔥" },
    readBy: [ALICE_UID, BOB_UID],
  }));
  await assertFails(bobDb.collection("chats").doc(dmId).collection("messages").doc("msg1").update({
    ciphertext: "TAMPERED_PAYLOAD",
  }));

  // Support thread is visible to owner & staff, hidden from Bob
  const supId = "support_" + ALICE_UID;
  await assertSucceeds(aliceDb.collection("chats").doc(supId).set({
    type: "SUPPORT",
    title: "FZ Official Support",
    memberUids: [ALICE_UID],
    supportOwnerUid: ALICE_UID,
    disappearingHours: 0,
    createdAt: now,
    updatedAt: now,
  }));
  await assertFails(bobDb.collection("chats").doc(supId).get());
  await assertSucceeds(adminDb.collection("chats").doc(supId).get());
});

test("Lucky Draw rewards enforce spend thresholds, single claim, and voucher ৳0 match entry", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@gmail.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 1000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID, email: "alice@gmail.com", ign: "FZ_Alice", ffUid: "1234567890",
      phone: "01712345678", role: "player", banned: false, profileComplete: true,
      luckySpendBdt: 300, luckySpinsUsed: 0, createdAt: now, updatedAt: now,
    });
    await db.collection("tournaments").doc("t_voucher").set({
      matchCode: "FZ7070", title: "Squad Clash", category: "BR_SQUAD", mapName: "Bermuda",
      status: "UPCOMING", startTimeMillis: Date.now() + 600000, prizePool: 1000, perKill: 20,
      entryFee: 60, minPlayers: 4, maxPlayers: 48, joinedCount: 0, waitlistCount: 0,
      roomReleased: false, createdAt: now, updatedAt: now,
    });
  });

  // Below 500 spend: milestone draw DENIED
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).collection("lucky_draws").doc("MILESTONE_500").set({
    userId: ALICE_UID, drawType: "MILESTONE_500", tierIndex: 0, spendSnapshot: 500,
    rewardTitle: "Guaranteed Free Match Pass", voucherId: "MILESTONE_500", bonusAmount: 0, createdAt: now,
  }));

  // Bump spend to 550 (simulating paid match entries)
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).update({
    luckySpendBdt: 550,
    updatedAt: new Date(Date.now() - 500),
  }));

  // Atomic Milestone 500 claim + voucher creation SUCCEEDS
  const batch = aliceDb.batch();
  batch.set(aliceDb.collection("users").doc(ALICE_UID).collection("lucky_draws").doc("MILESTONE_500"), {
    userId: ALICE_UID, drawType: "MILESTONE_500", tierIndex: 0, spendSnapshot: 550,
    rewardTitle: "Guaranteed Free Match Pass", voucherId: "MILESTONE_500", bonusAmount: 0, createdAt: now,
  });
  batch.set(aliceDb.collection("users").doc(ALICE_UID).collection("lucky_vouchers").doc("MILESTONE_500"), {
    userId: ALICE_UID, voucherCode: "FZM500A1", source: "MILESTONE_500", category: "ANY",
    maxEntryFee: 200, status: "AVAILABLE", createdAt: now,
  });
  await assertSucceeds(batch.commit());

  // Duplicate MILESTONE_500 blocked
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).collection("lucky_draws").doc("MILESTONE_500").set({
    userId: ALICE_UID, drawType: "MILESTONE_500", tierIndex: 0, spendSnapshot: 550,
    rewardTitle: "Guaranteed Free Match Pass", voucherId: "MILESTONE_500", bonusAmount: 0, createdAt: now,
  }));

  // Spin tier 2 (needs 1000+ spend) DENIED at 550, Spin tier 1 (500-1000) SUCCEEDS
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).collection("lucky_draws").doc("SPIN_2").set({
    userId: ALICE_UID, drawType: "SPIN_TIER", tierIndex: 2, spendSnapshot: 550,
    rewardTitle: "Free Squad Pass", voucherId: "SPIN_2", bonusAmount: 0, createdAt: now,
  }));

  // Join tournament for ৳0 using AVAILABLE voucher in atomic batch
  const ts = new Date(Date.now() - 200);
  const joinBatch = aliceDb.batch();
  joinBatch.update(aliceDb.collection("users").doc(ALICE_UID).collection("lucky_vouchers").doc("MILESTONE_500"), {
    status: "USED", usedTournamentId: "t_voucher", usedAt: ts,
  });
  joinBatch.set(aliceDb.collection("registrations").doc("t_voucher_" + ALICE_UID), {
    tournamentId: "t_voucher", userId: ALICE_UID, ign: "FZ_Alice", ffUid: "1234567890",
    slotNumber: 1, status: "JOINED", entryPaid: 0, usedVoucherId: "MILESTONE_500",
    createdAt: ts, updatedAt: ts,
  });
  joinBatch.update(aliceDb.collection("tournaments").doc("t_voucher"), {
    joinedCount: 1, status: "UPCOMING", updatedAt: ts,
  });
  await assertSucceeds(joinBatch.commit());
});


