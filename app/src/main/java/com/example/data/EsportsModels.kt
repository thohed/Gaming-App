package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class PlayerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val gamerTag: String = "",
    val email: String = "",
    val phone: String = "",
    val role: String = "PLAYER",
    val freeFireUid: String = "",
    val pubgUid: String = "",
    val efootballUid: String = "",
    val codmUid: String = "",
    val availableBalanceBdt: Long = 0L,
    val winningBalanceBdt: Long = 0L,
    val matchesPlayed: Long = 0L,
    val totalKills: Long = 0L,
    val totalWins: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EsportsGame(
    @DocumentId val id: String = "",
    val organizerId: String = "",
    val name: String = "",
    val code: String = "",
    val supportedModes: String = "",
    val defaultRules: String = "",
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Tournament(
    @DocumentId val id: String = "",
    val organizerId: String = "",
    val tournamentCode: String = "",
    val title: String = "",
    val gameName: String = "",
    val matchType: String = "",
    val mapName: String = "",
    val teamSize: Long = 1L,
    val entryFeeBdt: Long = 0L,
    val prizePoolBdt: Long = 0L,
    val perKillPrizeBdt: Long = 0L,
    val maxTeams: Long = 48L,
    val registeredTeamsCount: Long = 0L,
    val startTimeLabel: String = "",
    val startTimeEpochMillis: Long = 0L,
    val status: String = "OPEN",
    val rulesText: String = "",
    val joinKeyHint: String = "",
    val winnerName: String = "",
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GameRoom(
    @DocumentId val id: String = "",
    val tournamentId: String = "",
    val organizerId: String = "",
    val joinKey: String = "",
    val roomId: String = "",
    val roomPassword: String = "",
    val releaseTimeEpochMillis: Long = 0L,
    val credentialsReleased: Boolean = false,
    val approvedParticipantUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EsportsTeam(
    @DocumentId val id: String = "",
    val captainId: String = "",
    val captainName: String = "",
    val teamName: String = "",
    val teamTag: String = "",
    val gameName: String = "",
    val inviteCode: String = "",
    val memberNames: List<String> = emptyList(),
    val memberGameUids: List<String> = emptyList(),
    val memberUids: List<String> = emptyList(),
    val totalWins: Long = 0L,
    val totalEarningsBdt: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TournamentRegistration(
    @DocumentId val id: String = "",
    val userId: String = "",
    val organizerId: String = "",
    val tournamentId: String = "",
    val tournamentCode: String = "",
    val tournamentTitle: String = "",
    val gameName: String = "",
    val teamName: String = "",
    val playerGameUid: String = "",
    val entryFeeBdt: Long = 0L,
    val paymentOrderId: String = "",
    val paymentProvider: String = "bKash",
    val paymentStatus: String = "Pending",
    val registrationStatus: String = "PENDING_PAYMENT",
    val joinKeyEntered: String = "",
    val claimedKills: Long = 0L,
    val claimedRank: Long = 0L,
    val resultNote: String = "",
    val resultStatus: String = "NOT_SUBMITTED",
    val prizeAwardedBdt: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentOrder(
    @DocumentId val id: String = "",
    val orderId: String = "",
    val transactionRef: String = "",
    val idempotencyKey: String = "",
    val userId: String = "",
    val playerName: String = "",
    val teamName: String = "",
    val tournamentId: String = "",
    val tournamentCode: String = "",
    val tournamentName: String = "",
    val registrationId: String = "",
    val provider: String = "bKash",
    val amountBdt: Long = 0L,
    val currency: String = "BDT",
    val payerAccount: String = "",
    val providerTrxId: String = "",
    val status: String = "Pending",
    val verificationMethod: String = "SERVER_TO_SERVER_PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentProviderConfig(
    @DocumentId val id: String = "",
    val providerId: String = "bKash",
    val displayName: String = "",
    val apiDocumentation: String = "",
    val merchantStatus: String = "PENDING_CONFIGURATION",
    val environmentMode: String = "SANDBOX",
    val merchantDisplayNumber: String = "",
    val enabled: Boolean = true,
    val visibility: String = "PUBLIC",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlayerWallet(
    @DocumentId val id: String = "",
    val userId: String = "",
    val gamerTag: String = "",
    val availableBalanceBdt: Long = 0L,
    val winningBalanceBdt: Long = 0L,
    val totalDepositedBdt: Long = 0L,
    val totalEntryFeesBdt: Long = 0L,
    val totalPrizesWonBdt: Long = 0L,
    val totalWithdrawnBdt: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LedgerTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val gamerTag: String = "",
    val category: String = "DEPOSIT", // DEPOSIT, ENTRY_FEE, PRIZE, WITHDRAWAL, REFUND
    val provider: String = "bKash",
    val referenceId: String = "",
    val title: String = "",
    val amountBdt: Long = 0L,
    val status: String = "Pending",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WithdrawalRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val gamerTag: String = "",
    val provider: String = "bKash",
    val receiverNumber: String = "",
    val amountBdt: Long = 0L,
    val status: String = "PENDING_REVIEW", // PENDING_REVIEW, APPROVED_PROCESSING, PAID_VERIFIED, REJECTED
    val payoutTrxRef: String = "",
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PrizeDistribution(
    @DocumentId val id: String = "",
    val userId: String = "",
    val gamerTag: String = "",
    val teamName: String = "",
    val tournamentId: String = "",
    val tournamentTitle: String = "",
    val placementRank: Long = 1L,
    val killsCount: Long = 0L,
    val prizeAmountBdt: Long = 0L,
    val approvedByAdminId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TournamentMatch(
    @DocumentId val id: String = "",
    val tournamentId: String = "",
    val tournamentTitle: String = "",
    val gameName: String = "",
    val roundLabel: String = "",
    val mapName: String = "",
    val startTimeLabel: String = "",
    val status: String = "SCHEDULED",
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MatchResultRecord(
    @DocumentId val id: String = "",
    val tournamentId: String = "",
    val tournamentTitle: String = "",
    val gameName: String = "",
    val userId: String = "",
    val teamName: String = "",
    val kills: Long = 0L,
    val placementRank: Long = 1L,
    val prizeWonBdt: Long = 0L,
    val status: String = "SUBMITTED",
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val playerId: String = "",
    val gamerTag: String = "",
    val gameName: String = "",
    val totalKills: Long = 0L,
    val totalWins: Long = 0L,
    val totalPoints: Long = 0L,
    val prizeWonBdt: Long = 0L,
    val tierBadge: String = "Pro",
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EsportsNotification(
    @DocumentId val id: String = "",
    val targetScope: String = "ALL",
    val title: String = "",
    val body: String = "",
    val category: String = "TOURNAMENT",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
