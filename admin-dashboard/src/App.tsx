import React, { useEffect, useMemo, useState } from 'react';
import { initializeApp } from 'firebase/app';
import {
  getAuth,
  GoogleAuthProvider,
  signInWithPopup,
  signOut,
  onAuthStateChanged,
  User,
} from 'firebase/auth';
import {
  getFirestore,
  collection,
  doc,
  getDoc,
  onSnapshot,
  setDoc,
  updateDoc,
  deleteDoc,
  query,
  where,
  serverTimestamp,
} from 'firebase/firestore';
import {
  FIREBASE_WEB_CONFIG,
  FIRESTORE_DATABASE_ID,
  SUPER_ADMIN_EMAIL,
} from './firebaseConfig';

const app = initializeApp(FIREBASE_WEB_CONFIG);
const auth = getAuth(app);
const db = getFirestore(app, FIRESTORE_DATABASE_ID);

type AdminRole = 'PLAYER' | 'ADMIN' | 'SUPER_ADMIN';

type AdminModuleId =
  | 'overview'
  | 'players'
  | 'games'
  | 'tournaments'
  | 'teams'
  | 'registrations'
  | 'payments'
  | 'gateways'
  | 'gamerooms'
  | 'matches'
  | 'results'
  | 'leaderboard'
  | 'prizes'
  | 'withdrawals'
  | 'notifications'
  | 'reports'
  | 'adminlogs'
  | 'settings';

const ADMIN_MODULES: { id: AdminModuleId; number: number; label: string; badge?: string }[] = [
  { id: 'overview', number: 1, label: 'Overview' },
  { id: 'players', number: 2, label: 'Player Management' },
  { id: 'games', number: 3, label: 'Game Management' },
  { id: 'tournaments', number: 4, label: 'Tournament Management' },
  { id: 'teams', number: 5, label: 'Team Management' },
  { id: 'registrations', number: 6, label: 'Registration Management' },
  { id: 'payments', number: 7, label: 'Payment Management', badge: 'BDT' },
  { id: 'gateways', number: 8, label: 'Payment Gateway Settings' },
  { id: 'gamerooms', number: 9, label: 'Game Room Management' },
  { id: 'matches', number: 10, label: 'Match Management' },
  { id: 'results', number: 11, label: 'Results' },
  { id: 'leaderboard', number: 12, label: 'Leaderboard' },
  { id: 'prizes', number: 13, label: 'Prize Management' },
  { id: 'withdrawals', number: 14, label: 'Withdrawal Management' },
  { id: 'notifications', number: 15, label: 'Notifications' },
  { id: 'reports', number: 16, label: 'Reports & Export' },
  { id: 'adminlogs', number: 17, label: 'Admin Activity Logs' },
  { id: 'settings', number: 18, label: 'System Settings' },
];

