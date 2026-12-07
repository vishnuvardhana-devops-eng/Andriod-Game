package com.vishnu.ludo.ads

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.appopen.AppOpenAd
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.vishnu.ludo.BuildConfig
import com.vishnu.ludo.Track
import java.time.LocalDate
import java.util.concurrent.atomic.AtomicBoolean

/**
 * All advertising in one place:
 *  - a rewarded video players choose to watch for [REWARD_COINS] coins, up to [DAILY_REWARDS] times a day;
 *  - a rewarded video on the winner screen that doubles the match's coins;
 *  - a full-screen ad after a finished match, at most every [MATCHES_PER_INTERSTITIAL] matches, never within
 *    [INTERSTITIAL_GAP_MS] of the last full-screen ad, and never before a player's [FREE_MATCHES]th match;
 *  - a small banner at the bottom of the home page;
 *  - an app-open ad when a regular player comes back after [APP_OPEN_AWAY_MS] away (never on a cold start of a new
 *    player, never during a game, never within [INTERSTITIAL_GAP_MS] of another full-screen ad).
 * Ads start only after Google's consent check (shown to users in regions that require it). Failed loads are
 * retried with a growing delay, so an ad that was unavailable once comes back by itself.
 * Buying "Remove ads" turns off the banner and the between-match ads; the optional videos stay.
 */
