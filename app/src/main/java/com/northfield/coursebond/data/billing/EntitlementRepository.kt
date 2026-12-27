package com.northfield.coursebond.data.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.northfield.coursebond.BuildConfig
import com.northfield.coursebond.data.local.AppPreferencesStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTier {
    FREE,
    PRO,
}

enum class BillingPlan(
    val productId: String,
    val isSubscription: Boolean,
    val fallbackPrice: String,
) {
    MONTHLY("coursebond_pro_monthly", true, "$3.99/mo"),
    YEARLY("coursebond_pro_yearly", true, "$27.99/yr"),
    LIFETIME("coursebond_pro_lifetime", false, "$49.99"),
}

data class BillingUiState(
    val tier: AppTier = AppTier.FREE,
    val isConnected: Boolean = false,
    val hasPendingPurchase: Boolean = false,
    val debugPreviewEnabled: Boolean = false,
    val isDebugBuild: Boolean = BuildConfig.DEBUG,
    val productPrices: Map<String, String> = BillingPlan.entries.associate { it.productId to it.fallbackPrice },
    val statusMessage: String? = null,
)

private object BillingClientQueries {
    fun queryCatalog(
        client: BillingClient,
        productType: String,
        productIds: List<String>,
        onDetailsLoaded: (List<ProductDetails>) -> Unit,
    ) {
        if (productIds.isEmpty()) return
        val products =
            productIds.map { id ->
                QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(id)
                    .setProductType(productType)
                    .build()
            }
        val params = QueryProductDetailsParams.newBuilder().setProductList(products).build()
        client.queryProductDetailsAsync(params) { result, detailsResult ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                onDetailsLoaded(detailsResult.productDetailsList)
            }
        }
    }

    fun queryPurchases(
        client: BillingClient,
        productType: String,
        onPurchasesLoaded: (List<Purchase>) -> Unit,
    ) {
        val params = QueryPurchasesParams.newBuilder().setProductType(productType).build()
        client.queryPurchasesAsync(params) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                onPurchasesLoaded(purchases)
            }
        }
    }
}

