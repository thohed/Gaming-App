package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AddCard
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.VerifiedUser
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
import com.example.data.LedgerTransaction
import com.example.data.PaymentOrder
import com.example.data.PlayerProfile
import com.example.data.PlayerWallet
import com.example.data.PrizeDistribution
import com.example.data.WithdrawalRequest
import com.example.ui.theme.BkashPink
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.CrimsonAlert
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

/**
 * PART 5 — WALLET AND PRIZE MANAGEMENT (Tab 3: Wallet)
 * Separate sections for:
 * 1. Available balance
 * 2. Winning balance
 * 3. Deposit history
 * 4. Tournament entry fee history
 * 5. Prize history
 * 6. Withdrawal history
 */
@Composable
fun PlayerWalletScreen(
    profile: PlayerProfile?,
    wallet: PlayerWallet?,
    ledgerTransactions: List<LedgerTransaction>,
    paymentOrders: List<PaymentOrder>,
    prizes: List<PrizeDistribution>,
    withdrawals: List<WithdrawalRequest>,
    onSubmitDeposit: (provider: String, senderNumber: String, trxId: String, amountBdt: Long) -> Unit,
    onSubmitWithdrawal: (provider: String, receiverNumber: String, amountBdt: Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var walletFormMode by remember { mutableStateOf("WITHDRAW") } // WITHDRAW or DEPOSIT
    var selectedProvider by remember { mutableStateOf("bKash") }
    var accountNumberInput by remember(profile) {
        mutableStateOf(profile?.phone?.ifBlank { "01700000000" } ?: "01700000000")
    }
    var amountInput by remember { mutableStateOf("100") }
    var trxIdInput by remember(selectedProvider) {
        val prefix = when (selectedProvider) {
            "Nagad" -> "NGD"
            "Rocket" -> "RKT"
            else -> "BKH"
        }
        mutableStateOf("$prefix-8839201")
    }

    // History section tab:
    // 0 = Deposit History | 1 = Entry Fee History | 2 = Prize History | 3 = Withdrawal History
    var selectedHistoryTab by remember { mutableIntStateOf(0) }

    val availableBalanceBdt = wallet?.availableBalanceBdt ?: profile?.availableBalanceBdt ?: 0L
    val winningBalanceBdt = wallet?.winningBalanceBdt ?: profile?.winningBalanceBdt ?: 0L

    val depositHistory = remember(ledgerTransactions) {
        ledgerTransactions.filter { it.category == "DEPOSIT" }
    }
    val entryFeeHistory = remember(ledgerTransactions, paymentOrders) {
        ledgerTransactions.filter { it.category == "ENTRY_FEE" || it.category == "REFUND" }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("player_wallet_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "PLAYER WALLET & PRIZE PAYOUTS",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            Text(
                text = "Separate Available & Winning Balances • Server-Verified bKash, Nagad & Rocket Ledger",
                style = MaterialTheme.typography.bodySmall,
                color = ElectricBlue
            )
        }

        // 1 & 2. Available Balance & Winning Balance Cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = EsportsCardSurface),
                    border = BorderStroke(1.5.dp, ElectricBlue),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "AVAILABLE BALANCE",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricBlue
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "৳$availableBalanceBdt",
                            style = MaterialTheme.typography.headlineLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Verified Deposit Funds",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = EsportsCardSurface),
                    border = BorderStroke(1.5.dp, ChampionshipGold),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "WINNING BALANCE",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampionshipGold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "৳$winningBalanceBdt",
                            style = MaterialTheme.typography.headlineLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Withdrawable Prize Pool",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        // Prize Withdrawal & Deposit Request Card (bKash / Nagad / Rocket)
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = EsportsCardSurface),
                border = BorderStroke(1.dp, EsportsBorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { walletFormMode = "WITHDRAW" },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (walletFormMode == "WITHDRAW") ChampionshipGold else EsportsCardElevated,
                                contentColor = if (walletFormMode == "WITHDRAW") EsportsBlack else Color.White
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.Default.EmojiEvents, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Withdraw", style = MaterialTheme.typography.labelLarge)
                        }
                        Button(
                            onClick = { walletFormMode = "DEPOSIT" },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (walletFormMode == "DEPOSIT") NeonPurple else EsportsCardElevated,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.Default.AddCard, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Deposit", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    // 3 Bangladesh Payment Gateways (bKash | Nagad | Rocket)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "bKash" to BkashPink,
                            "Nagad" to NagadOrange,
                            "Rocket" to RocketPurple
                        ).forEach { (provider, color) ->
                            val selected = selectedProvider == provider
                            Surface(
                                color = if (selected) color.copy(alpha = 0.22f) else EsportsCardElevated,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (selected) color else EsportsBorderSubtle),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 44.dp)
                                    .clickable { selectedProvider = provider }
                            ) {
                                Text(
                                    text = provider,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (selected) color else TextSecondary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        color = EsportsCardElevated,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (walletFormMode == "WITHDRAW") {
                                "Withdrawal Verification Policy: Submit your $selectedProvider personal receiving number and amount (Min ৳50). Admin reviews the request, executes payout, and records a verified Payout Reference ID before marking PAID_VERIFIED."
                            } else {
                                "Deposit Verification Policy: Submit your $selectedProvider sender number and Transaction ID (TrxID). Available balance updates only after backend/admin verification."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(12.dp)
                        )
                    }

                    OutlinedTextField(
                        value = accountNumberInput,
                        onValueChange = { accountNumberInput = it },
                        label = {
                            Text(
                                if (walletFormMode == "WITHDRAW") "$selectedProvider Receiving Mobile Account"
                                else "$selectedProvider Sender Mobile Account"
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wallet_phone_input")
                    )

                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { amountInput = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Amount in BDT (৳)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wallet_amount_input")
                    )

                    if (walletFormMode == "DEPOSIT") {
                        OutlinedTextField(
                            value = trxIdInput,
                            onValueChange = { trxIdInput = it },
                            label = { Text("$selectedProvider Transaction ID (TrxID)") },
                            placeholder = { Text("e.g., BKH8839201 / NGD774411 / RKT552299") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("wallet_trx_input")
                        )
                    }

                    Button(
                        onClick = {
                            val amt = amountInput.toLongOrNull() ?: 0L
                            if (walletFormMode == "DEPOSIT") {
                                onSubmitDeposit(selectedProvider, accountNumberInput, trxIdInput, amt)
                            } else {
                                onSubmitWithdrawal(selectedProvider, accountNumberInput, amt)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (walletFormMode == "DEPOSIT") NeonPurple else ChampionshipGold,
                            contentColor = if (walletFormMode == "DEPOSIT") Color.White else EsportsBlack
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 50.dp)
                            .testTag("submit_wallet_request_button")
                    ) {
                        Text(
                            text = if (walletFormMode == "DEPOSIT") {
                                "Submit $selectedProvider Deposit (৳$amountInput)"
                            } else {
                                "Request Prize Withdrawal (৳$amountInput)"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Separate 4 History Sections Selector
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                        contentDescription = null,
                        tint = ElectricBlue
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "FINANCIAL LEDGER & PAYOUT HISTORIES",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val historyTabs = listOf(
                        0 to "Deposit History (${depositHistory.size})",
                        1 to "Entry Fee History (${entryFeeHistory.size})",
                        2 to "Prize History (${prizes.size})",
                        3 to "Withdrawal History (${withdrawals.size})"
                    )
                    historyTabs.forEach { (idx, label) ->
                        FilterChip(
                            selected = selectedHistoryTab == idx,
                            onClick = { selectedHistoryTab = idx },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonPurple.copy(alpha = 0.25f),
                                selectedLabelColor = NeonPurpleBright
                            ),
                            modifier = Modifier.testTag("wallet_history_tab_$idx")
                        )
                    }
                }
            }
        }

        when (selectedHistoryTab) {
            0 -> {
                if (depositHistory.isEmpty()) {
                    item {
                        EmptyHistoryCard("No Deposit History yet. Verified bKash, Nagad, and Rocket deposits appear here.")
                    }
                } else {
                    items(depositHistory, key = { it.id }) { tx ->
                        LedgerTransactionCard(tx)
                    }
                }
            }
            1 -> {
                if (entryFeeHistory.isEmpty() && paymentOrders.isEmpty()) {
                    item {
                        EmptyHistoryCard("No Tournament Entry Fee payments yet. Join a tournament to create a bKash, Nagad, or Rocket payment order.")
                    }
                } else {
                    items(paymentOrders, key = { it.id }) { order ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = EsportsCardSurface),
                            border = BorderStroke(1.dp, EsportsBorderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${order.tournamentName} (${order.tournamentCode})",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${order.provider} • Ref: ${order.transactionRef} • TrxID: ${order.providerTrxId.ifBlank { "Pending" }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                    Text(
                                        text = "Team: ${order.teamName} • Payer: ${order.payerAccount}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ElectricBlue
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "৳${order.amountBdt}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = ElectricBlue,
                                        fontWeight = FontWeight.Bold
                                    )
                                    PaymentStatusBadge(status = order.status)
                                }
                            }
                        }
                    }
                }
            }
            2 -> {
                if (prizes.isEmpty()) {
                    item {
                        EmptyHistoryCard("No Tournament Prizes awarded yet. Verified match placements and kill bonuses credited to your Winning Balance appear here.")
                    }
                } else {
                    items(prizes, key = { it.id }) { prize ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = EsportsCardSurface),
                            border = BorderStroke(1.dp, ChampionshipGold.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${prize.tournamentTitle} • Rank #${prize.placementRank}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Team: ${prize.teamName} • Eliminations: ${prize.killsCount} Kills",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "+৳${prize.prizeAmountBdt}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = ChampionshipGold,
                                        fontWeight = FontWeight.Bold
                                    )
                                    PaymentStatusBadge(status = "APPROVED")
                                }
                            }
                        }
                    }
                }
            }
            3 -> {
                if (withdrawals.isEmpty()) {
                    item {
                        EmptyHistoryCard("No Prize Withdrawal requests yet. Request a payout from your Winning Balance via bKash, Nagad, or Rocket.")
                    }
                } else {
                    items(withdrawals, key = { it.id }) { wd ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = EsportsCardSurface),
                            border = BorderStroke(1.dp, EsportsBorderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${wd.provider} Payout → ${wd.receiverNumber}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (wd.payoutTrxRef.isNotBlank()) {
                                            "Verified Payout Ref: ${wd.payoutTrxRef}"
                                        } else {
                                            "Payout Ref: Awaiting Admin Verification"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ElectricBlue
                                    )
                                    if (wd.adminNote.isNotBlank()) {
                                        Text(
                                            text = wd.adminNote,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "৳${wd.amountBdt}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = ChampionshipGold,
                                        fontWeight = FontWeight.Bold
                                    )
                                    PaymentStatusBadge(status = wd.status)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Tab 4: Player Profile & Official Game UIDs Screen
 */
@Composable
fun PlayerProfileScreen(
    profile: PlayerProfile?,
    verifiedRole: String,
    isAuthorizedAdmin: Boolean,
    onSaveProfile: (
        gamerTag: String,
        phone: String,
        freeFireUid: String,
        pubgUid: String,
        efootballUid: String,
        codmUid: String
    ) -> Unit,
    onOpenAdminPortal: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var gamerTagInput by remember(profile) { mutableStateOf(profile?.gamerTag.orEmpty()) }
    var phoneInput by remember(profile) { mutableStateOf(profile?.phone.orEmpty()) }
    var ffUidInput by remember(profile) { mutableStateOf(profile?.freeFireUid.orEmpty()) }
    var pubgUidInput by remember(profile) { mutableStateOf(profile?.pubgUid.orEmpty()) }
    var efbUidInput by remember(profile) { mutableStateOf(profile?.efootballUid.orEmpty()) }
    var codmUidInput by remember(profile) { mutableStateOf(profile?.codmUid.orEmpty()) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("player_profile_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "PLAYER PROFILE & GAME UIDs",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Role: $verifiedRole • ${profile?.email ?: ""}",
                        style = MaterialTheme.typography.bodySmall,
                        color = ElectricBlue
                    )
                }
                Button(
                    onClick = onSignOut,
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonAlert),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 46.dp)
                        .testTag("sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = "Logout",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Logout", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // Strict Role Guard: Only authorized Admins see the Admin Portal entry button;
        // Ordinary PLAYER users NEVER see any Admin links.
        if (isAuthorizedAdmin) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = EsportsCardSurface),
                    border = BorderStroke(1.5.dp, CrimsonAlert),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.AdminPanelSettings,
                                contentDescription = null,
                                tint = CrimsonAlert
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "AUTHORIZED ADMIN ACCOUNT ($verifiedRole)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "You have verified administrative privileges to send Room IDs & Passwords and approve registrations.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                        Button(
                            onClick = onOpenAdminPortal,
                            colors = ButtonDefaults.buttonColors(containerColor = CrimsonAlert),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("profile_open_admin_portal_button")
                        ) {
                            Icon(Icons.Default.AdminPanelSettings, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Open Admin Command Portal", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = EsportsCardSurface),
                border = BorderStroke(1.dp, EsportsBorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.VerifiedUser,
                            contentDescription = null,
                            tint = EmeraldSuccess
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "VERIFIED BANGLADESH PLAYER IDENTITY",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CareerStatPill("MATCHES", "${profile?.matchesPlayed ?: 0L}", Modifier.weight(1f))
                        CareerStatPill("TOTAL KILLS", "${profile?.totalKills ?: 0L}", Modifier.weight(1f))
                        CareerStatPill("WINS", "${profile?.totalWins ?: 0L}", Modifier.weight(1f))
                    }

                    OutlinedTextField(
                        value = gamerTagInput,
                        onValueChange = { gamerTagInput = it },
                        label = { Text("E-SPOT Gamer Tag / Display Name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_gamer_tag_input")
                    )

                    OutlinedTextField(
                        value = phoneInput,
                        onValueChange = { phoneInput = it },
                        label = { Text("Bangladesh Phone Number (bKash/Nagad/Rocket)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = ffUidInput,
                        onValueChange = { ffUidInput = it },
                        label = { Text("Free Fire Game UID") },
                        placeholder = { Text("e.g., 2849102938") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_ff_uid_input")
                    )

                    OutlinedTextField(
                        value = pubgUidInput,
                        onValueChange = { pubgUidInput = it },
                        label = { Text("PUBG Mobile Character ID") },
                        placeholder = { Text("e.g., 5129384756") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = efbUidInput,
                        onValueChange = { efbUidInput = it },
                        label = { Text("eFootball Owner ID") },
                        placeholder = { Text("e.g., 998-112-334") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = codmUidInput,
                        onValueChange = { codmUidInput = it },
                        label = { Text("Call of Duty Mobile UID") },
                        placeholder = { Text("e.g., 67429182736") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            onSaveProfile(
                                gamerTagInput,
                                phoneInput,
                                ffUidInput,
                                pubgUidInput,
                                efbUidInput,
                                codmUidInput
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 50.dp)
                            .testTag("save_profile_button")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Save Player Profile & Game UIDs",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LedgerTransactionCard(tx: LedgerTransaction) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = EsportsCardSurface),
        border = BorderStroke(1.dp, EsportsBorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${tx.category} • ${tx.provider}",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = tx.title,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Text(
                    text = "Ref: ${tx.referenceId}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricBlue
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "৳${tx.amountBdt}",
                    style = MaterialTheme.typography.titleMedium,
                    color = ElectricBlue,
                    fontWeight = FontWeight.Bold
                )
                PaymentStatusBadge(status = tx.status)
            }
        }
    }
}

@Composable
private fun EmptyHistoryCard(message: String) {
    Surface(
        color = EsportsCardSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, EsportsBorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Composable
private fun CareerStatPill(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = EsportsCardElevated,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, EsportsBorderSubtle),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text(text = value, style = MaterialTheme.typography.titleMedium, color = ElectricBlue, fontWeight = FontWeight.Bold)
        }
    }
}
