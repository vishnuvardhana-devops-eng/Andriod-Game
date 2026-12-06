package com.vishnu.ludo.billing

import android.app.Activity
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.acknowledgePurchase
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import com.vishnu.ludo.BuildConfig
import com.vishnu.ludo.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Google Play Billing for the one-time "Remove ads" purchase.
 *
 * Create a one-time product with the ID in [BuildConfig.REMOVE_ADS_PRODUCT] ("remove_ads") in Play Console →
 * Monetize with Play → Products → In-app products. Until it exists (or outside a Play install) [price] stays null
 * and the app simply hides the button. Purchases are restored automatically on every launch.
 */
class Billing(context: Context, private val onOwnedChanged: (Boolean) -> Unit) : BillingClientStateListener {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var details: ProductDetails? = null

    /** Localised price of "Remove ads", once Play has told us (null = not available). */
    var price by mutableStateOf<String?>(null)
        private set

    var message by mutableStateOf<String?>(null)

    private val client: BillingClient = BillingClient.newBuilder(context.applicationContext)
        .setListener { result, purchases -> onPurchases(result, purchases) }
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()

    fun start() {
        if (!client.isReady) runCatching { client.startConnection(this) }
    }

    override fun onBillingSetupFinished(result: BillingResult) {
        if (result.responseCode != BillingClient.BillingResponseCode.OK) return
        scope.launch {
            refreshOwned()
            loadProduct()
        }
    }

    override fun onBillingServiceDisconnected() = Unit

    private suspend fun loadProduct() {
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(
                listOf(
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(BuildConfig.REMOVE_ADS_PRODUCT)
                        .setProductType(BillingClient.ProductType.INAPP)
                        .build()
                )
            ).build()
        val result = runCatching { client.queryProductDetails(params) }.getOrNull() ?: return
        details = result.productDetailsList?.firstOrNull()
        price = details?.oneTimePurchaseOfferDetails?.formattedPrice
    }

    /** Restores the purchase on a new phone or after reinstalling. */
    private suspend fun refreshOwned() {
        val result = runCatching {
            client.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build())
        }.getOrNull() ?: return
        if (result.billingResult.responseCode != BillingClient.BillingResponseCode.OK) return
        val mine = result.purchasesList.filter { BuildConfig.REMOVE_ADS_PRODUCT in it.products }
        mine.forEach { acknowledge(it) }
        onOwnedChanged(mine.any { it.purchaseState == Purchase.PurchaseState.PURCHASED })
    }

    fun buy(activity: Activity) {
        val d = details ?: run { message = "Not available right now. Please try again later."; return }
        val offer = d.oneTimePurchaseOfferDetails
        val product = BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(d)
            .apply { offer?.offerToken?.let { setOfferToken(it) } }
            .build()
        client.launchBillingFlow(activity, BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(product)).build())
    }

    private fun onPurchases(result: BillingResult, purchases: List<Purchase>?) {
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> purchases.orEmpty()
                .filter { BuildConfig.REMOVE_ADS_PRODUCT in it.products }
                .forEach { p ->
                    when (p.purchaseState) {
                        Purchase.PurchaseState.PURCHASED -> {
                            onOwnedChanged(true)
                            message = "Thank you! Ads are removed."
                            Track.event("remove_ads_purchased")
                            scope.launch { acknowledge(p) }
                        }
                        Purchase.PurchaseState.PENDING -> message = "Payment pending. Ads will be removed once it completes."
                        else -> Unit
                    }
                }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> scope.launch { refreshOwned() }
            BillingClient.BillingResponseCode.USER_CANCELED -> Unit
            else -> message = "Purchase didn't go through. Please try again."
        }
    }

    private suspend fun acknowledge(p: Purchase) {
        if (p.purchaseState != Purchase.PurchaseState.PURCHASED || p.isAcknowledged) return
        runCatching {
            client.acknowledgePurchase(AcknowledgePurchaseParams.newBuilder().setPurchaseToken(p.purchaseToken).build())
        }
    }
}
