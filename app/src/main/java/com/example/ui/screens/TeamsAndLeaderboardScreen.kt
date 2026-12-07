package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PersonAdd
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.EsportsTeam
import com.example.data.GameRoom
import com.example.data.LeaderboardEntry
import com.example.data.PlayerProfile
import com.example.data.TournamentRegistration
import com.example.ui.theme.ChampionshipGold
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

@Composable
fun TeamsAndLeaderboardScreen(
    profile: PlayerProfile?,
    myTeams: List<EsportsTeam>,
    leaderboard: List<LeaderboardEntry>,
    myRegistrations: List<TournamentRegistration>,
    unlockedRoomsByTournament: Map<String, GameRoom>,
    onCreateSquad: (
        captainName: String,
        teamName: String,
        teamTag: String,
        gameName: String,
        primaryGameUid: String,
        teammateNamesInput: String
    ) -> Unit,
    onAddMember: (EsportsTeam, String, String) -> Unit,
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var activeTab by remember { mutableIntStateOf(0) } // 0 = My Teams, 1 = Leaderboard, 2 = Joined Rooms
    var showCreateSquadForm by remember { mutableStateOf(false) }

    var squadNameInput by remember { mutableStateOf("Dhaka Vipers") }
    var squadTagInput by remember { mutableStateOf("DVP") }
    var selectedGame by remember { mutableStateOf("Free Fire") }
    var captainUidInput by remember(profile) {
        mutableStateOf(profile?.freeFireUid?.ifBlank { "FF-998877" } ?: "FF-998877")
    }
    var teammatesCsvInput by remember { mutableStateOf("RifatBD, SniperSakib") }

    var invitingTeamId by remember { mutableStateOf<String?>(null) }
    var newMemberName by remember { mutableStateOf("") }
    var newMemberUid by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("teams_leaderboard_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "MY TEAMS, LEADERBOARD & JOINED ROOMS",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val tabs = listOf(
                        Triple(0, "My Teams (${myTeams.size})", Icons.Default.Groups),
                        Triple(1, "Leaderboard", Icons.Default.Leaderboard),
                        Triple(2, "Joined (${myRegistrations.size})", Icons.Default.History)
                    )
                    tabs.forEach { (idx, label, icon) ->
                        val selected = activeTab == idx
                        Surface(
                            color = if (selected) NeonPurple.copy(alpha = 0.25f) else EsportsCardSurface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (selected) NeonPurpleBright else EsportsBorderSubtle
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 46.dp)
                                .clickable { activeTab = idx }
                                .testTag("subtab_$idx")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (selected) NeonPurpleBright else TextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) NeonPurpleBright else TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        when (activeTab) {
            0 -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "CREATE & MANAGE ESPORTS TEAMS",
                            style = MaterialTheme.typography.titleSmall,
                            color = ElectricBlue,
                            fontWeight = FontWeight.Bold
                        )
                        Button(
                            onClick = { showCreateSquadForm = !showCreateSquadForm },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 44.dp)
                                .testTag("toggle_create_squad_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (showCreateSquadForm) "Close" else "New Team")
                        }
                    }
                }

                if (showCreateSquadForm) {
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
                                    text = "REGISTER NEW DUO / SQUAD ROSTER",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = NeonPurpleBright,
                                    fontWeight = FontWeight.Bold
                                )

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf("Free Fire", "PUBG Mobile", "Call of Duty Mobile", "eFootball").forEach { g ->
                                        FilterChip(
                                            selected = selectedGame == g,
                                            onClick = { selectedGame = g },
                                            label = { Text(g, style = MaterialTheme.typography.labelSmall) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = ElectricBlue.copy(alpha = 0.2f),
                                                selectedLabelColor = ElectricBlue
                                            )
                                        )
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedTextField(
                                        value = squadNameInput,
                                        onValueChange = { squadNameInput = it },
                                        label = { Text("Team Name") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1.6f)
                                            .testTag("squad_name_input")
                                    )
                                    OutlinedTextField(
                                        value = squadTagInput,
                                        onValueChange = { squadTagInput = it },
                                        label = { Text("Tag") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("squad_tag_input")
                                    )
                                }

                                OutlinedTextField(
                                    value = captainUidInput,
                                    onValueChange = { captainUidInput = it },
                                    label = { Text("Captain In-Game UID") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                OutlinedTextField(
                                    value = teammatesCsvInput,
                                    onValueChange = { teammatesCsvInput = it },
                                    label = { Text("Initial Teammates (comma-separated gamer tags)") },
                                    placeholder = { Text("e.g., RifatBD, SniperSakib, NaimFF") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Button(
                                    onClick = {
                                        onCreateSquad(
                                            profile?.gamerTag ?: "Captain",
                                            squadNameInput,
                                            squadTagInput,
                                            selectedGame,
                                            captainUidInput,
                                            teammatesCsvInput
                                        )
                                        showCreateSquadForm = false
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ElectricBlue,
                                        contentColor = EsportsBlack
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 50.dp)
                                        .testTag("confirm_create_squad_button")
                                ) {
                                    Icon(Icons.Default.GroupAdd, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Create Team & Generate Invite Code",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                if (myTeams.isEmpty()) {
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
                                    imageVector = Icons.Default.Groups,
                                    contentDescription = null,
                                    tint = ElectricBlue,
                                    modifier = Modifier.size(40.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "No Teams Created Yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Tap 'New Team' above to create a Duo or 4v4 Squad and generate a team invite code.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                } else {
                    items(myTeams, key = { it.id }) { team ->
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
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${team.teamName} [${team.teamTag}]",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = "${team.gameName} • Captain: ${team.captainName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ElectricBlue
                                        )
                                    }
                                    Surface(
                                        color = EsportsCardElevated,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, NeonPurple)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .clickable {
                                                    val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                    cb?.setPrimaryClip(ClipData.newPlainText("Team Invite Code", team.inviteCode))
                                                    onMessage("Invite Code ${team.inviteCode} copied!")
                                                }
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = team.inviteCode,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = NeonPurpleBright
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Icon(
                                                imageVector = Icons.Default.ContentCopy,
                                                contentDescription = "Copy Invite Code",
                                                tint = NeonPurpleBright,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = "ACTIVE ROSTER (${team.memberNames.size}/6):",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    team.memberNames.forEachIndexed { index, memberName ->
                                        val memberUid = team.memberGameUids.getOrNull(index) ?: "Verified Slot"
                                        Surface(
                                            color = EsportsCardElevated,
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = "#${index + 1} $memberName",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = TextPrimary
                                                )
                                                Text(
                                                    text = memberUid,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = ElectricBlue
                                                )
                                            }
                                        }
                                    }
                                }

                                if (invitingTeamId == team.id) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = newMemberName,
                                            onValueChange = { newMemberName = it },
                                            label = { Text("Gamer Tag") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = newMemberUid,
                                            onValueChange = { newMemberUid = it },
                                            label = { Text("Game UID") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { invitingTeamId = null },
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 48.dp)
                                        ) {
                                            Text("Cancel")
                                        }
                                        Button(
                                            onClick = {
                                                onAddMember(team, newMemberName.ifBlank { "SquadMember" }, newMemberUid.ifBlank { "UID-2026" })
                                                newMemberName = ""
                                                newMemberUid = ""
                                                invitingTeamId = null
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 48.dp)
                                        ) {
                                            Text("Add Player")
                                        }
                                    }
                                } else if (team.memberNames.size < 6) {
                                    OutlinedButton(
                                        onClick = { invitingTeamId = team.id },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 48.dp)
                                    ) {
                                        Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Invite / Add Player to Roster")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = EsportsCardElevated),
                        border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = null,
                                tint = ChampionshipGold,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "BANGLADESH SEASON 1 HALL OF FAME",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = ChampionshipGold,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Ranked by verified tournament wins, eliminations, and prize pool earnings.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }

                itemsIndexed(leaderboard, key = { _, item -> item.id }) { index, entry ->
                    val rankNum = index + 1
                    val rankColor = when (rankNum) {
                        1 -> ChampionshipGold
                        2 -> ElectricBlue
                        3 -> NeonPurpleBright
                        else -> TextSecondary
                    }

                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = EsportsCardSurface),
                        border = BorderStroke(1.dp, if (rankNum <= 3) rankColor.copy(alpha = 0.6f) else EsportsBorderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    color = rankColor.copy(alpha = 0.18f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, rankColor),
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = "#$rankNum",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = rankColor
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = entry.gamerTag,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${entry.gameName} • ${entry.tierBadge} • ${entry.totalWins} Wins • ${entry.totalKills} Kills",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${entry.totalPoints} PTS",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ElectricBlue
                                )
                                Text(
                                    text = "৳${entry.prizeWonBdt} Won",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChampionshipGold
                                )
                            }
                        }
                    }
                }
            }

            2 -> {
                if (myRegistrations.isEmpty()) {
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
                                    imageVector = Icons.Default.History,
                                    contentDescription = null,
                                    tint = ElectricBlue,
                                    modifier = Modifier.size(38.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "No Joined Tournaments Yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Join a tournament from the Home or Tournaments tab. Once joined, you can track your waiting status and find your Room ID & Password here as soon as the Admin sends it!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                } else {
                    items(myRegistrations, key = { it.id }) { reg ->
                        val unlockedRoom = unlockedRoomsByTournament[reg.tournamentId]
                        val isRoomReady = unlockedRoom != null &&
                            unlockedRoom.credentialsReleased &&
                            unlockedRoom.roomId.isNotBlank()
                        val regColor = if (isRoomReady) EmeraldSuccess else paymentStatusColor(reg.registrationStatus)

                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = EsportsCardSurface),
                            border = BorderStroke(1.5.dp, regColor),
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
                                    Text(
                                        text = "${reg.tournamentCode} • ${reg.tournamentTitle}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    PaymentStatusBadge(
                                        status = if (isRoomReady) "ROOM SENT" else reg.registrationStatus
                                    )
                                }
                                Text(
                                    text = "${reg.gameName} • Team: ${reg.teamName} (${reg.playerGameUid})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ElectricBlue
                                )
                                Text(
                                    text = "Entry Fee: ৳${reg.entryFeeBdt} via ${reg.paymentProvider} • Order: ${reg.paymentOrderId} (${reg.paymentStatus})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )

                                if (isRoomReady && unlockedRoom != null) {
                                    Surface(
                                        color = EmeraldSuccess.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, EmeraldSuccess),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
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
                                                    text = "ADMIN SENT ROOM ID & PASSWORD!",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = EmeraldSuccess,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                OutlinedButton(
                                                    onClick = {
                                                        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                        cb?.setPrimaryClip(ClipData.newPlainText("Room ID", unlockedRoom.roomId))
                                                        onMessage("Room ID (${unlockedRoom.roomId}) copied!")
                                                    },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .defaultMinSize(minHeight = 46.dp)
                                                ) {
                                                    Text("ID: ${unlockedRoom.roomId}", color = EmeraldSuccess)
                                                }
                                                OutlinedButton(
                                                    onClick = {
                                                        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                        cb?.setPrimaryClip(ClipData.newPlainText("Room Password", unlockedRoom.roomPassword))
                                                        onMessage("Password (${unlockedRoom.roomPassword}) copied!")
                                                    },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .defaultMinSize(minHeight = 46.dp)
                                                ) {
                                                    Text("Pass: ${unlockedRoom.roomPassword}", color = ElectricBlue)
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    Surface(
                                        color = ChampionshipGold.copy(alpha = 0.12f),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.7f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.HourglassTop,
                                                contentDescription = null,
                                                tint = ChampionshipGold,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "Waiting for Admin to send Room / Tournament ID & Password. You will find it here automatically once sent!",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = ChampionshipGold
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
    }
}
