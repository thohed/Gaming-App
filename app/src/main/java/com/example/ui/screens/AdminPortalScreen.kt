package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.GameRoom
import com.example.data.Tournament
import com.example.data.TournamentRegistration
import com.example.data.WithdrawalRequest
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.EsportsBlack
import com.example.ui.theme.EsportsBorderSubtle
import com.example.ui.theme.EsportsCardElevated
import com.example.ui.theme.EsportsCardSurface
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonPurpleBright
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * STRICTLY PROTECTED ADMIN PORTAL SCREEN
 * - Accessible ONLY when `verifiedRole in listOf("ADMIN", "SUPER_ADMIN")`.
 * - Ordinary users (`verifiedRole == "PLAYER"`) can NEVER see or access this portal.
 * - Allows authorized Admins to send Room / Tournament ID and Password to waiting players,
 *   approve registrations, create tournaments, and verify prize withdrawals.
 */
@Composable
fun AdminPortalScreen(
    verifiedRole: String,
    adminEmail: String,
    tournaments: List<Tournament>,
    allRegistrations: List<TournamentRegistration>,
    allGameRooms: List<GameRoom>,
    allWithdrawals: List<WithdrawalRequest>,
    onSendRoomIdAndPasswordToTournament: (
        tournament: Tournament,
        roomId: String,
        roomPassword: String,
        joinKey: String
    ) -> Unit,
    onApproveSingleRegistrationAndSendRoom: (
        registration: TournamentRegistration,
        roomId: String,
        roomPassword: String,
        joinKey: String
    ) -> Unit,
    onCreateTournamentWithRoom: (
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
    ) -> Unit,
    onVerifyWithdrawal: (
        withdrawal: WithdrawalRequest,
        payoutTrxRef: String,
        approve: Boolean
    ) -> Unit,
    onSwitchToPlayerView: () -> Unit,
    onAdminLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onSwitchToPlayerView() }

    val isAuthorizedAdmin = verifiedRole == "ADMIN" || verifiedRole == "SUPER_ADMIN"

    // Hard server-role guard: Ordinary PLAYER accounts receive HTTP 403 Access Denied
    if (!isAuthorizedAdmin) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp)
                .testTag("admin_403_forbidden_screen"),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = EsportsCardSurface),
                border = BorderStroke(1.5.dp, CrimsonAlert),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Block,
                        contentDescription = "Access Denied",
                        tint = CrimsonAlert,
                        modifier = Modifier.size(48.dp)
                    )
                    Text(
                        text = "403 ACCESS DENIED",
                        style = MaterialTheme.typography.headlineMedium,
                        color = CrimsonAlert
                    )
                    Text(
                        text = "Ordinary Player accounts cannot view or access the Admin Portal. Administrative privileges require a verified server role in /admins.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Button(
                        onClick = onSwitchToPlayerView,
                        colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("Return to Player App")
                    }
                    OutlinedButton(
                        onClick = onAdminLogout,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("Logout", color = CrimsonAlert)
                    }
                }
            }
        }
        return
    }

    // 0 = Send Room ID & Pass | 1 = Joined Players Waiting | 2 = Create Tournament | 3 = Withdrawals
    var selectedSection by remember { mutableIntStateOf(0) }

    val defaultTournament = tournaments.firstOrNull()
    var selectedTournamentId by remember(tournaments) {
        mutableStateOf(defaultTournament?.id.orEmpty())
    }
    val activeTournament = remember(tournaments, selectedTournamentId) {
        tournaments.firstOrNull { it.id == selectedTournamentId } ?: tournaments.firstOrNull()
    }
    val existingRoomForSelected = remember(allGameRooms, activeTournament) {
        allGameRooms.firstOrNull { it.tournamentId == activeTournament?.id }
    }

    var roomIdInput by remember(activeTournament, existingRoomForSelected) {
        mutableStateOf(
            existingRoomForSelected?.roomId?.ifBlank { null }
                ?: "BD-ROOM-${activeTournament?.tournamentCode?.takeLast(3) ?: "101"}"
        )
    }
    var roomPassInput by remember(activeTournament, existingRoomForSelected) {
        mutableStateOf(
            existingRoomForSelected?.roomPassword?.ifBlank { null }
                ?: "ESP-${activeTournament?.tournamentCode?.takeLast(3) ?: "101"}9"
        )
    }
    var joinKeyInput by remember(activeTournament, existingRoomForSelected) {
        mutableStateOf(
            existingRoomForSelected?.joinKey?.ifBlank { null }
                ?: activeTournament?.joinKeyHint?.ifBlank { "FF-SQUAD-101" }
                ?: "FF-SQUAD-101"
        )
    }

    // Create Tournament state
    var newTrnTitle by remember { mutableStateOf("Dhaka Pro Booyah Night Cup") }
    var newTrnGame by remember { mutableStateOf("Free Fire") }
    var newTrnMode by remember { mutableStateOf("Squad") }
    var newTrnMap by remember { mutableStateOf("Bermuda") }
    var newTrnEntryFee by remember { mutableStateOf("50") }
    var newTrnPrizePool by remember { mutableStateOf("3000") }
    var newTrnPerKill by remember { mutableStateOf("15") }
    var newTrnRoomId by remember { mutableStateOf("BD-ROOM-777") }
    var newTrnRoomPass by remember { mutableStateOf("PASS-777") }
    var newTrnJoinKey by remember { mutableStateOf("FF-PRO-777") }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("admin_portal_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Admin Portal Header Bar with Player View Switch & Admin Logout
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = EsportsCardSurface),
                border = BorderStroke(1.5.dp, CrimsonAlert),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.AdminPanelSettings,
                                contentDescription = null,
                                tint = CrimsonAlert,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "E-SPOT ADMIN COMMAND PORTAL",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Verified Role: $verifiedRole • $adminEmail",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChampionshipGold
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onSwitchToPlayerView,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("switch_to_player_view_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.SportsEsports,
                                contentDescription = null,
                                tint = ElectricBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Player View",
                                color = ElectricBlue,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        Button(
                            onClick = onAdminLogout,
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonAlert),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("admin_logout_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Admin Logout",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }

        // 2. Admin Section Tabs
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val waitingCount = allRegistrations.count { it.registrationStatus != "APPROVED" }
                val tabs = listOf(
                    0 to "Send Room ID & Pass",
                    1 to "Waiting Players (${allRegistrations.size})",
                    2 to "Create Tournament",
                    3 to "Withdrawals (${allWithdrawals.size})"
                )
                tabs.forEach { (idx, title) ->
                    val selected = selectedSection == idx
                    FilterChip(
                        selected = selected,
                        onClick = { selectedSection = idx },
                        label = {
                            Text(
                                text = if (idx == 1 && waitingCount > 0) "$title • $waitingCount Pending" else title,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CrimsonAlert.copy(alpha = 0.24f),
                            selectedLabelColor = ChampionshipGold,
                            containerColor = EsportsCardSurface,
                            labelColor = TextSecondary
                        ),
                        modifier = Modifier.testTag("admin_tab_$idx")
                    )
                }
            }
        }

        when (selectedSection) {
            0 -> {
                // SECTION 0: SEND ROOM / TOURNAMENT ID & PASSWORD TO JOINED PLAYERS
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = EsportsCardSurface),
                        border = BorderStroke(1.5.dp, ElectricBlue),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.LockOpen,
                                    contentDescription = null,
                                    tint = EmeraldSuccess
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "SEND ROOM / TOURNAMENT ID & PASSWORD",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Select a tournament below, enter the Custom Room ID and Password, and tap Send. Every player who joined that tournament immediately receives the Room ID & Password on their screen!",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }

                            Text(
                                text = "1. SELECT TOURNAMENT:",
                                style = MaterialTheme.typography.labelMedium,
                                color = ElectricBlue
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                tournaments.forEach { trn ->
                                    val isSelected = activeTournament?.id == trn.id
                                    val joinedForTrn = allRegistrations.count { it.tournamentId == trn.id }
                                    val waitingForTrn = allRegistrations.count {
                                        it.tournamentId == trn.id && it.registrationStatus != "APPROVED"
                                    }
                                    Surface(
                                        color = if (isSelected) NeonPurple.copy(alpha = 0.22f) else EsportsCardElevated,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) NeonPurpleBright else EsportsBorderSubtle
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { selectedTournamentId = trn.id }
                                            .testTag("admin_select_trn_${trn.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${trn.tournamentCode} • ${trn.title}",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = TextPrimary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "${trn.gameName} (${trn.matchType}) • Joined: $joinedForTrn • Waiting for Room ID: $waitingForTrn",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = if (waitingForTrn > 0) ChampionshipGold else ElectricBlue
                                                )
                                            }
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Default.CheckCircle,
                                                    contentDescription = "Selected",
                                                    tint = NeonPurpleBright
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (activeTournament != null) {
                                Text(
                                    text = "2. ENTER ROOM / TOURNAMENT ID & PASSWORD FOR ${activeTournament.tournamentCode}:",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = EmeraldSuccess
                                )

                                OutlinedTextField(
                                    value = roomIdInput,
                                    onValueChange = { roomIdInput = it },
                                    label = { Text("Custom Game Room ID / Match ID") },
                                    placeholder = { Text("e.g., 88442211 or BD-ROOM-101") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_room_id_input")
                                )

                                OutlinedTextField(
                                    value = roomPassInput,
                                    onValueChange = { roomPassInput = it },
                                    label = { Text("Custom Game Room Password") },
                                    placeholder = { Text("e.g., ESP9988") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_room_password_input")
                                )

                                OutlinedTextField(
                                    value = joinKeyInput,
                                    onValueChange = { joinKeyInput = it },
                                    label = { Text("Tournament Join Key") },
                                    leadingIcon = { Icon(Icons.Default.VpnKey, contentDescription = null) },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_join_key_input")
                                )

                                Button(
                                    onClick = {
                                        onSendRoomIdAndPasswordToTournament(
                                            activeTournament,
                                            roomIdInput,
                                            roomPassInput,
                                            joinKeyInput
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = EmeraldSuccess,
                                        contentColor = EsportsBlack
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 52.dp)
                                        .testTag("admin_send_room_credentials_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Send Room ID & Password to Joined Players",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                // SECTION 1: INDIVIDUAL JOINED PLAYERS WAITING FOR ROOM ID & PASSWORD
                if (allRegistrations.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = EsportsCardSurface),
                            border = BorderStroke(1.dp, EsportsBorderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "No player registrations yet. When a player joins a tournament, their registration appears here so you can approve and send them the Room ID & Password.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    }
                } else {
                    items(allRegistrations, key = { it.id }) { reg ->
                        var customRoomId by remember(reg.id) {
                            mutableStateOf("BD-ROOM-${reg.tournamentCode.takeLast(3)}")
                        }
                        var customRoomPass by remember(reg.id) {
                            mutableStateOf("ESP-${reg.tournamentCode.takeLast(3)}9")
                        }
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = EsportsCardSurface),
                            border = BorderStroke(
                                1.dp,
                                if (reg.registrationStatus == "APPROVED") EmeraldSuccess else ChampionshipGold
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${reg.teamName} (${reg.playerGameUid})",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${reg.tournamentCode} • ${reg.tournamentTitle}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ElectricBlue
                                        )
                                    }
                                    PaymentStatusBadge(status = reg.registrationStatus)
                                }

                                Text(
                                    text = "Gateway: ${reg.paymentProvider} (৳${reg.entryFeeBdt}) • Payment Status: ${reg.paymentStatus}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = customRoomId,
                                        onValueChange = { customRoomId = it },
                                        label = { Text("Room ID") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = customRoomPass,
                                        onValueChange = { customRoomPass = it },
                                        label = { Text("Room Password") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Button(
                                    onClick = {
                                        onApproveSingleRegistrationAndSendRoom(
                                            reg,
                                            customRoomId,
                                            customRoomPass,
                                            reg.joinKeyEntered.ifBlank { "ESP-KEY-101" }
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = EmeraldSuccess,
                                        contentColor = EsportsBlack
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("approve_send_room_${reg.id}")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (reg.registrationStatus == "APPROVED") {
                                            "Update & Resend Room ID + Pass"
                                        } else {
                                            "Approve Player & Send Room ID + Pass"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                // SECTION 2: CREATE NEW TOURNAMENT & INITIAL ROOM ID
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = EsportsCardSurface),
                        border = BorderStroke(1.dp, NeonPurple),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "CREATE NEW TOURNAMENT & PROTECTED GAME ROOM",
                                style = MaterialTheme.typography.titleMedium,
                                color = NeonPurpleBright,
                                fontWeight = FontWeight.Bold
                            )

                            OutlinedTextField(
                                value = newTrnTitle,
                                onValueChange = { newTrnTitle = it },
                                label = { Text("Tournament Title") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = newTrnGame,
                                    onValueChange = { newTrnGame = it },
                                    label = { Text("Game") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = newTrnMode,
                                    onValueChange = { newTrnMode = it },
                                    label = { Text("Match Type") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = newTrnMap,
                                    onValueChange = { newTrnMap = it },
                                    label = { Text("Map") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = newTrnEntryFee,
                                    onValueChange = { newTrnEntryFee = it.filter { ch -> ch.isDigit() } },
                                    label = { Text("Entry (৳)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = newTrnPrizePool,
                                    onValueChange = { newTrnPrizePool = it.filter { ch -> ch.isDigit() } },
                                    label = { Text("Prize Pool (৳)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = newTrnPerKill,
                                    onValueChange = { newTrnPerKill = it.filter { ch -> ch.isDigit() } },
                                    label = { Text("Per Kill (৳)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = newTrnRoomId,
                                    onValueChange = { newTrnRoomId = it },
                                    label = { Text("Room ID") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = newTrnRoomPass,
                                    onValueChange = { newTrnRoomPass = it },
                                    label = { Text("Room Password") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            OutlinedTextField(
                                value = newTrnJoinKey,
                                onValueChange = { newTrnJoinKey = it },
                                label = { Text("Tournament Join Key") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Button(
                                onClick = {
                                    onCreateTournamentWithRoom(
                                        newTrnTitle,
                                        newTrnGame,
                                        newTrnMode,
                                        newTrnMap,
                                        if (newTrnMode.equals("Solo", ignoreCase = true)) 1L else 4L,
                                        newTrnEntryFee.toLongOrNull() ?: 50L,
                                        newTrnPrizePool.toLongOrNull() ?: 3000L,
                                        newTrnPerKill.toLongOrNull() ?: 15L,
                                        24L,
                                        "Tonight • 9:30 PM BST",
                                        newTrnJoinKey,
                                        newTrnRoomId,
                                        newTrnRoomPass,
                                        "Official Bangladesh Esports Fair Play Rules."
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 50.dp)
                                    .testTag("admin_create_tournament_button")
                            ) {
                                Icon(Icons.Default.AddCircle, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Publish Tournament & Game Room", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            3 -> {
                // SECTION 3: WITHDRAWAL PAYOUT VERIFICATION
                if (allWithdrawals.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = EsportsCardSurface),
                            border = BorderStroke(1.dp, EsportsBorderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "No pending prize withdrawal requests.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    }
                } else {
                    items(allWithdrawals, key = { it.id }) { wd ->
                        var payoutRefInput by remember(wd.id) {
                            mutableStateOf(wd.payoutTrxRef.ifBlank { "BKH-PAY-${wd.id.take(5).uppercase()}" })
                        }
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = EsportsCardSurface),
                            border = BorderStroke(1.dp, EsportsBorderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${wd.gamerTag} • ৳${wd.amountBdt} via ${wd.provider}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    PaymentStatusBadge(status = wd.status)
                                }
                                Text(
                                    text = "Receiver Account: ${wd.receiverNumber}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ElectricBlue
                                )
                                if (wd.status != "PAID_VERIFIED") {
                                    OutlinedTextField(
                                        value = payoutRefInput,
                                        onValueChange = { payoutRefInput = it },
                                        label = { Text("Verified Payout Reference ID") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { onVerifyWithdrawal(wd, "", false) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 48.dp)
                                        ) {
                                            Text("Reject", color = CrimsonAlert)
                                        }
                                        Button(
                                            onClick = { onVerifyWithdrawal(wd, payoutRefInput, true) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = EmeraldSuccess,
                                                contentColor = EsportsBlack
                                            ),
                                            modifier = Modifier
                                                .weight(1.4f)
                                                .defaultMinSize(minHeight = 48.dp)
                                        ) {
                                            Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Verify Payout")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