class Ads(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("ads", Context.MODE_PRIVATE)
    private val started = AtomicBoolean(false)
    private val main = Handler(Looper.getMainLooper())

    private var rewarded: RewardedAd? = null
    private var interstitial: InterstitialAd? = null
    private var appOpen: AppOpenAd? = null
    private var appOpenLoadedAt = 0L
    private var loadingAppOpen = false
    private var loadingRewarded = false
    private var loadingInterstitial = false
    private var rewardedFailures = 0
    private var interstitialFailures = 0
    private var lastFullScreenAt = 0L
    private var matchJustFinished = false

    /** True once the ads SDK may show ads (after consent). Drives the banner. */
    var canShowAds by mutableStateOf(false)
        private set

    /** True when a rewarded video is ready to show. */
    var rewardReady by mutableStateOf(false)
        private set

    /** Rewarded videos for free coins still allowed today. */
    var rewardsLeft by mutableIntStateOf(rewardsLeftToday())
        private set

    /** Set by the "Remove ads" purchase: no banner and no between-match ads. */
    var adsRemoved by mutableStateOf(prefs.getBoolean("removed", false))
        private set

    /** VIP members see no banner and no between-match ads either (optional videos stay). */
    private var vipOn by mutableStateOf(false)
    fun setVip(active: Boolean) {
        vipOn = active
        if (active) { interstitial = null; appOpen = null }
    }

    /** No banner, no between-match or app-open ads: bought "Remove ads" or VIP. */
    private val noAds: Boolean get() = adsRemoved || vipOn

    fun setRemoved(removed: Boolean) {
        adsRemoved = removed
        prefs.edit().putBoolean("removed", removed).apply()
        if (removed) interstitial = null
    }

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
            MobileAds.initialize(appContext) {
                main.post {
                    canShowAds = true
                    loadRewarded()
                    loadInterstitial()
                    loadAppOpen()
                }
            }
        }.start()
    }

    /** Waits a little longer after each failure: 10 s, 20 s, 40 s … up to 5 minutes. */
    private fun backoff(failures: Int): Long = (10_000L shl (failures - 1).coerceIn(0, 5)).coerceAtMost(300_000L)

    private fun loadRewarded() {
        if (!started.get() || loadingRewarded || rewarded != null) return
        loadingRewarded = true
        RewardedAd.load(appContext, BuildConfig.ADMOB_REWARDED_ID, AdRequest.Builder().build(), object : RewardedAdLoadCallback() {
            override fun onAdLoaded(ad: RewardedAd) {
                rewarded = ad; loadingRewarded = false; rewardReady = true; rewardedFailures = 0
            }
            override fun onAdFailedToLoad(error: LoadAdError) {
                rewarded = null; loadingRewarded = false; rewardReady = false
                rewardedFailures++
                main.postDelayed(::loadRewarded, backoff(rewardedFailures))
            }
        })
    }

    private fun loadInterstitial() {
        if (!started.get() || noAds || loadingInterstitial || interstitial != null) return
        loadingInterstitial = true
        InterstitialAd.load(appContext, BuildConfig.ADMOB_INTERSTITIAL_ID, AdRequest.Builder().build(), object : InterstitialAdLoadCallback() {
            override fun onAdLoaded(ad: InterstitialAd) {
                interstitial = ad; loadingInterstitial = false; interstitialFailures = 0
            }
            override fun onAdFailedToLoad(error: LoadAdError) {
                interstitial = null; loadingInterstitial = false
                interstitialFailures++
                main.postDelayed(::loadInterstitial, backoff(interstitialFailures))
            }
        })
    }

    /**
     * Shows a rewarded video. [onReward] runs only if the player watched it to the end.
     * [daily] videos (free coins from the home page) count towards the daily limit. [placement] names it for analytics.
     */
    fun showRewarded(activity: Activity, daily: Boolean = true, placement: String? = null, onReward: (Int) -> Unit) {
        if (daily && rewardsLeft <= 0) {
            Toast.makeText(activity, "That's all the free-coin videos for today. Come back tomorrow!", Toast.LENGTH_SHORT).show()
            return
        }
        val ad = rewarded ?: run {
            Toast.makeText(activity, "Video is loading. Please try again in a moment.", Toast.LENGTH_SHORT).show()
            rewardedFailures = 0
            main.removeCallbacksAndMessages(null)
            loadRewarded(); loadInterstitial()
            return
        }
        rewarded = null
        rewardReady = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                lastFullScreenAt = System.currentTimeMillis()
                loadRewarded()
            }
            override fun onAdFailedToShowFullScreenContent(error: AdError) = loadRewarded()
        }
        ad.show(activity) {
            if (daily) {
                val count = if (prefs.getLong("rewardDay", -1) == today()) prefs.getInt("rewardCount", 0) else 0
                prefs.edit().putLong("rewardDay", today()).putInt("rewardCount", count + 1).apply()
                rewardsLeft = rewardsLeftToday()
            }
            Track.event("ad_reward", "placement" to (placement ?: if (daily) "free_coins" else "double_coins"))
            onReward(REWARD_COINS)
        }
    }

    private fun loadAppOpen() {
        if (!started.get() || noAds || loadingAppOpen || appOpen != null || BuildConfig.ADMOB_APP_OPEN_ID.isBlank()) return
        loadingAppOpen = true
        AppOpenAd.load(appContext, BuildConfig.ADMOB_APP_OPEN_ID, AdRequest.Builder().build(), object : AppOpenAd.AppOpenAdLoadCallback() {
            override fun onAdLoaded(ad: AppOpenAd) {
                appOpen = ad; appOpenLoadedAt = System.currentTimeMillis(); loadingAppOpen = false
            }
            override fun onAdFailedToLoad(error: LoadAdError) {
                appOpen = null; loadingAppOpen = false
            }
        })
    }

    /** Remember when the app went to the background (for the app-open ad). */
    fun onBackground() {
        prefs.edit().putLong("backgroundAt", System.currentTimeMillis()).apply()
    }

    /**
     * Shows the app-open ad when coming back to the app, if it's fair: a regular player (some matches played),
     * away for hours, not in a game, and no other full-screen ad in the last few minutes.
     */
    fun maybeShowAppOpen(activity: Activity, inGame: Boolean) {
        val now = System.currentTimeMillis()
        val away = now - prefs.getLong("backgroundAt", now)
        val ad = appOpen
        val fresh = now - appOpenLoadedAt < 4 * 60 * 60 * 1000L
        val due = !noAds && !inGame && prefs.getInt("matches", 0) >= APP_OPEN_MIN_MATCHES &&
            away >= APP_OPEN_AWAY_MS && now - lastFullScreenAt > INTERSTITIAL_GAP_MS
        if (ad == null || !fresh) { appOpen = null; loadAppOpen(); return }
        if (!due) return
        appOpen = null
        lastFullScreenAt = now
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() = loadAppOpen()
            override fun onAdFailedToShowFullScreenContent(error: AdError) = loadAppOpen()
        }
        Track.event("ad_app_open")
        ad.show(activity)
    }

    /** Call when a match (vs computer or online) ends. */
    fun onMatchFinished() {
        prefs.edit().putInt("matches", prefs.getInt("matches", 0) + 1).apply()
        matchJustFinished = true
    }

    /** Call when the player leaves the game screen. Shows a between-matches ad only after a finished match. */
    fun maybeShowInterstitial(activity: Activity) {
        if (!matchJustFinished) return
        matchJustFinished = false
        if (noAds) return
        val matches = prefs.getInt("matches", 0)
        val now = System.currentTimeMillis()
        val due = matches >= FREE_MATCHES && matches % MATCHES_PER_INTERSTITIAL == 0 && now - lastFullScreenAt > INTERSTITIAL_GAP_MS
        val ad = interstitial
        if (!due || ad == null) { loadInterstitial(); return }
        interstitial = null
        lastFullScreenAt = now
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
                ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        }.getOrDefault(false)

    /** Banner on the home page: only with a banner unit ID, after consent, and without "Remove ads". */
    val showBanner: Boolean get() = canShowAds && !noAds && BuildConfig.ADMOB_BANNER_ID.isNotBlank()

    companion object {
        const val REWARD_COINS = 100
        const val DAILY_REWARDS = 5
        const val FREE_MATCHES = 2
        const val MATCHES_PER_INTERSTITIAL = 2
        const val INTERSTITIAL_GAP_MS = 3 * 60 * 1000L
        const val APP_OPEN_AWAY_MS = 4 * 60 * 60 * 1000L
        const val APP_OPEN_MIN_MATCHES = 5
    }
}