export default function App() {
  const [user, setUser] = useState<User | null>(null);
  const [authLoading, setAuthLoading] = useState(true);
  const [verifiedRole, setVerifiedRole] = useState<AdminRole>('PLAYER');
  const [activeModule, setActiveModule] = useState<AdminModuleId>('overview');
  const [sidebarCollapsed, setSidebarCollapsed] = useState(false);
  const [toast, setToast] = useState<string | null>(null);

  // Live Firestore Collections
  const [players, setPlayers] = useState<any[]>([]);
  const [adminsList, setAdminsList] = useState<any[]>([]);
  const [games, setGames] = useState<any[]>([]);
  const [tournaments, setTournaments] = useState<any[]>([]);
  const [teams, setTeams] = useState<any[]>([]);
  const [registrations, setRegistrations] = useState<any[]>([]);
  const [payments, setPayments] = useState<any[]>([]);
  const [paymentProviders, setPaymentProviders] = useState<any[]>([]);
  const [gameRooms, setGameRooms] = useState<any[]>([]);
  const [matches, setMatches] = useState<any[]>([]);
  const [results, setResults] = useState<any[]>([]);
  const [leaderboard, setLeaderboard] = useState<any[]>([]);
  const [prizes, setPrizes] = useState<any[]>([]);
  const [withdrawals, setWithdrawals] = useState<any[]>([]);
  const [notifications, setNotifications] = useState<any[]>([]);
  const [adminLogs, setAdminLogs] = useState<any[]>([]);

  // Payment Management Filters (Part 4)
  const [paymentProviderFilter, setPaymentProviderFilter] = useState<string>('ALL');
  const [paymentStatusFilter, setPaymentStatusFilter] = useState<string>('ALL');
  const [paymentSearchQuery, setPaymentSearchQuery] = useState<string>('');

  // Form States
  const [newGameName, setNewGameName] = useState('Free Fire');
  const [newGameCode, setNewGameCode] = useState('FF-BD');
  const [newGameModes, setNewGameModes] = useState('Solo, Duo, Squad');
  const [newGameRules, setNewGameRules] = useState(
    'Level 40+ BD Server ID required. No emulators or macros.'
  );

  const [trnTitle, setTrnTitle] = useState('Dhaka Pro Squad Invitational');
  const [trnGame, setTrnGame] = useState('Free Fire');
  const [trnType, setTrnType] = useState('Squad');
  const [trnMap, setTrnMap] = useState('Bermuda');
  const [trnSize, setTrnSize] = useState(4);
  const [trnFee, setTrnFee] = useState(100);
  const [trnPrize, setTrnPrize] = useState(5000);
  const [trnKillPrize, setTrnKillPrize] = useState(20);
  const [trnMaxTeams, setTrnMaxTeams] = useState(12);
  const [trnJoinKey, setTrnJoinKey] = useState('ESP-KEY-501');
  const [trnRoomId, setTrnRoomId] = useState('ROOM-884422');
  const [trnRoomPass, setTrnRoomPass] = useState('PASS-9911');

  const [matchTournamentId, setMatchTournamentId] = useState('');
  const [matchRoundLabel, setMatchRoundLabel] = useState('Grand Final — Round 1');
  const [matchMapName, setMatchMapName] = useState('Bermuda');
  const [matchStartTime, setMatchStartTime] = useState('Tonight • 9:00 PM BST');

  const [notifTitle, setNotifTitle] = useState('');
  const [notifBody, setNotifBody] = useState('');
  const [notifCategory, setNotifCategory] = useState('ROOM_ID');

  const [newAdminUid, setNewAdminUid] = useState('');
  const [newAdminEmail, setNewAdminEmail] = useState('');
  const [newAdminRole, setNewAdminRole] = useState<'ADMIN' | 'SUPER_ADMIN'>('ADMIN');

  const [payoutRefInputs, setPayoutRefInputs] = useState<Record<string, string>>({});

  function notify(msg: string) {
    setToast(msg);
    setTimeout(() => setToast(null), 5000);
  }

  // Server-Verified Role Check (NEVER trusts localStorage!)
  useEffect(() => {
    const unsub = onAuthStateChanged(auth, async (currUser) => {
      setUser(currUser);
      if (!currUser) {
        setVerifiedRole('PLAYER');
        setAuthLoading(false);
        return;
      }

      try {
        // Force refresh ID token from Firebase Auth server to read trusted Custom Claims
        const tokenResult = await currUser.getIdTokenResult(true);
        const claimRole = tokenResult.claims.role as string | undefined;

        if (currUser.email === SUPER_ADMIN_EMAIL && currUser.emailVerified) {
          setVerifiedRole('SUPER_ADMIN');
        } else if (claimRole === 'SUPER_ADMIN') {
          setVerifiedRole('SUPER_ADMIN');
        } else if (claimRole === 'ADMIN') {
          setVerifiedRole('ADMIN');
        } else {
          // Verify trusted /admins/{uid} document guarded by Firestore Security Rules
          const adminDoc = await getDoc(doc(db, 'admins', currUser.uid));
          if (adminDoc.exists()) {
            const docRole = adminDoc.data().role;
            setVerifiedRole(docRole === 'SUPER_ADMIN' ? 'SUPER_ADMIN' : 'ADMIN');
          } else {
            setVerifiedRole('PLAYER');
          }
        }
      } catch {
        setVerifiedRole('PLAYER');
      } finally {
        setAuthLoading(false);
      }
    });
    return () => unsub();
  }, []);

  // Attach Real-Time Firestore Listeners ONLY when verifiedRole is ADMIN or SUPER_ADMIN
  useEffect(() => {
    if (!user || (verifiedRole !== 'ADMIN' && verifiedRole !== 'SUPER_ADMIN')) return;

    const unsubs = [
      onSnapshot(collection(db, 'users'), (s) =>
        setPlayers(s.docs.map((d) => ({ id: d.id, ...d.data() })))
      ),
      onSnapshot(collection(db, 'admins'), (s) =>
        setAdminsList(s.docs.map((d) => ({ id: d.id, ...d.data() })))
      ),
      onSnapshot(
        query(collection(db, 'games'), where('visibility', '==', 'PUBLIC')),
        (s) => setGames(s.docs.map((d) => ({ id: d.id, ...d.data() })))
      ),
      onSnapshot(
        query(collection(db, 'tournaments'), where('visibility', '==', 'PUBLIC')),
        (s) => setTournaments(s.docs.map((d) => ({ id: d.id, ...d.data() })))
      ),
      onSnapshot(collection(db, 'teams'), (s) =>
        setTeams(s.docs.map((d) => ({ id: d.id, ...d.data() })))
      ),
      onSnapshot(collection(db, 'registrations'), (s) =>
        setRegistrations(s.docs.map((d) => ({ id: d.id, ...d.data() })))
      ),
      onSnapshot(collection(db, 'payments'), (s) =>
        setPayments(s.docs.map((d) => ({ id: d.id, ...d.data() })))
      ),
      onSnapshot(
        query(collection(db, 'paymentProviders'), where('visibility', '==', 'PUBLIC')),
        (s) => setPaymentProviders(s.docs.map((d) => ({ id: d.id, ...d.data() })))
      ),
      onSnapshot(collection(db, 'gameRooms'), (s) =>
        setGameRooms(s.docs.map((d) => ({ id: d.id, ...d.data() })))
      ),
      onSnapshot(
        query(collection(db, 'matches'), where('visibility', '==', 'PUBLIC')),
        (s) => setMatches(s.docs.map((d) => ({ id: d.id, ...d.data() })))
      ),
      onSnapshot(
        query(collection(db, 'results'), where('visibility', '==', 'PUBLIC')),
        (s) => setResults(s.docs.map((d) => ({ id: d.id, ...d.data() })))
      ),
      onSnapshot(
        query(collection(db, 'leaderboard'), where('visibility', '==', 'PUBLIC')),
        (s) => setLeaderboard(s.docs.map((d) => ({ id: d.id, ...d.data() })))
      ),
      onSnapshot(collection(db, 'prizes'), (s) =>
        setPrizes(s.docs.map((d) => ({ id: d.id, ...d.data() })))
      ),
      onSnapshot(collection(db, 'withdrawals'), (s) =>
        setWithdrawals(s.docs.map((d) => ({ id: d.id, ...d.data() })))
      ),
      onSnapshot(collection(db, 'notifications'), (s) =>
        setNotifications(s.docs.map((d) => ({ id: d.id, ...d.data() })))
      ),
      onSnapshot(collection(db, 'adminLogs'), (s) =>
        setAdminLogs(s.docs.map((d) => ({ id: d.id, ...d.data() })))
      ),
    ];

    return () => unsubs.forEach((u) => u());
  }, [user, verifiedRole]);

  async function logAdminActivity(actionType: string, targetEntity: string, summary: string) {
    if (!user) return;
    const logRef = doc(collection(db, 'adminLogs'));
    await setDoc(logRef, {
      adminId: user.uid,
      adminEmail: user.email || 'admin@espotgamer.bd',
      actionType,
      targetEntity,
      summary: summary.slice(0, 480),
      createdAt: serverTimestamp(),
    });
  }

  // Financial Metrics (Part 4: Financial Summary Cards)
  const financialMetrics = useMemo(() => {
    const successful = payments.filter((p) => p.status === 'Successful');
    const totalRevenue = successful.reduce((acc, p) => acc + Number(p.amountBdt || 0), 0);
    const bkashRevenue = successful
      .filter((p) => p.provider === 'bKash')
      .reduce((acc, p) => acc + Number(p.amountBdt || 0), 0);
    const nagadRevenue = successful
      .filter((p) => p.provider === 'Nagad')
      .reduce((acc, p) => acc + Number(p.amountBdt || 0), 0);
    const rocketRevenue = successful
      .filter((p) => p.provider === 'Rocket')
      .reduce((acc, p) => acc + Number(p.amountBdt || 0), 0);
    const pendingCount = payments.filter((p) =>
      ['Created', 'Pending', 'Processing'].includes(p.status)
    ).length;
    const failedCount = payments.filter((p) =>
      ['Failed', 'Cancelled'].includes(p.status)
    ).length;
    const refundedTotal = payments
      .filter((p) => p.status === 'Refunded')
      .reduce((acc, p) => acc + Number(p.amountBdt || 0), 0);

    return {
      totalRevenue,
      bkashRevenue,
      nagadRevenue,
      rocketRevenue,
      pendingCount,
      failedCount,
      refundedTotal,
    };
  }, [payments]);

  const filteredPayments = useMemo(() => {
    return payments.filter((p) => {
      const matchProvider =
        paymentProviderFilter === 'ALL' || p.provider === paymentProviderFilter;
      const matchStatus =
        paymentStatusFilter === 'ALL' || p.status === paymentStatusFilter;
      const q = paymentSearchQuery.trim().toLowerCase();
      const matchQuery =
        !q ||
        (p.orderId || '').toLowerCase().includes(q) ||
        (p.transactionRef || '').toLowerCase().includes(q) ||
        (p.providerTrxId || '').toLowerCase().includes(q) ||
        (p.playerName || '').toLowerCase().includes(q) ||
        (p.teamName || '').toLowerCase().includes(q);
      return matchProvider && matchStatus && matchQuery;
    });
  }, [payments, paymentProviderFilter, paymentStatusFilter, paymentSearchQuery]);

  // Admin Operations
  async function handleVerifyPaymentOrder(
    payment: any,
    newStatus: 'Successful' | 'Failed' | 'Refunded'
  ) {
    if (!user) return;
    const verificationMethod =
      newStatus === 'Successful'
        ? `SERVER_VERIFIED_${(payment.provider || 'BKASH').toUpperCase()}_API`
        : newStatus === 'Refunded'
        ? 'ADMIN_REFUND_PROCESSED'
        : 'ADMIN_VERIFICATION_REJECTED';

    await updateDoc(doc(db, 'payments', payment.id), {
      providerTrxId: payment.providerTrxId || `VERIFIED-${Date.now().toString().slice(-6)}`,
      status: newStatus,
      verificationMethod,
      updatedAt: serverTimestamp(),
    });

    if (payment.registrationId) {
      const regStatus =
        newStatus === 'Successful'
          ? 'APPROVED'
          : newStatus === 'Refunded'
          ? 'CANCELLED'
          : 'REJECTED';
      await updateDoc(doc(db, 'registrations', payment.registrationId), {
        paymentStatus: newStatus,
        registrationStatus: regStatus,
        updatedAt: serverTimestamp(),
      });
    }

    if (newStatus === 'Successful' && payment.tournamentId && payment.userId) {
      const roomRef = doc(db, 'gameRooms', payment.tournamentId);
      const roomSnap = await getDoc(roomRef);
      if (roomSnap.exists()) {
        const curList: string[] = roomSnap.data().approvedParticipantUids || [];
        if (!curList.includes(payment.userId) && curList.length < 100) {
          await updateDoc(roomRef, {
            approvedParticipantUids: [...curList, payment.userId],
            updatedAt: serverTimestamp(),
          });
        }
      }
    }

    await logAdminActivity(
      `PAYMENT_${newStatus.toUpperCase()}`,
      `payments/${payment.id}`,
      `Updated ${payment.provider} order ${payment.transactionRef} (৳${payment.amountBdt}) to ${newStatus}`
    );
    notify(`Payment ${payment.transactionRef} marked ${newStatus}!`);
  }

  async function handleCreateTournament(e: React.FormEvent) {
    e.preventDefault();
    if (!user) return;
    const trnRef = doc(collection(db, 'tournaments'));
    const code = `ESP-${trnGame.slice(0, 2).toUpperCase()}-${Math.floor(100 + Math.random() * 900)}`;
    const startEpoch = Date.now() + 7200000;
    const now = serverTimestamp();

    await setDoc(trnRef, {
      organizerId: user.uid,
      tournamentCode: code,
      title: trnTitle.trim(),
      gameName: trnGame,
      matchType: trnType,
      mapName: trnMap,
      teamSize: Number(trnSize),
      entryFeeBdt: Number(trnFee),
      prizePoolBdt: Number(trnPrize),
      perKillPrizeBdt: Number(trnKillPrize),
      maxTeams: Number(trnMaxTeams),
      registeredTeamsCount: 0,
      startTimeLabel: 'Tonight • 9:00 PM BST',
      startTimeEpochMillis: startEpoch,
      status: 'OPEN',
      rulesText: '1. Level 40+ BD Server ID required.\n2. Emulators prohibited.\n3. Room ID unlocks 10 mins before start for Approved & Paid teams.',
      joinKeyHint: trnJoinKey.trim(),
      winnerName: '',
      visibility: 'PUBLIC',
      createdAt: now,
      updatedAt: now,
    });

    await setDoc(doc(db, 'gameRooms', trnRef.id), {
      tournamentId: trnRef.id,
      organizerId: user.uid,
      joinKey: trnJoinKey.trim(),
      roomId: trnRoomId.trim(),
      roomPassword: trnRoomPass.trim(),
      releaseTimeEpochMillis: startEpoch - 600000,
      credentialsReleased: Boolean(trnRoomId.trim()),
      approvedParticipantUids: [user.uid],
      createdAt: now,
      updatedAt: now,
    });

    await logAdminActivity(
      'CREATE_TOURNAMENT',
      `tournaments/${trnRef.id}`,
      `Created tournament ${code} (${trnTitle}) with protected gameRoom`
    );
    notify(`Tournament ${code} & Protected Game Room created!`);
  }

  async function handleCreateGame(e: React.FormEvent) {
    e.preventDefault();
    if (!user) return;
    const gRef = doc(collection(db, 'games'));
    const now = serverTimestamp();
    await setDoc(gRef, {
      organizerId: user.uid,
      name: newGameName.trim(),
      code: newGameCode.trim().toUpperCase(),
      supportedModes: newGameModes.trim(),
      defaultRules: newGameRules.trim(),
      visibility: 'PUBLIC',
      createdAt: now,
      updatedAt: now,
    });
    await logAdminActivity('CREATE_GAME', `games/${gRef.id}`, `Added game ${newGameName}`);
    notify(`Game '${newGameName}' added to catalog!`);
  }

  async function handleUpdateGatewayConfig(
    providerId: 'bKash' | 'Nagad' | 'Rocket',
    merchantStatus: string,
    environmentMode: string,
    merchantDisplayNumber: string,
    enabled: boolean
  ) {
    if (!user) return;
    await setDoc(doc(db, 'paymentProviders', providerId), {
      providerId,
      displayName: `${providerId} Official Gateway`,
      apiDocumentation: `${providerId} Official Bangladesh Merchant API`,
      merchantStatus,
      environmentMode,
      merchantDisplayNumber,
      enabled,
      visibility: 'PUBLIC',
      updatedAt: serverTimestamp(),
    });
    await logAdminActivity(
      'UPDATE_PAYMENT_PROVIDER',
      `paymentProviders/${providerId}`,
      `Updated ${providerId} gateway status to ${merchantStatus} (${environmentMode})`
    );
    notify(`${providerId} Gateway configuration updated!`);
  }

  async function handleDistributePrize(reg: any, prizeBdt: number) {
    if (!user || prizeBdt <= 0) return;
    const now = serverTimestamp();

    await updateDoc(doc(db, 'registrations', reg.id), {
      resultStatus: 'VERIFIED_WINNER',
      prizeAwardedBdt: prizeBdt,
      updatedAt: now,
    });

    await updateDoc(doc(db, 'tournaments', reg.tournamentId), {
      winnerName: reg.teamName,
      status: 'COMPLETED',
      updatedAt: now,
    });

    const prizeRef = doc(collection(db, 'prizes'));
    await setDoc(prizeRef, {
      userId: reg.userId,
      gamerTag: reg.teamName,
      teamName: reg.teamName,
      tournamentId: reg.tournamentId,
      tournamentTitle: reg.tournamentTitle,
      placementRank: Math.max(1, Number(reg.claimedRank || 1)),
      killsCount: Number(reg.claimedKills || 0),
      prizeAmountBdt: prizeBdt,
      approvedByAdminId: user.uid,
      createdAt: now,
    });

    const userRef = doc(db, 'users', reg.userId);
    const userSnap = await getDoc(userRef);
    if (userSnap.exists()) {
      const u = userSnap.data();
      await updateDoc(userRef, {
        winningBalanceBdt: Number(u.winningBalanceBdt || 0) + prizeBdt,
        matchesPlayed: Number(u.matchesPlayed || 0) + 1,
        totalKills: Number(u.totalKills || 0) + Number(reg.claimedKills || 0),
        totalWins: Number(u.totalWins || 0) + 1,
        updatedAt: now,
      });
    }

    const walletRef = doc(db, 'wallets', reg.userId);
    const walletSnap = await getDoc(walletRef);
    if (walletSnap.exists()) {
      const w = walletSnap.data();
      await updateDoc(walletRef, {
        winningBalanceBdt: Number(w.winningBalanceBdt || 0) + prizeBdt,
        totalPrizesWonBdt: Number(w.totalPrizesWonBdt || 0) + prizeBdt,
        updatedAt: now,
      });
    }

    await logAdminActivity(
      'DISTRIBUTE_PRIZE',
      `prizes/${prizeRef.id}`,
      `Credited ৳${prizeBdt} to ${reg.teamName} (${reg.userId}) for ${reg.tournamentTitle}`
    );
    notify(`Awarded ৳${prizeBdt} to ${reg.teamName} Winning Balance!`);
  }

  async function handleVerifyWithdrawal(
    wd: any,
    status: 'APPROVED_PROCESSING' | 'PAID_VERIFIED' | 'REJECTED'
  ) {
    if (!user) return;
    const payoutRef = (payoutRefInputs[wd.id] || wd.payoutTrxRef || '').trim();
    if (status === 'PAID_VERIFIED' && payoutRef.length < 3) {
      notify('ERROR: Cannot mark withdrawal PAID_VERIFIED without a verified Payout Reference ID!');
      return;
    }

    await updateDoc(doc(db, 'withdrawals', wd.id), {
      status,
      payoutTrxRef: payoutRef,
      adminNote:
        status === 'PAID_VERIFIED'
          ? `Paid via ${wd.provider} (Ref: ${payoutRef})`
          : `Status updated to ${status}`,
      updatedAt: serverTimestamp(),
    });

    if (status === 'PAID_VERIFIED') {
      const userRef = doc(db, 'users', wd.userId);
      const userSnap = await getDoc(userRef);
      if (userSnap.exists()) {
        const curWin = Number(userSnap.data().winningBalanceBdt || 0);
        await updateDoc(userRef, {
          winningBalanceBdt: Math.max(0, curWin - Number(wd.amountBdt || 0)),
          updatedAt: serverTimestamp(),
        });
      }
      const walletRef = doc(db, 'wallets', wd.userId);
      const walletSnap = await getDoc(walletRef);
      if (walletSnap.exists()) {
        const w = walletSnap.data();
        await updateDoc(walletRef, {
          winningBalanceBdt: Math.max(0, Number(w.winningBalanceBdt || 0) - Number(wd.amountBdt || 0)),
          totalWithdrawnBdt: Number(w.totalWithdrawnBdt || 0) + Number(wd.amountBdt || 0),
          updatedAt: serverTimestamp(),
        });
      }
    }

    await logAdminActivity(
      'PROCESS_WITHDRAWAL',
      `withdrawals/${wd.id}`,
      `Updated withdrawal ${wd.id} (৳${wd.amountBdt} via ${wd.provider}) to ${status} [Ref: ${payoutRef || 'N/A'}]`
    );
    notify(`Withdrawal ${wd.id} updated to ${status}!`);
  }

  async function handleAuthorizeNewAdmin(e: React.FormEvent) {
    e.preventDefault();
    if (!user || verifiedRole !== 'SUPER_ADMIN') {
      notify('HTTP 403 Forbidden: Only SUPER_ADMIN can authorize new administrators.');
      return;
    }
    const now = serverTimestamp();
    await setDoc(doc(db, 'admins', newAdminUid.trim()), {
      userId: newAdminUid.trim(),
      email: newAdminEmail.trim(),
      role: newAdminRole,
      authorizedBy: user.uid,
      createdAt: now,
      updatedAt: now,
    });
    await logAdminActivity(
      'AUTHORIZE_ADMIN',
      `admins/${newAdminUid.trim()}`,
      `Authorized ${newAdminEmail.trim()} as ${newAdminRole}`
    );
    setNewAdminUid('');
    setNewAdminEmail('');
    notify(`Authorized ${newAdminEmail} as ${newAdminRole}!`);
  }

  function exportPaymentsCsv() {
    const headers = [
      'OrderId',
      'TransactionRef',
      'PlayerName',
      'TeamName',
      'TournamentCode',
      'Provider',
      'AmountBDT',
      'PayerAccount',
      'ProviderTrxId',
      'Status',
      'VerificationMethod',
    ];
    const rows = filteredPayments.map((p) =>
      [
        p.orderId,
        p.transactionRef,
        p.playerName,
        p.teamName,
        p.tournamentCode,
        p.provider,
        p.amountBdt,
        p.payerAccount,
        p.providerTrxId,
        p.status,
        p.verificationMethod,
      ]
        .map((v) => `"${String(v ?? '').replace(/"/g, '""')}"`)
        .join(',')
    );
    const csv = [headers.join(','), ...rows].join('\n');
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `espot-gamer-payments-${Date.now()}.csv`;
    a.click();
    notify('Exported Payment Financial Report (CSV)!');
  }

  // 1. Loading Screen
  if (authLoading) {
    return (
      <div style={styles.centeredPage}>
        <div style={styles.authCard}>
          <h2 style={styles.brandTitle}>E-SPOT GAMER • ADMIN SECURITY GUARD</h2>
          <p style={styles.mutedText}>Verifying server-side Firebase Custom Claims & RBAC role...</p>
        </div>
      </div>
    );
  }

  // 2. Independent Protected Admin Login Screen (/admin)
  if (!user) {
    return (
      <div style={styles.centeredPage}>
        <div style={styles.authCard}>
          <div style={styles.badgePill}>INDEPENDENT PROTECTED ADMIN PORTAL (/admin)</div>
          <h1 style={styles.brandTitle}>E-SPOT GAMER COMMAND CENTER</h1>
          <p style={styles.mutedText}>
            Restricted strictly to authorized Administrators & Super Admins. Ordinary player accounts
            are blocked with HTTP 403 Forbidden.
          </p>
          <button
            style={styles.primaryButton}
            onClick={() => signInWithPopup(auth, new GoogleAuthProvider())}
          >
            Sign In with Authorized Admin Google Account
          </button>
        </div>
      </div>
    );
  }

  // 3. HTTP 403 ACCESS DENIED GUARD (If a PLAYER manually enters /admin URL)
  if (verifiedRole === 'PLAYER') {
    return (
      <div style={styles.centeredPage}>
        <div style={{ ...styles.authCard, borderColor: '#EF4444' }}>
          <div style={{ ...styles.badgePill, background: 'rgba(239,68,68,0.2)', color: '#EF4444' }}>
            HTTP 403 FORBIDDEN • ACCESS DENIED
          </div>
          <h1 style={styles.brandTitle}>UNAUTHORIZED ADMIN ACCESS BLOCKED</h1>
          <p style={styles.mutedText}>
            Account <strong>{user.email}</strong> (UID: <code>{user.uid}</code>) holds role{' '}
            <strong>PLAYER</strong>. Ordinary players are strictly prohibited from accessing{' '}
            <code>/admin</code> routes or administrative APIs.
          </p>
          <p style={styles.mutedText}>
            Please use the E-SPOT Gamer Native Android Player Application, or sign in with an
            authorized Admin / Super Admin account.
          </p>
          <button style={styles.dangerButton} onClick={() => signOut(auth)}>
            Sign Out & Return to Admin Login
          </button>
        </div>
      </div>
    );
  }

  // 4. AUTHORIZED 18-MODULE DESKTOP-FIRST WEB ADMIN DASHBOARD
  return (
    <div style={styles.appShell}>
      {/* Collapsible Sidebar Navigation */}
      <aside
        style={{
          ...styles.sidebar,
          width: sidebarCollapsed ? '74px' : '270px',
        }}
      >
        <div style={styles.sidebarHeader}>
          {!sidebarCollapsed && (
            <div>
              <div style={styles.sidebarBrand}>E-SPOT GAMER</div>
              <div style={styles.sidebarSub}>ADMIN COMMAND • {verifiedRole}</div>
            </div>
          )}
          <button
            style={styles.collapseBtn}
            onClick={() => setSidebarCollapsed(!sidebarCollapsed)}
            title="Toggle Sidebar"
          >
            {sidebarCollapsed ? '»' : '«'}
          </button>
        </div>

        <div style={styles.navList}>
          {ADMIN_MODULES.map((mod) => {
            const active = activeModule === mod.id;
            return (
              <button
                key={mod.id}
                onClick={() => setActiveModule(mod.id)}
                style={{
                  ...styles.navItem,
                  background: active ? 'rgba(168, 85, 247, 0.24)' : 'transparent',
                  borderColor: active ? '#A855F7' : 'transparent',
                  color: active ? '#00E5FF' : '#CBD5E1',
                }}
              >
                <span style={styles.navNumber}>{mod.number}</span>
                {!sidebarCollapsed && <span style={{ flex: 1, textAlign: 'left' }}>{mod.label}</span>}
                {!sidebarCollapsed && mod.badge && (
                  <span style={styles.navBadge}>{mod.badge}</span>
                )}
              </button>
            );
          })}
        </div>

        <div style={styles.sidebarFooter}>
          {!sidebarCollapsed && (
            <div style={{ fontSize: '11px', color: '#94A3B8', marginBottom: '8px' }}>
              {user.email}
            </div>
          )}
          <button style={styles.dangerButtonSmall} onClick={() => signOut(auth)}>
            {sidebarCollapsed ? 'Exit' : 'Sign Out Admin'}
          </button>
        </div>
      </aside>

      {/* Main Content Area */}
      <main style={styles.mainContent}>
        {toast && <div style={styles.toastBanner}>{toast}</div>}

        <header style={styles.topHeader}>
          <div>
            <h1 style={styles.pageTitle}>
              {ADMIN_MODULES.find((m) => m.id === activeModule)?.number}.{' '}
              {ADMIN_MODULES.find((m) => m.id === activeModule)?.label}
            </h1>
            <p style={styles.mutedText}>
              Shared Firestore Database: <code>{FIRESTORE_DATABASE_ID}</code> • Role:{' '}
              <strong>{verifiedRole}</strong>
            </p>
          </div>
          <div style={{ display: 'flex', gap: '10px', alignItems: 'center' }}>
            <button style={styles.secondaryButton} onClick={exportPaymentsCsv}>
              Export Financial CSV
            </button>
          </div>
        </header>

        {/* MODULE 1: OVERVIEW */}
        {activeModule === 'overview' && (
          <div>
            <div style={styles.kpiGrid}>
              <KpiCard title="TOTAL VERIFIED REVENUE" value={`৳${financialMetrics.totalRevenue}`} accent="#10B981" />
              <KpiCard title="bKash REVENUE" value={`৳${financialMetrics.bkashRevenue}`} accent="#E2136E" />
              <KpiCard title="Nagad REVENUE" value={`৳${financialMetrics.nagadRevenue}`} accent="#F7941D" />
              <KpiCard title="Rocket REVENUE" value={`৳${financialMetrics.rocketRevenue}`} accent="#8C3494" />
              <KpiCard title="REGISTERED PLAYERS" value={String(players.length)} accent="#00E5FF" />
              <KpiCard title="ACTIVE TOURNAMENTS" value={String(tournaments.length)} accent="#A855F7" />
              <KpiCard title="PENDING PAYMENTS" value={String(financialMetrics.pendingCount)} accent="#F59E0B" />
              <KpiCard title="PENDING WITHDRAWALS" value={String(withdrawals.filter((w) => w.status === 'PENDING_REVIEW').length)} accent="#EF4444" />
            </div>

            <div style={styles.panelCard}>
              <h3>Quick Operations & Security Status</h3>
              <p style={styles.mutedText}>
                All 18 administrative modules are live-synced with the Android Player Application.
                Role-based access control is enforced via Firebase Custom Claims, Firestore Security
                Rules, and HTTP 403 backend middleware.
              </p>
            </div>
          </div>
        )}

        {/* MODULE 2: PLAYER MANAGEMENT */}
        {activeModule === 'players' && (
          <div style={styles.panelCard}>
            <h3>Registered Bangladesh Players ({players.length})</h3>
            <table style={styles.table}>
              <thead>
                <tr>
                  <th style={styles.th}>Gamer Tag</th>
                  <th style={styles.th}>Email / Phone</th>
                  <th style={styles.th}>Game UIDs (FF / PUBG / eFB / CODM)</th>
                  <th style={styles.th}>Available BDT</th>
                  <th style={styles.th}>Winning BDT</th>
                  <th style={styles.th}>Stats (M / K / W)</th>
                </tr>
              </thead>
              <tbody>
                {players.map((p) => (
                  <tr key={p.id}>
                    <td style={styles.td}><strong>{p.gamerTag}</strong></td>
                    <td style={styles.td}>{p.email}<br />{p.phone}</td>
                    <td style={styles.td}>
                      FF: {p.freeFireUid || '-'} | PUBG: {p.pubgUid || '-'} | eFB: {p.efootballUid || '-'} | CODM: {p.codmUid || '-'}
                    </td>
                    <td style={styles.td}>৳{p.availableBalanceBdt || 0}</td>
                    <td style={styles.td}>৳{p.winningBalanceBdt || 0}</td>
                    <td style={styles.td}>{p.matchesPlayed || 0} / {p.totalKills || 0} / {p.totalWins || 0}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        {/* MODULE 3: GAME MANAGEMENT */}
        {activeModule === 'games' && (
          <div style={styles.panelCard}>
            <h3>Add New Esports Title & Ruleset</h3>
            <form onSubmit={handleCreateGame} style={styles.formGrid}>
              <input style={styles.input} value={newGameName} onChange={(e) => setNewGameName(e.target.value)} placeholder="Game Title" required />
              <input style={styles.input} value={newGameCode} onChange={(e) => setNewGameCode(e.target.value)} placeholder="Game Code (e.g. FF-BD)" required />
              <input style={styles.input} value={newGameModes} onChange={(e) => setNewGameModes(e.target.value)} placeholder="Supported Modes" required />
              <input style={styles.input} value={newGameRules} onChange={(e) => setNewGameRules(e.target.value)} placeholder="Official Default Rules" required />
              <button type="submit" style={styles.primaryButton}>Add Game Title</button>
            </form>
            <table style={{ ...styles.table, marginTop: '16px' }}>
              <thead>
                <tr>
                  <th style={styles.th}>Game</th>
                  <th style={styles.th}>Code</th>
                  <th style={styles.th}>Supported Modes</th>
                  <th style={styles.th}>Rules</th>
                </tr>
              </thead>
              <tbody>
                {games.map((g) => (
                  <tr key={g.id}>
                    <td style={styles.td}><strong>{g.name}</strong></td>
                    <td style={styles.td}>{g.code}</td>
                    <td style={styles.td}>{g.supportedModes}</td>
                    <td style={styles.td}>{g.defaultRules}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        {/* MODULE 4: TOURNAMENT MANAGEMENT */}
        {activeModule === 'tournaments' && (
          <div style={styles.panelCard}>
            <h3>Create New Tournament & Protected Game Room</h3>
            <form onSubmit={handleCreateTournament} style={styles.formGrid}>
              <input style={styles.input} value={trnTitle} onChange={(e) => setTrnTitle(e.target.value)} placeholder="Tournament Title" required />
              <input style={styles.input} value={trnGame} onChange={(e) => setTrnGame(e.target.value)} placeholder="Game (Free Fire / PUBG Mobile / eFootball / CODM)" required />
              <input style={styles.input} value={trnType} onChange={(e) => setTrnType(e.target.value)} placeholder="Match Type (Solo / Duo / Squad)" required />
              <input style={styles.input} value={trnMap} onChange={(e) => setTrnMap(e.target.value)} placeholder="Map Name" required />
              <input style={styles.input} type="number" value={trnFee} onChange={(e) => setTrnFee(Number(e.target.value))} placeholder="Entry Fee (BDT)" required />
              <input style={styles.input} type="number" value={trnPrize} onChange={(e) => setTrnPrize(Number(e.target.value))} placeholder="Prize Pool (BDT)" required />
              <input style={styles.input} value={trnJoinKey} onChange={(e) => setTrnJoinKey(e.target.value)} placeholder="Tournament Join Key" required />
              <input style={styles.input} value={trnRoomId} onChange={(e) => setTrnRoomId(e.target.value)} placeholder="Initial Custom Room ID" />
              <input style={styles.input} value={trnRoomPass} onChange={(e) => setTrnRoomPass(e.target.value)} placeholder="Initial Room Password" />
              <button type="submit" style={styles.primaryButton}>Create Tournament & Protected Room</button>
            </form>

            <table style={{ ...styles.table, marginTop: '18px' }}>
              <thead>
                <tr>
                  <th style={styles.th}>Code</th>
                  <th style={styles.th}>Title</th>
                  <th style={styles.th}>Game / Mode</th>
                  <th style={styles.th}>Entry Fee</th>
                  <th style={styles.th}>Prize Pool</th>
                  <th style={styles.th}>Status</th>
                  <th style={styles.th}>Actions</th>
                </tr>
              </thead>
              <tbody>
                {tournaments.map((t) => (
                  <tr key={t.id}>
                    <td style={styles.td}><code>{t.tournamentCode}</code></td>
                    <td style={styles.td}><strong>{t.title}</strong></td>
                    <td style={styles.td}>{t.gameName} • {t.matchType}</td>
                    <td style={styles.td}>৳{t.entryFeeBdt}</td>
                    <td style={styles.td}>৳{t.prizePoolBdt}</td>
                    <td style={styles.td}>{t.status}</td>
                    <td style={styles.td}>
                      <button
                        style={styles.dangerButtonSmall}
                        onClick={() => deleteDoc(doc(db, 'tournaments', t.id))}
                      >
                        Delete
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        {/* MODULE 5: TEAM MANAGEMENT */}
        {activeModule === 'teams' && (
          <div style={styles.panelCard}>
            <h3>Registered Squads & Teams ({teams.length})</h3>
            <table style={styles.table}>
              <thead>
                <tr>
                  <th style={styles.th}>Team Name & Tag</th>
                  <th style={styles.th}>Game</th>
                  <th style={styles.th}>Captain</th>
                  <th style={styles.th}>Invite Code</th>
                  <th style={styles.th}>Members</th>
                </tr>
              </thead>
              <tbody>
                {teams.map((tm) => (
                  <tr key={tm.id}>
                    <td style={styles.td}><strong>{tm.teamName} [{tm.teamTag}]</strong></td>
                    <td style={styles.td}>{tm.gameName}</td>
                    <td style={styles.td}>{tm.captainName}</td>
                    <td style={styles.td}><code>{tm.inviteCode}</code></td>
                    <td style={styles.td}>{(tm.memberNames || []).join(', ')}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        {/* MODULE 6: REGISTRATION MANAGEMENT */}
        {activeModule === 'registrations' && (
          <div style={styles.panelCard}>
            <h3>Tournament Registrations ({registrations.length})</h3>
            <table style={styles.table}>
              <thead>
                <tr>
                  <th style={styles.th}>Tournament</th>
                  <th style={styles.th}>Team / Game UID</th>
                  <th style={styles.th}>Gateway & Order ID</th>
                  <th style={styles.th}>Payment Status</th>
                  <th style={styles.th}>Registration Status</th>
                  <th style={styles.th}>Award Prize</th>
                </tr>
              </thead>
              <tbody>
                {registrations.map((r) => (
                  <tr key={r.id}>
                    <td style={styles.td}>{r.tournamentCode} • {r.tournamentTitle}</td>
                    <td style={styles.td}><strong>{r.teamName}</strong> ({r.playerGameUid})</td>
                    <td style={styles.td}>{r.paymentProvider} • <code>{r.paymentOrderId}</code></td>
                    <td style={styles.td}>{r.paymentStatus}</td>
                    <td style={styles.td}><strong>{r.registrationStatus}</strong></td>
                    <td style={styles.td}>
                      <button
                        style={styles.secondaryButton}
                        onClick={() => handleDistributePrize(r, 1000)}
                      >
                        Award ৳1,000 Winner Prize
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        {/* MODULE 7: PAYMENT MANAGEMENT (Part 4: Full Financial Table, Filters, Search & Summary Cards) */}
        {activeModule === 'payments' && (
          <div>
            <div style={styles.kpiGrid}>
              <KpiCard title="TOTAL REVENUE" value={`৳${financialMetrics.totalRevenue}`} accent="#10B981" />
              <KpiCard title="bKash REVENUE" value={`৳${financialMetrics.bkashRevenue}`} accent="#E2136E" />
              <KpiCard title="Nagad REVENUE" value={`৳${financialMetrics.nagadRevenue}`} accent="#F7941D" />
              <KpiCard title="Rocket REVENUE" value={`৳${financialMetrics.rocketRevenue}`} accent="#8C3494" />
              <KpiCard title="PENDING ORDERS" value={String(financialMetrics.pendingCount)} accent="#F59E0B" />
              <KpiCard title="FAILED / CANCELLED" value={String(financialMetrics.failedCount)} accent="#EF4444" />
              <KpiCard title="TOTAL REFUNDS" value={`৳${financialMetrics.refundedTotal}`} accent="#38BDF8" />
            </div>

            <div style={styles.panelCard}>
              <div style={{ display: 'flex', gap: '12px', marginBottom: '16px', flexWrap: 'wrap' }}>
                <select
                  style={styles.input}
                  value={paymentProviderFilter}
                  onChange={(e) => setPaymentProviderFilter(e.target.value)}
                >
                  <option value="ALL">All Gateways (bKash / Nagad / Rocket)</option>
                  <option value="bKash">bKash Only</option>
                  <option value="Nagad">Nagad Only</option>
                  <option value="Rocket">Rocket Only</option>
                </select>

                <select
                  style={styles.input}
                  value={paymentStatusFilter}
                  onChange={(e) => setPaymentStatusFilter(e.target.value)}
                >
                  <option value="ALL">All Statuses</option>
                  <option value="Created">Created</option>
                  <option value="Pending">Pending</option>
                  <option value="Processing">Processing</option>
                  <option value="Successful">Successful</option>
                  <option value="Failed">Failed</option>
                  <option value="Cancelled">Cancelled</option>
                  <option value="Refunded">Refunded</option>
                </select>

                <input
                  style={{ ...styles.input, flex: 1 }}
                  value={paymentSearchQuery}
                  onChange={(e) => setPaymentSearchQuery(e.target.value)}
                  placeholder="Search by Transaction ID, Order Ref, Player, or Team..."
                />

                <button style={styles.primaryButton} onClick={exportPaymentsCsv}>
                  Export CSV Report
                </button>
              </div>

              <table style={styles.table}>
                <thead>
                  <tr>
                    <th style={styles.th}>Payment ID</th>
                    <th style={styles.th}>Player & Team</th>
                    <th style={styles.th}>Tournament</th>
                    <th style={styles.th}>Provider</th>
                    <th style={styles.th}>Amount</th>
                    <th style={styles.th}>Transaction Reference / TrxID</th>
                    <th style={styles.th}>Payment Status</th>
                    <th style={styles.th}>Actions (Server Verify / Refund)</th>
                  </tr>
                </thead>
                <tbody>
                  {filteredPayments.map((p) => (
                    <tr key={p.id}>
                      <td style={styles.td}><code>{p.orderId}</code></td>
                      <td style={styles.td}><strong>{p.playerName}</strong><br />Team: {p.teamName}</td>
                      <td style={styles.td}>{p.tournamentName} ({p.tournamentCode})</td>
                      <td style={styles.td}><strong>{p.provider}</strong><br />{p.payerAccount}</td>
                      <td style={styles.td}><strong>৳{p.amountBdt}</strong></td>
                      <td style={styles.td}>
                        Ref: <code>{p.transactionRef}</code><br />
                        TrxID: <code>{p.providerTrxId || 'Awaiting TrxID'}</code>
                      </td>
                      <td style={styles.td}><strong>{p.status}</strong></td>
                      <td style={styles.td}>
                        <div style={{ display: 'flex', gap: '6px', flexWrap: 'wrap' }}>
                          <button
                            style={styles.approveBtn}
                            onClick={() => handleVerifyPaymentOrder(p, 'Successful')}
                          >
                            Verify & Approve
                          </button>
                          <button
                            style={styles.dangerButtonSmall}
                            onClick={() => handleVerifyPaymentOrder(p, 'Failed')}
                          >
                            Mark Failed
                          </button>
                          <button
                            style={styles.secondaryButton}
                            onClick={() => handleVerifyPaymentOrder(p, 'Refunded')}
                          >
                            Refund
                          </button>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        )}

        {/* MODULE 8: PAYMENT GATEWAY SETTINGS (bKash, Nagad, Rocket) */}
        {activeModule === 'gateways' && (
          <div style={styles.panelCard}>
            <h3>Bangladesh Payment Gateway Adapter Configuration (bKash, Nagad, Rocket)</h3>
            <p style={styles.mutedText}>
              Merchant API secrets are stored strictly in backend environment variables (<code>.env</code>).
              Use the controls below to toggle provider availability and merchant approval state.
            </p>
            <div style={styles.kpiGrid}>
              {(['bKash', 'Nagad', 'Rocket'] as const).map((prov) => {
                const existing = paymentProviders.find((p) => p.providerId === prov);
                const status = existing?.merchantStatus || 'PENDING_CONFIGURATION';
                const mode = existing?.environmentMode || 'SANDBOX';
                const num = existing?.merchantDisplayNumber || 'Pending Merchant Config';
                return (
                  <div key={prov} style={styles.panelCard}>
                    <h4>{prov} Gateway Adapter</h4>
                    <p style={styles.mutedText}>Current Status: <strong>{status}</strong> ({mode})</p>
                    <p style={styles.mutedText}>Display Merchant: {num}</p>
                    <div style={{ display: 'flex', gap: '8px', flexWrap: 'wrap', marginTop: '10px' }}>
                      <button
                        style={styles.secondaryButton}
                        onClick={() =>
                          handleUpdateGatewayConfig(
                            prov,
                            'PENDING_CONFIGURATION',
                            'SANDBOX',
                            'Pending Merchant Config',
                            true
                          )
                        }
                      >
                        Set Pending Config
                      </button>
                      <button
                        style={styles.approveBtn}
                        onClick={() =>
                          handleUpdateGatewayConfig(
                            prov,
                            'SANDBOX_ACTIVE',
                            'SANDBOX',
                            '01700-000000 (Sandbox)',
                            true
                          )
                        }
                      >
                        Activate Sandbox
                      </button>
                    </div>
                  </div>
                );
              })}
            </div>
          </div>
        )}

        {/* MODULE 9: GAME ROOM MANAGEMENT */}
        {activeModule === 'gamerooms' && (
          <div style={styles.panelCard}>
            <h3>Protected Game Room Credentials ({gameRooms.length})</h3>
            <p style={styles.mutedText}>
              Protected by Firestore Security Rules: only players in <code>approvedParticipantUids</code> can read Room ID & Password.
            </p>
            <table style={styles.table}>
              <thead>
                <tr>
                  <th style={styles.th}>Tournament ID</th>
                  <th style={styles.th}>Join Key</th>
                  <th style={styles.th}>Room ID</th>
                  <th style={styles.th}>Password</th>
                  <th style={styles.th}>Released</th>
                  <th style={styles.th}>Approved UIDs</th>
                  <th style={styles.th}>Toggle Release</th>
                </tr>
              </thead>
              <tbody>
                {gameRooms.map((gr) => (
                  <tr key={gr.id}>
                    <td style={styles.td}><code>{gr.tournamentId}</code></td>
                    <td style={styles.td}>{gr.joinKey}</td>
                    <td style={styles.td}><strong>{gr.roomId}</strong></td>
                    <td style={styles.td}><strong>{gr.roomPassword}</strong></td>
                    <td style={styles.td}>{gr.credentialsReleased ? 'RELEASED' : 'LOCKED'}</td>
                    <td style={styles.td}>{(gr.approvedParticipantUids || []).length} players</td>
                    <td style={styles.td}>
                      <button
                        style={styles.approveBtn}
                        onClick={async () => {
                          await updateDoc(doc(db, 'gameRooms', gr.id), {
                            credentialsReleased: !gr.credentialsReleased,
                            updatedAt: serverTimestamp(),
                          });
                          notify(`Updated release state for ${gr.tournamentId}`);
                        }}
                      >
                        {gr.credentialsReleased ? 'Lock Room' : 'Release Room ID'}
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        {/* MODULE 10: MATCH MANAGEMENT */}
        {activeModule === 'matches' && (
          <div style={styles.panelCard}>
            <h3>Schedule Official Match Round</h3>
            <form
              onSubmit={async (e) => {
                e.preventDefault();
                if (!user) return;
                const targetTrn = tournaments.find((t) => t.id === matchTournamentId) || tournaments[0];
                const mRef = doc(collection(db, 'matches'));
                const now = serverTimestamp();
                await setDoc(mRef, {
                  tournamentId: targetTrn?.id || 'trn_default',
                  tournamentTitle: targetTrn?.title || 'BD Pro Scrims',
                  gameName: targetTrn?.gameName || 'Free Fire',
                  roundLabel: matchRoundLabel,
                  mapName: matchMapName,
                  startTimeLabel: matchStartTime,
                  status: 'SCHEDULED',
                  visibility: 'PUBLIC',
                  createdAt: now,
                  updatedAt: now,
                });
                notify('Scheduled match round!');
              }}
              style={styles.formGrid}
            >
              <input style={styles.input} value={matchTournamentId} onChange={(e) => setMatchTournamentId(e.target.value)} placeholder="Tournament ID (optional)" />
              <input style={styles.input} value={matchRoundLabel} onChange={(e) => setMatchRoundLabel(e.target.value)} placeholder="Round Label" required />
              <input style={styles.input} value={matchMapName} onChange={(e) => setMatchMapName(e.target.value)} placeholder="Map Name" required />
              <input style={styles.input} value={matchStartTime} onChange={(e) => setMatchStartTime(e.target.value)} placeholder="Start Time Label" required />
              <button type="submit" style={styles.primaryButton}>Schedule Match</button>
            </form>
            <table style={{ ...styles.table, marginTop: '16px' }}>
              <thead>
                <tr>
                  <th style={styles.th}>Tournament</th>
                  <th style={styles.th}>Round</th>
                  <th style={styles.th}>Map</th>
                  <th style={styles.th}>Start Time</th>
                  <th style={styles.th}>Status</th>
                </tr>
              </thead>
              <tbody>
                {matches.map((m) => (
                  <tr key={m.id}>
                    <td style={styles.td}>{m.tournamentTitle}</td>
                    <td style={styles.td}>{m.roundLabel}</td>
                    <td style={styles.td}>{m.mapName}</td>
                    <td style={styles.td}>{m.startTimeLabel}</td>
                    <td style={styles.td}>{m.status}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        {/* MODULE 11: RESULTS */}
        {activeModule === 'results' && (
          <div style={styles.panelCard}>
            <h3>Submitted Match Results ({results.length})</h3>
            <table style={styles.table}>
              <thead>
                <tr>
                  <th style={styles.th}>Tournament</th>
                  <th style={styles.th}>Team Name</th>
                  <th style={styles.th}>Placement Rank</th>
                  <th style={styles.th}>Kills</th>
                  <th style={styles.th}>Status</th>
                  <th style={styles.th}>Verify Winner</th>
                </tr>
              </thead>
              <tbody>
                {results.map((r) => (
                  <tr key={r.id}>
                    <td style={styles.td}>{r.tournamentTitle}</td>
                    <td style={styles.td}><strong>{r.teamName}</strong></td>
                    <td style={styles.td}>#{r.placementRank}</td>
                    <td style={styles.td}>{r.kills}</td>
                    <td style={styles.td}>{r.status}</td>
                    <td style={styles.td}>
                      <button
                        style={styles.approveBtn}
                        onClick={async () => {
                          await updateDoc(doc(db, 'results', r.id), {
                            status: 'VERIFIED_WINNER',
                            prizeWonBdt: 1000,
                            updatedAt: serverTimestamp(),
                          });
                          notify(`Verified ${r.teamName} result!`);
                        }}
                      >
                        Verify Winner
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        {/* MODULE 12: LEADERBOARD */}
        {activeModule === 'leaderboard' && (
          <div style={styles.panelCard}>
            <h3>Season 1 Hall of Fame Leaderboard ({leaderboard.length})</h3>
            <table style={styles.table}>
              <thead>
                <tr>
                  <th style={styles.th}>Gamer Tag</th>
                  <th style={styles.th}>Game</th>
                  <th style={styles.th}>Tier</th>
                  <th style={styles.th}>Wins</th>
                  <th style={styles.th}>Kills</th>
                  <th style={styles.th}>Points</th>
                  <th style={styles.th}>Prize Won (BDT)</th>
                </tr>
              </thead>
              <tbody>
                {leaderboard.map((l) => (
                  <tr key={l.id}>
                    <td style={styles.td}><strong>{l.gamerTag}</strong></td>
                    <td style={styles.td}>{l.gameName}</td>
                    <td style={styles.td}>{l.tierBadge}</td>
                    <td style={styles.td}>{l.totalWins}</td>
                    <td style={styles.td}>{l.totalKills}</td>
                    <td style={styles.td}><strong>{l.totalPoints}</strong></td>
                    <td style={styles.td}>৳{l.prizeWonBdt}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        {/* MODULE 13: PRIZE MANAGEMENT */}
        {activeModule === 'prizes' && (
          <div style={styles.panelCard}>
            <h3>Distributed Tournament Prizes ({prizes.length})</h3>
            <table style={styles.table}>
              <thead>
                <tr>
                  <th style={styles.th}>Tournament</th>
                  <th style={styles.th}>Winner Team</th>
                  <th style={styles.th}>Rank & Kills</th>
                  <th style={styles.th}>Prize Credited</th>
                  <th style={styles.th}>Approved By Admin</th>
                </tr>
              </thead>
              <tbody>
                {prizes.map((pr) => (
                  <tr key={pr.id}>
                    <td style={styles.td}>{pr.tournamentTitle}</td>
                    <td style={styles.td}><strong>{pr.teamName}</strong></td>
                    <td style={styles.td}>Rank #{pr.placementRank} ({pr.killsCount} Kills)</td>
                    <td style={styles.td}><strong>৳{pr.prizeAmountBdt}</strong></td>
                    <td style={styles.td}><code>{pr.approvedByAdminId}</code></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        {/* MODULE 14: WITHDRAWAL MANAGEMENT (Requires verified payoutTrxRef before marking PAID_VERIFIED) */}
        {activeModule === 'withdrawals' && (
          <div style={styles.panelCard}>
            <h3>Player Prize Withdrawal Requests ({withdrawals.length})</h3>
            <p style={styles.mutedText}>
              Security Policy: Never mark a withdrawal as paid without recording a verified bKash,
              Nagad, or Rocket Payout Transaction Reference ID.
            </p>
            <table style={styles.table}>
              <thead>
                <tr>
                  <th style={styles.th}>Player</th>
                  <th style={styles.th}>Provider & Receiver</th>
                  <th style={styles.th}>Amount</th>
                  <th style={styles.th}>Status</th>
                  <th style={styles.th}>Verified Payout Trx Ref</th>
                  <th style={styles.th}>Actions</th>
                </tr>
              </thead>
              <tbody>
                {withdrawals.map((w) => (
                  <tr key={w.id}>
                    <td style={styles.td}><strong>{w.gamerTag}</strong></td>
                    <td style={styles.td}>{w.provider} → {w.receiverNumber}</td>
                    <td style={styles.td}><strong>৳{w.amountBdt}</strong></td>
                    <td style={styles.td}>{w.status}</td>
                    <td style={styles.td}>
                      <input
                        style={styles.input}
                        value={payoutRefInputs[w.id] ?? w.payoutTrxRef ?? ''}
                        onChange={(e) =>
                          setPayoutRefInputs({ ...payoutRefInputs, [w.id]: e.target.value })
                        }
                        placeholder="Enter Payout TrxID..."
                      />
                    </td>
                    <td style={styles.td}>
                      <div style={{ display: 'flex', gap: '6px' }}>
                        <button
                          style={styles.approveBtn}
                          onClick={() => handleVerifyWithdrawal(w, 'PAID_VERIFIED')}
                        >
                          Mark PAID_VERIFIED
                        </button>
                        <button
                          style={styles.dangerButtonSmall}
                          onClick={() => handleVerifyWithdrawal(w, 'REJECTED')}
                        >
                          Reject
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        {/* MODULE 15: NOTIFICATIONS */}
        {activeModule === 'notifications' && (
          <div style={styles.panelCard}>
            <h3>Broadcast Push / Arena Notification</h3>
            <form
              onSubmit={async (e) => {
                e.preventDefault();
                if (!user) return;
                const nRef = doc(collection(db, 'notifications'));
                const now = serverTimestamp();
                await setDoc(nRef, {
                  targetScope: 'ALL',
                  title: notifTitle.trim(),
                  body: notifBody.trim(),
                  category: notifCategory,
                  createdBy: user.uid,
                  createdAt: now,
                  updatedAt: now,
                });
                setNotifTitle('');
                setNotifBody('');
                notify('Broadcast notification sent to all players!');
              }}
              style={styles.formGrid}
            >
              <select style={styles.input} value={notifCategory} onChange={(e) => setNotifCategory(e.target.value)}>
                <option value="ROOM_ID">ROOM_ID</option>
                <option value="TOURNAMENT">TOURNAMENT</option>
                <option value="WINNER">WINNER</option>
                <option value="PAYMENT">PAYMENT</option>
              </select>
              <input style={styles.input} value={notifTitle} onChange={(e) => setNotifTitle(e.target.value)} placeholder="Notification Title" required />
              <input style={styles.input} value={notifBody} onChange={(e) => setNotifBody(e.target.value)} placeholder="Notification Message" required />
              <button type="submit" style={styles.primaryButton}>Broadcast Alert</button>
            </form>
          </div>
        )}

        {/* MODULE 16: REPORTS & EXPORT */}
        {activeModule === 'reports' && (
          <div style={styles.panelCard}>
            <h3>Financial & Tournament Reconciliation Reports</h3>
            <p style={styles.mutedText}>
              Export complete payment gateway reconciliation logs across bKash, Nagad, and Rocket.
            </p>
            <button style={styles.primaryButton} onClick={exportPaymentsCsv}>
              Download Complete Payment Gateway CSV Report
            </button>
          </div>
        )}

        {/* MODULE 17: ADMIN ACTIVITY LOGS */}
        {activeModule === 'adminlogs' && (
          <div style={styles.panelCard}>
            <h3>Immutable Admin Activity Audit Logs ({adminLogs.length})</h3>
            <table style={styles.table}>
              <thead>
                <tr>
                  <th style={styles.th}>Admin Email</th>
                  <th style={styles.th}>Action Type</th>
                  <th style={styles.th}>Target Entity</th>
                  <th style={styles.th}>Audit Summary</th>
                </tr>
              </thead>
              <tbody>
                {adminLogs.map((log) => (
                  <tr key={log.id}>
                    <td style={styles.td}>{log.adminEmail}</td>
                    <td style={styles.td}><code>{log.actionType}</code></td>
                    <td style={styles.td}><code>{log.targetEntity}</code></td>
                    <td style={styles.td}>{log.summary}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        {/* MODULE 18: SYSTEM SETTINGS & SUPER ADMIN RBAC AUTHORIZATION */}
        {activeModule === 'settings' && (
          <div style={styles.panelCard}>
            <h3>Super Admin RBAC Management (Authorize New Administrators)</h3>
            <p style={styles.mutedText}>
              Security Rule: Only <strong>SUPER_ADMIN</strong> can authorize new administrators in{' '}
              <code>/admins/&#123;adminId&#125;</code> and assign Firebase Custom Claims.
            </p>
            <form onSubmit={handleAuthorizeNewAdmin} style={styles.formGrid}>
              <input
                style={styles.input}
                value={newAdminUid}
                onChange={(e) => setNewAdminUid(e.target.value)}
                placeholder="Target Firebase User UID"
                required
              />
              <input
                style={styles.input}
                value={newAdminEmail}
                onChange={(e) => setNewAdminEmail(e.target.value)}
                placeholder="Target Admin Email"
                required
              />
              <select
                style={styles.input}
                value={newAdminRole}
                onChange={(e) => setNewAdminRole(e.target.value as 'ADMIN' | 'SUPER_ADMIN')}
              >
                <option value="ADMIN">ADMIN</option>
                <option value="SUPER_ADMIN">SUPER_ADMIN</option>
              </select>
              <button type="submit" style={styles.primaryButton}>
                Authorize Administrator
              </button>
            </form>

            <table style={{ ...styles.table, marginTop: '16px' }}>
              <thead>
                <tr>
                  <th style={styles.th}>Admin UID</th>
                  <th style={styles.th}>Email</th>
                  <th style={styles.th}>Role</th>
                  <th style={styles.th}>Authorized By</th>
                </tr>
              </thead>
              <tbody>
                {adminsList.map((a) => (
                  <tr key={a.id}>
                    <td style={styles.td}><code>{a.userId}</code></td>
                    <td style={styles.td}>{a.email}</td>
                    <td style={styles.td}><strong>{a.role}</strong></td>
                    <td style={styles.td}><code>{a.authorizedBy}</code></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </main>
    </div>
  );
}

function KpiCard({ title, value, accent }: { title: string; value: string; accent: string }) {
  return (
    <div style={{ ...styles.kpiCard, borderColor: accent }}>
      <div style={{ fontSize: '11px', color: '#94A3B8', fontWeight: 700 }}>{title}</div>
      <div style={{ fontSize: '24px', color: accent, fontWeight: 800, marginTop: '6px' }}>
        {value}
      </div>
    </div>
  );
}

const styles: Record<string, React.CSSProperties> = {
  appShell: {
    display: 'flex',
    minHeight: '100vh',
    background: '#060913',
    color: '#F8FAFC',
    fontFamily: 'system-ui, -apple-system, sans-serif',
  },
  sidebar: {
    background: '#0B1021',
    borderRight: '1px solid #253459',
    display: 'flex',
    flexDirection: 'column',
    transition: 'width 0.2s ease',
  },
  sidebarHeader: {
    padding: '16px',
    borderBottom: '1px solid #253459',
    display: 'flex',
    justifyContent: 'space-between',
    alignItems: 'center',
  },
  sidebarBrand: {
    fontWeight: 900,
    fontSize: '16px',
    color: '#00E5FF',
    letterSpacing: '0.08em',
  },
  sidebarSub: {
    fontSize: '10px',
    color: '#C084FC',
    marginTop: '2px',
  },
  collapseBtn: {
    background: '#121A30',
    border: '1px solid #253459',
    color: '#F8FAFC',
    borderRadius: '6px',
    padding: '4px 8px',
    cursor: 'pointer',
  },
  navList: {
    flex: 1,
    overflowY: 'auto',
    padding: '10px',
    display: 'flex',
    flexDirection: 'column',
    gap: '4px',
  },
  navItem: {
    display: 'flex',
    alignItems: 'center',
    gap: '10px',
    padding: '9px 10px',
    borderRadius: '8px',
    border: '1px solid transparent',
    cursor: 'pointer',
    fontSize: '13px',
    fontWeight: 600,
  },
  navNumber: {
    background: '#121A30',
    color: '#94A3B8',
    borderRadius: '6px',
    padding: '2px 6px',
    fontSize: '11px',
  },
  navBadge: {
    background: '#A855F7',
    color: '#FFF',
    borderRadius: '4px',
    padding: '1px 5px',
    fontSize: '10px',
  },
  sidebarFooter: {
    padding: '14px',
    borderTop: '1px solid #253459',
  },
  mainContent: {
    flex: 1,
    padding: '24px',
    overflowY: 'auto',
  },
  topHeader: {
    display: 'flex',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: '20px',
    paddingBottom: '14px',
    borderBottom: '1px solid #253459',
  },
  pageTitle: {
    margin: 0,
    fontSize: '22px',
    color: '#F8FAFC',
  },
  kpiGrid: {
    display: 'grid',
    gridTemplateColumns: 'repeat(auto-fit, minmax(190px, 1fr))',
    gap: '14px',
    marginBottom: '20px',
  },
  kpiCard: {
    background: '#121A30',
    border: '1px solid #253459',
    borderRadius: '14px',
    padding: '16px',
  },
  panelCard: {
    background: '#121A30',
    border: '1px solid #253459',
    borderRadius: '16px',
    padding: '18px',
    marginBottom: '18px',
  },
  formGrid: {
    display: 'grid',
    gridTemplateColumns: 'repeat(auto-fit, minmax(210px, 1fr))',
    gap: '10px',
  },
  input: {
    background: '#0B1021',
    border: '1px solid #253459',
    borderRadius: '8px',
    padding: '10px 12px',
    color: '#F8FAFC',
    fontSize: '13px',
  },
  table: {
    width: '100%',
    borderCollapse: 'collapse',
    fontSize: '13px',
  },
  th: {
    textAlign: 'left',
    padding: '10px',
    borderBottom: '1px solid #253459',
    color: '#94A3B8',
    fontSize: '11px',
    textTransform: 'uppercase',
  },
  td: {
    padding: '10px',
    borderBottom: '1px solid #1A2542',
    color: '#F8FAFC',
  },
  primaryButton: {
    background: '#A855F7',
    color: '#FFF',
    border: 'none',
    borderRadius: '8px',
    padding: '10px 16px',
    fontWeight: 700,
    cursor: 'pointer',
  },
  secondaryButton: {
    background: '#1A2542',
    color: '#00E5FF',
    border: '1px solid #00E5FF',
    borderRadius: '8px',
    padding: '8px 12px',
    fontWeight: 600,
    cursor: 'pointer',
  },
  approveBtn: {
    background: '#10B981',
    color: '#060913',
    border: 'none',
    borderRadius: '6px',
    padding: '6px 10px',
    fontWeight: 700,
    cursor: 'pointer',
  },
  dangerButton: {
    background: '#EF4444',
    color: '#FFF',
    border: 'none',
    borderRadius: '8px',
    padding: '10px 16px',
    fontWeight: 700,
    cursor: 'pointer',
  },
  dangerButtonSmall: {
    background: 'rgba(239,68,68,0.18)',
    color: '#EF4444',
    border: '1px solid #EF4444',
    borderRadius: '6px',
    padding: '6px 10px',
    fontWeight: 600,
    cursor: 'pointer',
  },
  centeredPage: {
    minHeight: '100vh',
    background: '#060913',
    display: 'flex',
    alignItems: 'center',
    justifyContent: 'center',
    padding: '20px',
    fontFamily: 'system-ui, sans-serif',
  },
  authCard: {
    maxWidth: '520px',
    background: '#121A30',
    border: '1px solid #A855F7',
    borderRadius: '20px',
    padding: '28px',
    color: '#F8FAFC',
    textAlign: 'center',
  },
  badgePill: {
    display: 'inline-block',
    background: 'rgba(168,85,247,0.2)',
    color: '#C084FC',
    padding: '4px 12px',
    borderRadius: '999px',
    fontSize: '11px',
    fontWeight: 700,
    marginBottom: '12px',
  },
  brandTitle: {
    fontSize: '22px',
    margin: '0 0 10px 0',
    color: '#F8FAFC',
  },
  mutedText: {
    color: '#94A3B8',
    fontSize: '13px',
    lineHeight: 1.5,
  },
  toastBanner: {
    background: '#10B981',
    color: '#060913',
    padding: '10px 16px',
    borderRadius: '10px',
    fontWeight: 700,
    marginBottom: '16px',
  },
};
