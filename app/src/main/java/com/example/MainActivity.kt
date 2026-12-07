package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.EsportsRepository
import com.example.data.Tournament
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOut
import com.example.ui.screens.AdminPortalScreen
import com.example.ui.screens.HomeAndTournamentsScreen
import com.example.ui.screens.PaymentCheckoutScreen
import com.example.ui.screens.PlayerProfileScreen
import com.example.ui.screens.PlayerWalletScreen
import com.example.ui.screens.TeamsAndLeaderboardScreen
import com.example.ui.screens.TournamentDetailScreen
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.EsportsBlack
import com.example.ui.theme.EsportsCardElevated
import com.example.ui.theme.EsportsDeepNavy
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.EsportsViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var requestedAdminLoginOnSignIn by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { requestedAdminLogin ->
                requestedAdminLoginOnSignIn = requestedAdminLogin
                currentUser = Firebase.auth.currentUser
            }
        )
    } else {
        val uid = user.uid
        key(uid) {
            EsportsPlayerRoot(
                currentUserId = uid,
                currentUserEmail = user.email.orEmpty(),
                requestedAdminLoginOnSignIn = requestedAdminLoginOnSignIn,
                onConsumeAdminLoginRequest = { requestedAdminLoginOnSignIn = false }
            )
        }
    }
}

/**
 * SEPARATE PLAYER APPLICATION & STRICTLY ROLE-GATED ADMIN PORTAL
 * - Ordinary users (`verifiedRole == "PLAYER"`) see ONLY the 5-tab Player App:
 *   Home | Tournaments | My Teams | Wallet | Profile
 *   and can NEVER view or access the Admin Portal.
 * - Verified Admins (`verifiedRole in listOf("ADMIN", "SUPER_ADMIN")`) can open the separate
 *   Admin Portal to send Room / Tournament IDs & Passwords to waiting players, or switch to Player View.
 */
