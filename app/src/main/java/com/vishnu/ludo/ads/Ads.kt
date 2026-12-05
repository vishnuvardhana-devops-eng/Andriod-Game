package com.vishnu.ludo.ads

import android.app.Activity
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.vishnu.ludo.BuildConfig
import java.time.LocalDate
import java.util.concurrent.atomic.AtomicBoolean

/**
 * All advertising in one place:
 *  - a rewarded video players choose to watch for [REWARD_COINS] coins, up to [DAILY_REWARDS] times a day;
 *  - a full-screen ad between matches, at most every [MATCHES_PER_INTERSTITIAL] matches and never
 *    within [INTERSTITIAL_GAP_MS] of the last one, and never before a player's [FREE_MATCHES]th match.
 * Ads start only after Google's consent check (shown to users in regions that require it).
 */
class Ads(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("ads", Context.MODE_PRIVATE)
    private val started = AtomicBoolean(false)

    private var rewarded: RewardedAd? = null
    private var interstitial: InterstitialAd? = null
    private var loadingRewarded = false
    private var loadingInterstitial = false
    private var lastInterstitialAt = 0L

    /** True when a rewarded video is ready to show. */
    var rewardReady by mutableStateOf(false)
        private set

    /** Rewarded videos still allowed today. */
    var rewardsLeft by mutableIntStateOf(rewardsLeftToday())
        private set

    private fun today() = LocalDate.now().toEpochDay()

    private fun rewardsLeftToday(): Int =
        if (prefs.getLong("rewardDay", -1) == today()) (DAILY_REWARDS - prefs.getInt("rewardCount", 0)).coerceAtLeast(0) else DAILY_REWARDS

    /** Runs the consent check (shows the form only where the law needs it), then starts the ads SDK. */
    fun start(activity: Activity) {
        val consent = UserMessagingPlatform.getConsentInformation(activity)
        consent.requestConsentInfoUpdate(
            activity,
            ConsentRequestParameters.Builder().build(),
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) {
                    if (consent.canRequestAds()) initialise()
                }
            },
            { if (consent.canRequestAds()) initialise() },
        )
        // Consent from an earlier launch: start straight away.
        if (consent.canRequestAds()) initialise()
    }

    private fun initialise() {
        if (!started.compareAndSet(false, true)) return
        Thread {
            MobileAds.initialize(appContext) {}
        }.start()
        loadRewarded()
        loadInterstitial()
    }

    private fun loadRewarded() {
        if (!started.get() || loadingRewarded || rewarded != null) return
        loadingRewarded = true
        RewardedAd.load(appContext, BuildConfig.ADMOB_REWARDED_ID, AdRequest.Builder().build(), object : RewardedAdLoadCallback() {
            override fun onAdLoaded(ad: RewardedAd) {
                rewarded = ad; loadingRewarded = false; rewardReady = true
            }
            override fun onAdFailedToLoad(error: LoadAdError) {
                rewarded = null; loadingRewarded = false; rewardReady = false
            }
        })
    }

    private fun loadInterstitial() {
        if (!started.get() || loadingInterstitial || interstitial != null) return
        loadingInterstitial = true
        InterstitialAd.load(appContext, BuildConfig.ADMOB_INTERSTITIAL_ID, AdRequest.Builder().build(), object : InterstitialAdLoadCallback() {
            override fun onAdLoaded(ad: InterstitialAd) {
                interstitial = ad; loadingInterstitial = false
            }
            override fun onAdFailedToLoad(error: LoadAdError) {
                interstitial = null; loadingInterstitial = false
            }
        })
    }

    /** Shows the rewarded video. [onReward] runs only if the player watched it to the end. */
    fun showRewarded(activity: Activity, onReward: (Int) -> Unit) {
        val ad = rewarded ?: run { loadRewarded(); return }
        if (rewardsLeft <= 0) return
        rewarded = null
        rewardReady = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() = loadRewarded()
            override fun onAdFailedToShowFullScreenContent(error: AdError) = loadRewarded()
        }
        ad.show(activity) {
            val count = if (prefs.getLong("rewardDay", -1) == today()) prefs.getInt("rewardCount", 0) else 0
            prefs.edit().putLong("rewardDay", today()).putInt("rewardCount", count + 1).apply()
            rewardsLeft = rewardsLeftToday()
            onReward(REWARD_COINS)
        }
    }

    /** Call when a match ends. */
    fun onMatchFinished() {
        prefs.edit().putInt("matches", prefs.getInt("matches", 0) + 1).apply()
    }

    /** Call when the player leaves a finished match. Shows a between-matches ad if one is due. */
    fun maybeShowInterstitial(activity: Activity) {
        val matches = prefs.getInt("matches", 0)
        val now = System.currentTimeMillis()
        val due = matches >= FREE_MATCHES && matches % MATCHES_PER_INTERSTITIAL == 0 && now - lastInterstitialAt > INTERSTITIAL_GAP_MS
        val ad = interstitial
        if (!due || ad == null) { loadInterstitial(); return }
        interstitial = null
        lastInterstitialAt = now
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() = loadInterstitial()
            override fun onAdFailedToShowFullScreenContent(error: AdError) = loadInterstitial()
        }
        ad.show(activity)
    }

    /** Opens the privacy-options form (for regions with a consent requirement). */
    fun showPrivacyOptions(activity: Activity) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) {}
    }

    val privacyOptionsRequired: Boolean
        get() = runCatching {
            UserMessagingPlatform.getConsentInformation(appContext).privacyOptionsRequirementStatus ==
                com.google.android.ump.ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        }.getOrDefault(false)

    companion object {
        const val REWARD_COINS = 100
        const val DAILY_REWARDS = 5
        const val FREE_MATCHES = 2
        const val MATCHES_PER_INTERSTITIAL = 2
        const val INTERSTITIAL_GAP_MS = 3 * 60 * 1000L
    }
}
