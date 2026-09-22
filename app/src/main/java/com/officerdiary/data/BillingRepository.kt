package com.officerdiary.data

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.*

class BillingRepository(context: Context) {

    // Listener must be declared BEFORE billingClient uses it in its initializer.
    private val purchasesUpdatedListener =
        PurchasesUpdatedListener { billingResult, purchases ->
            when (billingResult.responseCode) {
                BillingClient.BillingResponseCode.OK -> {
                    purchases?.forEach { purchase ->
                        if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
                            acknowledgePurchase(purchase)
                            updateFirestoreWithPurchase(purchase)
                        }
                    }
                }
                BillingClient.BillingResponseCode.USER_CANCELED -> {
                    _error.value = "Purchase cancelled"
                }
                else -> {
                    _error.value = "Purchase failed"
                }
            }
        }

    private val billingClient = BillingClient.newBuilder(context)
        .setListener(purchasesUpdatedListener)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build()
        )
        .build()

    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    // State flows
    private val _subscriptionProducts = MutableStateFlow<List<ProductDetails>>(emptyList())
    val subscriptionProducts: StateFlow<List<ProductDetails>> = _subscriptionProducts

    private val _userSubscription = MutableStateFlow<UserSubscription?>(null)
    val userSubscription: StateFlow<UserSubscription?> = _userSubscription

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    // Google Play Product IDs (must match Google Play Console)
    private val PRODUCT_IDS = listOf(
        "officer_diary_pro_monthly",
        "officer_diary_pro_6month",
        "officer_diary_pro_yearly",
        "officer_diary_premium_monthly"
    )

    // ========== INITIALIZATION ==========

    // A background scope for reconnect retries triggered from the (non-suspend)
    // onBillingServiceDisconnected callback.
    private val repositoryScope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    suspend fun startBillingConnection() {
        withContext(Dispatchers.Main) {
            billingClient.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(billingResult: BillingResult) {
                    if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                        loadSubscriptionProducts()
                        loadUserSubscription()
                    } else {
                        _error.value = "Billing unavailable"
                    }
                }

                override fun onBillingServiceDisconnected() {
                    // Called outside any coroutine — hop back in via the repository scope.
                    repositoryScope.launch { startBillingConnection() }
                }
            })
        }
    }

    // ========== LOAD PRODUCTS FROM GOOGLE PLAY ==========

    private fun loadSubscriptionProducts() {
        _isLoading.value = true

        val productList = PRODUCT_IDS.map { productId ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(productId)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        }

        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        billingClient.queryProductDetailsAsync(params) { billingResult, queryResult ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                _subscriptionProducts.value = queryResult.productDetailsList.sortedBy {
                    it.subscriptionOfferDetails?.firstOrNull()
                        ?.pricingPhases?.pricingPhaseList?.firstOrNull()
                        ?.priceAmountMicros ?: 0L
                }
            }
            _isLoading.value = false
        }
    }

    // ========== LAUNCH PURCHASE FLOW ==========

    fun launchBillingFlow(activity: Activity, productDetails: ProductDetails) {
        val offerToken = productDetails.subscriptionOfferDetails
            ?.firstOrNull()?.offerToken ?: return

        val billingFlowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(
                listOf(
                    BillingFlowParams.ProductDetailsParams.newBuilder()
                        .setProductDetails(productDetails)
                        .setOfferToken(offerToken)
                        .build()
                )
            )
            .build()

        billingClient.launchBillingFlow(activity, billingFlowParams)
    }

    // ========== ACKNOWLEDGE PURCHASE ==========

    private fun acknowledgePurchase(purchase: Purchase) {
        if (purchase.isAcknowledged) return

        val params = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchase.purchaseToken)
            .build()

        billingClient.acknowledgePurchase(params) { billingResult ->
            if (billingResult.responseCode != BillingClient.BillingResponseCode.OK) {
                _error.value = "Failed to acknowledge purchase"
            }
        }
    }

    // ========== UPDATE FIRESTORE WITH PURCHASE ✅ ==========

    private fun updateFirestoreWithPurchase(purchase: Purchase) {
        val userId = auth.currentUser?.uid
        if (userId == null) {
            _error.value = "Not authenticated"
            return
        }

        val productId = purchase.products.firstOrNull() ?: return

        val (tier, daysValid, displayName) = when (productId) {
            "officer_diary_pro_monthly" -> Triple("pro", 30, "Pro - Monthly")
            "officer_diary_pro_6month" -> Triple("pro", 180, "Pro - 6 Months")
            "officer_diary_pro_yearly" -> Triple("pro", 365, "Pro - Yearly")
            "officer_diary_premium_monthly" -> Triple("premium", 30, "Premium - Monthly")
            else -> return
        }

        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_YEAR, daysValid)
        val expiryDate = Timestamp(calendar.time)

        // Update Firestore
        firestore.collection("users").document(userId).update(
            mapOf(
                "subscription_tier" to tier,
                "subscription_active" to true,
                "subscription_expires_at" to expiryDate,
                "subscription_product_id" to productId,
                "subscription_product_name" to displayName,
                "google_play_purchase_token" to purchase.purchaseToken,
                "last_subscription_update" to Timestamp.now()
            )
        ).addOnSuccessListener {
            _userSubscription.value = UserSubscription(
                tier = tier,
                isActive = true,
                expiryDate = calendar.time,
                productId = productId,
                productName = displayName
            )
            _error.value = null
        }.addOnFailureListener { e ->
            _error.value = e.message
        }
    }

    // ========== LOAD USER SUBSCRIPTION FROM FIRESTORE ==========

    private fun loadUserSubscription() {
        val userId = auth.currentUser?.uid ?: return

        firestore.collection("users").document(userId).get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val tier = document.getString("subscription_tier") ?: "free"
                    val isActive = document.getBoolean("subscription_active") ?: false
                    val expiryTimestamp = document.getTimestamp("subscription_expires_at")
                    val productId = document.getString("subscription_product_id")
                    val productName = document.getString("subscription_product_name")

                    val isExpired = expiryTimestamp?.toDate()?.let {
                        it.before(Date())
                    } ?: false

                    if (isExpired && isActive) {
                        markSubscriptionAsInactive(userId)
                    } else {
                        _userSubscription.value = UserSubscription(
                            tier = tier,
                            isActive = isActive && !isExpired,
                            expiryDate = expiryTimestamp?.toDate(),
                            productId = productId,
                            productName = productName
                        )
                    }
                }
            }
    }

    // ========== CANCEL SUBSCRIPTION ==========

    /**
     * वर्गणी रद्द करण्यासाठी Google Play चे सदस्यता पान उघडते.
     *
     * पूर्वी हे फक्त Firestore मध्ये subscription_active = false लिहीत असे. त्याने
     * ॲपमध्ये "रद्द झाली" असे दिसे, पण Google Play वरची वर्गणी चालूच राहून पैसे
     * कापले जात राहत — म्हणजे वापरकर्त्याची दिशाभूल. शिवाय आता सुरक्षा-नियम
     * क्लायंटला ती फील्ड लिहूच देत नाहीत, त्यामुळे ते बटण काहीच करत नव्हते.
     *
     * रद्द करण्याचा अधिकार फक्त Google Play कडे आहे; म्हणून तिथेच पाठवले जाते.
     */
    fun cancelSubscription(context: Context) {
        val productId = _userSubscription.value?.productId
        val url = if (!productId.isNullOrBlank()) {
            "https://play.google.com/store/account/subscriptions" +
                "?sku=$productId&package=${context.packageName}"
        } else {
            "https://play.google.com/store/account/subscriptions"
        }
        val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))
            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    // ========== REFRESH STATUS ==========

    fun refreshSubscriptionStatus() {
        loadUserSubscription()
    }

    // ========== CLEANUP ==========

    fun disconnect() {
        repositoryScope.cancel()
        if (billingClient.isReady) {
            billingClient.endConnection()
        }
    }

    private fun markSubscriptionAsInactive(userId: String) {
        firestore.collection("users").document(userId).update(
            mapOf(
                "subscription_active" to false,
                "subscription_tier" to "free"
            )
        )
    }
}

data class UserSubscription(
    val tier: String,
    val isActive: Boolean,
    val expiryDate: Date? = null,
    val productId: String? = null,
    val productName: String? = null
)
