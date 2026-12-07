package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.EsportsTeam
import com.example.data.PaymentGatewayRegistry
import com.example.data.PaymentOrder
import com.example.data.PaymentProviderConfig
import com.example.data.PlayerProfile
import com.example.data.Tournament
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
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun PaymentCheckoutScreen(
    tournament: Tournament,
    profile: PlayerProfile?,
    myTeams: List<EsportsTeam>,
    providerConfigs: List<PaymentProviderConfig>,
    existingOrder: PaymentOrder?,
    onBack: () -> Unit,
    onCreateOrder: (
        teamName: String,
        playerGameUid: String,
        providerId: String,
        payerAccount: String,
        joinKeyEntered: String,
        config: PaymentProviderConfig?,
        initialProviderTrxId: String
    ) -> Unit,
    onSubmitGatewayTrx: (
        orderId: String,
        registrationId: String,
        payerAccount: String,
        providerTrxId: String
    ) -> Unit,
    onCancelOrder: (orderId: String, registrationId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val defaultGameUid = remember(profile, tournament.gameName) {
        val g = tournament.gameName.lowercase()
        when {
            g.contains("free fire") -> profile?.freeFireUid.orEmpty()
            g.contains("pubg") -> profile?.pubgUid.orEmpty()
            g.contains("efootball") -> profile?.efootballUid.orEmpty()
            g.contains("duty") || g.contains("cod") -> profile?.codmUid.orEmpty()
            else -> profile?.freeFireUid.orEmpty()
        }
    }

    var teamNameInput by remember(existingOrder, profile, myTeams) {
        mutableStateOf(
            existingOrder?.teamName?.ifBlank { null }
                ?: myTeams.firstOrNull()?.teamName
                ?: profile?.gamerTag?.ifBlank { "Dhaka Squad" }
                ?: "Dhaka Squad"
        )
    }
    var playerGameUidInput by remember(defaultGameUid) {
        mutableStateOf(defaultGameUid.ifBlank { "UID-998877" })
    }
    var joinKeyInput by remember(tournament.joinKeyHint) {
        mutableStateOf(tournament.joinKeyHint.removePrefix("Join Key:").trim().ifBlank { "ESP-JOIN-101" })
    }
    var selectedProviderId by remember(existingOrder) {
        mutableStateOf(existingOrder?.provider?.ifBlank { "bKash" } ?: "bKash")
    }
    var payerAccountInput by remember(existingOrder, profile) {
        mutableStateOf(
            existingOrder?.payerAccount?.ifBlank { null }
                ?: profile?.phone?.ifBlank { "01700000000" }
                ?: "01700000000"
        )
    }
    var providerTrxIdInput by remember(existingOrder, selectedProviderId) {
        val prefix = when (selectedProviderId) {
            "Nagad" -> "NGD"
            "Rocket" -> "RKT"
            else -> "BKH"
        }
        mutableStateOf(
            existingOrder?.providerTrxId?.ifBlank { "$prefix-99112233" }
                ?: "$prefix-99112233"
        )
    }

    val providerConfigMap = remember(providerConfigs) {
        providerConfigs.associateBy { it.providerId }
    }
    val activeAdapter = remember(selectedProviderId) {
        PaymentGatewayRegistry.getAdapter(selectedProviderId)
    }
    val activeConfig = providerConfigMap[selectedProviderId]
    val sessionDescriptor = remember(activeAdapter, activeConfig) {
        activeAdapter.buildSessionDescriptor(activeConfig)
    }

    val currentStatus = existingOrder?.status ?: "Created"

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("payment_checkout_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Top Checkout Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(44.dp)
                        .background(EsportsCardSurface, RoundedCornerShape(12.dp))
                        .testTag("payment_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Tournament",
                        tint = TextPrimary
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "BANGLADESH PAYMENT GATEWAY CHECKOUT",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricBlue
                    )
                    Text(
                        text = "Join Tournament & Pay Entry Fee",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                }
            }
        }

        // 2. Order Summary Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = EsportsCardSurface),
                border = BorderStroke(
                    1.5.dp,
                    Brush.horizontalGradient(listOf(NeonPurple, ElectricBlue))
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Payments,
                                contentDescription = null,
                                tint = ElectricBlue,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "TOURNAMENT PAYMENT SUMMARY",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        PaymentStatusBadge(status = currentStatus)
                    }

                    HorizontalDivider(color = EsportsBorderSubtle)

                    SummaryItemRow(label = "Tournament Name", value = tournament.title)
                    SummaryItemRow(
                        label = "Tournament ID",
                        value = "${tournament.tournamentCode} (${tournament.id})"
                    )
                    SummaryItemRow(
                        label = "Team Name",
                        value = teamNameInput.ifBlank { "Dhaka Squad" }
                    )
                    SummaryItemRow(
                        label = "Game & Match Format",
                        value = "${tournament.gameName} • ${tournament.matchType} (${tournament.teamSize}v${tournament.teamSize})"
                    )
                    SummaryItemRow(
                        label = "Entry Fee (Per Team)",
                        value = "৳${tournament.entryFeeBdt} BDT"
                    )
                    SummaryItemRow(
                        label = "Selected Gateway",
                        value = sessionDescriptor.displayName
                    )
                    if (existingOrder != null) {
                        SummaryItemRow(
                            label = "Order Reference",
                            value = existingOrder.transactionRef
                        )
                        SummaryItemRow(
                            label = "Idempotency Key",
                            value = existingOrder.idempotencyKey
                        )
                    }

                    HorizontalDivider(color = EsportsBorderSubtle)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "TOTAL PAYABLE AMOUNT",
                                style = MaterialTheme.typography.labelMedium,
                                color = ElectricBlue
                            )
                            Text(
                                text = "Zero hidden fees • Server-verified BDT settlement",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Text(
                            text = "৳${tournament.entryFeeBdt}",
                            style = MaterialTheme.typography.headlineLarge,
                            color = ChampionshipGold,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // 3. Transaction Status Lifecycle Tracker
        item {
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
                    Text(
                        text = "TRANSACTION STATUS LIFECYCLE",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val allStatuses = listOf(
                            "Created",
                            "Pending",
                            "Processing",
                            "Successful"
                        )
                        allStatuses.forEach { step ->
                            val isActive = currentStatus.equals(step, ignoreCase = true)
                            val color = paymentStatusColor(step)
                            Surface(
                                color = if (isActive) color.copy(alpha = 0.22f) else EsportsCardElevated,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (isActive) color else EsportsBorderSubtle
                                )
                            ) {
                                Text(
                                    text = step,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isActive) color else TextMuted,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                    if (currentStatus in listOf("Failed", "Cancelled", "Refunded")) {
                        Surface(
                            color = CrimsonAlert.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, CrimsonAlert),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Current Transaction State: $currentStatus",
                                style = MaterialTheme.typography.labelMedium,
                                color = CrimsonAlert,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        }

        // 4. Modular Bangladesh Payment Method Selector (1. bKash | 2. Nagad | 3. Rocket)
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
                    Text(
                        text = "SELECT BANGLADESH PAYMENT GATEWAY",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )

                    PaymentGatewayRegistry.allAdapters.forEach { adapter ->
                        val cfg = providerConfigMap[adapter.providerId]
                        val desc = adapter.buildSessionDescriptor(cfg)
                        val isSelected = selectedProviderId == adapter.providerId
                        val brandColor = when (adapter.providerId) {
                            "bKash" -> BkashPink
                            "Nagad" -> NagadOrange
                            else -> RocketPurple
                        }

                        Surface(
                            color = if (isSelected) brandColor.copy(alpha = 0.15f) else EsportsCardElevated,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) brandColor else EsportsBorderSubtle
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = existingOrder == null) {
                                    selectedProviderId = adapter.providerId
                                }
                                .testTag("gateway_option_${adapter.providerId.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .background(brandColor, CircleShape)
                                    ) {
                                        Text(
                                            text = adapter.badgeCode,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = adapter.providerId,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = TextPrimary,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Surface(
                                                color = EsportsBlack.copy(alpha = 0.7f),
                                                shape = RoundedCornerShape(6.dp),
                                                border = BorderStroke(1.dp, brandColor.copy(alpha = 0.6f))
                                            ) {
                                                Text(
                                                    text = desc.merchantStatus.replace("_", " "),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = brandColor,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = desc.officialApiName,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                        Text(
                                            text = "Endpoint: ${desc.serverCreateEndpointPath}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ElectricBlue
                                        )
                                    }
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "Selected",
                                        tint = brandColor
                                    )
                                }
                            }
                        }
                    }

                    // Official API & Merchant Configuration Banner
                    Surface(
                        color = EsportsCardElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = ElectricBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "${sessionDescriptor.displayName} (${sessionDescriptor.environmentMode})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ElectricBlue
                                )
                                Text(
                                    text = sessionDescriptor.paymentInstructionText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                                Text(
                                    text = "Docs: ${sessionDescriptor.officialDocumentationRef}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonPurpleBright
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Join Tournament & Create Order OR Manage Active Order
        item {
            if (existingOrder == null) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = EsportsCardSurface),
                    border = BorderStroke(1.dp, NeonPurple),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "TEAM DETAILS & PAYMENT SUBMISSION",
                            style = MaterialTheme.typography.titleSmall,
                            color = NeonPurpleBright,
                            fontWeight = FontWeight.Bold
                        )

                        if (myTeams.isNotEmpty()) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                myTeams.take(3).forEach { squad ->
                                    FilterChip(
                                        selected = teamNameInput == squad.teamName,
                                        onClick = { teamNameInput = squad.teamName },
                                        label = { Text("${squad.teamName} [${squad.teamTag}]") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = NeonPurple.copy(alpha = 0.25f),
                                            selectedLabelColor = NeonPurpleBright
                                        )
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = teamNameInput,
                            onValueChange = { teamNameInput = it },
                            label = { Text("Team / Squad Name") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_team_name_input")
                        )

                        OutlinedTextField(
                            value = playerGameUidInput,
                            onValueChange = { playerGameUidInput = it },
                            label = { Text("${tournament.gameName} In-Game UID") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_game_uid_input")
                        )

                        OutlinedTextField(
                            value = joinKeyInput,
                            onValueChange = { joinKeyInput = it },
                            label = { Text("Tournament Join Key (${tournament.joinKeyHint})") },
                            leadingIcon = { Icon(Icons.Default.VpnKey, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_join_key_input")
                        )

                        OutlinedTextField(
                            value = payerAccountInput,
                            onValueChange = { payerAccountInput = it },
                            label = { Text("$selectedProviderId Payer Mobile Account Number") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_payer_account_input")
                        )

                        OutlinedTextField(
                            value = providerTrxIdInput,
                            onValueChange = { providerTrxIdInput = it },
                            label = { Text("$selectedProviderId Transaction ID (TrxID)") },
                            placeholder = { Text("e.g., BKH-99112233") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_initial_trx_input")
                        )

                        Button(
                            onClick = {
                                onCreateOrder(
                                    teamNameInput,
                                    playerGameUidInput,
                                    selectedProviderId,
                                    payerAccountInput,
                                    joinKeyInput,
                                    activeConfig,
                                    providerTrxIdInput
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp)
                                .testTag("create_payment_order_button")
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Join Tournament & Submit $selectedProviderId (৳${tournament.entryFeeBdt})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            } else {
                // Step 2: Order Created -> Waiting for Admin Room ID & Password or Update TrxID
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = EsportsCardSurface),
                    border = BorderStroke(1.dp, ElectricBlue),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (existingOrder.status == "Successful") {
                                    Icons.Default.VerifiedUser
                                } else {
                                    Icons.Default.HourglassTop
                                },
                                contentDescription = null,
                                tint = if (existingOrder.status == "Successful") EmeraldSuccess else ChampionshipGold
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (existingOrder.status == "Successful") {
                                    "PAYMENT VERIFIED & ROOM UNLOCKED"
                                } else {
                                    "JOINED! WAITING FOR ADMIN TO SEND ROOM ID & PASSWORD"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = if (existingOrder.status == "Successful") EmeraldSuccess else ChampionshipGold,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Text(
                            text = "Order ${existingOrder.transactionRef} is recorded in '${existingOrder.status}' status. As soon as the Admin sends the Room ID & Password for ${tournament.title}, it will appear automatically on your Tournament & Home screen!",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )

                        Button(
                            onClick = onBack,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldSuccess,
                                contentColor = EsportsBlack
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 50.dp)
                                .testTag("return_to_waiting_room_button")
                        ) {
                            Text(
                                text = "Return to Tournament Waiting Room",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        OutlinedTextField(
                            value = payerAccountInput,
                            onValueChange = { payerAccountInput = it },
                            enabled = existingOrder.status in listOf("Created", "Pending", "Processing"),
                            label = { Text("${existingOrder.provider} Payer Account Number") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = providerTrxIdInput,
                            onValueChange = { providerTrxIdInput = it },
                            enabled = existingOrder.status in listOf("Created", "Pending", "Processing"),
                            label = { Text("${existingOrder.provider} Transaction ID / Payment Ref ID") },
                            placeholder = { Text("e.g., BKH99112233 / NGD774411 / RKT552299") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("checkout_provider_trx_input")
                        )

                        if (existingOrder.status in listOf("Created", "Pending", "Processing")) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        onCancelOrder(existingOrder.orderId, existingOrder.registrationId)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("cancel_payment_order_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Cancel,
                                        contentDescription = null,
                                        tint = CrimsonAlert,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Cancel", color = CrimsonAlert)
                                }

                                Button(
                                    onClick = {
                                        onSubmitGatewayTrx(
                                            existingOrder.orderId,
                                            existingOrder.registrationId,
                                            payerAccountInput,
                                            providerTrxIdInput
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ElectricBlue,
                                        contentColor = EsportsBlack
                                    ),
                                    modifier = Modifier
                                        .weight(1.4f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("submit_gateway_trx_button")
                                ) {
                                    Icon(Icons.Default.Security, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Update TrxID",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        } else if (existingOrder.status == "Successful") {
                            Surface(
                                color = EmeraldSuccess.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, EmeraldSuccess),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "PAYMENT VERIFIED (${existingOrder.verificationMethod}): Your registration is APPROVED and private Game Room ID & Password access is unlocked!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = EmeraldSuccess,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryItemRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun PaymentStatusBadge(status: String) {
    val color = paymentStatusColor(status)
    Surface(
        color = color.copy(alpha = 0.18f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, color)
    ) {
        Text(
            text = status.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

fun paymentStatusColor(status: String): Color {
    return when (status) {
        "Successful", "APPROVED", "PAID_VERIFIED", "ROOM SENT" -> EmeraldSuccess
        "Processing", "APPROVED_PROCESSING" -> ElectricBlue
        "Pending", "Created", "PENDING_PAYMENT", "PENDING_REVIEW" -> ChampionshipGold
        "Failed", "Cancelled", "Refunded", "REJECTED" -> CrimsonAlert
        else -> TextSecondary
    }
}
