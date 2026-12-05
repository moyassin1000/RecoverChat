# AdMob integration — RecoverChat V2.5 Build 7

Two release-style build types:
- release: offline internal testing; no advertising/billing SDK or Internet permission. This remains the recommended first Play internal test.
- commercial: real Google Mobile Ads SDK and UMP, with Google sample ad IDs by default. AdMob opt-in and UMP consent eligibility are required before the app requests ads. Banner on the dashboard only; optional rewarded ad suppresses visible ads for one hour. Native and interstitial SDK code is prepared but not displayed in current UI. No ad request includes message or media contents. Do not use real units during testing.

To configure live ads, create an Android app in AdMob for com.recoverchat.app and create Banner, Rewarded, Native and Interstitial units. Add the real AdMob App ID and four unit IDs to your local user Gradle properties (~/.gradle/gradle.properties) or a controlled build environment; never commit signing secrets. IDs are identifiers, not passwords. Example property names:
admobLive=true
admobAppId=YOUR_APP_ID
admobBannerId=YOUR_BANNER_UNIT
admobRewardedId=YOUR_REWARDED_UNIT
admobNativeId=YOUR_NATIVE_UNIT
admobInterstitialId=YOUR_INTERSTITIAL_UNIT

Run gradle :app:bundleCommercial. Release remains offline and the default CI uses test units. Sign the commercial AAB with the same established upload key before Google Play testing. The Signed APK and AAB workflow supports commercial and offline variants after permanent key setup (SIGNING.md). Update privacy URL and Data Safety to reflect SDK behavior, configure UMP privacy messages, verify consent/placement and Play/AdMob approval. No real ads, payments or publisher earnings have been activated by this commit.

https://developers.google.com/admob/android/privacy
https://developers.google.com/admob/android/test-ads
