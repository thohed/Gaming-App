package com.example.data

import java.util.UUID

/**
 * Modular Bangladesh Payment Gateway Architecture.
 *
 * Implements separate provider adapters for:
 * 1. bKash (bKash Tokenized Checkout Merchant API v1.2.0-beta)
 * 2. Nagad (Nagad Merchant PGW Checkout & Server Verification API)
 * 3. Rocket (DBBL Nexus / Rocket Mobile Banking Merchant API)
 *
 * Security Rules:
 * - No merchant secrets, private keys, or API passwords are stored in client code.
 * - All merchant credentials reside strictly on the server (.env / Firebase Cloud Functions).
 * - Unconfigured or pending-approval providers are explicitly marked as PENDING_CONFIGURATION.
 * - Client-side payment submission only creates/moves an order to Pending/Processing;
 *   only server-to-server verification or authorized Admin verification can transition an order to Successful.
 */
data class PaymentSessionDescriptor(
    val providerId: String,
    val displayName: String,
    val badgeCode: String,
    val officialApiName: String,
    val officialDocumentationRef: String,
    val serverCreateEndpointPath: String,
    val serverVerifyEndpointPath: String,
    val merchantStatus: String,
    val environmentMode: String,
    val merchantDisplayNumber: String,
    val paymentInstructionText: String
)

data class PreparedPaymentOrderPayload(
    val orderId: String,
    val transactionRef: String,
    val idempotencyKey: String,
    val providerId: String,
    val amountBdt: Long,
    val currency: String = "BDT",
    val initialStatus: String = "Pending",
    val verificationMethod: String
)

interface PaymentGatewayAdapter {
    val providerId: String
    val displayName: String
    val badgeCode: String
    val officialApiName: String
    val officialDocumentationRef: String
    val serverCreateEndpointPath: String
    val serverVerifyEndpointPath: String

    fun buildSessionDescriptor(config: PaymentProviderConfig?): PaymentSessionDescriptor

    fun preparePaymentOrder(
        userId: String,
        tournamentId: String,
        tournamentCode: String,
        amountBdt: Long,
        config: PaymentProviderConfig?
    ): PreparedPaymentOrderPayload
}

/**
 * 1. bKash Tokenized Checkout Adapter
 * Official Spec: bKash Tokenized Checkout API (`/tokenized/checkout/token/grant`, `/tokenized/checkout/create`, `/tokenized/checkout/execute`)
 */
class BkashPaymentAdapter : PaymentGatewayAdapter {
    override val providerId: String = "bKash"
    override val displayName: String = "bKash Tokenized Checkout"
    override val badgeCode: String = "bK"
    override val officialApiName: String = "bKash Tokenized Checkout API v1.2.0-beta"
    override val officialDocumentationRef: String = "https://developer.bka.sh/docs/tokenized-checkout-overview"
    override val serverCreateEndpointPath: String = "/api/payments/bkash/tokenized/create"
    override val serverVerifyEndpointPath: String = "/api/payments/bkash/tokenized/execute"

    override fun buildSessionDescriptor(config: PaymentProviderConfig?): PaymentSessionDescriptor {
        val status = config?.merchantStatus?.ifBlank { "PENDING_CONFIGURATION" } ?: "PENDING_CONFIGURATION"
        val envMode = config?.environmentMode?.ifBlank { "SANDBOX" } ?: "SANDBOX"
        val number = config?.merchantDisplayNumber?.ifBlank { "Pending Merchant Config" } ?: "Pending Merchant Config"
        return PaymentSessionDescriptor(
            providerId = providerId,
            displayName = config?.displayName?.ifBlank { displayName } ?: displayName,
            badgeCode = badgeCode,
            officialApiName = officialApiName,
            officialDocumentationRef = officialDocumentationRef,
            serverCreateEndpointPath = serverCreateEndpointPath,
            serverVerifyEndpointPath = serverVerifyEndpointPath,
            merchantStatus = status,
            environmentMode = envMode,
            merchantDisplayNumber = number,
            paymentInstructionText = if (status == "PENDING_CONFIGURATION") {
                "bKash Tokenized Checkout adapter is active in Pending Merchant Configuration mode. Create your payment order and submit your bKash Wallet Number & TrxID for backend server verification."
            } else {
                "bKash Merchant ($number • $envMode): Complete your bKash payment and submit your TrxID for server-to-server verification."
            }
        )
    }

