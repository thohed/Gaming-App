package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.GameRoom
import com.example.data.PaymentOrder
import com.example.data.Tournament
import com.example.data.TournamentRegistration
import com.example.ui.theme.BkashPink
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.EsportsBlack
import com.example.ui.theme.EsportsBorderSubtle
import com.example.ui.theme.EsportsCardElevated
import com.example.ui.theme.EsportsCardSurface
import com.example.ui.theme.NagadOrange
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonPurpleBright
import com.example.ui.theme.RocketPurple
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@Composable
fun TournamentDetailScreen(
    tournament: Tournament,
    existingRegistration: TournamentRegistration?,
    existingPaymentOrder: PaymentOrder?,
    protectedRoom: GameRoom?,
    roomAccessError: String?,
    onBack: () -> Unit,
    onOpenPaymentCheckout: () -> Unit,
    onRefreshRoomCredentials: (String) -> Unit,
    onSubmitResult: (
        registration: TournamentRegistration,
        claimedKills: Long,
        claimedRank: Long,
        resultNote: String
    ) -> Unit,
    onCopiedMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current

    var currentTimeMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(tournament.id) {
        onRefreshRoomCredentials(tournament.id)
        while (true) {
            currentTimeMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    var killsInput by remember(existingRegistration) {
        mutableStateOf((existingRegistration?.claimedKills ?: 0L).toString())
    }
    var rankInput by remember(existingRegistration) {
        mutableStateOf((existingRegistration?.claimedRank?.takeIf { it > 0L } ?: 1L).toString())
    }
    var resultProofInput by remember(existingRegistration) {
        mutableStateOf(existingRegistration?.resultNote.orEmpty())
    }

    val isRoomUnlocked = protectedRoom != null &&
        protectedRoom.credentialsReleased &&
        protectedRoom.roomId.isNotBlank()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("tournament_detail_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Top Back Bar & Match Title
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(44.dp)
                        .background(EsportsCardSurface, RoundedCornerShape(12.dp))
                        .testTag("back_from_detail_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = TextPrimary
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${tournament.tournamentCode} • ${tournament.gameName.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricBlue
                    )
                    Text(
                        text = tournament.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 2. Hero Match Header & Countdown Timer Card
        item {
            val remainingMs = (tournament.startTimeEpochMillis - currentTimeMillis).coerceAtLeast(0L)
            val hours = remainingMs / 3_600_000L
            val minutes = (remainingMs % 3_600_000L) / 60_000L
            val seconds = (remainingMs % 60_000L) / 1_000L
            val countdownFormatted = String.format("%02dh : %02dm : %02ds", hours, minutes, seconds)

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = EsportsCardSurface),
                border = BorderStroke(1.dp, Brush.horizontalGradient(listOf(NeonPurple, ElectricBlue))),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(145.dp)
                    ) {
                        Image(
                            painter = painterResource(id = getGameArtworkRes(tournament.gameName)),
                            contentDescription = tournament.gameName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, EsportsCardSurface)
                                    )
                                )
                        )
                        Surface(
                            color = EsportsBlack.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, ElectricBlue),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Timer,
                                    contentDescription = null,
                                    tint = ElectricBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "MATCH START COUNTDOWN",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                    Text(
                                        text = if (remainingMs > 0L) countdownFormatted else "MATCH IN PROGRESS / STARTED",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = ElectricBlue
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        DetailStatColumn("FORMAT", "${tournament.matchType} (${tournament.teamSize}v${tournament.teamSize})")
                        DetailStatColumn("MAP", tournament.mapName)
                        DetailStatColumn("PRIZE POOL", "৳${tournament.prizePoolBdt}")
                        DetailStatColumn("PER KILL", "৳${tournament.perKillPrizeBdt}")
                        DetailStatColumn("ENTRY/TEAM", "৳${tournament.entryFeeBdt}")
                    }
                }
            }
        }

        // 3. Winner Announcement Banner (if winner declared)
        if (tournament.winnerName.isNotBlank()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = ChampionshipGold.copy(alpha = 0.14f)),
                    border = BorderStroke(1.5.dp, ChampionshipGold),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = ChampionshipGold,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "OFFICIAL TOURNAMENT CHAMPION",
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampionshipGold
                            )
                            Text(
                                text = tournament.winnerName,
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "Verified by E-SPOT Referee & Prize Credited to Winning Wallet",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }

        // 4. PROTECTED GAME ROOM SYSTEM (gameRooms/{tournamentId})
        // Real-time transition: Not Joined -> Waiting for Admin Room ID & Pass -> Room ID & Pass Sent!
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = EsportsCardSurface),
                border = BorderStroke(
                    1.5.dp,
                    when {
                        isRoomUnlocked -> EmeraldSuccess
                        existingRegistration != null -> ChampionshipGold
                        else -> NeonPurple
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("game_room_credentials_card")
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
                                imageVector = when {
                                    isRoomUnlocked -> Icons.Default.LockOpen
                                    existingRegistration != null -> Icons.Default.HourglassTop
                                    else -> Icons.Default.Lock
                                },
                                contentDescription = null,
                                tint = when {
                                    isRoomUnlocked -> EmeraldSuccess
                                    existingRegistration != null -> ChampionshipGold
                                    else -> NeonPurpleBright
                                },
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "ROOM / TOURNAMENT ID & PASSWORD",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        IconButton(
                            onClick = { onRefreshRoomCredentials(tournament.id) },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh Room Status",
                                tint = ElectricBlue,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    when {
                        isRoomUnlocked && protectedRoom != null -> {
                            Surface(
                                color = EmeraldSuccess.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, EmeraldSuccess),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "ROOM ID & PASSWORD SENT BY ADMIN — UNLOCKED!",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = EmeraldSuccess,
                                        fontWeight = FontWeight.Bold
                                    )
                                    CredentialCopyRow(
                                        label = "ROOM / TOURNAMENT ID",
                                        value = protectedRoom.roomId,
                                        onCopy = {
                                            copyToClipboard(context, "Room ID", protectedRoom.roomId)
                                            onCopiedMessage("Room ID (${protectedRoom.roomId}) copied to clipboard!")
                                        }
                                    )
                                    CredentialCopyRow(
                                        label = "ROOM PASSWORD",
                                        value = protectedRoom.roomPassword.ifBlank { "NO PASSWORD" },
                                        onCopy = {
                                            copyToClipboard(context, "Room Password", protectedRoom.roomPassword)
                                            onCopiedMessage("Room Password (${protectedRoom.roomPassword}) copied to clipboard!")
                                        }
                                    )
                                    CredentialCopyRow(
                                        label = "TOURNAMENT JOIN KEY",
                                        value = protectedRoom.joinKey,
                                        onCopy = {
                                            copyToClipboard(context, "Join Key", protectedRoom.joinKey)
                                            onCopiedMessage("Tournament Join Key copied!")
                                        }
                                    )
                                }
                            }
                        }

                        existingRegistration != null -> {
                            // Player has joined and is WAITING for Admin to send Room ID & Password
                            Surface(
                                color = ChampionshipGold.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, ChampionshipGold),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.HourglassTop,
                                            contentDescription = null,
                                            tint = ChampionshipGold,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "WAITING FOR ADMIN TO SEND ROOM ID & PASSWORD",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = ChampionshipGold,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = "You have joined ${tournament.title} as Team '${existingRegistration.teamName}' (UID: ${existingRegistration.playerGameUid}).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "As soon as the Admin sends the Room / Tournament ID and Password for this match, it will unlock right here in real time with one-tap Copy buttons!",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }

                        else -> {
                            // Player hasn't joined yet
                            Surface(
                                color = EsportsCardElevated,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, EsportsBorderSubtle),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "JOIN THIS TOURNAMENT TO RECEIVE ROOM ID & PASSWORD",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ChampionshipGold
                                    )
                                    Text(
                                        text = roomAccessError
                                            ?: "Join this tournament via bKash, Nagad, or Rocket. Once you join, your status changes to 'Waiting for Admin' and the Room ID & Password unlock here automatically when sent by Admin.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. PAYMENT GATEWAY CHECKOUT LAUNCHER OR REGISTRATION STATUS & RESULT SUBMISSION
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = EsportsCardSurface),
                border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (existingRegistration != null) Icons.Default.Verified else Icons.Default.Payments,
                                contentDescription = null,
                                tint = ElectricBlue
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (existingRegistration == null) {
                                    "JOIN TOURNAMENT & PAY ENTRY FEE"
                                } else {
                                    "MY REGISTRATION & PAYMENT STATUS"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (existingRegistration != null) {
                            PaymentStatusBadge(status = existingRegistration.registrationStatus)
                        }
                    }

                    // Supported Payment Gateways Pill Row (bKash, Nagad, Rocket)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "bKash" to BkashPink,
                            "Nagad" to NagadOrange,
                            "Rocket" to RocketPurple
                        ).forEach { (name, color) ->
                            Surface(
                                color = color.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, color)
                            ) {
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = color,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    if (existingRegistration == null) {
                        Text(
                            text = "Per-Team Entry Fee: ৳${tournament.entryFeeBdt} BDT • Tap below to join the tournament with bKash, Nagad, or Rocket and wait in the lobby for Admin to send the Room ID & Password.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )

                        Button(
                            onClick = onOpenPaymentCheckout,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp)
                                .testTag("open_payment_checkout_button")
                        ) {
                            Icon(Icons.Default.Payments, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Join Tournament & Pay (৳${tournament.entryFeeBdt})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Surface(
                            color = EsportsCardElevated,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Team: ${existingRegistration.teamName} • Game UID: ${existingRegistration.playerGameUid}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Order ID: ${existingRegistration.paymentOrderId} • Gateway: ${existingRegistration.paymentProvider}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                                Text(
                                    text = "Payment Status: ${existingPaymentOrder?.status ?: existingRegistration.paymentStatus} • Registration: ${existingRegistration.registrationStatus}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = paymentStatusColor(existingRegistration.registrationStatus)
                                )
                                if (existingRegistration.prizeAwardedBdt > 0L) {
                                    Text(
                                        text = "Prize Awarded: ৳${existingRegistration.prizeAwardedBdt} (Credited to Winning Wallet)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ChampionshipGold
                                    )
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = onOpenPaymentCheckout,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("manage_payment_order_button")
                        ) {
                            Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("View / Update Payment Gateway Order")
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "SUBMIT POST-MATCH RESULT (KILLS & PLACEMENT)",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonPurpleBright
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = killsInput,
                                onValueChange = { killsInput = it.filter { ch -> ch.isDigit() } },
                                label = { Text("Total Kills") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = rankInput,
                                onValueChange = { rankInput = it.filter { ch -> ch.isDigit() } },
                                label = { Text("Final Rank (#1-#100)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        OutlinedTextField(
                            value = resultProofInput,
                            onValueChange = { resultProofInput = it },
                            label = { Text("Match Summary / Scoreboard Proof Reference") },
                            placeholder = { Text("e.g., Booyah #1 with 11 Squad Kills, Slot #4") },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Button(
                            onClick = {
                                val k = killsInput.toLongOrNull() ?: 0L
                                val r = rankInput.toLongOrNull() ?: 1L
                                onSubmitResult(existingRegistration, k, r, resultProofInput)
                            },
                            enabled = existingRegistration.resultStatus != "VERIFIED_WINNER",
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue, contentColor = EsportsBlack),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("submit_match_result_button")
                        ) {
                            Icon(Icons.Default.MilitaryTech, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (existingRegistration.resultStatus == "VERIFIED_WINNER") {
                                    "Result Verified as Winner"
                                } else {
                                    "Submit Match Result (${existingRegistration.resultStatus})"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // 6. Tournament Rules & Fair Play Policy
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = EsportsCardSurface),
                border = BorderStroke(1.dp, EsportsBorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Gavel,
                            contentDescription = null,
                            tint = ChampionshipGold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "TOURNAMENT RULES & FAIR PLAY REGULATION",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = tournament.rulesText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailStatColumn(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun CredentialCopyRow(
    label: String,
    value: String,
    onCopy: () -> Unit
) {
    Surface(
        color = EsportsCardSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, EsportsBorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    color = ElectricBlue,
                    fontWeight = FontWeight.Bold
                )
            }
            OutlinedButton(
                onClick = onCopy,
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier.defaultMinSize(minHeight = 42.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ContentCopy,
                    contentDescription = "Copy $label",
                    tint = ElectricBlue,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Copy",
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricBlue
                )
            }
        }
    }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
}
