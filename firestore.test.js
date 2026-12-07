const { test, before, after, beforeEach } = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require('@firebase/rules-unit-testing');

const PROJECT_ID = 'demo-no-project';
const DATABASE_ID = 'ai-studio-android-espotgam-393e3d49-9ebf-4b29-93e3-affc14a5022c';

let testEnv;

before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      host: '127.0.0.1',
      port: 8085,
      rules: fs.readFileSync('firestore.rules', 'utf8'),
    },
  });
});

beforeEach(async () => {
  await testEnv.clearFirestore();
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

function getDb(context) {
  return context.firestore(DATABASE_ID);
}

function nowTs() {
  return new Date(Date.now() - 1000);
}

test('Scenario 1: Player creates an account and zero-balance wallet, cannot escalate role to ADMIN', async () => {
  const playerCtx = testEnv.authenticatedContext('player_1', {
    email: 'player1@example.com',
    email_verified: true,
  });
  const playerDb = getDb(playerCtx);
  const ts = nowTs();

  await assertSucceeds(
    playerDb.collection('users').doc('player_1').set({
      userId: 'player_1',
      gamerTag: 'BD Sniper',
      email: 'player1@example.com',
      phone: '+8801711000111',
      role: 'PLAYER',
      freeFireUid: 'FF99887766',
      pubgUid: 'PUBG554433',
      efootballUid: '',
      codmUid: '',
      availableBalanceBdt: 0,
      winningBalanceBdt: 0,
      matchesPlayed: 0,
      totalKills: 0,
      totalWins: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    playerDb.collection('wallets').doc('player_1').set({
      userId: 'player_1',
      gamerTag: 'BD Sniper',
      availableBalanceBdt: 0,
      winningBalanceBdt: 0,
      totalDepositedBdt: 0,
      totalEntryFeesBdt: 0,
      totalPrizesWonBdt: 0,
      totalWithdrawnBdt: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Attempting to self-promote to SUPER_ADMIN on creation fails
  const attackerCtx = testEnv.authenticatedContext('player_2', {
    email: 'player2@example.com',
    email_verified: true,
  });
  const attackerDb = getDb(attackerCtx);

  await assertFails(
    attackerDb.collection('users').doc('player_2').set({
      userId: 'player_2',
      gamerTag: 'Hacker',
      email: 'player2@example.com',
      phone: '+8801700000000',
      role: 'SUPER_ADMIN',
      freeFireUid: '',
      pubgUid: '',
      efootballUid: '',
      codmUid: '',
      availableBalanceBdt: 0,
      winningBalanceBdt: 0,
      matchesPlayed: 0,
      totalKills: 0,
      totalWins: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test('Scenario 2 & 3: Player cannot open Admin Dashboard data or call admin database operations', async () => {
  const playerCtx = testEnv.authenticatedContext('player_1', {
    email: 'player1@example.com',
    email_verified: true,
    role: 'PLAYER',
  });
  const playerDb = getDb(playerCtx);
  const ts = nowTs();

  // Scenario 2: Player cannot read admin activity logs or list admins
  await assertFails(playerDb.collection('adminLogs').get());
  await assertFails(playerDb.collection('admins').get());

  // Scenario 3: Player cannot create tournaments, authorize admins, or configure payment providers
  await assertFails(
    playerDb.collection('tournaments').doc('trn_hack').set({
      organizerId: 'player_1',
      tournamentCode: 'ESP-HACK',
      title: 'Fake Cup',
      gameName: 'Free Fire',
      matchType: 'Squad',
      mapName: 'Bermuda',
      teamSize: 4,
      entryFeeBdt: 0,
      prizePoolBdt: 999999,
      perKillPrizeBdt: 0,
      maxTeams: 12,
      registeredTeamsCount: 0,
      startTimeLabel: 'Tonight 9 PM',
      startTimeEpochMillis: Date.now() + 3600000,
      status: 'OPEN',
      rulesText: 'No rules',
      joinKeyHint: 'KEY-1',
      winnerName: '',
      visibility: 'PUBLIC',
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    playerDb.collection('admins').doc('player_1').set({
      userId: 'player_1',
      email: 'player1@example.com',
      role: 'ADMIN',
      authorizedBy: 'player_1',
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    playerDb.collection('paymentProviders').doc('bKash').set({
      providerId: 'bKash',
      displayName: 'bKash Tokenized Checkout',
      apiDocumentation: 'bKash Official API',
      merchantStatus: 'LIVE_MERCHANT_VERIFIED',
      environmentMode: 'PRODUCTION',
      merchantDisplayNumber: '01700000000',
      enabled: true,
      visibility: 'PUBLIC',
      updatedAt: ts,
    })
  );
});

test('Scenario 4 & 5: Super Admin & Admin access Admin Dashboard, authorize Admin, and create Tournament + Protected Game Room', async () => {
  const superAdminCtx = testEnv.authenticatedContext('super_admin_1', {
    email: 'emonislam79799@gmail.com',
    email_verified: true,
    role: 'SUPER_ADMIN',
  });
  const superAdminDb = getDb(superAdminCtx);
  const ts = nowTs();

  // Super Admin authorizes a secondary Admin
  await assertSucceeds(
    superAdminDb.collection('admins').doc('admin_ops_1').set({
      userId: 'admin_ops_1',
      email: 'ops@espotgamer.bd',
      role: 'ADMIN',
      authorizedBy: 'super_admin_1',
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Authorized Admin accesses admin collections and creates a tournament + protected game room
  const adminCtx = testEnv.authenticatedContext('admin_ops_1', {
    email: 'ops@espotgamer.bd',
    email_verified: true,
    role: 'ADMIN',
  });
  const adminDb = getDb(adminCtx);

  await assertSucceeds(
    adminDb.collection('tournaments').doc('trn_ff_pro_1').set({
      organizerId: 'admin_ops_1',
      tournamentCode: 'ESP-FF-501',
      title: 'Dhaka Pro Squad Invitational',
      gameName: 'Free Fire',
      matchType: 'Squad',
      mapName: 'Bermuda',
      teamSize: 4,
      entryFeeBdt: 100,
      prizePoolBdt: 5000,
      perKillPrizeBdt: 20,
      maxTeams: 12,
      registeredTeamsCount: 0,
      startTimeLabel: 'Tonight 9:00 PM BST',
      startTimeEpochMillis: Date.now() + 3600000,
      status: 'OPEN',
      rulesText: 'No emulators. Screen recording mandatory.',
      joinKeyHint: 'JOIN-FF-501',
      winnerName: '',
      visibility: 'PUBLIC',
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    adminDb.collection('gameRooms').doc('trn_ff_pro_1').set({
      tournamentId: 'trn_ff_pro_1',
      organizerId: 'admin_ops_1',
      joinKey: 'JOIN-FF-501',
      roomId: 'ROOM-8844221',
      roomPassword: 'PASS-9911',
      releaseTimeEpochMillis: Date.now() + 1800000,
      credentialsReleased: true,
      approvedParticipantUids: [],
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test('Scenario 6, 7, 8, 9, 10: End-to-End Team Registration -> bKash Payment Order -> Server Verification -> Registration Approved & Room Unlocked -> Admin Audit', async () => {
  const adminCtx = testEnv.authenticatedContext('super_admin_1', {
    email: 'emonislam79799@gmail.com',
    email_verified: true,
    role: 'SUPER_ADMIN',
  });
  const adminDb = getDb(adminCtx);

  const playerCtx = testEnv.authenticatedContext('player_1', {
    email: 'player1@example.com',
    email_verified: true,
    role: 'PLAYER',
  });
  const playerDb = getDb(playerCtx);
  const ts = nowTs();

  // Admin creates tournament and secret gameRoom (initially player_1 is NOT in approvedParticipantUids)
  await assertSucceeds(
    adminDb.collection('tournaments').doc('trn_501').set({
      organizerId: 'super_admin_1',
      tournamentCode: 'ESP-FF-501',
      title: 'BD National Squad Cup',
      gameName: 'Free Fire',
      matchType: 'Squad',
      mapName: 'Bermuda',
      teamSize: 4,
      entryFeeBdt: 150,
      prizePoolBdt: 10000,
      perKillPrizeBdt: 25,
      maxTeams: 24,
      registeredTeamsCount: 0,
      startTimeLabel: 'Friday 10:00 PM BST',
      startTimeEpochMillis: Date.now() + 3600000,
      status: 'OPEN',
      rulesText: 'Official Bangladesh National Squad rules apply.',
      joinKeyHint: 'KEY-501',
      winnerName: '',
      visibility: 'PUBLIC',
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    adminDb.collection('gameRooms').doc('trn_501').set({
      tournamentId: 'trn_501',
      organizerId: 'super_admin_1',
      joinKey: 'KEY-501',
      roomId: 'SECRET-ROOM-777',
      roomPassword: 'SECRET-PASS-999',
      releaseTimeEpochMillis: Date.now() + 600000,
      credentialsReleased: false,
      approvedParticipantUids: [],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Unapproved player cannot read the protected Game Room
  await assertFails(playerDb.collection('gameRooms').doc('trn_501').get());

  // Scenario 6: Player creates a team and registers for the tournament (PENDING_PAYMENT)
  await assertSucceeds(
    playerDb.collection('teams').doc('team_alpha').set({
      captainId: 'player_1',
      captainName: 'BD Sniper',
      teamName: 'Dhaka Vanguard',
      teamTag: 'DVG',
      gameName: 'Free Fire',
      inviteCode: 'DVG-881',
      memberNames: ['BD Sniper'],
      memberGameUids: ['FF99887766'],
      memberUids: ['player_1'],
      totalWins: 0,
      totalEarningsBdt: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    playerDb.collection('registrations').doc('reg_501_player_1').set({
      userId: 'player_1',
      organizerId: 'super_admin_1',
      tournamentId: 'trn_501',
      tournamentCode: 'ESP-FF-501',
      tournamentTitle: 'BD National Squad Cup',
      gameName: 'Free Fire',
      teamName: 'Dhaka Vanguard',
      playerGameUid: 'FF99887766',
      entryFeeBdt: 150,
      paymentOrderId: 'pay_501_player_1',
      paymentProvider: 'bKash',
      paymentStatus: 'Pending',
      registrationStatus: 'PENDING_PAYMENT',
      joinKeyEntered: 'KEY-501',
      claimedKills: 0,
      claimedRank: 0,
      resultNote: '',
      resultStatus: 'NOT_SUBMITTED',
      prizeAwardedBdt: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Scenario 7: Player selects bKash and creates a payment order in Pending status
  await assertSucceeds(
    playerDb.collection('payments').doc('pay_501_player_1').set({
      orderId: 'pay_501_player_1',
      transactionRef: 'ESP-PAY-2026-0001',
      idempotencyKey: 'IDEM-trn_501-player_1',
      userId: 'player_1',
      playerName: 'BD Sniper',
      teamName: 'Dhaka Vanguard',
      tournamentId: 'trn_501',
      tournamentCode: 'ESP-FF-501',
      tournamentName: 'BD National Squad Cup',
      registrationId: 'reg_501_player_1',
      provider: 'bKash',
      amountBdt: 150,
      currency: 'BDT',
      payerAccount: '01711000111',
      providerTrxId: '',
      status: 'Pending',
      verificationMethod: 'PENDING_SERVER_CALLBACK',
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Player CANNOT fake payment verification to 'Successful' from client
  await assertFails(
    playerDb.collection('payments').doc('pay_501_player_1').update({
      status: 'Successful',
      updatedAt: nowTs(),
    })
  );

  // Player CAN submit their providerTrxId to transition from 'Pending' to 'Processing'
  await assertSucceeds(
    playerDb.collection('payments').doc('pay_501_player_1').update({
      payerAccount: '01711000111',
      providerTrxId: 'BKH99112233',
      status: 'Processing',
      updatedAt: nowTs(),
    })
  );

  // Scenario 8: Backend / Admin verifies payment server-to-server -> 'Successful'
  await assertSucceeds(
    adminDb.collection('payments').doc('pay_501_player_1').update({
      providerTrxId: 'BKH99112233',
      status: 'Successful',
      verificationMethod: 'SERVER_TO_SERVER_BKASH',
      updatedAt: nowTs(),
    })
  );

  // Scenario 9: Registration becomes APPROVED and player gets access to Game Room ID & Password
  await assertSucceeds(
    adminDb.collection('registrations').doc('reg_501_player_1').update({
      paymentStatus: 'Successful',
      registrationStatus: 'APPROVED',
      updatedAt: nowTs(),
    })
  );

  await assertSucceeds(
    adminDb.collection('gameRooms').doc('trn_501').update({
      credentialsReleased: true,
      approvedParticipantUids: ['player_1'],
      updatedAt: nowTs(),
    })
  );

  // Now the approved player CAN read the protected Game Room ID and Password!
  const roomSnap = await assertSucceeds(playerDb.collection('gameRooms').doc('trn_501').get());
  assert.equal(roomSnap.data().roomId, 'SECRET-ROOM-777');
  assert.equal(roomSnap.data().roomPassword, 'SECRET-PASS-999');

  // Scenario 10: Admin views payment record in Admin Dashboard and writes audit log
  const paymentSnap = await assertSucceeds(adminDb.collection('payments').doc('pay_501_player_1').get());
  assert.equal(paymentSnap.data().status, 'Successful');
  assert.equal(paymentSnap.data().provider, 'bKash');

  await assertSucceeds(
    adminDb.collection('adminLogs').doc('log_001').set({
      adminId: 'super_admin_1',
      adminEmail: 'emonislam79799@gmail.com',
      actionType: 'VERIFY_PAYMENT',
      targetEntity: 'payments/pay_501_player_1',
      summary: 'Verified bKash payment BKH99112233 (150 BDT) and approved registration reg_501_player_1',
      createdAt: nowTs(),
    })
  );
});