    override fun preparePaymentOrder(
        userId: String,
        tournamentId: String,
        tournamentCode: String,
        amountBdt: Long,
        config: PaymentProviderConfig?
    ): PreparedPaymentOrderPayload {
        val cleanTournament = tournamentId.replace(Regex("[^a-zA-Z0-9_\\-]"), "").take(24)
        val cleanUser = userId.replace(Regex("[^a-zA-Z0-9_\\-]"), "").take(20)
        val orderId = "pay_bkash_${cleanTournament}_${cleanUser}"
        val shortHash = UUID.randomUUID().toString().uppercase().replace("-", "").take(8)
        val transactionRef = "ESP-BK-${tournamentCode.take(10)}-$shortHash"
        val idempotencyKey = "IDEM-BK-$cleanTournament-$cleanUser"
        val merchantStatus = config?.merchantStatus ?: "PENDING_CONFIGURATION"
        return PreparedPaymentOrderPayload(
            orderId = orderId,
            transactionRef = transactionRef,
            idempotencyKey = idempotencyKey,
            providerId = providerId,
            amountBdt = amountBdt,
            initialStatus = "Pending",
            verificationMethod = "BKASH_SERVER_VERIFICATION_${merchantStatus}"
        )
    }
}

/**
 * 2. Nagad Merchant Payment Gateway Adapter
 * Official Spec: Nagad PGW API (`/api/dfs/check-out/initialize/{merchantId}/{orderId}`, `/api/dfs/check-out/complete/{paymentRefId}`, `/api/dfs/verify/payment/{paymentRefId}`)
 */
class NagadPaymentAdapter : PaymentGatewayAdapter {
    override val providerId: String = "Nagad"
    override val displayName: String = "Nagad Merchant PGW"
    override val badgeCode: String = "NG"
    override val officialApiName: String = "Nagad Digital Financial Service PGW API"
    override val officialDocumentationRef: String = "https://nagad.com.bd/merchant-integration-guide"
    override val serverCreateEndpointPath: String = "/api/payments/nagad/check-out/initialize"
    override val serverVerifyEndpointPath: String = "/api/payments/nagad/verify/payment"

    override fun buildSessionDescriptor(config: PaymentProviderConfig?): PaymentSessionDescriptor {
        val status = config?.merchantStatus?.ifBlank { "PENDING_CONFIGURATION" } ?: "PENDING_CONFIGURATION"
        val envMode = config?.environmentMode?.ifBlank { "SANDBOX" } ?: "SANDBOX"
        val number = config?.merchantDisplayNumber?.ifBlank { "Pending Merchant Config" } ?: "Pending Merchant Config"
        return PaymentSessionDescriptor(
            providerId = providerId,
            displayName = config?.displayName?.ifBlank { displayName } ?: displayName,
            badgeCode = badgeCode,
            officialApiName = officialApiName,
            officialDocumentationRef = officialDocumentationRef,
            serverCreateEndpointPath = serverCreateEndpointPath,
            serverVerifyEndpointPath = serverVerifyEndpointPath,
            merchantStatus = status,
            environmentMode = envMode,
            merchantDisplayNumber = number,
            paymentInstructionText = if (status == "PENDING_CONFIGURATION") {
                "Nagad PGW adapter is active in Pending RSA Merchant Configuration mode. Create your payment order and submit your Nagad Account & Payment Ref ID for backend server verification."
            } else {
                "Nagad Merchant ($number • $envMode): Complete your Nagad payment and submit your Payment Reference ID for server verification."
            }
        )
    }

    override fun preparePaymentOrder(
        userId: String,
        tournamentId: String,
        tournamentCode: String,
        amountBdt: Long,
        config: PaymentProviderConfig?
    ): PreparedPaymentOrderPayload {
        val cleanTournament = tournamentId.replace(Regex("[^a-zA-Z0-9_\\-]"), "").take(24)
        val cleanUser = userId.replace(Regex("[^a-zA-Z0-9_\\-]"), "").take(20)
        val orderId = "pay_nagad_${cleanTournament}_${cleanUser}"
        val shortHash = UUID.randomUUID().toString().uppercase().replace("-", "").take(8)
        val transactionRef = "ESP-NG-${tournamentCode.take(10)}-$shortHash"
        val idempotencyKey = "IDEM-NG-$cleanTournament-$cleanUser"
        val merchantStatus = config?.merchantStatus ?: "PENDING_CONFIGURATION"
        return PreparedPaymentOrderPayload(
            orderId = orderId,
            transactionRef = transactionRef,
            idempotencyKey = idempotencyKey,
            providerId = providerId,
            amountBdt = amountBdt,
            initialStatus = "Pending",
            verificationMethod = "NAGAD_SERVER_VERIFICATION_${merchantStatus}"
        )
    }
}

/**
 * 3. Rocket (DBBL Mobile Banking) Payment Gateway Adapter
 * Official Spec: DBBL Nexus / Rocket E-Commerce Merchant Gateway (Requires formal Dutch-Bangla Bank Merchant Agreement & IP Whitelisting)
 */
class RocketPaymentAdapter : PaymentGatewayAdapter {
    override val providerId: String = "Rocket"
    override val displayName: String = "Rocket (DBBL Nexus Gateway)"
    override val badgeCode: String = "RK"
    override val officialApiName: String = "DBBL Nexus / Rocket E-Commerce Merchant API"
    override val officialDocumentationRef: String = "https://www.dutchbanglabank.com/rocket/merchant-payment.html"
    override val serverCreateEndpointPath: String = "/api/payments/rocket/session/create"
    override val serverVerifyEndpointPath: String = "/api/payments/rocket/transaction/verify"