@Composable
fun EsportsPlayerRoot(
    currentUserId: String,
    currentUserEmail: String,
    requestedAdminLoginOnSignIn: Boolean,
    onConsumeAdminLoginRequest: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: EsportsViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                EsportsViewModel(EsportsRepository(db), currentUserId)
            }
        }
    )

    val verifiedRole by viewModel.verifiedRoleState.collectAsStateWithLifecycle()
    val isAuthorizedAdmin = verifiedRole == "ADMIN" || verifiedRole == "SUPER_ADMIN"

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val walletState by viewModel.walletState.collectAsStateWithLifecycle()
    val gamesState by viewModel.gamesState.collectAsStateWithLifecycle()
    val tournamentsState by viewModel.tournamentsState.collectAsStateWithLifecycle()
    val myTeamsState by viewModel.myTeamsState.collectAsStateWithLifecycle()
    val myRegistrationsState by viewModel.myRegistrationsState.collectAsStateWithLifecycle()
    val myPaymentOrdersState by viewModel.myPaymentOrdersState.collectAsStateWithLifecycle()
    val paymentProvidersState by viewModel.paymentProvidersState.collectAsStateWithLifecycle()
    val ledgerTransactionsState by viewModel.ledgerTransactionsState.collectAsStateWithLifecycle()
    val withdrawalsState by viewModel.withdrawalsState.collectAsStateWithLifecycle()
    val prizesState by viewModel.prizesState.collectAsStateWithLifecycle()
    val matchesState by viewModel.matchesState.collectAsStateWithLifecycle()
    val resultsState by viewModel.resultsState.collectAsStateWithLifecycle()
    val leaderboardState by viewModel.leaderboardState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val unlockedRoomsByTournament by viewModel.unlockedRoomsByTournament.collectAsStateWithLifecycle()

    val adminRegistrations by viewModel.adminRegistrationsState.collectAsStateWithLifecycle()
    val adminGameRooms by viewModel.adminGameRoomsState.collectAsStateWithLifecycle()
    val adminWithdrawals by viewModel.adminWithdrawalsState.collectAsStateWithLifecycle()

    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val selectedTournamentRoom by viewModel.selectedTournamentRoom.collectAsStateWithLifecycle()
    val roomAccessError by viewModel.roomAccessError.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val wallet = (walletState as? UiState.Success)?.data
    val games = (gamesState as? UiState.Success)?.data ?: emptyList()
    val tournaments = (tournamentsState as? UiState.Success)?.data ?: emptyList()
    val myTeams = (myTeamsState as? UiState.Success)?.data ?: emptyList()
    val myRegistrations = (myRegistrationsState as? UiState.Success)?.data ?: emptyList()
    val myPaymentOrders = (myPaymentOrdersState as? UiState.Success)?.data ?: emptyList()
    val paymentProviders = (paymentProvidersState as? UiState.Success)?.data ?: emptyList()
    val ledgerTransactions = (ledgerTransactionsState as? UiState.Success)?.data ?: emptyList()
    val withdrawals = (withdrawalsState as? UiState.Success)?.data ?: emptyList()
    val prizes = (prizesState as? UiState.Success)?.data ?: emptyList()
    val scheduledMatches = (matchesState as? UiState.Success)?.data ?: emptyList()
    val publishedResults = (resultsState as? UiState.Success)?.data ?: emptyList()
    val leaderboard = (leaderboardState as? UiState.Success)?.data ?: emptyList()
    val notifications = (notificationsState as? UiState.Success)?.data ?: emptyList()

    // 5 Player Bottom Navigation Tabs:
    // 0 = Home | 1 = Tournaments | 2 = My Teams | 3 = Wallet | 4 = Profile
    var currentTab by remember { mutableIntStateOf(0) }
    var selectedTournamentId by remember { mutableStateOf<String?>(null) }
    var showPaymentCheckoutForTournamentId by remember { mutableStateOf<String?>(null) }
    var isAdminPortalOpen by remember { mutableStateOf(false) }
    var localToastMessage by remember { mutableStateOf<String?>(null) }

    // Enforce strict Admin Login request handling:
    // If the user selected "Admin Login" on AuthScreen:
    // - If verifiedRole is ADMIN or SUPER_ADMIN -> open Admin Portal.
    // - If verifiedRole is PLAYER -> block with 403 Access Denied message and keep in Player App!
    LaunchedEffect(requestedAdminLoginOnSignIn, verifiedRole) {
        if (requestedAdminLoginOnSignIn) {
            if (isAuthorizedAdmin) {
                isAdminPortalOpen = true
                onConsumeAdminLoginRequest()
            } else {
                isAdminPortalOpen = false
                localToastMessage =
                    "403 Access Denied: Ordinary Player accounts cannot access the Admin Portal. Signed in to Player App."
                onConsumeAdminLoginRequest()
            }
        }
    }

    val selectedTournament: Tournament? = remember(tournaments, selectedTournamentId) {
        tournaments.firstOrNull { it.id == selectedTournamentId }
    }
    val checkoutTournament: Tournament? = remember(tournaments, showPaymentCheckoutForTournamentId) {
        tournaments.firstOrNull { it.id == showPaymentCheckoutForTournamentId }
    }

    Scaffold(
        containerColor = EsportsBlack,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            // Hide Player 5-tab bar when inside the separate Admin Portal
            if (!isAdminPortalOpen) {
                NavigationBar(
                    containerColor = EsportsDeepNavy,
                    tonalElevation = 8.dp,
                    modifier = Modifier
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .testTag("bottom_navigation_bar")
                ) {
                    val navItems = listOf(
                        Triple(0, "Home", Icons.Filled.Home to Icons.Outlined.Home),
                        Triple(1, "Tournaments", Icons.Filled.SportsEsports to Icons.Outlined.SportsEsports),
                        Triple(2, "My Teams", Icons.Filled.Groups to Icons.Outlined.Groups),
                        Triple(3, "Wallet", Icons.Filled.AccountBalanceWallet to Icons.Outlined.AccountBalanceWallet),
                        Triple(4, "Profile", Icons.Filled.Person to Icons.Outlined.Person)
                    )

                    navItems.forEach { (index, label, icons) ->
                        val selected = currentTab == index && selectedTournament == null && checkoutTournament == null
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                showPaymentCheckoutForTournamentId = null
                                selectedTournamentId = null
                                currentTab = index
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) icons.first else icons.second,
                                    contentDescription = label
                                )
                            },
                            label = {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = ElectricBlue,
                                selectedTextColor = ElectricBlue,
                                indicatorColor = NeonPurple.copy(alpha = 0.28f),
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary
                            ),
                            modifier = Modifier.testTag("nav_tab_$index")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (isBusy) {
                LinearProgressIndicator(
                    color = ElectricBlue,
                    trackColor = EsportsDeepNavy,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            val activeBanner = localToastMessage ?: statusBanner
            AnimatedVisibility(
                visible = activeBanner != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                val isDeniedBanner = activeBanner?.contains("403") == true
                Surface(
                    color = EsportsCardElevated,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, if (isDeniedBanner) CrimsonAlert else EmeraldSuccess),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = null,
                                tint = if (isDeniedBanner) CrimsonAlert else EmeraldSuccess,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = activeBanner.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                        }
                        IconButton(
                            onClick = {
                                localToastMessage = null
                                viewModel.clearStatusBanner()
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Dismiss notification",
                                tint = TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                when {
                    isAdminPortalOpen -> {
                        AdminPortalScreen(
                            verifiedRole = verifiedRole,
                            adminEmail = currentUserEmail.ifBlank { profile?.email.orEmpty() },
                            tournaments = tournaments,
                            allRegistrations = adminRegistrations,
                            allGameRooms = adminGameRooms,
                            allWithdrawals = adminWithdrawals,
                            onSendRoomIdAndPasswordToTournament = { trn, rId, rPass, jKey ->
                                viewModel.adminSendRoomIdAndPasswordToJoinedPlayers(trn, rId, rPass, jKey)
                            },
                            onApproveSingleRegistrationAndSendRoom = { reg, rId, rPass, jKey ->
                                viewModel.adminApproveSingleRegistrationAndSendRoom(reg, rId, rPass, jKey)
                            },
                            onCreateTournamentWithRoom = { title, game, mode, map, tSize, fee, pool, kill, maxT, start, jKey, rId, rPass, rules ->
                                viewModel.adminCreateTournamentWithRoom(
                                    title, game, mode, map, tSize, fee, pool, kill, maxT, start, jKey, rId, rPass, rules
                                )
                            },
                            onVerifyWithdrawal = { wd, ref, approve ->
                                viewModel.adminVerifyWithdrawal(wd, ref, approve)
                            },
                            onSwitchToPlayerView = {
                                isAdminPortalOpen = false
                            },
                            onAdminLogout = {
                                isAdminPortalOpen = false
                                signOut(credentialManager, scope)
                            }
                        )
                    }

                    checkoutTournament != null -> {
                        val existingOrder = myPaymentOrders.firstOrNull {
                            it.tournamentId == checkoutTournament.id && it.status != "Cancelled"
                        }
                        PaymentCheckoutScreen(
                            tournament = checkoutTournament,
                            profile = profile,
                            myTeams = myTeams,
                            providerConfigs = paymentProviders,
                            existingOrder = existingOrder,
                            onBack = {
                                showPaymentCheckoutForTournamentId = null
                            },
                            onCreateOrder = { teamName, gameUid, providerId, payerAccount, joinKey, cfg, initialTrx ->
                                viewModel.initiatePaymentOrder(
                                    tournament = checkoutTournament,
                                    playerName = profile?.gamerTag ?: "Player",
                                    teamName = teamName,
                                    playerGameUid = gameUid,
                                    providerId = providerId,
                                    payerAccount = payerAccount,
                                    joinKeyEntered = joinKey,
                                    providerConfig = cfg,
                                    initialProviderTrxId = initialTrx
                                )
                            },
                            onSubmitGatewayTrx = { orderId, regId, payerAcc, providerTrx ->
                                viewModel.submitPaymentGatewayTrx(
                                    orderId = orderId,
                                    registrationId = regId,
                                    payerAccount = payerAcc,
                                    providerTrxId = providerTrx
                                )
                            },
                            onCancelOrder = { orderId, regId ->
                                viewModel.cancelPaymentOrder(orderId, regId)
                            }
                        )
                    }

                    selectedTournament != null -> {
                        val userReg = myRegistrations.firstOrNull { it.tournamentId == selectedTournament.id }
                        val userOrder = myPaymentOrders.firstOrNull { it.tournamentId == selectedTournament.id }
                        val roomForSelected = selectedTournamentRoom ?: unlockedRoomsByTournament[selectedTournament.id]
                        TournamentDetailScreen(
                            tournament = selectedTournament,
                            existingRegistration = userReg,
                            existingPaymentOrder = userOrder,
                            protectedRoom = roomForSelected,
                            roomAccessError = roomAccessError,
                            onBack = { selectedTournamentId = null },
                            onOpenPaymentCheckout = {
                                showPaymentCheckoutForTournamentId = selectedTournament.id
                            },
                            onRefreshRoomCredentials = { tId ->
                                viewModel.loadProtectedRoomForTournament(tId)
                            },
                            onSubmitResult = { reg, kills, rank, note ->
                                viewModel.submitMatchResult(reg, kills, rank, note)
                            },
                            onCopiedMessage = { msg ->
                                localToastMessage = msg
                            }
                        )
                    }

                    else -> {
                        when (currentTab) {
                            0 -> {
                                HomeAndTournamentsScreen(
                                    isTournamentsDirectoryTab = false,
                                    isAuthorizedAdmin = isAuthorizedAdmin,
                                    profile = profile,
                                    wallet = wallet,
                                    games = games,
                                    tournaments = tournaments,
                                    myRegistrations = myRegistrations,
                                    unlockedRoomsByTournament = unlockedRoomsByTournament,
                                    scheduledMatches = scheduledMatches,
                                    publishedResults = publishedResults,
                                    notifications = notifications,
                                    onSelectTournament = { t ->
                                        selectedTournamentId = t.id
                                        viewModel.loadProtectedRoomForTournament(t.id)
                                    },
                                    onNavigateToTournamentsTab = { currentTab = 1 },
                                    onNavigateToWallet = { currentTab = 3 },
                                    onOpenAdminPortal = {
                                        if (isAuthorizedAdmin) {
                                            isAdminPortalOpen = true
                                        }
                                    },
                                    onSignOut = {
                                        signOut(credentialManager, scope)
                                    },
                                    onCopiedMessage = { msg ->
                                        localToastMessage = msg
                                    }
                                )
                            }
                            1 -> {
                                HomeAndTournamentsScreen(
                                    isTournamentsDirectoryTab = true,
                                    isAuthorizedAdmin = isAuthorizedAdmin,
                                    profile = profile,
                                    wallet = wallet,
                                    games = games,
                                    tournaments = tournaments,
                                    myRegistrations = myRegistrations,
                                    unlockedRoomsByTournament = unlockedRoomsByTournament,
                                    scheduledMatches = scheduledMatches,
                                    publishedResults = publishedResults,
                                    notifications = notifications,
                                    onSelectTournament = { t ->
                                        selectedTournamentId = t.id
                                        viewModel.loadProtectedRoomForTournament(t.id)
                                    },
                                    onNavigateToTournamentsTab = { currentTab = 1 },
                                    onNavigateToWallet = { currentTab = 3 },
                                    onOpenAdminPortal = {
                                        if (isAuthorizedAdmin) {
                                            isAdminPortalOpen = true
                                        }
                                    },
                                    onSignOut = {
                                        signOut(credentialManager, scope)
                                    },
                                    onCopiedMessage = { msg ->
                                        localToastMessage = msg
                                    }
                                )
                            }
                            2 -> {
                                TeamsAndLeaderboardScreen(
                                    profile = profile,
                                    myTeams = myTeams,
                                    leaderboard = leaderboard,
                                    myRegistrations = myRegistrations,
                                    unlockedRoomsByTournament = unlockedRoomsByTournament,
                                    onCreateSquad = { capName, tName, tTag, gName, capUid, membersCsv ->
                                        viewModel.createSquad(capName, tName, tTag, gName, capUid, membersCsv)
                                    },
                                    onAddMember = { team, memberName, memberUid ->
                                        viewModel.addSquadMember(team, memberName, memberUid)
                                    },
                                    onMessage = { msg -> localToastMessage = msg }
                                )
                            }
                            3 -> {
                                PlayerWalletScreen(
                                    profile = profile,
                                    wallet = wallet,
                                    ledgerTransactions = ledgerTransactions,
                                    paymentOrders = myPaymentOrders,
                                    prizes = prizes,
                                    withdrawals = withdrawals,
                                    onSubmitDeposit = { provider, sender, trx, amt ->
                                        viewModel.requestDepositVerification(
                                            gamerTag = profile?.gamerTag ?: "Player",
                                            provider = provider,
                                            senderNumber = sender,
                                            trxId = trx,
                                            amountBdt = amt
                                        )
                                    },
                                    onSubmitWithdrawal = { provider, receiver, amt ->
                                        val winBal = wallet?.winningBalanceBdt ?: profile?.winningBalanceBdt ?: 0L
                                        viewModel.requestPrizeWithdrawal(
                                            gamerTag = profile?.gamerTag ?: "Player",
                                            provider = provider,
                                            receiverNumber = receiver,
                                            amountBdt = amt,
                                            currentWinningBalance = winBal
                                        )
                                    }
                                )
                            }
                            4 -> {
                                PlayerProfileScreen(
                                    profile = profile,
                                    verifiedRole = verifiedRole,
                                    isAuthorizedAdmin = isAuthorizedAdmin,
                                    onSaveProfile = { tag, phone, ff, pubg, efb, codm ->
                                        viewModel.savePlayerProfile(tag, phone, ff, pubg, efb, codm)
                                    },
                                    onOpenAdminPortal = {
                                        if (isAuthorizedAdmin) {
                                            isAdminPortalOpen = true
                                        }
                                    },
                                    onSignOut = {
                                        signOut(credentialManager, scope)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