class EntitlementRepository(
    context: Context,
    private val preferencesStore: AppPreferencesStore,
) : PurchasesUpdatedListener {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow(BillingUiState())
    val state: StateFlow<BillingUiState> = _state.asStateFlow()

    private var subsActive = false
    private var inappActive = false
    private var debugPreview = false
    private val productDetailsMap = mutableMapOf<String, ProductDetails>()

    private val billingClient: BillingClient =
        BillingClient.newBuilder(context.applicationContext)
            .setListener(this)
            .enablePendingPurchases(
                PendingPurchasesParams.newBuilder()
                    .enableOneTimeProducts()
                    .enablePrepaidPlans()
                    .build(),
            )
            .build()

    init {
        scope.launch {
            preferencesStore.preferencesFlow.collect { prefs ->
                debugPreview = BuildConfig.DEBUG && prefs.debugProPreview
                recomputeTier()
            }
        }
        startConnection()
    }

    fun startConnection() {
        if (billingClient.isReady) {
            refreshEntitlements()
            return
        }
        billingClient.startConnection(
            object : BillingClientStateListener {
                override fun onBillingSetupFinished(billingResult: BillingResult) {
                    val ok = billingResult.responseCode == BillingClient.BillingResponseCode.OK
                    _state.update { it.copy(isConnected = ok) }
                    if (ok) {
                        BillingClientQueries.queryCatalog(
                            billingClient,
                            BillingClient.ProductType.SUBS,
                            BillingPlan.entries.filter { it.isSubscription }.map { it.productId },
                            ::mergeCatalogDetails,
                        )
                        BillingClientQueries.queryCatalog(
                            billingClient,
                            BillingClient.ProductType.INAPP,
                            BillingPlan.entries.filterNot { it.isSubscription }.map { it.productId },
                            ::mergeCatalogDetails,
                        )
                        refreshEntitlements()
                    }
                }

                override fun onBillingServiceDisconnected() {
                    _state.update { it.copy(isConnected = false) }
                }
            },
        )
    }

    fun refreshEntitlements() {
        if (!billingClient.isReady) return
        BillingClientQueries.queryPurchases(billingClient, BillingClient.ProductType.SUBS) {
            handlePurchases(it, isSubs = true, isMixedUpdate = false)
        }
        BillingClientQueries.queryPurchases(billingClient, BillingClient.ProductType.INAPP) {
            handlePurchases(it, isSubs = false, isMixedUpdate = false)
        }
    }

    fun restorePurchases() {
        if (!billingClient.isReady) {
            _state.update { it.copy(statusMessage = "Play Store billing unavailable offline") }
            startConnection()
            return
        }
        BillingClientQueries.queryPurchases(billingClient, BillingClient.ProductType.SUBS) { subs ->
            handlePurchases(subs, isSubs = true, isMixedUpdate = false)
            BillingClientQueries.queryPurchases(billingClient, BillingClient.ProductType.INAPP) { inapp ->
                handlePurchases(inapp, isSubs = false, isMixedUpdate = false)
                val restored = (subs + inapp).any { it.purchaseState == Purchase.PurchaseState.PURCHASED }
                val message =
                    if (restored) {
                        "Purchases restored from Google Play"
                    } else {
                        "No active Google Play purchases found"
                    }
                _state.update { it.copy(statusMessage = message) }
            }
        }
    }

    fun launchPurchase(
        activity: Activity,
        plan: BillingPlan,
    ) {
        val details = productDetailsMap[plan.productId]
        val offerToken = details?.subscriptionOfferDetails?.firstOrNull()?.offerToken
        val errorMsg =
            when {
                !billingClient.isReady -> {
                    startConnection()
                    "Play Store not ready. Try again when online."
                }
                details == null -> {
                    startConnection()
                    "Product ${plan.productId} not yet loaded from Google Play."
                }
                plan.isSubscription && offerToken == null -> "No subscription offer available"
                else -> null
            }
        if (errorMsg != null) {
            _state.update { it.copy(statusMessage = errorMsg) }
            return
        }

        val productParams =
            BillingFlowParams.ProductDetailsParams.newBuilder()
                .setProductDetails(checkNotNull(details))
                .apply { if (plan.isSubscription) setOfferToken(checkNotNull(offerToken)) }
                .build()
        val flowParams =
            BillingFlowParams.newBuilder()
                .setProductDetailsParamsList(listOf(productParams))
                .build()
        billingClient.launchBillingFlow(activity, flowParams)
    }

    suspend fun setDebugProPreview(enabled: Boolean) {
        if (!BuildConfig.DEBUG) return
        preferencesStore.setDebugProPreview(enabled)
    }

    fun clearStatusMessage() {
        _state.update { it.copy(statusMessage = null) }
    }

    override fun onPurchasesUpdated(
        billingResult: BillingResult,
        purchases: MutableList<Purchase>?,
    ) {
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                purchases?.let { handlePurchases(it, isSubs = true, isMixedUpdate = true) }
                refreshEntitlements()
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _state.update { it.copy(statusMessage = "Purchase canceled") }
            }
            else -> {
                _state.update { it.copy(statusMessage = "Billing status: ${billingResult.debugMessage}") }
            }
        }
    }

    private fun mergeCatalogDetails(list: List<ProductDetails>) {
        val updatedPrices = _state.value.productPrices.toMutableMap()
        list.forEach { details ->
            productDetailsMap[details.productId] = details
            val priceText =
                details.subscriptionOfferDetails?.firstOrNull()?.pricingPhases
                    ?.pricingPhaseList?.lastOrNull()?.formattedPrice
                    ?: details.oneTimePurchaseOfferDetails?.formattedPrice
            if (!priceText.isNullOrBlank()) updatedPrices[details.productId] = priceText
        }
        _state.update { it.copy(productPrices = updatedPrices) }
    }

    private fun handlePurchases(
        purchases: List<Purchase>,
        isSubs: Boolean,
        isMixedUpdate: Boolean,
    ) {
        var hasPurchased = false
        var hasPending = false
        val validIds = BillingPlan.entries.map { it.productId }.toSet()

        purchases.filter { p -> p.products.any { it in validIds } }.forEach { purchase ->
            when (purchase.purchaseState) {
                Purchase.PurchaseState.PURCHASED -> {
                    hasPurchased = true
                    if (!purchase.isAcknowledged) {
                        val ack =
                            AcknowledgePurchaseParams.newBuilder()
                                .setPurchaseToken(purchase.purchaseToken)
                                .build()
                        billingClient.acknowledgePurchase(ack) { }
                    }
                }
                Purchase.PurchaseState.PENDING -> hasPending = true
            }
        }

        if (!isMixedUpdate) {
            if (isSubs) subsActive = hasPurchased else inappActive = hasPurchased
        } else if (hasPurchased) {
            refreshEntitlements()
        }
        _state.update { it.copy(hasPendingPurchase = hasPending) }
        recomputeTier()
    }

    private fun recomputeTier() {
        val unlocked = subsActive || inappActive || debugPreview
        _state.update {
            it.copy(
                tier = if (unlocked) AppTier.PRO else AppTier.FREE,
                debugPreviewEnabled = debugPreview,
            )
        }
    }
}
