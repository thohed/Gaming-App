package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.EsportsGame
import com.example.data.EsportsNotification
import com.example.data.GameRoom
import com.example.data.MatchResultRecord
import com.example.data.PlayerProfile
import com.example.data.PlayerWallet
import com.example.data.Tournament
import com.example.data.TournamentMatch
import com.example.data.TournamentRegistration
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
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@DrawableRes
fun getGameArtworkRes(gameName: String): Int {
    val lower = gameName.lowercase()
    return when {
        lower.contains("free fire") || lower.contains("ff") -> R.drawable.img_game_freefire_1796618599645
        lower.contains("pubg") -> R.drawable.img_game_pubg_1796618601887
        lower.contains("efootball") || lower.contains("pes") -> R.drawable.img_game_efootball_1796618601887
        lower.contains("duty") || lower.contains("cod") -> R.drawable.img_game_pubg_1796618601887
        else -> R.drawable.img_esports_hero_banner_1796618598628
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeAndTournamentsScreen(
    isTournamentsDirectoryTab: Boolean,
    isAuthorizedAdmin: Boolean,
    profile: PlayerProfile?,
    wallet: PlayerWallet?,
    games: List<EsportsGame>,
    tournaments: List<Tournament>,
    myRegistrations: List<TournamentRegistration>,
    unlockedRoomsByTournament: Map<String, GameRoom>,
    scheduledMatches: List<TournamentMatch>,
    publishedResults: List<MatchResultRecord>,
    notifications: List<EsportsNotification>,
    onSelectTournament: (Tournament) -> Unit,
    onNavigateToTournamentsTab: () -> Unit,
    onNavigateToWallet: () -> Unit,
    onOpenAdminPortal: () -> Unit,
    onSignOut: () -> Unit,
    onCopiedMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedGameFilter by remember { mutableStateOf("All Games") }
    var selectedFormatFilter by remember { mutableStateOf("All Modes") }
    var selectedStatusFilter by remember { mutableStateOf("ALL") }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var selectedGameRulesModal by remember { mutableStateOf<EsportsGame?>(null) }

    val availableGameNames = remember(games, tournaments) {
        val defaultGames = listOf("Free Fire", "PUBG Mobile", "eFootball", "Call of Duty Mobile")
        val dynamicGames = (games.map { it.name } + tournaments.map { it.gameName }).distinct()
        listOf("All Games") + (defaultGames + dynamicGames).distinct()
    }

    val filteredTournaments = remember(tournaments, selectedGameFilter, selectedFormatFilter, selectedStatusFilter) {
        tournaments.filter { t ->
            val matchesGame = selectedGameFilter == "All Games" || t.gameName.equals(selectedGameFilter, ignoreCase = true)
            val matchesFormat = selectedFormatFilter == "All Modes" || t.matchType.equals(selectedFormatFilter, ignoreCase = true)
            val matchesStatus = selectedStatusFilter == "ALL" || t.status.equals(selectedStatusFilter, ignoreCase = true)
            matchesGame && matchesFormat && matchesStatus
        }
    }

    val registrationMap = remember(myRegistrations) {
        myRegistrations.associateBy { it.tournamentId }
    }

    val availableBal = wallet?.availableBalanceBdt ?: profile?.availableBalanceBdt ?: 0L
    val winningBal = wallet?.winningBalanceBdt ?: profile?.winningBalanceBdt ?: 0L

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag(if (isTournamentsDirectoryTab) "tournaments_directory_list" else "home_tournaments_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Top Brand, Wallet, Role-Gated Admin Button (Hidden for Players) & Logout Bar
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.SportsEsports,
                                contentDescription = null,
                                tint = NeonPurple,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isTournamentsDirectoryTab) "TOURNAMENTS ARENA" else "E-SPOT GAMER",
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "PLAY. COMPETE. WIN. • ${profile?.gamerTag ?: "BD Player"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricBlue,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = EsportsCardElevated,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .clickable { onNavigateToWallet() }
                                .testTag("top_wallet_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AccountBalanceWallet,
                                    contentDescription = "Wallet Balance",
                                    tint = ChampionshipGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                val totalBdt = availableBal + winningBal
                                Text(
                                    text = "৳$totalBdt",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary
                                )
                            }
                        }

                        IconButton(
                            onClick = { showNotificationsSheet = true },
                            modifier = Modifier
                                .size(40.dp)
                                .background(EsportsCardSurface, CircleShape)
                                .testTag("notifications_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = "Arena Notifications",
                                tint = ElectricBlue,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        IconButton(
                            onClick = onSignOut,
                            modifier = Modifier
                                .size(40.dp)
                                .background(EsportsCardSurface, CircleShape)
                                .testTag("top_logout_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = "Logout",
                                tint = CrimsonAlert,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // STRICT ROLE GUARD: Only verified Admins see the Admin Portal entry chip.
                // Ordinary users (PLAYER) NEVER see this bar.
                if (isAuthorizedAdmin) {
                    Surface(
                        color = CrimsonAlert.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CrimsonAlert),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenAdminPortal() }
                            .testTag("open_admin_portal_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = CrimsonAlert,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Authorized Admin Account • Open Admin Portal (Send Room ID & Pass)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary
                                )
                            }
                            Text(
                                text = "OPEN →",
                                style = MaterialTheme.typography.labelMedium,
                                color = ChampionshipGold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // 2. LIVE JOINED TOURNAMENTS & ROOM ID / PASSWORD STATUS TRACKER
        // When a player joins a room/tournament, they immediately see "Waiting for Admin to send Room ID & Pass"
        // And the exact moment the Admin sends the Room ID & Password, it appears here with Copy buttons!
        if (myRegistrations.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = EsportsCardSurface),
                    border = BorderStroke(
                        1.5.dp,
                        if (unlockedRoomsByTournament.isNotEmpty()) EmeraldSuccess else ChampionshipGold
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("my_joined_rooms_live_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (unlockedRoomsByTournament.isNotEmpty()) {
                                        Icons.Default.LockOpen
                                    } else {
                                        Icons.Default.HourglassTop
                                    },
                                    contentDescription = null,
                                    tint = if (unlockedRoomsByTournament.isNotEmpty()) EmeraldSuccess else ChampionshipGold,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "MY JOINED ROOMS & TOURNAMENT IDs (${myRegistrations.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        myRegistrations.forEach { reg ->
                            val unlockedRoom = unlockedRoomsByTournament[reg.tournamentId]
                            val matchingTournament = tournaments.firstOrNull { it.id == reg.tournamentId }
                            val isRoomReady = unlockedRoom != null &&
                                unlockedRoom.credentialsReleased &&
                                unlockedRoom.roomId.isNotBlank()

                            Surface(
                                color = if (isRoomReady) EmeraldSuccess.copy(alpha = 0.12f) else EsportsCardElevated,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (isRoomReady) EmeraldSuccess else ChampionshipGold.copy(alpha = 0.7f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${reg.tournamentCode} • ${reg.tournamentTitle}",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = TextPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "Team: ${reg.teamName} • Game UID: ${reg.playerGameUid}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = ElectricBlue
                                            )
                                        }
                                        PaymentStatusBadge(
                                            status = if (isRoomReady) "ROOM SENT" else reg.registrationStatus
                                        )
                                    }

                                    if (isRoomReady && unlockedRoom != null) {
                                        Text(
                                            text = "ADMIN SENT ROOM ID & PASSWORD — READY TO JOIN IN-GAME!",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = EmeraldSuccess,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = {
                                                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                    cb?.setPrimaryClip(ClipData.newPlainText("Room ID", unlockedRoom.roomId))
                                                    onCopiedMessage("Room ID (${unlockedRoom.roomId}) copied!")
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .defaultMinSize(minHeight = 48.dp)
                                                    .testTag("copy_home_room_id_${reg.tournamentId}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.ContentCopy,
                                                    contentDescription = "Copy Room ID",
                                                    tint = EmeraldSuccess,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "ID: ${unlockedRoom.roomId}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = EmeraldSuccess,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }

                                            OutlinedButton(
                                                onClick = {
                                                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                    cb?.setPrimaryClip(ClipData.newPlainText("Room Password", unlockedRoom.roomPassword))
                                                    onCopiedMessage("Room Password (${unlockedRoom.roomPassword}) copied!")
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .defaultMinSize(minHeight = 48.dp)
                                                    .testTag("copy_home_room_pass_${reg.tournamentId}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.ContentCopy,
                                                    contentDescription = "Copy Room Password",
                                                    tint = ElectricBlue,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "Pass: ${unlockedRoom.roomPassword}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = ElectricBlue,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    } else {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.HourglassTop,
                                                contentDescription = null,
                                                tint = ChampionshipGold,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Waiting for Admin to send Room / Tournament ID & Password. It will appear here automatically as soon as Admin sends it!",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = ChampionshipGold
                                            )
                                        }
                                    }

                                    if (matchingTournament != null) {
                                        Button(
                                            onClick = { onSelectTournament(matchingTournament) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (isRoomReady) EmeraldSuccess else NeonPurple,
                                                contentColor = if (isRoomReady) EsportsBlack else Color.White
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .defaultMinSize(minHeight = 48.dp)
                                        ) {
                                            Text(
                                                text = if (isRoomReady) "Open Match Lobby & Submit Results" else "View Waiting Room Status",
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Hero Banner & Game Showcase (On Home Tab)
        if (!isTournamentsDirectoryTab) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, Brush.horizontalGradient(listOf(NeonPurple, ElectricBlue))),
                    colors = CardDefaults.cardColors(containerColor = EsportsCardSurface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(175.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_esports_hero_banner_1796618598628),
                            contentDescription = "E-SPOT Arena Banner",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            EsportsBlack.copy(alpha = 0.92f),
                                            EsportsBlack.copy(alpha = 0.65f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(18.dp)
                                .fillMaxWidth(0.88f)
                        ) {
                            Surface(
                                color = NeonPurple.copy(alpha = 0.25f),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, NeonPurpleBright)
                            ) {
                                Text(
                                    text = "SEASON 1 • BANGLADESH PRO SERIES",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonPurpleBright,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "DAILY CUSTOM ROOMS & CASH PRIZES",
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Join any room with bKash, Nagad & Rocket. Wait in the lobby and receive the Room ID & Password live when sent by Admin.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }

        // 4. Game Showcase Cards (Free Fire, PUBG Mobile, eFootball, CODM + Admin Games)
        item {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SELECT GAME ARENA",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    if (!isTournamentsDirectoryTab) {
                        Text(
                            text = "View All Tournaments →",
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricBlue,
                            modifier = Modifier.clickable { onNavigateToTournamentsTab() }
                        )
                    } else {
                        Text(
                            text = "Tap card to filter • Info for rules",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(availableGameNames.filter { it != "All Games" }) { gameTitle ->
                        val isSelected = selectedGameFilter.equals(gameTitle, ignoreCase = true)
                        val gameObj = games.firstOrNull { it.name.equals(gameTitle, ignoreCase = true) }
                        val countForGame = tournaments.count { it.gameName.equals(gameTitle, ignoreCase = true) }

                        Card(
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) ElectricBlue else EsportsBorderSubtle
                            ),
                            colors = CardDefaults.cardColors(containerColor = EsportsCardSurface),
                            modifier = Modifier
                                .width(156.dp)
                                .clickable {
                                    selectedGameFilter = if (isSelected) "All Games" else gameTitle
                                }
                                .testTag("game_card_${gameTitle.lowercase().replace(" ", "_")}")
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(84.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = getGameArtworkRes(gameTitle)),
                                        contentDescription = gameTitle,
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
                                        color = EsportsBlack.copy(alpha = 0.78f),
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                    ) {
                                        Text(
                                            text = "$countForGame Rooms",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ElectricBlue,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = gameTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (isSelected) "ACTIVE FILTER" else "TAP TO FILTER",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSelected) ElectricBlue else TextMuted
                                        )
                                        if (gameObj != null) {
                                            Text(
                                                text = "Rules",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = NeonPurpleBright,
                                                modifier = Modifier.clickable {
                                                    selectedGameRulesModal = gameObj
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
        }

        // 5. Match Format & Status Filters Bar
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("All Modes", "Solo", "Duo", "Squad", "Clash Squad", "1v1 Arena", "TDM 4v4").forEach { mode ->
                        val selected = selectedFormatFilter == mode
                        FilterChip(
                            selected = selected,
                            onClick = { selectedFormatFilter = mode },
                            label = {
                                Text(
                                    text = mode,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonPurple.copy(alpha = 0.25f),
                                selectedLabelColor = NeonPurpleBright,
                                containerColor = EsportsCardSurface,
                                labelColor = TextSecondary
                            )
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("ALL", "OPEN", "LIVE", "COMPLETED").forEach { st ->
                            val selected = selectedStatusFilter == st
                            Surface(
                                color = if (selected) ElectricBlue.copy(alpha = 0.2f) else EsportsCardSurface,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) ElectricBlue else EsportsBorderSubtle
                                ),
                                modifier = Modifier.clickable { selectedStatusFilter = st }
                            ) {
                                Text(
                                    text = st,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) ElectricBlue else TextSecondary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = "${filteredTournaments.size} Matches",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        }

        // 6. Tournament Cards List
        if (filteredTournaments.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = EsportsCardSurface),
                    border = BorderStroke(1.dp, EsportsBorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.FilterList,
                            contentDescription = null,
                            tint = ElectricBlue,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "No Tournaments Match Filter",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Reset filters to view all active Bangladesh Season 1 tournaments.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        OutlinedButton(
                            onClick = {
                                selectedGameFilter = "All Games"
                                selectedFormatFilter = "All Modes"
                                selectedStatusFilter = "ALL"
                            },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("Reset Filters")
                        }
                    }
                }
            }
        } else {
            items(filteredTournaments, key = { it.id }) { tournament ->
                val userReg = registrationMap[tournament.id]
                val unlockedRoom = unlockedRoomsByTournament[tournament.id]
                TournamentCardItem(
                    tournament = tournament,
                    userRegistration = userReg,
                    unlockedRoom = unlockedRoom,
                    onClick = { onSelectTournament(tournament) }
                )
            }
        }

        // 7. Scheduled Matches & Published Results Section
        if (scheduledMatches.isNotEmpty() || publishedResults.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = EsportsCardSurface),
                    border = BorderStroke(1.dp, EsportsBorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.MilitaryTech,
                                contentDescription = null,
                                tint = ChampionshipGold
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "OFFICIAL MATCH SCHEDULE & VERIFIED RESULTS",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        scheduledMatches.take(3).forEach { m ->
                            Surface(
                                color = EsportsCardElevated,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "${m.tournamentTitle} • ${m.roundLabel}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = "${m.gameName} • Map: ${m.mapName} • ${m.startTimeLabel}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                    }
                                    PaymentStatusBadge(status = m.status)
                                }
                            }
                        }

                        publishedResults.take(4).forEach { r ->
                            Surface(
                                color = EsportsCardElevated,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "#${r.placementRank} ${r.teamName} (${r.kills} Kills)",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${r.tournamentTitle} • ${r.gameName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                    }
                                    Text(
                                        text = if (r.prizeWonBdt > 0L) "৳${r.prizeWonBdt}" else r.status,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (r.prizeWonBdt > 0L) ChampionshipGold else ElectricBlue
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Notifications Bottom Sheet
    if (showNotificationsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showNotificationsSheet = false },
            containerColor = EsportsCardSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "ARENA NOTIFICATIONS & ROOM ALERTS",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
                if (notifications.isEmpty()) {
                    Text(
                        text = "No broadcast alerts yet. Room ID release notifications and winner announcements appear here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    notifications.forEach { notif ->
                        Surface(
                            color = EsportsCardElevated,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, EsportsBorderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = notif.category,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ElectricBlue
                                    )
                                    Text(
                                        text = "LIVE ALERT",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeonPurpleBright
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = notif.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = notif.body,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    // Game Rules Bottom Sheet
    if (selectedGameRulesModal != null) {
        val game = selectedGameRulesModal!!
        ModalBottomSheet(
            onDismissRequest = { selectedGameRulesModal = null },
            containerColor = EsportsCardSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "${game.name.uppercase()} — OFFICIAL RULES",
                    style = MaterialTheme.typography.headlineMedium,
                    color = ElectricBlue
                )
                Text(
                    text = "Supported Modes: ${game.supportedModes}",
                    style = MaterialTheme.typography.labelMedium,
                    color = NeonPurpleBright
                )
                Surface(
                    color = EsportsCardElevated,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = game.defaultRules,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                        modifier = Modifier.padding(14.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
fun TournamentCardItem(
    tournament: Tournament,
    userRegistration: TournamentRegistration?,
    unlockedRoom: GameRoom?,
    onClick: () -> Unit
) {
    val statusColor = when (tournament.status) {
        "LIVE" -> CrimsonAlert
        "OPEN" -> EmeraldSuccess
        "COMPLETED" -> ChampionshipGold
        else -> TextMuted
    }
    val hasUnlockedRoom = unlockedRoom != null && unlockedRoom.credentialsReleased && unlockedRoom.roomId.isNotBlank()

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = EsportsCardSurface),
        border = BorderStroke(
            width = 1.dp,
            color = when {
                hasUnlockedRoom -> EmeraldSuccess
                tournament.status == "LIVE" -> CrimsonAlert.copy(alpha = 0.7f)
                else -> EsportsBorderSubtle
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("tournament_card_${tournament.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(108.dp)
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
                                colors = listOf(
                                    EsportsBlack.copy(alpha = 0.45f),
                                    EsportsCardSurface.copy(alpha = 0.95f)
                                )
                            )
                        )
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            color = EsportsBlack.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = tournament.tournamentCode,
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricBlue,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Surface(
                            color = NeonPurple.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "${tournament.gameName} • ${tournament.matchType}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Surface(
                        color = statusColor.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, statusColor)
                    ) {
                        Text(
                            text = tournament.status,
                            style = MaterialTheme.typography.labelSmall,
                            color = statusColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = tournament.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = ElectricBlue,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = tournament.startTimeLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Text(
                            text = "• Map: ${tournament.mapName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MetricBox(
                        label = "PRIZE POOL",
                        value = "৳${tournament.prizePoolBdt}",
                        accent = ChampionshipGold,
                        modifier = Modifier.weight(1f)
                    )
                    MetricBox(
                        label = "PER KILL",
                        value = "৳${tournament.perKillPrizeBdt}",
                        accent = ElectricBlue,
                        modifier = Modifier.weight(1f)
                    )
                    MetricBox(
                        label = "ENTRY / TEAM",
                        value = if (tournament.entryFeeBdt == 0L) "FREE" else "৳${tournament.entryFeeBdt}",
                        accent = NeonPurpleBright,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                val progress = if (tournament.maxTeams > 0) {
                    (tournament.registeredTeamsCount.toFloat() / tournament.maxTeams.toFloat()).coerceIn(0f, 1f)
                } else 0f

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Groups,
                            contentDescription = null,
                            tint = ElectricBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${tournament.registeredTeamsCount}/${tournament.maxTeams} Teams Joined (${tournament.teamSize}v${tournament.teamSize})",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary
                        )
                    }
                    val slotsLeft = (tournament.maxTeams - tournament.registeredTeamsCount).coerceAtLeast(0L)
                    Text(
                        text = "$slotsLeft Slots Left",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (slotsLeft <= 3L) CrimsonAlert else EmeraldSuccess
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    color = ElectricBlue,
                    trackColor = EsportsCardElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp))
                )

                if (hasUnlockedRoom && unlockedRoom != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = EmeraldSuccess.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, EmeraldSuccess),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.LockOpen,
                                    contentDescription = null,
                                    tint = EmeraldSuccess,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Room ID: ${unlockedRoom.roomId} • Pass: ${unlockedRoom.roomPassword}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = EmeraldSuccess,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                } else if (userRegistration != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = ChampionshipGold.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.HourglassTop,
                                contentDescription = null,
                                tint = ChampionshipGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Joined! Waiting for Admin to send Room ID & Password",
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampionshipGold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (userRegistration != null) {
                        val regBadgeColor = if (hasUnlockedRoom) EmeraldSuccess else paymentStatusColor(userRegistration.registrationStatus)
                        Surface(
                            color = regBadgeColor.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, regBadgeColor)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Shield,
                                    contentDescription = null,
                                    tint = regBadgeColor,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (hasUnlockedRoom) "ROOM ID READY" else "WAITING FOR ROOM ID",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = regBadgeColor
                                )
                            }
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.VpnKey,
                                contentDescription = null,
                                tint = NeonPurpleBright,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Join Key: ${tournament.joinKeyHint}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }

                    Button(
                        onClick = onClick,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = when {
                                hasUnlockedRoom -> EmeraldSuccess
                                userRegistration != null -> ElectricBlue
                                else -> NeonPurple
                            },
                            contentColor = if (userRegistration != null || hasUnlockedRoom) EsportsBlack else Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("tournament_action_btn_${tournament.id}")
                    ) {
                        Text(
                            text = when {
                                hasUnlockedRoom -> "View Room ID & Pass"
                                userRegistration != null -> "Waiting Room Status"
                                else -> "Join & Pay"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricBox(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = EsportsCardElevated,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = accent,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