    override fun buildSessionDescriptor(config: PaymentProviderConfig?): PaymentSessionDescriptor {
        val status = config?.merchantStatus?.ifBlank { "PENDING_CONFIGURATION" } ?: "PENDING_CONFIGURATION"
        val envMode = config?.environmentMode?.ifBlank { "SANDBOX" } ?: "SANDBOX"
        val number = config?.merchantDisplayNumber?.ifBlank { "Pending DBBL Approval" } ?: "Pending DBBL Approval"
        return PaymentSessionDescriptor(
            providerId = providerId,
            displayName = config?.displayName?.ifBlank { displayName } ?: displayName,
            badgeCode = badgeCode,
            officialApiName = officialApiName,
            officialDocumentationRef = officialDocumentationRef,
            serverCreateEndpointPath = serverCreateEndpointPath,
            serverVerifyEndpointPath = serverVerifyEndpointPath,
            merchantStatus = status,
            environmentMode = envMode,
            merchantDisplayNumber = number,
            paymentInstructionText = if (status == "PENDING_CONFIGURATION") {
                "Rocket (DBBL) requires Dutch-Bangla Bank merchant approval & IP whitelisting (Pending Configuration). Submit your 12-digit Rocket Account & TrxID for verified backend settlement."
            } else {
                "Rocket DBBL Merchant ($number • $envMode): Complete your Rocket transfer and submit your DBBL TrxID for backend verification."
            }
        )
    }

    override fun preparePaymentOrder(
        userId: String,
        tournamentId: String,
        tournamentCode: String,
        amountBdt: Long,
        config: PaymentProviderConfig?
    ): PreparedPaymentOrderPayload {
        val cleanTournament = tournamentId.replace(Regex("[^a-zA-Z0-9_\\-]"), "").take(24)
        val cleanUser = userId.replace(Regex("[^a-zA-Z0-9_\\-]"), "").take(20)
        val orderId = "pay_rocket_${cleanTournament}_${cleanUser}"
        val shortHash = UUID.randomUUID().toString().uppercase().replace("-", "").take(8)
        val transactionRef = "ESP-RK-${tournamentCode.take(10)}-$shortHash"
        val idempotencyKey = "IDEM-RK-$cleanTournament-$cleanUser"
        val merchantStatus = config?.merchantStatus ?: "PENDING_CONFIGURATION"
        return PreparedPaymentOrderPayload(
            orderId = orderId,
            transactionRef = transactionRef,
            idempotencyKey = idempotencyKey,
            providerId = providerId,
            amountBdt = amountBdt,
            initialStatus = "Pending",
            verificationMethod = "ROCKET_DBBL_VERIFICATION_${merchantStatus}"
        )
    }
}

object PaymentGatewayRegistry {
    private val bkashAdapter = BkashPaymentAdapter()
    private val nagadAdapter = NagadPaymentAdapter()
    private val rocketAdapter = RocketPaymentAdapter()

    val allAdapters: List<PaymentGatewayAdapter> = listOf(
        bkashAdapter,
        nagadAdapter,
        rocketAdapter
    )

    fun getAdapter(providerId: String): PaymentGatewayAdapter {
        return when (providerId) {
            "Nagad" -> nagadAdapter
            "Rocket" -> rocketAdapter
            else -> bkashAdapter
        }
    }

    fun defaultProviderConfigs(): List<PaymentProviderConfig> = listOf(
        PaymentProviderConfig(
            id = "bKash",
            providerId = "bKash",
            displayName = "bKash Tokenized Checkout",
            apiDocumentation = "bKash Tokenized Checkout API v1.2.0-beta",
            merchantStatus = "PENDING_CONFIGURATION",
            environmentMode = "SANDBOX",
            merchantDisplayNumber = "Pending bKash PGW Config",
            enabled = true,
            visibility = "PUBLIC"
        ),
        PaymentProviderConfig(
            id = "Nagad",
            providerId = "Nagad",
            displayName = "Nagad Merchant PGW",
            apiDocumentation = "Nagad DFS Check-Out & Verify API",
            merchantStatus = "PENDING_CONFIGURATION",
            environmentMode = "SANDBOX",
            merchantDisplayNumber = "Pending Nagad RSA Config",
            enabled = true,
            visibility = "PUBLIC"
        ),
        PaymentProviderConfig(
            id = "Rocket",
            providerId = "Rocket",
            displayName = "Rocket (DBBL Nexus Gateway)",
            apiDocumentation = "DBBL Nexus E-Commerce Merchant Gateway",
            merchantStatus = "PENDING_CONFIGURATION",
            environmentMode = "SANDBOX",
            merchantDisplayNumber = "Pending DBBL Merchant Approval",
            enabled = true,
            visibility = "PUBLIC"
        )
    )
}
