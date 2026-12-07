package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class EsportsRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun isBootstrappedSuperAdminSession(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email.equals("emonislam79799@gmail.com", ignoreCase = true) && user.isEmailVerified
    }

    /**
     * Server-verified Role Observer:
     * Checks trusted `/admins/{uid}` document + verified bootstrapped Super Admin token.
     * Ordinary players ALWAYS resolve to "PLAYER" and can never access Admin routes or operations.
     */
    fun observeVerifiedRole(userId: String): Flow<String> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Session mismatch" }
        if (isBootstrappedSuperAdminSession()) {
            emit("SUPER_ADMIN")
        }
        emitAll(
            db.collection("admins").document(uid)
                .snapshots()
                .map { snapshot ->
                    val dbRole = snapshot.getString("role").orEmpty()
                    when {
                        isBootstrappedSuperAdminSession() || dbRole == "SUPER_ADMIN" -> "SUPER_ADMIN"
                        dbRole == "ADMIN" -> "ADMIN"
                        else -> "PLAYER"
                    }
                }
                .catch {
                    emit(if (isBootstrappedSuperAdminSession()) "SUPER_ADMIN" else "PLAYER")
                }
        )
    }

    // 1. Observe Current User's PlayerProfile (users/{uid})
    fun observePlayerProfile(userId: String): Flow<PlayerProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Session mismatch" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(PlayerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .catch { error ->
                    rethrowOrLog(error, uid, OperationType.GET, path)
                }
        )
    }

    // 2. Observe Player Wallet (wallets/{uid})
    fun observePlayerWallet(userId: String): Flow<PlayerWallet?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Session mismatch" }
        val path = "wallets/$uid"
        emitAll(
            db.collection("wallets").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(PlayerWallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .catch { error ->
                    rethrowOrLog(error, uid, OperationType.GET, path)
                }
        )
    }

    // 3. Observe Supported Games (games where visibility == 'PUBLIC')
    fun observeGames(): Flow<List<EsportsGame>> = flow {
        val uid = requireUserId()
        val path = "games"
        emitAll(
            db.collection("games")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snapshot ->
                    val list = snapshot.toObjects(EsportsGame::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    if (list.isEmpty()) defaultPreviewGames() else list
                }
                .catch { error ->
                    rethrowOrLog(error, uid, OperationType.LIST, path)
                }
        )
    }

    // 4. Observe Public Tournaments (tournaments where visibility == 'PUBLIC')
    fun observeTournaments(): Flow<List<Tournament>> = flow {
        val uid = requireUserId()
        val path = "tournaments"
        emitAll(
            db.collection("tournaments")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snapshot ->
                    val list = snapshot.toObjects(Tournament::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.startTimeEpochMillis }
                    if (list.isEmpty()) defaultPreviewTournaments() else list
                }
                .catch { error ->
                    rethrowOrLog(error, uid, OperationType.LIST, path)
                }
        )
    }

    // 5. Observe User's Teams (teams where memberUids array-contains uid)
    fun observeMyTeams(userId: String): Flow<List<EsportsTeam>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Session mismatch" }
        val path = "teams"
        emitAll(
            db.collection("teams")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(EsportsTeam::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    rethrowOrLog(error, uid, OperationType.LIST, path)
                }
        )
    }

    // 6. Observe Player's Tournament Registrations (registrations where userId == uid)
    fun observeMyRegistrations(userId: String): Flow<List<TournamentRegistration>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Session mismatch" }
        val path = "registrations"
        emitAll(
            db.collection("registrations")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(TournamentRegistration::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    rethrowOrLog(error, uid, OperationType.LIST, path)
                }
        )
    }

    // 7. Observe Player's Payment Orders (payments where userId == uid)
    fun observeMyPaymentOrders(userId: String): Flow<List<PaymentOrder>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Session mismatch" }
        val path = "payments"
        emitAll(
            db.collection("payments")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PaymentOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    rethrowOrLog(error, uid, OperationType.LIST, path)
                }
        )
    }

    // 8. Observe Payment Gateway Provider Configurations (paymentProviders where visibility == 'PUBLIC')
    fun observePaymentProviders(): Flow<List<PaymentProviderConfig>> = flow {
        val uid = requireUserId()
        val path = "paymentProviders"
        emitAll(
            db.collection("paymentProviders")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snapshot ->
                    val list = snapshot.toObjects(PaymentProviderConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    if (list.isEmpty()) PaymentGatewayRegistry.defaultProviderConfigs() else list
                }
                .catch { error ->
                    rethrowOrLog(error, uid, OperationType.LIST, path)
                }
        )
    }

    // 9. Observe Player's Ledger Transactions (transactions where userId == uid)
    fun observeMyLedgerTransactions(userId: String): Flow<List<LedgerTransaction>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Session mismatch" }
        val path = "transactions"
        emitAll(
            db.collection("transactions")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(LedgerTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    rethrowOrLog(error, uid, OperationType.LIST, path)
                }
        )
    }

    // 10. Observe Player's Withdrawal Requests (withdrawals where userId == uid)
    fun observeMyWithdrawals(userId: String): Flow<List<WithdrawalRequest>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Session mismatch" }
        val path = "withdrawals"
        emitAll(
            db.collection("withdrawals")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(WithdrawalRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    rethrowOrLog(error, uid, OperationType.LIST, path)
                }
        )
    }

    // 11. Observe Player's Prize Distributions (prizes where userId == uid)
    fun observeMyPrizes(userId: String): Flow<List<PrizeDistribution>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Session mismatch" }
        val path = "prizes"
        emitAll(
            db.collection("prizes")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PrizeDistribution::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    rethrowOrLog(error, uid, OperationType.LIST, path)
                }
        )
    }

    // 12. Observe Scheduled Tournament Matches (matches where visibility == 'PUBLIC')
    fun observeMatches(): Flow<List<TournamentMatch>> = flow {
        val uid = requireUserId()
        val path = "matches"
        emitAll(
            db.collection("matches")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(TournamentMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    rethrowOrLog(error, uid, OperationType.LIST, path)
                }
        )
    }

    // 13. Observe Published Match Results (results where visibility == 'PUBLIC')
    fun observeResults(): Flow<List<MatchResultRecord>> = flow {
        val uid = requireUserId()
        val path = "results"
        emitAll(
            db.collection("results")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(MatchResultRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    rethrowOrLog(error, uid, OperationType.LIST, path)
                }
        )
    }

    // 14. Observe Public Leaderboard (leaderboard where visibility == 'PUBLIC')
    fun observeLeaderboard(): Flow<List<LeaderboardEntry>> = flow {
        val uid = requireUserId()
        val path = "leaderboard"
        emitAll(
            db.collection("leaderboard")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snapshot ->
                    val list = snapshot.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.totalPoints }
                    if (list.isEmpty()) defaultPreviewLeaderboard() else list
                }
                .catch { error ->
                    rethrowOrLog(error, uid, OperationType.LIST, path)
                }
        )
    }

    // 15. Observe Broadcast Notifications (notifications where targetScope == 'ALL')
    fun observeNotifications(): Flow<List<EsportsNotification>> = flow {
        val uid = requireUserId()
        val path = "notifications"
        emitAll(
            db.collection("notifications")
                .whereEqualTo("targetScope", "ALL")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(EsportsNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    rethrowOrLog(error, uid, OperationType.LIST, path)
                }
        )
    }

    /**
     * Real-Time Protected Room Listener (`gameRooms/{tournamentId}`):
     * Streams live updates whenever Admin sends or updates the Room ID & Password.
     */
    fun observeProtectedRoomLive(tournamentId: String): Flow<GameRoom?> = flow {
        requireUserId()
        if (tournamentId.isBlank()) {
            emit(null)
            return@flow
        }
        emitAll(
            db.collection("gameRooms").document(tournamentId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .catch {
                    // When player is still PENDING_PAYMENT (waiting for Admin approval), rules block read -> emit null
                    emit(null)
                }
        )
    }

    // Fetch Protected Game Room Credentials (gameRooms/{tournamentId})
    // Succeeds ONLY if current user's UID is in approvedParticipantUids (or Admin)
    suspend fun fetchProtectedRoomCredentials(tournamentId: String): Result<GameRoom?> {
        val docPath = "gameRooms/$tournamentId"
        return try {
            requireUserId()
            require(tournamentId.isNotBlank()) { "Tournament ID must not be blank" }
            val snapshot = db.collection("gameRooms").document(tournamentId).get().await()
            val room = if (snapshot.exists()) {
                snapshot.toObject(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else {
                null
            }
            Result.success(room)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Fetches all unlocked GameRoom credentials for the player's joined registrations
     * so the Home, Tournaments, and Joined screens can immediately display the Room ID & Password
     * as soon as the Admin sends it.
     */
    suspend fun fetchUnlockedRoomsForTournaments(tournamentIds: List<String>): Map<String, GameRoom> {
        val result = mutableMapOf<String, GameRoom>()
        for (tId in tournamentIds.distinct()) {
            if (tId.isBlank()) continue
            try {
                val snap = db.collection("gameRooms").document(tId).get().await()
                if (snap.exists()) {
                    val room = snap.toObject(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    if (room != null) {
                        result[tId] = room
                    }
                }
            } catch (_: Exception) {
                // Player not yet approved for this room; keep waiting state
            }
        }
        return result
    }

    // Ensure PlayerProfile (users/{uid}) and PlayerWallet (wallets/{uid}) exist on sign-in
    suspend fun ensurePlayerProfileInitialized(): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val user = auth.currentUser
            val defaultTag = (user?.displayName?.takeIf { it.length >= 2 } ?: "Gamer_${uid.take(5)}").take(40)
            val email = (user?.email ?: "").take(120)

            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            val userSnap = userRef.get().await()
            if (!userSnap.exists()) {
                userRef.set(
                    mapOf(
                        "userId" to uid,
                        "gamerTag" to defaultTag,
                        "email" to email,
                        "phone" to "01700000000",
                        "role" to "PLAYER",
                        "freeFireUid" to "",
                        "pubgUid" to "",
                        "efootballUid" to "",
                        "codmUid" to "",
                        "availableBalanceBdt" to 0L,
                        "winningBalanceBdt" to 0L,
                        "matchesPlayed" to 0L,
                        "totalKills" to 0L,
                        "totalWins" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val walletRef = db.collection("wallets").document(uid)
            docPath = walletRef.path
            val walletSnap = walletRef.get().await()
            if (!walletSnap.exists()) {
                walletRef.set(
                    mapOf(
                        "userId" to uid,
                        "gamerTag" to defaultTag,
                        "availableBalanceBdt" to 0L,
                        "winningBalanceBdt" to 0L,
                        "totalDepositedBdt" to 0L,
                        "totalEntryFeesBdt" to 0L,
                        "totalPrizesWonBdt" to 0L,
                        "totalWithdrawnBdt" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // If this session is the bootstrapped verified Super Admin and catalog is empty, seed initial Firestore data
            if (isBootstrappedSuperAdminSession()) {
                seedInitialDataIfSuperAdmin()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    // Update Player Profile & Game UIDs (Player cannot modify role, balances, or stats)
    suspend fun updatePlayerProfile(
        gamerTag: String,
        phone: String,
        freeFireUid: String,
        pubgUid: String,
        efootballUid: String,
        codmUid: String
    ): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val cleanTag = gamerTag.trim().ifBlank { "BD_Gamer" }.take(50)
            require(cleanTag.length >= 2) { "Gamer Tag must be at least 2 characters." }
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "gamerTag" to cleanTag,
                    "phone" to phone.trim().ifBlank { "01700000000" }.take(25),
                    "freeFireUid" to freeFireUid.trim().take(40),
                    "pubgUid" to pubgUid.trim().take(40),
                    "efootballUid" to efootballUid.trim().take(40),
                    "codmUid" to codmUid.trim().take(40),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // Create a Squad / Team with Invite Code
    suspend fun createTeam(
        captainName: String,
        teamName: String,
        teamTag: String,
        gameName: String,
        primaryGameUid: String,
        teammateNamesInput: String
    ): Result<Unit> {
        var docPath = "teams"
        return try {
            val uid = requireUserId()
            val cleanTeamName = teamName.trim().ifBlank { "Dhaka Squad" }.take(50)
            val cleanTag = teamTag.trim().ifBlank { "DHK" }.uppercase().take(10)
            require(cleanTeamName.length >= 2) { "Team name must be at least 2 characters." }
            require(cleanTag.length >= 2) { "Team tag must be 2–10 characters." }

            val extraMembers = teammateNamesInput.split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .take(4)
            val memberNames = (listOf(captainName.ifBlank { "Captain" }) + extraMembers).take(6)
            val memberGameUids = listOf(primaryGameUid.ifBlank { "UID-PENDING" })
            val inviteCode = "ESP-${cleanTag.take(4)}-${(1000..9999).random()}"

            val docRef = db.collection("teams").document()
            docPath = docRef.path
            val payload = mapOf(
                "captainId" to uid,
                "captainName" to captainName.ifBlank { "Captain" }.take(50),
                "teamName" to cleanTeamName,
                "teamTag" to cleanTag,
                "gameName" to gameName.take(40),
                "inviteCode" to inviteCode.take(20),
                "memberNames" to memberNames,
                "memberGameUids" to memberGameUids,
                "memberUids" to listOf(uid),
                "totalWins" to 0L,
                "totalEarningsBdt" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    // Add Member to Team Roster
    suspend fun addMemberToTeam(
        team: EsportsTeam,
        newMemberName: String,
        newMemberGameUid: String
    ): Result<Unit> {
        val docPath = "teams/${team.id}"
        return try {
            requireUserId()
            require(team.id.isNotBlank()) { "Team ID missing" }
            require(newMemberName.trim().length >= 2) { "Member name must be at least 2 characters" }
            require(team.memberNames.size < 6) { "Maximum 6 squad members allowed" }

            val updatedNames = (team.memberNames + newMemberName.trim().take(40)).take(6)
            val updatedUids = (team.memberGameUids + newMemberGameUid.trim().ifBlank { "UID-MEMBER" }.take(40)).take(6)

            db.collection("teams").document(team.id).update(
                mapOf(
                    "memberNames" to updatedNames,
                    "memberGameUids" to updatedUids,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Tournament Join & Payment Order Creation:
     * Uses the modular PaymentGatewayAdapter (bKash, Nagad, or Rocket) to create:
     * 1. A TournamentRegistration in `/registrations/{regDocId}` with `registrationStatus = "PENDING_PAYMENT"`.
     * 2. A PaymentOrder in `/payments/{orderId}` with unique `transactionRef` and `idempotencyKey`.
     * 3. An immutable LedgerTransaction entry in `/transactions/{txId}`.
     * If `initialProviderTrxId` is also provided (4+ chars), automatically submits the TrxID into `Processing`
     * so the player immediately enters "Waiting for Admin to Send Room ID & Password" state in one tap!
     */
    suspend fun createRegistrationAndPaymentOrder(
        tournament: Tournament,
        playerName: String,
        teamName: String,
        playerGameUid: String,
        providerId: String,
        payerAccount: String,
        joinKeyEntered: String,
        providerConfig: PaymentProviderConfig?,
        initialProviderTrxId: String = ""
    ): Result<PaymentOrder> {
        var docPath = "registrations"
        return try {
            val uid = requireUserId()
            require(tournament.id.isNotBlank()) { "Invalid tournament ID" }
            val safeTeamName = teamName.trim().ifBlank { playerName.ifBlank { "BD Squad" } }.take(50)
            val safeGameUid = playerGameUid.trim().ifBlank { "UID-${uid.take(6).uppercase()}" }.take(40)
            val safePayerAccount = payerAccount.trim().ifBlank { "01700000000" }.take(25)

            val adapter = PaymentGatewayRegistry.getAdapter(providerId)
            val prepared = adapter.preparePaymentOrder(
                userId = uid,
                tournamentId = tournament.id,
                tournamentCode = tournament.tournamentCode.ifBlank { "ESP-TRN" },
                amountBdt = tournament.entryFeeBdt,
                config = providerConfig
            )

            val cleanTournamentId = tournament.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "").take(28)
            val cleanUid = uid.replace(Regex("[^a-zA-Z0-9_\\-]"), "").take(24)
            val regDocId = "reg_${cleanTournamentId}_${cleanUid}"

            // 1. Write Registration (PENDING_PAYMENT)
            val regRef = db.collection("registrations").document(regDocId)
            docPath = regRef.path
            regRef.set(
                mapOf(
                    "userId" to uid,
                    "organizerId" to tournament.organizerId.ifBlank { "system_admin" },
                    "tournamentId" to tournament.id,
                    "tournamentCode" to tournament.tournamentCode.ifBlank { "ESP-BD-101" }.take(30),
                    "tournamentTitle" to tournament.title.take(80),
                    "gameName" to tournament.gameName.take(40),
                    "teamName" to safeTeamName,
                    "playerGameUid" to safeGameUid,
                    "entryFeeBdt" to tournament.entryFeeBdt,
                    "paymentOrderId" to prepared.orderId,
                    "paymentProvider" to prepared.providerId,
                    "paymentStatus" to "Pending",
                    "registrationStatus" to "PENDING_PAYMENT",
                    "joinKeyEntered" to joinKeyEntered.trim().take(40),
                    "claimedKills" to 0L,
                    "claimedRank" to 0L,
                    "resultNote" to "",
                    "resultStatus" to "NOT_SUBMITTED",
                    "prizeAwardedBdt" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // 2. Write PaymentOrder (Pending)
            val payRef = db.collection("payments").document(prepared.orderId)
            docPath = payRef.path
            payRef.set(
                mapOf(
                    "orderId" to prepared.orderId,
                    "transactionRef" to prepared.transactionRef,
                    "idempotencyKey" to prepared.idempotencyKey,
                    "userId" to uid,
                    "playerName" to playerName.ifBlank { "Player" }.take(50),
                    "teamName" to safeTeamName,
                    "tournamentId" to tournament.id,
                    "tournamentCode" to tournament.tournamentCode.ifBlank { "ESP-BD-101" }.take(30),
                    "tournamentName" to tournament.title.take(80),
                    "registrationId" to regDocId,
                    "provider" to prepared.providerId,
                    "amountBdt" to prepared.amountBdt,
                    "currency" to "BDT",
                    "payerAccount" to safePayerAccount,
                    "providerTrxId" to "",
                    "status" to "Pending",
                    "verificationMethod" to prepared.verificationMethod,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // 3. Write LedgerTransaction (ENTRY_FEE, Pending)
            val txRef = db.collection("transactions").document("tx_${prepared.orderId}")
            docPath = txRef.path
            txRef.set(
                mapOf(
                    "userId" to uid,
                    "gamerTag" to playerName.ifBlank { "Player" }.take(50),
                    "category" to "ENTRY_FEE",
                    "provider" to prepared.providerId,
                    "referenceId" to prepared.transactionRef,
                    "title" to "Entry Fee: ${tournament.title.take(65)}",
                    "amountBdt" to prepared.amountBdt,
                    "status" to "Pending",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            var finalStatus = "Pending"
            var finalTrxId = ""
            val cleanInitialTrx = initialProviderTrxId.trim().uppercase().take(60)
            if (cleanInitialTrx.length >= 4) {
                payRef.update(
                    mapOf(
                        "payerAccount" to safePayerAccount,
                        "providerTrxId" to cleanInitialTrx,
                        "status" to "Processing",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                regRef.update(
                    mapOf(
                        "paymentStatus" to "Processing",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                finalStatus = "Processing"
                finalTrxId = cleanInitialTrx
            }

            val createdOrder = PaymentOrder(
                id = prepared.orderId,
                orderId = prepared.orderId,
                transactionRef = prepared.transactionRef,
                idempotencyKey = prepared.idempotencyKey,
                userId = uid,
                playerName = playerName.ifBlank { "Player" }.take(50),
                teamName = safeTeamName,
                tournamentId = tournament.id,
                tournamentCode = tournament.tournamentCode.ifBlank { "ESP-BD-101" },
                tournamentName = tournament.title,
                registrationId = regDocId,
                provider = prepared.providerId,
                amountBdt = prepared.amountBdt,
                currency = "BDT",
                payerAccount = safePayerAccount,
                providerTrxId = finalTrxId,
                status = finalStatus,
                verificationMethod = prepared.verificationMethod
            )
            Result.success(createdOrder)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Step 2 of Tournament Payment Checkout:
     * Player submits their gateway TrxID / Payment Reference ID.
     * Moves PaymentOrder from `Pending` -> `Processing` for backend server-to-server / Admin verification.
     */
    suspend fun submitPaymentGatewayVerification(
        orderId: String,
        registrationId: String,
        payerAccount: String,
        providerTrxId: String
    ): Result<Unit> {
        var docPath = "payments/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank()) { "Payment Order ID is required" }
            val safeAccount = payerAccount.trim().ifBlank { "01700000000" }.take(25)
            val safeTrx = providerTrxId.trim().uppercase().take(60)
            require(safeTrx.length >= 4) { "Enter a valid gateway Transaction ID (TrxID, 4+ characters)" }

            db.collection("payments").document(orderId).update(
                mapOf(
                    "payerAccount" to safeAccount,
                    "providerTrxId" to safeTrx,
                    "status" to "Processing",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (registrationId.isNotBlank()) {
                docPath = "registrations/$registrationId"
                db.collection("registrations").document(registrationId).update(
                    mapOf(
                        "paymentStatus" to "Processing",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Player cancels a Pending/Processing payment order before backend verification.
     */
    suspend fun cancelPaymentOrder(
        orderId: String,
        registrationId: String
    ): Result<Unit> {
        var docPath = "payments/$orderId"
        return try {
            requireUserId()
            db.collection("payments").document(orderId).update(
                mapOf(
                    "status" to "Cancelled",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (registrationId.isNotBlank()) {
                docPath = "registrations/$registrationId"
                db.collection("registrations").document(registrationId).update(
                    mapOf(
                        "paymentStatus" to "Cancelled",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // Player Submits Match Result (Updates Registration + Creates Public MatchResultRecord in SUBMITTED state)
    suspend fun submitMatchResult(
        registration: TournamentRegistration,
        claimedKills: Long,
        claimedRank: Long,
        resultNote: String
    ): Result<Unit> {
        var docPath = "registrations/${registration.id}"
        return try {
            val uid = requireUserId()
            require(registration.id.isNotBlank()) { "Registration ID missing" }
            require(claimedKills in 0L..100L) { "Kills must be between 0 and 100" }
            require(claimedRank in 1L..100L) { "Placement rank must be between 1 and 100" }

            db.collection("registrations").document(registration.id).update(
                mapOf(
                    "claimedKills" to claimedKills,
                    "claimedRank" to claimedRank,
                    "resultNote" to resultNote.trim().take(300),
                    "resultStatus" to "SUBMITTED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val cleanRegId = registration.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "").take(48)
            val resRef = db.collection("results").document("res_$cleanRegId")
            docPath = resRef.path
            resRef.set(
                mapOf(
                    "tournamentId" to registration.tournamentId,
                    "tournamentTitle" to registration.tournamentTitle.take(80),
                    "gameName" to registration.gameName.take(40),
                    "userId" to uid,
                    "teamName" to registration.teamName.take(50),
                    "kills" to claimedKills,
                    "placementRank" to claimedRank,
                    "prizeWonBdt" to 0L,
                    "status" to "SUBMITTED",
                    "visibility" to "PUBLIC",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // Submit Wallet Deposit Order (bKash / Nagad / Rocket) -> recorded in /transactions as Processing
    suspend fun submitDepositRequest(
        gamerTag: String,
        provider: String,
        senderNumber: String,
        trxId: String,
        amountBdt: Long
    ): Result<Unit> {
        var docPath = "transactions"
        return try {
            val uid = requireUserId()
            require(amountBdt in 10L..500000L) { "Deposit amount must be between 10 and 500,000 BDT" }
            val safeNumber = senderNumber.trim().ifBlank { "01700000000" }.take(25)
            val safeTrx = trxId.trim().uppercase().take(60)
            require(safeTrx.length >= 4) { "Enter a valid Transaction ID (TrxID, 4+ chars)" }

            val docRef = db.collection("transactions").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "gamerTag" to gamerTag.ifBlank { "Player" }.take(50),
                "category" to "DEPOSIT",
                "provider" to provider,
                "referenceId" to safeTrx,
                "title" to "$provider Deposit (${safeNumber.take(15)})",
                "amountBdt" to amountBdt,
                "status" to "Processing",
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    // Submit Prize Withdrawal Request (From Winning Balance to bKash / Nagad / Rocket)
    suspend fun submitWithdrawalRequest(
        gamerTag: String,
        provider: String,
        receiverNumber: String,
        amountBdt: Long,
        currentWinningBalance: Long
    ): Result<Unit> {
        var docPath = "withdrawals"
        return try {
            val uid = requireUserId()
            require(amountBdt >= 50L) { "Minimum withdrawal request is 50 BDT" }
            require(amountBdt <= currentWinningBalance) { "Insufficient Winning Balance (৳$currentWinningBalance available)" }
            val safeNumber = receiverNumber.trim().ifBlank { "01700000000" }.take(25)
            require(safeNumber.length >= 6) { "Enter a valid $provider receiving number" }

            val wdRef = db.collection("withdrawals").document()
            docPath = wdRef.path
            wdRef.set(
                mapOf(
                    "userId" to uid,
                    "gamerTag" to gamerTag.ifBlank { "Player" }.take(50),
                    "provider" to provider,
                    "receiverNumber" to safeNumber,
                    "amountBdt" to amountBdt,
                    "status" to "PENDING_REVIEW",
                    "payoutTrxRef" to "",
                    "adminNote" to "Awaiting Admin payout verification",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val txRef = db.collection("transactions").document("tx_wd_${wdRef.id}")
            docPath = txRef.path
            txRef.set(
                mapOf(
                    "userId" to uid,
                    "gamerTag" to gamerTag.ifBlank { "Player" }.take(50),
                    "category" to "WITHDRAWAL",
                    "provider" to provider,
                    "referenceId" to "WD-${wdRef.id.take(8).uppercase()}",
                    "title" to "Prize Withdrawal to $provider (${safeNumber.take(15)})",
                    "amountBdt" to amountBdt,
                    "status" to "Pending",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    // =========================================================================
    // PROTECTED ADMIN PORTAL OPERATIONS (Strictly Enforced by isAdmin() in Firestore Rules)
    // Ordinary users ("PLAYER") can NEVER call or see these in the UI or pass Firestore rules.
    // =========================================================================

    fun observeAllRegistrationsForAdmin(): Flow<List<TournamentRegistration>> = flow {
        requireUserId()
        emitAll(
            db.collection("registrations")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(TournamentRegistration::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch {
                    emit(emptyList())
                }
        )
    }

    fun observeAllPaymentsForAdmin(): Flow<List<PaymentOrder>> = flow {
        requireUserId()
        emitAll(
            db.collection("payments")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PaymentOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch {
                    emit(emptyList())
                }
        )
    }

    fun observeAllWithdrawalsForAdmin(): Flow<List<WithdrawalRequest>> = flow {
        requireUserId()
        emitAll(
            db.collection("withdrawals")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(WithdrawalRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch {
                    emit(emptyList())
                }
        )
    }

    fun observeAllGameRoomsForAdmin(): Flow<List<GameRoom>> = flow {
        requireUserId()
        emitAll(
            db.collection("gameRooms")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch {
                    emit(emptyList())
                }
        )
    }

    /**
     * ADMIN ACTION: Send Room / Tournament ID and Password to all Joined Players of a Tournament.
     * 1. Ensures the tournament document exists in `/tournaments/{tournament.id}`.
     * 2. Finds all registrations for `tournament.id` in `/registrations`.
     * 3. Approves all pending/processing registrations (`registrationStatus = "APPROVED"`, `paymentStatus = "Successful"`)
     *    and marks their `/payments/{orderId}` as `"Successful"`.
     * 4. Upserts `/gameRooms/{tournament.id}` with `roomId`, `roomPassword`, `joinKey`, `credentialsReleased = true`,
     *    and adds EVERY joined player's `userId` to `approvedParticipantUids`.
     * 5. Broadcasts a live notification so waiting players immediately see the Room ID & Password!
     */
    suspend fun adminSendRoomCredentialsAndApproveJoinedPlayers(
        tournament: Tournament,
        roomId: String,
        roomPassword: String,
        joinKey: String
    ): Result<Int> {
        var docPath = "gameRooms/${tournament.id}"
        return try {
            val adminUid = requireUserId()
            val cleanRoomId = roomId.trim().take(40)
            val cleanRoomPass = roomPassword.trim().take(40)
            val cleanJoinKey = joinKey.trim().ifBlank { tournament.joinKeyHint.ifBlank { "ESP-JOIN-101" } }.take(40)
            require(cleanRoomId.length >= 2) { "Enter a valid Room / Match ID (at least 2 characters)" }
            require(cleanRoomPass.isNotEmpty()) { "Enter a Room Password" }

            // 1. Ensure tournament exists in Firestore
            val trnRef = db.collection("tournaments").document(tournament.id)
            val trnSnap = trnRef.get().await()
            if (!trnSnap.exists()) {
                trnRef.set(
                    mapOf(
                        "organizerId" to adminUid,
                        "tournamentCode" to tournament.tournamentCode.ifBlank { "ESP-FF-101" },
                        "title" to tournament.title,
                        "gameName" to tournament.gameName,
                        "matchType" to tournament.matchType,
                        "mapName" to tournament.mapName,
                        "teamSize" to tournament.teamSize,
                        "entryFeeBdt" to tournament.entryFeeBdt,
                        "prizePoolBdt" to tournament.prizePoolBdt,
                        "perKillPrizeBdt" to tournament.perKillPrizeBdt,
                        "maxTeams" to tournament.maxTeams,
                        "registeredTeamsCount" to tournament.registeredTeamsCount,
                        "startTimeLabel" to tournament.startTimeLabel,
                        "startTimeEpochMillis" to tournament.startTimeEpochMillis,
                        "status" to "LIVE",
                        "rulesText" to tournament.rulesText,
                        "joinKeyHint" to cleanJoinKey,
                        "winnerName" to tournament.winnerName,
                        "visibility" to "PUBLIC",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // 2. Query all registrations for this tournament
            val regSnap = db.collection("registrations")
                .whereEqualTo("tournamentId", tournament.id)
                .get()
                .await()
            val registrations = regSnap.toObjects(
                TournamentRegistration::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).filter { it.registrationStatus != "REJECTED" && it.registrationStatus != "CANCELLED" }

            // 3. Approve each registration & its linked payment order
            var approvedCount = 0
            val participantUids = mutableSetOf(adminUid)
            for (reg in registrations) {
                participantUids.add(reg.userId)
                if (reg.registrationStatus != "APPROVED" || reg.paymentStatus != "Successful") {
                    db.collection("registrations").document(reg.id).update(
                        mapOf(
                            "registrationStatus" to "APPROVED",
                            "paymentStatus" to "Successful",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    if (reg.paymentOrderId.isNotBlank()) {
                        try {
                            db.collection("payments").document(reg.paymentOrderId).update(
                                mapOf(
                                    "status" to "Successful",
                                    "verificationMethod" to "ADMIN_ROOM_RELEASE_VERIFIED",
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        } catch (_: Exception) {
                        }
                    }
                }
                approvedCount++
            }

            // 4. Upsert Protected GameRoom with all joined players in approvedParticipantUids
            val roomRef = db.collection("gameRooms").document(tournament.id)
            docPath = roomRef.path
            val roomSnap = roomRef.get().await()
            if (roomSnap.exists()) {
                val existingRoom = roomSnap.toObject(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                val mergedUids = ((existingRoom?.approvedParticipantUids ?: emptyList()) + participantUids)
                    .filter { it.isNotBlank() }
                    .distinct()
                    .take(100)
                roomRef.update(
                    mapOf(
                        "joinKey" to cleanJoinKey,
                        "roomId" to cleanRoomId,
                        "roomPassword" to cleanRoomPass,
                        "releaseTimeEpochMillis" to System.currentTimeMillis(),
                        "credentialsReleased" to true,
                        "approvedParticipantUids" to mergedUids,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                roomRef.set(
                    mapOf(
                        "tournamentId" to tournament.id,
                        "organizerId" to adminUid,
                        "joinKey" to cleanJoinKey,
                        "roomId" to cleanRoomId,
                        "roomPassword" to cleanRoomPass,
                        "releaseTimeEpochMillis" to System.currentTimeMillis(),
                        "credentialsReleased" to true,
                        "approvedParticipantUids" to participantUids.toList().take(100),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // 5. Broadcast live Notification
            val notifRef = db.collection("notifications").document()
            notifRef.set(
                mapOf(
                    "targetScope" to "ALL",
                    "title" to "Room ID & Password Sent: ${tournament.title}".take(80),
                    "body" to "Admin released Room ID & Password for ${tournament.tournamentCode}. Open your joined tournament to copy Room ID ($cleanRoomId) & Password!".take(400),
                    "category" to "ROOM_RELEASE",
                    "createdBy" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(approvedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * ADMIN ACTION: Approve a single joined registration & send Room ID and Password directly.
     */
    suspend fun adminApproveSingleRegistrationAndSendRoom(
        registration: TournamentRegistration,
        roomId: String,
        roomPassword: String,
        joinKey: String
    ): Result<Unit> {
        var docPath = "registrations/${registration.id}"
        return try {
            val adminUid = requireUserId()
            val cleanRoomId = roomId.trim().ifBlank { "BD-ROOM-${registration.tournamentCode.takeLast(3)}" }.take(40)
            val cleanRoomPass = roomPassword.trim().ifBlank { "ESP-9988" }.take(40)
            val cleanJoinKey = joinKey.trim().ifBlank { registration.joinKeyEntered.ifBlank { "ESP-KEY-101" } }.take(40)

            // 1. Update Registration -> APPROVED & Successful
            db.collection("registrations").document(registration.id).update(
                mapOf(
                    "registrationStatus" to "APPROVED",
                    "paymentStatus" to "Successful",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // 2. Update linked Payment Order -> Successful
            if (registration.paymentOrderId.isNotBlank()) {
                try {
                    db.collection("payments").document(registration.paymentOrderId).update(
                        mapOf(
                            "status" to "Successful",
                            "verificationMethod" to "ADMIN_VERIFIED_AND_ROOM_SENT",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } catch (_: Exception) {
                }
            }

            // 3. Add player's userId to gameRooms/{tournamentId}.approvedParticipantUids and set Room ID & Pass
            val roomRef = db.collection("gameRooms").document(registration.tournamentId)
            docPath = roomRef.path
            val roomSnap = roomRef.get().await()
            if (roomSnap.exists()) {
                val existing = roomSnap.toObject(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                val mergedUids = ((existing?.approvedParticipantUids ?: emptyList()) + listOf(registration.userId, adminUid))
                    .filter { it.isNotBlank() }
                    .distinct()
                    .take(100)
                roomRef.update(
                    mapOf(
                        "joinKey" to cleanJoinKey,
                        "roomId" to cleanRoomId,
                        "roomPassword" to cleanRoomPass,
                        "releaseTimeEpochMillis" to System.currentTimeMillis(),
                        "credentialsReleased" to true,
                        "approvedParticipantUids" to mergedUids,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                roomRef.set(
                    mapOf(
                        "tournamentId" to registration.tournamentId,
                        "organizerId" to adminUid,
                        "joinKey" to cleanJoinKey,
                        "roomId" to cleanRoomId,
                        "roomPassword" to cleanRoomPass,
                        "releaseTimeEpochMillis" to System.currentTimeMillis(),
                        "credentialsReleased" to true,
                        "approvedParticipantUids" to listOf(registration.userId, adminUid).distinct(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * ADMIN ACTION: Create a new Tournament and initialize its Protected Game Room.
     */
    suspend fun adminCreateTournamentWithRoom(
        title: String,
        gameName: String,
        matchType: String,
        mapName: String,
        teamSize: Long,
        entryFeeBdt: Long,
        prizePoolBdt: Long,
        perKillPrizeBdt: Long,
        maxTeams: Long,
        startTimeLabel: String,
        joinKey: String,
        roomId: String,
        roomPassword: String,
        rulesText: String
    ): Result<Unit> {
        var docPath = "tournaments"
        return try {
            val adminUid = requireUserId()
            val cleanTitle = title.trim().ifBlank { "Bangladesh Pro Arena Cup" }.take(80)
            val code = "ESP-${gameName.take(2).uppercase()}-${(100..999).random()}"
            val trnId = "trn_${System.currentTimeMillis()}"
            val now = System.currentTimeMillis()
            val cleanKey = joinKey.trim().ifBlank { code }.take(40)

            val trnRef = db.collection("tournaments").document(trnId)
            docPath = trnRef.path
            trnRef.set(
                mapOf(
                    "organizerId" to adminUid,
                    "tournamentCode" to code,
                    "title" to cleanTitle,
                    "gameName" to gameName.take(40),
                    "matchType" to matchType.take(30),
                    "mapName" to mapName.ifBlank { "Bermuda" }.take(40),
                    "teamSize" to teamSize.coerceIn(1L, 4L),
                    "entryFeeBdt" to entryFeeBdt.coerceIn(0L, 10000L),
                    "prizePoolBdt" to prizePoolBdt.coerceIn(0L, 500000L),
                    "perKillPrizeBdt" to perKillPrizeBdt.coerceIn(0L, 5000L),
                    "maxTeams" to maxTeams.coerceIn(2L, 100L),
                    "registeredTeamsCount" to 0L,
                    "startTimeLabel" to startTimeLabel.ifBlank { "Tonight • 9:30 PM BST" }.take(60),
                    "startTimeEpochMillis" to (now + 3_600_000L),
                    "status" to "OPEN",
                    "rulesText" to rulesText.ifBlank { "Official Bangladesh Esports Fair Play Rules." }.take(1500),
                    "joinKeyHint" to cleanKey,
                    "winnerName" to "",
                    "visibility" to "PUBLIC",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val roomRef = db.collection("gameRooms").document(trnId)
            docPath = roomRef.path
            roomRef.set(
                mapOf(
                    "tournamentId" to trnId,
                    "organizerId" to adminUid,
                    "joinKey" to cleanKey,
                    "roomId" to roomId.trim().ifBlank { "ROOM-$code" }.take(40),
                    "roomPassword" to roomPassword.trim().ifBlank { "PASS-99" }.take(40),
                    "releaseTimeEpochMillis" to (now + 3_000_000L),
                    "credentialsReleased" to roomId.isNotBlank(),
                    "approvedParticipantUids" to listOf(adminUid),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * ADMIN ACTION: Verify or reject a player withdrawal request with a Payout Reference ID.
     */
    suspend fun adminVerifyWithdrawal(
        withdrawal: WithdrawalRequest,
        payoutTrxRef: String,
        approve: Boolean
    ): Result<Unit> {
        val docPath = "withdrawals/${withdrawal.id}"
        return try {
            requireUserId()
            val cleanRef = payoutTrxRef.trim().ifBlank { "PAYOUT-${System.currentTimeMillis() % 100000}" }.take(60)
            db.collection("withdrawals").document(withdrawal.id).update(
                mapOf(
                    "status" to if (approve) "PAID_VERIFIED" else "REJECTED",
                    "payoutTrxRef" to if (approve) cleanRef else "",
                    "adminNote" to if (approve) "Verified payout Ref: $cleanRef" else "Rejected by Admin review",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // Seed initial Firestore catalog ONLY if the signed-in account is the verified Super Admin
    private suspend fun seedInitialDataIfSuperAdmin() {
        val uid = auth.currentUser?.uid ?: return
        if (!isBootstrappedSuperAdminSession()) return
        val existingTournaments = db.collection("tournaments")
            .whereEqualTo("visibility", "PUBLIC")
            .limit(1)
            .get()
            .await()
        if (!existingTournaments.isEmpty) return

        // Seed Payment Providers (bKash, Nagad, Rocket)
        PaymentGatewayRegistry.defaultProviderConfigs().forEach { provider ->
            db.collection("paymentProviders").document(provider.providerId).set(
                mapOf(
                    "providerId" to provider.providerId,
                    "displayName" to provider.displayName,
                    "apiDocumentation" to provider.apiDocumentation,
                    "merchantStatus" to provider.merchantStatus,
                    "environmentMode" to provider.environmentMode,
                    "merchantDisplayNumber" to provider.merchantDisplayNumber,
                    "enabled" to provider.enabled,
                    "visibility" to "PUBLIC",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        // Seed Official Games
        defaultPreviewGames().forEach { game ->
            db.collection("games").document(game.id).set(
                mapOf(
                    "organizerId" to uid,
                    "name" to game.name,
                    "code" to game.code,
                    "supportedModes" to game.supportedModes,
                    "defaultRules" to game.defaultRules,
                    "visibility" to "PUBLIC",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        // Seed Official Tournaments & Protected Game Rooms
        defaultPreviewTournaments().forEach { trn ->
            db.collection("tournaments").document(trn.id).set(
                mapOf(
                    "organizerId" to uid,
                    "tournamentCode" to trn.tournamentCode,
                    "title" to trn.title,
                    "gameName" to trn.gameName,
                    "matchType" to trn.matchType,
                    "mapName" to trn.mapName,
                    "teamSize" to trn.teamSize,
                    "entryFeeBdt" to trn.entryFeeBdt,
                    "prizePoolBdt" to trn.prizePoolBdt,
                    "perKillPrizeBdt" to trn.perKillPrizeBdt,
                    "maxTeams" to trn.maxTeams,
                    "registeredTeamsCount" to trn.registeredTeamsCount,
                    "startTimeLabel" to trn.startTimeLabel,
                    "startTimeEpochMillis" to trn.startTimeEpochMillis,
                    "status" to trn.status,
                    "rulesText" to trn.rulesText,
                    "joinKeyHint" to trn.joinKeyHint,
                    "winnerName" to trn.winnerName,
                    "visibility" to "PUBLIC",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            db.collection("gameRooms").document(trn.id).set(
                mapOf(
                    "tournamentId" to trn.id,
                    "organizerId" to uid,
                    "joinKey" to trn.joinKeyHint,
                    "roomId" to "BD-ROOM-${trn.tournamentCode.takeLast(3)}",
                    "roomPassword" to "ESP-${trn.tournamentCode.takeLast(3)}9",
                    "releaseTimeEpochMillis" to (trn.startTimeEpochMillis - 600_000L),
                    "credentialsReleased" to true,
                    "approvedParticipantUids" to listOf(uid),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    private fun defaultPreviewGames(): List<EsportsGame> = listOf(
        EsportsGame(
            id = "game_freefire",
            name = "Free Fire",
            code = "FF-BD",
            supportedModes = "Solo, Duo, Squad",
            defaultRules = "Level 40+ Free Fire BD Server ID required. No emulators, macros, or third-party scripts."
        ),
        EsportsGame(
            id = "game_pubgm",
            name = "PUBG Mobile",
            code = "PUBGM-BD",
            supportedModes = "Solo, Duo, Squad",
            defaultRules = "Official Bangladesh Battle Royale point matrix (10 pts Booyah/Chicken Dinner + 1 pt per elimination)."
        ),
        EsportsGame(
            id = "game_efootball",
            name = "eFootball",
            code = "EFOOT-BD",
            supportedModes = "1v1 Knockout",
            defaultRules = "1v1 Friend Match Room • 6 Minutes Match Length • Extra Time & Penalties ON."
        ),
        EsportsGame(
            id = "game_codm",
            name = "Call of Duty Mobile",
            code = "CODM-BD",
            supportedModes = "5v5 Search & Destroy, Battle Royale Squad",
            defaultRules = "Competitive S&D ruleset. Screenshot of final scoreboard mandatory for result verification."
        )
    )

    private fun defaultPreviewTournaments(): List<Tournament> {
        val now = System.currentTimeMillis()
        return listOf(
            Tournament(
                id = "trn_ff_dhaka_royale",
                organizerId = "espot_official",
                tournamentCode = "ESP-FF-101",
                title = "Dhaka Cyber Arena Squad Cup",
                gameName = "Free Fire",
                matchType = "Squad",
                mapName = "Bermuda",
                teamSize = 4L,
                entryFeeBdt = 100L,
                prizePoolBdt = 5000L,
                perKillPrizeBdt = 20L,
                maxTeams = 12L,
                registeredTeamsCount = 8L,
                startTimeLabel = "Tonight • 9:00 PM BST",
                startTimeEpochMillis = now + 5_400_000L,
                status = "OPEN",
                rulesText = "1. BD Server Level 40+ required.\n2. Emulators strictly prohibited.\n3. Custom Room ID & Password unlock 10 mins before start for Approved & Paid squads.",
                joinKeyHint = "FF-SQUAD-101",
                winnerName = "",
                visibility = "PUBLIC"
            ),
            Tournament(
                id = "trn_ff_rush_solo",
                organizerId = "espot_official",
                tournamentCode = "ESP-FF-102",
                title = "Bangladesh Booyah Solo Blitz",
                gameName = "Free Fire",
                matchType = "Solo",
                mapName = "Purgatory",
                teamSize = 1L,
                entryFeeBdt = 30L,
                prizePoolBdt = 1500L,
                perKillPrizeBdt = 15L,
                maxTeams = 48L,
                registeredTeamsCount = 34L,
                startTimeLabel = "Tonight • 10:30 PM BST",
                startTimeEpochMillis = now + 9_000_000L,
                status = "OPEN",
                rulesText = "Solo survival rush. Every confirmed elimination awards ৳15 + Top 3 placement pool.",
                joinKeyHint = "FF-SOLO-102",
                winnerName = "",
                visibility = "PUBLIC"
            ),
            Tournament(
                id = "trn_pubg_championship",
                organizerId = "espot_official",
                tournamentCode = "ESP-PB-201",
                title = "Chittagong Erangel Pro Scrims",
                gameName = "PUBG Mobile",
                matchType = "Squad",
                mapName = "Erangel",
                teamSize = 4L,
                entryFeeBdt = 150L,
                prizePoolBdt = 8000L,
                perKillPrizeBdt = 25L,
                maxTeams = 20L,
                registeredTeamsCount = 15L,
                startTimeLabel = "Tomorrow • 8:00 PM BST",
                startTimeEpochMillis = now + 28_800_000L,
                status = "OPEN",
                rulesText = "Official PMPL point distribution. Mobile devices only. Screen recording required for final circle.",
                joinKeyHint = "PB-ERANGEL-201",
                winnerName = "",
                visibility = "PUBLIC"
            ),
            Tournament(
                id = "trn_efootball_knockout",
                organizerId = "espot_official",
                tournamentCode = "ESP-EF-301",
                title = "BD eFootball 1v1 Champions Cup",
                gameName = "eFootball",
                matchType = "Solo",
                mapName = "Stadium 1v1",
                teamSize = 1L,
                entryFeeBdt = 50L,
                prizePoolBdt = 2000L,
                perKillPrizeBdt = 0L,
                maxTeams = 32L,
                registeredTeamsCount = 24L,
                startTimeLabel = "Tomorrow • 9:30 PM BST",
                startTimeEpochMillis = now + 36_000_000L,
                status = "OPEN",
                rulesText = "6 min match duration • Extra Time & Penalties ON • Authentic Dream Team squads allowed.",
                joinKeyHint = "EF-CUP-301",
                winnerName = "",
                visibility = "PUBLIC"
            ),
            Tournament(
                id = "trn_codm_snd_pro",
                organizerId = "espot_official",
                tournamentCode = "ESP-CD-401",
                title = "Call of Duty Mobile S&D Showdown",
                gameName = "Call of Duty Mobile",
                matchType = "Squad",
                mapName = "Firing Range",
                teamSize = 4L,
                entryFeeBdt = 120L,
                prizePoolBdt = 4500L,
                perKillPrizeBdt = 10L,
                maxTeams = 16L,
                registeredTeamsCount = 12L,
                startTimeLabel = "Friday • 10:00 PM BST",
                startTimeEpochMillis = now + 54_000_000L,
                status = "OPEN",
                rulesText = "Competitive Search & Destroy ruleset. No persistence perk or banned scorestreaks.",
                joinKeyHint = "CD-SND-401",
                winnerName = "",
                visibility = "PUBLIC"
            )
        )
    }

    private fun defaultPreviewLeaderboard(): List<LeaderboardEntry> = listOf(
        LeaderboardEntry(
            id = "lb_1",
            playerId = "pro_bd_1",
            gamerTag = "DHAKA•VANGUARD",
            gameName = "Free Fire",
            totalKills = 184L,
            totalWins = 22L,
            totalPoints = 4040L,
            prizeWonBdt = 18500L,
            tierBadge = "Grandmaster"
        ),
        LeaderboardEntry(
            id = "lb_2",
            playerId = "pro_bd_2",
            gamerTag = "CTG•PHANTOM",
            gameName = "PUBG Mobile",
            totalKills = 152L,
            totalWins = 17L,
            totalPoints = 3220L,
            prizeWonBdt = 14200L,
            tierBadge = "Conqueror"
        ),
        LeaderboardEntry(
            id = "lb_3",
            playerId = "pro_bd_3",
            gamerTag = "SYLHET•STRIKER",
            gameName = "eFootball",
            totalKills = 94L,
            totalWins = 19L,
            totalPoints = 2840L,
            prizeWonBdt = 9800L,
            tierBadge = "Division 1"
        ),
        LeaderboardEntry(
            id = "lb_4",
            playerId = "pro_bd_4",
            gamerTag = "RAJSHAHI•APEX",
            gameName = "Call of Duty Mobile",
            totalKills = 128L,
            totalWins = 12L,
            totalPoints = 2480L,
            prizeWonBdt = 7600L,
            tierBadge = "Legendary"
        )
    )

    private fun rethrowOrLog(
        error: Throwable,
        expectedUid: String,
        operationType: OperationType,
        path: String
    ): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }
}
