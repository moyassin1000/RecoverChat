package com.recoverchat.app
import android.app.Activity
import com.google.android.gms.ads.*
import com.google.android.gms.ads.interstitial.*
import com.google.android.gms.ads.rewarded.*
import com.google.android.ump.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

class Ads(private val activity: Activity) {
    private val consent = UserMessagingPlatform.getConsentInformation(activity)
    var ready by mutableStateOf(false)
        private set
    private var initializing = false
    private var lastFull = 0L
    private var interstitial: InterstitialAd? = null
    private var rewarded: RewardedAd? = null
    fun start() {
        consent.requestConsentInfoUpdate(activity, ConsentRequestParameters.Builder().build(), {
            UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { init() }
        }, { init() })
    }
    private fun init() {
        if (!consent.canRequestAds() || initializing) return
        initializing = true
        MobileAds.initialize(activity) { activity.runOnUiThread { ready = true; preload() } }
    }
    private fun preload() {
        if (!ready || !consent.canRequestAds()) return
        InterstitialAd.load(activity, "ca-app-pub-3940256099942544/1033173712", AdRequest.Builder().build(), object: InterstitialAdLoadCallback() {
            override fun onAdLoaded(ad: InterstitialAd) { interstitial = ad }
        })
        RewardedAd.load(activity, "ca-app-pub-3940256099942544/5224354917", AdRequest.Builder().build(), object: RewardedAdLoadCallback() {
            override fun onAdLoaded(ad: RewardedAd) { rewarded = ad }
        })
    }
    fun privacy() { UserMessagingPlatform.showPrivacyOptionsForm(activity) { ready = consent.canRequestAds() && initializing } }
    fun canShow() = ready && consent.canRequestAds()
    fun transition() {
        if (!canShow() || System.currentTimeMillis()-lastFull < 180000L) return
        val ad = interstitial ?: return
        interstitial = null
        lastFull = System.currentTimeMillis()
        ad.fullScreenContentCallback = object: FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() { preload() }
            override fun onAdFailedToShowFullScreenContent(error: AdError) { preload() }
        }
        ad.show(activity)
    }
    fun reward(onReward: () -> Unit): Boolean {
        if (!canShow()) return false
        val ad = rewarded ?: return false
        rewarded = null
        ad.fullScreenContentCallback = object: FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() { preload() }
            override fun onAdFailedToShowFullScreenContent(error: AdError) { preload() }
        }
        ad.show(activity) { onReward() }
        return true
    }
    @Composable fun Banner(modifier: Modifier = Modifier) {
        if (!canShow()) return
        val view = remember { AdView(activity).apply { setAdSize(AdSize.BANNER); adUnitId = "ca-app-pub-3940256099942544/6300978111"; loadAd(AdRequest.Builder().build()) } }
        DisposableEffect(view) { onDispose { view.destroy() } }
        AndroidView(factory = { view }, modifier = modifier)
    }
}
