package com.recoverchat.app
import android.app.Activity
import com.google.android.gms.ads.*
import com.google.android.gms.ads.interstitial.*
import com.google.android.gms.ads.rewarded.*
import com.google.android.ump.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Button
import android.view.View

class Ads(private val activity: Activity) {
    private val consent = UserMessagingPlatform.getConsentInformation(activity)
    var ready by mutableStateOf(false)
        private set
    private var initializing = false
    private var optedIn=false
    private var lastFull = 0L
    private var interstitial: InterstitialAd? = null
    private var rewarded: RewardedAd? = null
    fun start() {
        optedIn=true
        consent.requestConsentInfoUpdate(activity, ConsentRequestParameters.Builder().build(), {
            UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { init() }
        }, { init() })
    }
    private fun init() {
        if (!optedIn || !consent.canRequestAds()) return
        if (initializing) { ready=true; preload(); return }
        initializing = true
        MobileAds.initialize(activity) { activity.runOnUiThread { ready = optedIn && consent.canRequestAds(); preload() } }
    }
    private fun preload() {
        if (!optedIn || !ready || !consent.canRequestAds()) return
        InterstitialAd.load(activity, BuildConfig.AD_INTERSTITIAL, AdRequest.Builder().build(), object: InterstitialAdLoadCallback() {
            override fun onAdLoaded(ad: InterstitialAd) { if(canShow()) interstitial = ad }
        })
        RewardedAd.load(activity, BuildConfig.AD_REWARD, AdRequest.Builder().build(), object: RewardedAdLoadCallback() {
            override fun onAdLoaded(ad: RewardedAd) { if(canShow()) rewarded = ad }
        })
    }
    fun privacy() { UserMessagingPlatform.showPrivacyOptionsForm(activity) { ready = optedIn && consent.canRequestAds() && initializing } }
    fun stop(){ optedIn=false;ready=false;interstitial=null;rewarded=null }
    fun canShow() = optedIn && ready && consent.canRequestAds()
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
    @Composable fun Native(modifier: Modifier=Modifier) {
        if(!canShow()) return
        var ad by remember{mutableStateOf<NativeAd?>(null)}
        DisposableEffect(Unit){
            var disposed=false
            val loader=AdLoader.Builder(activity,BuildConfig.AD_NATIVE).forNativeAd{loaded->
                if(disposed)loaded.destroy() else {ad?.destroy();ad=loaded}
            }.build()
            loader.loadAd(AdRequest.Builder().build())
            onDispose{disposed=true;ad?.destroy();ad=null}
        }
        val current=ad?:return
        key(current) {AndroidView(modifier=modifier,factory={
            NativeAdView(activity).apply{
                val layout=LinearLayout(activity).apply{orientation=LinearLayout.VERTICAL;setPadding(20,16,20,16)}
                val label=TextView(activity).apply{text="Ad / إعلان"}
                val headline=TextView(activity).apply{text=current.headline;textSize=18f}
                val body=TextView(activity).apply{text=current.body.orEmpty();visibility=if(current.body==null)View.GONE else View.VISIBLE}
                val call=Button(activity).apply{text=current.callToAction.orEmpty();visibility=if(current.callToAction==null)View.GONE else View.VISIBLE}
                layout.addView(label);layout.addView(headline);layout.addView(body);layout.addView(call)
                addView(layout);headlineView=headline;bodyView=body;callToActionView=call;setNativeAd(current)
            }
        })}
    }
    @Composable fun Banner(modifier: Modifier = Modifier) {
        if (!canShow()) return
        val view = remember { AdView(activity).apply { setAdSize(AdSize.BANNER); adUnitId = BuildConfig.AD_BANNER; loadAd(AdRequest.Builder().build()) } }
        DisposableEffect(view) { onDispose { view.destroy() } }
        AndroidView(factory = { view }, modifier = modifier)
    }
}
