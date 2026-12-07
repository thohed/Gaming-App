package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.EsportsGame
import com.example.data.EsportsNotification
import com.example.data.EsportsRepository
import com.example.data.EsportsTeam
import com.example.data.GameRoom
import com.example.data.LeaderboardEntry
import com.example.data.LedgerTransaction
import com.example.data.MatchResultRecord
import com.example.data.PaymentOrder
import com.example.data.PaymentProviderConfig
import com.example.data.PlayerProfile
import com.example.data.PlayerWallet
import com.example.data.PrizeDistribution
import com.example.data.Tournament
import com.example.data.TournamentMatch
import com.example.data.TournamentRegistration
import com.example.data.WithdrawalRequest
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class EsportsViewModel(
    private val repository: EsportsRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _selectedTournamentRoom = MutableStateFlow<GameRoom?>(null)
    val selectedTournamentRoom: StateFlow<GameRoom?> = _selectedTournamentRoom.asStateFlow()

    private val _roomAccessError = MutableStateFlow<String?>(null)
    val roomAccessError: StateFlow<String?> = _roomAccessError.asStateFlow()

    private val _activeCheckoutOrder = MutableStateFlow<PaymentOrder?>(null)
    val activeCheckoutOrder: StateFlow<PaymentOrder?> = _activeCheckoutOrder.asStateFlow()

    private val _unlockedRoomsByTournament = MutableStateFlow<Map<String, GameRoom>>(emptyMap())
    val unlockedRoomsByTournament: StateFlow<Map<String, GameRoom>> = _unlockedRoomsByTournament.asStateFlow()

    private var activeRoomTournamentId: String? = null
    private var roomListenerJob: Job? = null

    val verifiedRoleState: StateFlow<String> =
        repository.observeVerifiedRole(currentUserId)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = if (repository.isBootstrappedSuperAdminSession()) "SUPER_ADMIN" else "PLAYER"
            )

    val profileState: StateFlow<UiState<PlayerProfile?>> =
        repository.observePlayerProfile(currentUserId).toUiStateFlow("Failed to load player profile")

    val walletState: StateFlow<UiState<PlayerWallet?>> =
        repository.observePlayerWallet(currentUserId).toUiStateFlow("Failed to load player wallet")

    val gamesState: StateFlow<UiState<List<EsportsGame>>> =
        repository.observeGames().toUiStateFlow("Failed to load games")

    val tournamentsState: StateFlow<UiState<List<Tournament>>> =
        repository.observeTournaments().toUiStateFlow("Failed to load tournaments")

    val myTeamsState: StateFlow<UiState<List<EsportsTeam>>> =
        repository.observeMyTeams(currentUserId).toUiStateFlow("Failed to load squads")

    val myRegistrationsState: StateFlow<UiState<List<TournamentRegistration>>> =
        repository.observeMyRegistrations(currentUserId).toUiStateFlow("Failed to load registrations")

    val myPaymentOrdersState: StateFlow<UiState<List<PaymentOrder>>> =
        repository.observeMyPaymentOrders(currentUserId).toUiStateFlow("Failed to load payment orders")

    val paymentProvidersState: StateFlow<UiState<List<PaymentProviderConfig>>> =
        repository.observePaymentProviders().toUiStateFlow("Failed to load payment providers")

    val ledgerTransactionsState: StateFlow<UiState<List<LedgerTransaction>>> =
        repository.observeMyLedgerTransactions(currentUserId).toUiStateFlow("Failed to load ledger transactions")

    val withdrawalsState: StateFlow<UiState<List<WithdrawalRequest>>> =
        repository.observeMyWithdrawals(currentUserId).toUiStateFlow("Failed to load withdrawals")

    val prizesState: StateFlow<UiState<List<PrizeDistribution>>> =
        repository.observeMyPrizes(currentUserId).toUiStateFlow("Failed to load prizes")

    val matchesState: StateFlow<UiState<List<TournamentMatch>>> =
        repository.observeMatches().toUiStateFlow("Failed to load scheduled matches")

    val resultsState: StateFlow<UiState<List<MatchResultRecord>>> =
        repository.observeResults().toUiStateFlow("Failed to load match results")

    val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> =
        repository.observeLeaderboard().toUiStateFlow("Failed to load leaderboard")

    val notificationsState: StateFlow<UiState<List<EsportsNotification>>> =
        repository.observeNotifications().toUiStateFlow("Failed to load notifications")

    // Admin Portal Streams (Populated only when current user is an authorized Admin / Super Admin)
    val adminRegistrationsState: StateFlow<List<TournamentRegistration>> =
        repository.observeAllRegistrationsForAdmin()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val adminPaymentsState: StateFlow<List<PaymentOrder>> =
        repository.observeAllPaymentsForAdmin()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val adminWithdrawalsState: StateFlow<List<WithdrawalRequest>> =
        repository.observeAllWithdrawalsForAdmin()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val adminGameRoomsState: StateFlow<List<GameRoom>> =
        repository.observeAllGameRoomsForAdmin()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    init {
        viewModelScope.launch {
            repository.ensurePlayerProfileInitialized()
        }
        // Automatically refresh unlocked Room IDs & Passwords whenever registrations or notifications change in real time
        viewModelScope.launch {
            myRegistrationsState.collectLatest { state ->
                val regs = (state as? UiState.Success)?.data ?: emptyList()
                refreshUnlockedRooms(regs)
                val targetId = activeRoomTournamentId
                if (!targetId.isNullOrBlank()) {
                    startLiveRoomSubscription(targetId)
                }
            }
        }
        viewModelScope.launch {
            notificationsState.collectLatest {
                val regs = (myRegistrationsState.value as? UiState.Success)?.data ?: emptyList()
                if (regs.isNotEmpty()) {
                    refreshUnlockedRooms(regs)
                }
                val targetId = activeRoomTournamentId
                if (!targetId.isNullOrBlank()) {
                    startLiveRoomSubscription(targetId)
                }
            }
        }
    }

    private suspend fun refreshUnlockedRooms(registrations: List<TournamentRegistration>) {
        val joinedTournamentIds = registrations.map { it.tournamentId }.distinct()
        if (joinedTournamentIds.isEmpty()) {
            _unlockedRoomsByTournament.value = emptyMap()
            return
        }
        val fetched = repository.fetchUnlockedRoomsForTournaments(joinedTournamentIds)
        _unlockedRoomsByTournament.value = fetched
    }

    private fun <T> Flow<T>.toUiStateFlow(defaultErrorMsg: String): StateFlow<UiState<T>> {
        return this
            .map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, defaultErrorMsg, rootError)
                emit(UiState.Error(rootError.message ?: defaultErrorMsg))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun setActiveCheckoutOrder(order: PaymentOrder?) {
        _activeCheckoutOrder.value = order
    }

    fun loadProtectedRoomForTournament(tournamentId: String) {
        activeRoomTournamentId = tournamentId
        _roomAccessError.value = null
        startLiveRoomSubscription(tournamentId)
    }

    private fun startLiveRoomSubscription(tournamentId: String) {
        roomListenerJob?.cancel()
        roomListenerJob = viewModelScope.launch {
            repository.observeProtectedRoomLive(tournamentId).collectLatest { room ->
                _selectedTournamentRoom.value = room
                if (room != null) {
                    _unlockedRoomsByTournament.value = _unlockedRoomsByTournament.value + (tournamentId to room)
                    _roomAccessError.value = null
                } else {
                    _roomAccessError.value =
                        "Waiting for Admin to send Room ID & Password. Once Admin approves your registration and releases the room, the Room ID & Password appear here automatically."
                }
            }
        }
    }

    fun savePlayerProfile(
        gamerTag: String,
        phone: String,
        freeFireUid: String,
        pubgUid: String,
        efootballUid: String,
        codmUid: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updatePlayerProfile(
                gamerTag, phone, freeFireUid, pubgUid, efootballUid, codmUid
            )
            _isBusy.value = false
            res.onSuccess {
                _statusBanner.value = "Player profile and Game UIDs saved!"
            }.onFailure { e ->
                _statusBanner.value = e.localizedMessage ?: "Failed to update profile"
            }
        }
    }

    fun createSquad(
        captainName: String,
        teamName: String,
        teamTag: String,
        gameName: String,
        primaryGameUid: String,
        teammateNamesInput: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.createTeam(
                captainName, teamName, teamTag, gameName, primaryGameUid, teammateNamesInput
            )
            _isBusy.value = false
            res.onSuccess {
                _statusBanner.value = "Squad '${teamName.ifBlank { "Dhaka Squad" }}' created with invite code!"
            }.onFailure { e ->
                _statusBanner.value = e.localizedMessage ?: "Failed to create squad"
            }
        }
    }

    fun addSquadMember(team: EsportsTeam, memberName: String, memberGameUid: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.addMemberToTeam(team, memberName, memberGameUid)
            _isBusy.value = false
            res.onSuccess {
                _statusBanner.value = "$memberName added to ${team.teamName}!"
            }.onFailure { e ->
                _statusBanner.value = e.localizedMessage ?: "Failed to add member"
            }
        }
    }

    fun initiatePaymentOrder(
        tournament: Tournament,
        playerName: String,
        teamName: String,
        playerGameUid: String,
        providerId: String,
        payerAccount: String,
        joinKeyEntered: String,
        providerConfig: PaymentProviderConfig?,
        initialProviderTrxId: String = "",
        onOrderCreated: (PaymentOrder) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.createRegistrationAndPaymentOrder(
                tournament = tournament,
                playerName = playerName,
                teamName = teamName,
                playerGameUid = playerGameUid,
                providerId = providerId,
                payerAccount = payerAccount,
                joinKeyEntered = joinKeyEntered,
                providerConfig = providerConfig,
                initialProviderTrxId = initialProviderTrxId
            )
            _isBusy.value = false
            res.onSuccess { order ->
                _activeCheckoutOrder.value = order
                _statusBanner.value = if (order.status == "Processing") {
                    "Joined ${tournament.title}! TrxID (${order.providerTrxId}) submitted — waiting for Admin to send Room ID & Password."
                } else {
                    "${order.provider} Order ${order.transactionRef} created. Enter your TrxID below to complete registration."
                }
                onOrderCreated(order)
            }.onFailure { e ->
                _statusBanner.value = e.localizedMessage ?: "Failed to create payment order"
            }
        }
    }

    fun submitPaymentGatewayTrx(
        orderId: String,
        registrationId: String,
        payerAccount: String,
        providerTrxId: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.submitPaymentGatewayVerification(
                orderId = orderId,
                registrationId = registrationId,
                payerAccount = payerAccount,
                providerTrxId = providerTrxId
            )
            _isBusy.value = false
            res.onSuccess {
                _statusBanner.value = "TrxID $providerTrxId submitted! Status: Waiting for Admin to send Room ID & Password."
            }.onFailure { e ->
                _statusBanner.value = e.localizedMessage ?: "Failed to submit TrxID for verification"
            }
        }
    }

    fun cancelPaymentOrder(orderId: String, registrationId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.cancelPaymentOrder(orderId, registrationId)
            _isBusy.value = false
            res.onSuccess {
                _statusBanner.value = "Payment order $orderId cancelled."
            }.onFailure { e ->
                _statusBanner.value = e.localizedMessage ?: "Failed to cancel payment order"
            }
        }
    }

    fun submitMatchResult(
        registration: TournamentRegistration,
        claimedKills: Long,
        claimedRank: Long,
        resultNote: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.submitMatchResult(registration, claimedKills, claimedRank, resultNote)
            _isBusy.value = false
            res.onSuccess {
                _statusBanner.value = "Match result submitted for admin verification!"
            }.onFailure { e ->
                _statusBanner.value = e.localizedMessage ?: "Failed to submit result"
            }
        }
    }

    fun requestDepositVerification(
        gamerTag: String,
        provider: String,
        senderNumber: String,
        trxId: String,
        amountBdt: Long
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.submitDepositRequest(gamerTag, provider, senderNumber, trxId, amountBdt)
            _isBusy.value = false
            res.onSuccess {
                _statusBanner.value = "$provider deposit TrxID ($trxId) submitted for backend verification!"
            }.onFailure { e ->
                _statusBanner.value = e.localizedMessage ?: "Failed to submit deposit request"
            }
        }
    }

    fun requestPrizeWithdrawal(
        gamerTag: String,
        provider: String,
        receiverNumber: String,
        amountBdt: Long,
        currentWinningBalance: Long
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.submitWithdrawalRequest(
                gamerTag, provider, receiverNumber, amountBdt, currentWinningBalance
            )
            _isBusy.value = false
            res.onSuccess {
                _statusBanner.value = "Withdrawal request (৳$amountBdt via $provider) submitted for Admin payout review!"
            }.onFailure { e ->
                _statusBanner.value = e.localizedMessage ?: "Withdrawal request failed"
            }
        }
    }

    // =========================================================================
    // ADMIN PORTAL ACTIONS (Strictly guarded by verifiedRole in ["ADMIN", "SUPER_ADMIN"] and Firestore Rules)
    // =========================================================================

    fun adminSendRoomIdAndPasswordToJoinedPlayers(
        tournament: Tournament,
        roomId: String,
        roomPassword: String,
        joinKey: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.adminSendRoomCredentialsAndApproveJoinedPlayers(
                tournament = tournament,
                roomId = roomId,
                roomPassword = roomPassword,
                joinKey = joinKey
            )
            _isBusy.value = false
            res.onSuccess { count ->
                _statusBanner.value =
                    "Room ID ($roomId) & Password ($roomPassword) sent! Unlocked for $count joined team(s) in ${tournament.title}."
                val regs = (myRegistrationsState.value as? UiState.Success)?.data ?: emptyList()
                refreshUnlockedRooms(regs)
            }.onFailure { e ->
                _statusBanner.value = e.localizedMessage ?: "Failed to send Room ID & Password"
            }
        }
    }

    fun adminApproveSingleRegistrationAndSendRoom(
        registration: TournamentRegistration,
        roomId: String,
        roomPassword: String,
        joinKey: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.adminApproveSingleRegistrationAndSendRoom(
                registration = registration,
                roomId = roomId,
                roomPassword = roomPassword,
                joinKey = joinKey
            )
            _isBusy.value = false
            res.onSuccess {
                _statusBanner.value =
                    "Approved ${registration.teamName} and sent Room ID ($roomId) & Password ($roomPassword)!"
                val regs = (myRegistrationsState.value as? UiState.Success)?.data ?: emptyList()
                refreshUnlockedRooms(regs)
            }.onFailure { e ->
                _statusBanner.value = e.localizedMessage ?: "Failed to approve registration & send room"
            }
        }
    }

    fun adminCreateTournamentWithRoom(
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
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.adminCreateTournamentWithRoom(
                title = title,
                gameName = gameName,
                matchType = matchType,
                mapName = mapName,
                teamSize = teamSize,
                entryFeeBdt = entryFeeBdt,
                prizePoolBdt = prizePoolBdt,
                perKillPrizeBdt = perKillPrizeBdt,
                maxTeams = maxTeams,
                startTimeLabel = startTimeLabel,
                joinKey = joinKey,
                roomId = roomId,
                roomPassword = roomPassword,
                rulesText = rulesText
            )
            _isBusy.value = false
            res.onSuccess {
                _statusBanner.value = "Tournament '$title' created with Room ID ($roomId)!"
            }.onFailure { e ->
                _statusBanner.value = e.localizedMessage ?: "Failed to create tournament"
            }
        }
    }

    fun adminVerifyWithdrawal(
        withdrawal: WithdrawalRequest,
        payoutTrxRef: String,
        approve: Boolean
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.adminVerifyWithdrawal(withdrawal, payoutTrxRef, approve)
            _isBusy.value = false
            res.onSuccess {
                _statusBanner.value = if (approve) {
                    "Withdrawal ৳${withdrawal.amountBdt} marked PAID_VERIFIED (Ref: $payoutTrxRef)!"
                } else {
                    "Withdrawal request rejected."
                }
            }.onFailure { e ->
                _statusBanner.value = e.localizedMessage ?: "Failed to update withdrawal"
            }
        }
    }

    private companion object {
        const val TAG = "EsportsViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
