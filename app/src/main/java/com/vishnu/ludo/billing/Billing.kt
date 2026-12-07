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
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.acknowledgePurchase
import com.android.billingclient.api.consumePurchase
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import com.vishnu.ludo.BuildConfig
import com.vishnu.ludo.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Google Play Billing: "Remove ads" (one-time), coin packs (consumable) and VIP (monthly subscription).
 *
 * Create these in Play Console → Monetize with Play → Products, with the IDs below (or set billing.* in
 * gradle.properties). Anything that doesn't exist yet (or outside a Play install) simply has no price and its
 * button stays hidden. Purchases are restored on every launch; a coin pack is granted once per purchase token,
 * even if the app closes between paying and consuming.
 */
class Billing(
    context: Context,
    private val onOwnedChanged: (Boolean) -> Unit,
    private val onCoins: (Int) -> Unit = {},
    private val onVipChanged: (Boolean) -> Unit = {},
    /** The one-time starter bundle was bought (also on restore): give its dice. */
    private val onStarter: () -> Unit = {},
    /** A Season Gold Pass was bought: unlock the gold track of the current season. */
    private val onSeasonPass: () -> Unit = {},
) : BillingClientStateListener {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val prefs = context.applicationContext.getSharedPreferences("billing", Context.MODE_PRIVATE)
    private val details = mutableMapOf<String, ProductDetails>()

    data class CoinPack(val id: String, val coins: Int, val tag: String?)

    /** Localised price of "Remove ads", once Play has told us (null = not available). */
    var price by mutableStateOf<String?>(null)
        private set

    /** Prices of the coin packs that exist in Play, by product id. */
    var packPrices by mutableStateOf<Map<String, String>>(emptyMap())
        private set

    /** Starter bundle price (null = not available or already bought). */
    var starterPrice by mutableStateOf<String?>(null)
        private set
    var starterOwned by mutableStateOf(false)
        private set

    /** Season Gold Pass price (null = not available in Play yet). */
    var seasonPassPrice by mutableStateOf<String?>(null)
        private set

    /** Monthly VIP price (null = not available). */
    var vipPrice by mutableStateOf<String?>(null)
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
            loadProducts()
        }
    }

    override fun onBillingServiceDisconnected() = Unit

    private suspend fun query(ids: List<String>, type: String): List<ProductDetails> {
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(ids.map { QueryProductDetailsParams.Product.newBuilder().setProductId(it).setProductType(type).build() })
            .build()
        return runCatching { client.queryProductDetails(params).productDetailsList.orEmpty() }.getOrDefault(emptyList())
    }

    private suspend fun loadProducts() {
        query(listOf(BuildConfig.REMOVE_ADS_PRODUCT, BuildConfig.STARTER_PRODUCT, SEASON_PASS) + PACKS.map { it.id }, BillingClient.ProductType.INAPP).forEach { details[it.productId] = it }
        starterPrice = details[BuildConfig.STARTER_PRODUCT]?.oneTimePurchaseOfferDetails?.formattedPrice
        seasonPassPrice = details[SEASON_PASS]?.oneTimePurchaseOfferDetails?.formattedPrice
        query(listOf(VIP), BillingClient.ProductType.SUBS).forEach { details[it.productId] = it }
        price = details[BuildConfig.REMOVE_ADS_PRODUCT]?.oneTimePurchaseOfferDetails?.formattedPrice
        packPrices = PACKS.mapNotNull { p -> details[p.id]?.oneTimePurchaseOfferDetails?.formattedPrice?.let { p.id to it } }.toMap()
        vipPrice = details[VIP]?.subscriptionOfferDetails?.firstOrNull()?.pricingPhases?.pricingPhaseList?.lastOrNull()?.formattedPrice
    }

    /** Restores purchases on a new phone or after reinstalling, and finishes any interrupted coin pack. */
    private suspend fun refreshOwned() {
        val inapp = runCatching {
            client.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build())
        }.getOrNull()
        if (inapp != null && inapp.billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
            val removeAds = inapp.purchasesList.filter { BuildConfig.REMOVE_ADS_PRODUCT in it.products }
            removeAds.forEach { acknowledge(it) }
            onOwnedChanged(removeAds.any { it.purchaseState == Purchase.PurchaseState.PURCHASED })
            inapp.purchasesList.filter { p -> PACKS.any { it.id in p.products } }.forEach { grantPack(it) }
            inapp.purchasesList.filter { SEASON_PASS in it.products }.forEach { grantSeasonPass(it) }
            inapp.purchasesList.filter { BuildConfig.STARTER_PRODUCT in it.products && it.purchaseState == Purchase.PurchaseState.PURCHASED }.forEach { grantStarter(it) }
        }
        val subs = runCatching {
            client.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.SUBS).build())
        }.getOrNull()
        if (subs != null && subs.billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
            val vip = subs.purchasesList.filter { VIP in it.products && it.purchaseState == Purchase.PurchaseState.PURCHASED }
            vip.forEach { acknowledge(it) }
            onVipChanged(vip.isNotEmpty())
        }
    }

    fun buy(activity: Activity) = launch(activity, BuildConfig.REMOVE_ADS_PRODUCT)
    fun buyPack(activity: Activity, id: String) = launch(activity, id)
    fun buyVip(activity: Activity) = launch(activity, VIP)
    fun buyStarter(activity: Activity) = launch(activity, BuildConfig.STARTER_PRODUCT)
    fun buySeasonPass(activity: Activity) = launch(activity, SEASON_PASS)

    private fun launch(activity: Activity, id: String) {
        val d = details[id] ?: run { message = "Not available right now. Please try again later."; return }
        val builder = BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(d)
        if (d.productType == BillingClient.ProductType.SUBS) {
            val token = d.subscriptionOfferDetails?.firstOrNull()?.offerToken ?: run { message = "Not available right now."; return }
            builder.setOfferToken(token)
        } else {
            d.oneTimePurchaseOfferDetails?.offerToken?.let { builder.setOfferToken(it) }
        }
        client.launchBillingFlow(activity, BillingFlowParams.newBuilder().setProductDetailsParamsList(listOf(builder.build())).build())
        Track.event("purchase_start", "product" to id)
    }

    private fun onPurchases(result: BillingResult, purchases: List<Purchase>?) {
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> purchases.orEmpty().forEach { p ->
                if (p.purchaseState == Purchase.PurchaseState.PENDING) {
                    message = "Payment pending. You'll get it as soon as it completes."
                    return@forEach
                }
                if (p.purchaseState != Purchase.PurchaseState.PURCHASED) return@forEach
                when {
                    BuildConfig.REMOVE_ADS_PRODUCT in p.products -> {
                        onOwnedChanged(true)
                        message = "Thank you! Ads are removed."
                        Track.event("remove_ads_purchased")
                        scope.launch { acknowledge(p) }
                    }
                    VIP in p.products -> {
                        onVipChanged(true)
                        message = "Welcome to VIP! 👑"
                        Track.event("vip_purchased")
                        scope.launch { acknowledge(p) }
                    }
                    PACKS.any { it.id in p.products } -> scope.launch { grantPack(p) }
                    BuildConfig.STARTER_PRODUCT in p.products -> scope.launch { grantStarter(p) }
                    SEASON_PASS in p.products -> scope.launch { grantSeasonPass(p) }
                }
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> scope.launch { refreshOwned() }
            BillingClient.BillingResponseCode.USER_CANCELED -> Unit
            else -> message = "Purchase didn't go through. Please try again."
        }
    }

    /** Gives a coin pack's coins exactly once, then consumes it so it can be bought again. */
    private suspend fun grantPack(p: Purchase) {
        if (p.purchaseState != Purchase.PurchaseState.PURCHASED) return
        val pack = PACKS.firstOrNull { it.id in p.products } ?: return
        val granted = prefs.getStringSet("granted", emptySet())!!
        if (p.purchaseToken !in granted) {
            prefs.edit().putStringSet("granted", (granted + p.purchaseToken).toList().takeLast(200).toSet()).commit()
            onCoins(pack.coins * p.quantity)
            message = "+${pack.coins * p.quantity} coins added. Thank you! ❤️"
            Track.event("coins_purchased", "pack" to pack.id)
        }
        runCatching { client.consumePurchase(ConsumeParams.newBuilder().setPurchaseToken(p.purchaseToken).build()) }
    }

    /** Gold Pass: unlocks the current season's gold track once per purchase token, then is consumed (next season can buy again). */
    private suspend fun grantSeasonPass(p: Purchase) {
        if (p.purchaseState != Purchase.PurchaseState.PURCHASED) return
        val granted = prefs.getStringSet("granted", emptySet())!!
        if (p.purchaseToken !in granted) {
            prefs.edit().putStringSet("granted", (granted + p.purchaseToken).toList().takeLast(200).toSet()).commit()
            onSeasonPass()
            message = "Gold Pass unlocked! Collect your gold rewards. 🏆"
            Track.event("season_pass_purchased")
        }
        runCatching { client.consumePurchase(ConsumeParams.newBuilder().setPurchaseToken(p.purchaseToken).build()) }
    }

    /** Starter bundle: coins once per purchase token, the dice every time it's restored. Never consumed (one per player). */
    private suspend fun grantStarter(p: Purchase) {
        starterOwned = true
        starterPrice = null
        onStarter()
        val granted = prefs.getStringSet("granted", emptySet())!!
        if (p.purchaseToken !in granted) {
            prefs.edit().putStringSet("granted", (granted + p.purchaseToken).toList().takeLast(200).toSet()).commit()
            onCoins(STARTER_COINS)
            message = "Starter bundle unlocked: +$STARTER_COINS coins and the Lucky Charm dice! 🎉"
            Track.event("starter_purchased")
        }
        acknowledge(p)
    }

    private suspend fun acknowledge(p: Purchase) {
        if (p.purchaseState != Purchase.PurchaseState.PURCHASED || p.isAcknowledged) return
        runCatching {
            client.acknowledgePurchase(AcknowledgePurchaseParams.newBuilder().setPurchaseToken(p.purchaseToken).build())
        }
    }

    companion object {
        /** One small pack, bought as often as wanted. */
        val PACKS = listOf(CoinPack(BuildConfig.COINS_PACK_PRODUCT, 3_000, null))
        const val STARTER_COINS = 5_000
        val VIP: String get() = BuildConfig.VIP_PRODUCT
        val SEASON_PASS: String get() = BuildConfig.SEASON_PASS_PRODUCT
        const val VIP_DAILY_COINS = 500
    }
}
