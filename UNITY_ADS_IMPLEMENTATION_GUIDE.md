# Unity Ads implementation for KiduyuTV

**SDK:** Unity Ads Android SDK 4.22.0  
**Scope:** Direct Unity Ads integration for the phone and Android TV flavors.

This project uses Unity Ads directly; it does not use LevelPlay. The project
starts UMP consent from `MainActivity.onCreate`, initializes Unity only when ad
requests are allowed, preloads interstitials, shows them before player startup
when available, and places banners on phone home. The manager exposes the
current `RewardedAd` API with an explicit reward callback, but no user-facing
rewarded benefit is wired yet, so rewarded ads are not loaded automatically. TV
banners remain disabled pending physical-device remote/focus QA.

The old unversioned page at
[`/grow/ads/android-sdk`](https://docs.unity.com/en-us/grow/ads/android-sdk)
is a legacy navigation page. Follow the versioned 4.22.0 Android SDK docs and
the current API family (`InitializationConfiguration`, `InterstitialAd`,
`RewardedAd`, and `BannerAd`), not the older static load/show APIs.

## 1. What is already in this app

The project is configured with:

- `phone` and `tv` product flavors with distinct application ID suffixes.
- `minSdk 24`, `compileSdk 36`, Java 17, and Kotlin 2.2.0.
- Maven Central in `settings.gradle`.
- `KiduyuTvApp` as the application class in the shared manifest.
- Internet and network-state permissions in the shared manifest.
- Unity Ads 4.22.0 and Google UMP 4.0.0 dependencies.
- Game ID `6186149` and the supplied Android placement IDs in `BuildConfig`.
- A phone banner flag enabled and a TV banner flag disabled.

Unity's 4.22 requirements page lists Kotlin 2.1.x, while this project uses
Kotlin 2.2.0. Confirm that combination resolves and builds before release.
The app also enables R8 for release builds; SDK 4.20.0 and later include the
documented R8 rules. Unity's requirements warn that the SDK needs protobuf
lite and is incompatible with full `protobuf-java` / `protobuf-kotlin`.
Check the resolved dependency graph if dependency resolution or runtime
initialization fails.

## 2. Integration path

The app uses the direct Android SDK, as requested. Do not initialize Unity
independently if the app later migrates Unity Ads to a mediation adapter; use
that mediator's integration path instead. SDK 4.19 deprecated legacy static
initialization/load/show and `BannerView` APIs for removal in 5.0.0.

## 3. Dashboard setup

Before writing app code:

1. In Unity Monetization Dashboard, verify the Android app uses Game ID
   `6186149` and the placements below.
2. Ensure the phone and TV app listings / application IDs are configured as
   intended in the dashboard. Do not guess missing target IDs or make new
   placements without checking the dashboard.
3. Configure UMP messages and add Unity as an ad partner where applicable.
   The project uses a general-audience, not child-directed configuration.
4. Register test devices and force test mode ON in the Dashboard while
   validating.
5. Publish `app-ads.txt` at the developer domain associated with the store
   listing; Unity notes that banner demand can be reduced if it is missing.

An Android Game ID is a Unity Dashboard identifier, not a secret.

The supplied values are:

| Format | Placement ID | In-app status |
| --- | --- | --- |
| Interstitial | `Interstitial_Android` | Loaded for both flavors; shown before player startup when ready |
| Rewarded | `Rewarded_Android` | Manager API available; no caller until a reward benefit is defined |
| Banner | `Banner_Android` | Phone enabled; TV disabled pending QA |

## 4. Add the dependency for the direct SDK path

Maven Central is already configured in this repository's `settings.gradle`.
The dependency is already present in `app/build.gradle`:

```groovy
implementation 'com.unity3d.ads:unity-ads:4.22.0'
```

UMP is also included as `com.google.android.ump:user-messaging-platform:4.0.0`.

Unity's SDK automatically declares the Advertising ID permission for SDK
versions 4.1 and later. Review the merged manifest and Play Console data
disclosures; do not add permissions or privacy declarations by guesswork.

## 5. Configure IDs and flavor behavior

`buildConfig` is already enabled in `app/build.gradle`. The provided IDs are currently shared by both flavors. Keep the distinction
between a placement ID and any separate target ID in the dashboard; no target
IDs were supplied.

```groovy
productFlavors {
    phone {
        dimension "formfactor"
        applicationIdSuffix ".phone"

        buildConfigField "String", "UNITY_ANDROID_GAME_ID", "\"6186149\""
        buildConfigField "String", "UNITY_INTERSTITIAL_PLACEMENT_ID", "\"Interstitial_Android\""
        buildConfigField "String", "UNITY_REWARDED_PLACEMENT_ID", "\"Rewarded_Android\""
        buildConfigField "String", "UNITY_BANNER_PLACEMENT_ID", "\"Banner_Android\""
        buildConfigField "boolean", "UNITY_BANNER_ENABLED", "true"
    }

    tv {
        dimension "formfactor"
        applicationIdSuffix ".tv"

        buildConfigField "String", "UNITY_ANDROID_GAME_ID", "\"6186149\""
        buildConfigField "String", "UNITY_INTERSTITIAL_PLACEMENT_ID", "\"Interstitial_Android\""
        buildConfigField "String", "UNITY_REWARDED_PLACEMENT_ID", "\"Rewarded_Android\""
        buildConfigField "String", "UNITY_BANNER_PLACEMENT_ID", "\"Banner_Android\""
        buildConfigField "boolean", "UNITY_BANNER_ENABLED", "false"
    }
}
```

The app currently declares these shared IDs in `defaultConfig`, and only the
banner-enabled flag varies per flavor. Identifiers are not credentials.

## 6. Consent and one-time initialization

`MainActivity.onCreate` starts the UMP consent flow immediately. After the
consent form callback, `UnityAdsManager` checks `canRequestAds()` and
initializes Unity. Consent and initialization failures are retryable, while
the manager prevents duplicate in-flight requests. On initialization success
it preloads an interstitial.

The flow follows this pattern:

```kotlin
consentInformation.requestConsentInfoUpdate(
    activity,
    ConsentRequestParameters.Builder().build(),
    {
        UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) {
            if (consentInformation.canRequestAds()) initializeUnityAds()
        }
    },
    { error ->
        Log.e(TAG, "Consent update failed: ${error.message}")
        if (consentInformation.canRequestAds()) initializeUnityAds()
    }
)
```

The Unity initialization configuration uses Game ID `6186149`, `BuildConfig.DEBUG`
for SDK test mode, and an initialization listener. Initialization failure is
logged with the Unity error code and retried after a delay; ads remain
unavailable, and playback is not blocked. The manager guards repeated UMP and
SDK entry so requests are not duplicated.

## 7. Load and show an interstitial

Keep the loaded ad object. It is not enough to call `load()` and later call a
global static `show()`. A loaded ad expires, so clear the stored object and
load another one when the expiry callback fires.

```kotlin
import android.app.Activity
import android.util.Log
import com.kiduyuk.klausk.kiduyutv.BuildConfig
import com.unity3d.ads.InterstitialAd
import com.unity3d.ads.InterstitialShowListener
import com.unity3d.ads.LoadConfiguration
import com.unity3d.ads.ShowConfiguration
import com.unity3d.ads.ShowFinishState
import com.unity3d.ads.UnityAdsError
import com.unity3d.ads.UnityAdsExperimental

private var interstitialAd: InterstitialAd? = null

@OptIn(UnityAdsExperimental::class)
private fun loadInterstitial() {
    val placementId = BuildConfig.UNITY_INTERSTITIAL_PLACEMENT_ID
    val configuration = LoadConfiguration.Builder(placementId).build()

    InterstitialAd.load(configuration) { loadedAd, error ->
        if (loadedAd == null) {
            Log.w("UnityAds", "Interstitial load failed: ${error?.message}")
            interstitialAd = null
            return@load
        }

        interstitialAd = loadedAd
        loadedAd.onAdExpired = com.unity3d.ads.AdExpiredListener { expiredAd ->
            if (interstitialAd === expiredAd) {
                interstitialAd = null
                loadInterstitial()
            }
        }
    }
}

@OptIn(UnityAdsExperimental::class)
private fun showInterstitial(activity: Activity) {
    val ad = interstitialAd ?: return
    interstitialAd = null // Prevent a second tap from showing the same ad.

    ad.show(
        activity,
        ShowConfiguration.Builder().build(),
        object : InterstitialShowListener {
            override fun onStarted(unityAd: InterstitialAd) = Unit

            override fun onClicked(unityAd: InterstitialAd) = Unit

            override fun onCompleted(
                unityAd: InterstitialAd,
                state: ShowFinishState
            ) {
                loadInterstitial()
            }

            override fun onFailed(
                unityAd: InterstitialAd,
                error: UnityAdsError
            ) {
                Log.e("UnityAds", "Interstitial show failed: ${error.message}")
                loadInterstitial()
            }
        }
    )
}
```

The app calls the equivalent of `showInterstitialBeforePlayback()` when a
player activity is starting. It waits until the player activity is resumed,
then shows a preloaded ad. If no ad is ready or show fails, the player
continues. On completion/failure, the ad is cleared and another is loaded.
Failed loads retry after a delay; the app does not block playback on no-fill.

## 8. Load and show a rewarded ad

The Rewarded placement ID is configured and `UnityAdsManager` exposes
`preloadRewarded()` and `showRewarded(activity, onRewarded, onFinished)`. The
caller must define the benefit and explicit opt-in UX. Grant the reward only
from the manager's `onRewarded` callback; the manager protects against
duplicate reward callbacks, handles expiry, reloads after completion/failure,
and never blocks the caller when no ad is available. No product screen calls
this API until a benefit has been defined.

## 9. Banner (phone enabled, TV disabled)

Unity requires a dedicated banner placement. The 4.22 banner API returns an
Android `View`, which can be added to a reserved area in the view hierarchy.
In Compose, host that view with `AndroidView` and remove it when the screen is
disposed.

```kotlin
import android.util.Log
import android.view.ViewGroup
import com.kiduyuk.klausk.kiduyutv.BuildConfig
import com.unity3d.ads.BannerAd
import com.unity3d.ads.BannerConfiguration
import com.unity3d.ads.BannerShowListener
import com.unity3d.ads.BannerSize
import com.unity3d.ads.UnityAdsError
import com.unity3d.ads.UnityAdsExperimental

private var bannerAd: BannerAd? = null

@OptIn(UnityAdsExperimental::class)
private fun loadBanner(host: ViewGroup) {
    val showListener = object : BannerShowListener {
        override fun onImpression(ad: BannerAd) = Unit

        override fun onClicked(ad: BannerAd) = Unit

        override fun onFailedToShow(ad: BannerAd, error: UnityAdsError) {
            Log.e("UnityAds", "Banner failed to show: ${error.message}")
        }
    }

    val configuration = BannerConfiguration.Builder(
        BuildConfig.UNITY_BANNER_PLACEMENT_ID,
        BannerSize(320, 50),
        showListener
    ).build()

    BannerAd.load(configuration) { loadedAd, error ->
        if (loadedAd == null) {
            Log.w("UnityAds", "Banner load failed: ${error?.message}")
            return@load
        }

        val view = loadedAd.view
        if (view == null) {
            Log.e("UnityAds", "Banner loaded without a view")
            return@load
        }

        (view.parent as? ViewGroup)?.removeView(view)
        host.addView(view)
        bannerAd = loadedAd
    }
}
```

The app's `UnityBannerAd` Compose component hosts the SDK view. It is included
in the phone home screen and gated by `UNITY_BANNER_ENABLED`; the TV flavor's
flag is `false`, so no TV banner is loaded. It uses `BannerConfiguration`,
`BannerAd`, and `BannerSize`, not deprecated `BannerView`.

## 10. Consent and audience handling

The app uses UMP to collect/update consent and only initializes/requests Unity
ads when `ConsentInformation.canRequestAds()` is true. It exposes the UMP
privacy-options form when UMP reports that it is required. The manager also
provides `setPersonalizedAdsConsent(granted)` for an explicit, authoritative
CMP decision. Do not derive `granted` from `ConsentStatus.OBTAINED` or
`canRequestAds()`; configure the appropriate UMP messages and Unity as an ad
partner in the consent platform, then pass the CMP's actual personalized-ad
choice through that method if the product enables personalized ads.

**Do not map UMP's `ConsentStatus.OBTAINED` directly to
`UnityAds.userConsent = true`.** Google documents that this status means
consent was obtained but does not indicate whether the user accepted
personalized ads. The app therefore does not send Unity an opt-in signal based
only on this enum. Unity documents that, without a consent signal, it defaults
to contextual (non-personalized) ads. To enable personalized ads, connect an
authoritative, user-specific preference from the configured CMP to Unity's
privacy API; do not infer it from `canRequestAds()` or the status enum.

Unity's opt-in and opt-out signals are distinct and only one authoritative
signal applies for a given privacy framework. The app's declared audience is
general-audience/not child-directed; do not set `nonBehavioral` unless the
audience classification changes. Complete Play Data safety and audience
declarations before release.

## 11. Phone and Android TV behavior

### Phone

- Start with a banner on a non-player screen only if it fits the design.
- Preload interstitials and show them sparingly at a natural break.
- Offer rewarded ads only when the user explicitly asks for the stated
  benefit.
- Continue normal app behavior when initialization, loading, or showing
  fails.

### Android TV

Unity's Android SDK documentation does not explicitly certify Android TV
creative/controller support. The SDK may run on Android TV, but validate actual
creatives on physical target devices before enabling ads for TV users.

- Use the `tv` flavor's configured IDs and test the TV store listing.
- The TV flavor currently loads interstitials and can show them before player
  startup when ready; TV banners are explicitly disabled.
- Do not assume users have touch input. Test focus, D-pad/select, back, skip
  and close controls, click-through behavior, and return-to-app focus.
- Avoid banners that occupy scarce TV screen space or interfere with playback
  controls. Do not overlay ads on active playback.
- Do not enable TV banners until remote-control/focus QA passes; review
  interstitial usability on real devices before production rollout.

Android TV interaction is designed around navigation by directional pad and
select, not touch. See [Android TV app guidance](https://developer.android.com/training/tv/get-started).

## 12. Test and release checklist

- [x] Use the requested direct SDK route; LevelPlay is not integrated.
- [ ] Verify Dashboard app, Android Game ID, format, and placement IDs for
      each published flavor.
- [ ] Confirm the exact dependency versions resolve; check Kotlin 2.2.0 and
      protobuf compatibility.
- [ ] Register every physical test device in Unity Dashboard.
- [ ] Force test mode ON in the Dashboard while validating, and use debug
      builds with client test mode enabled.
- [ ] Verify initialization success and separately verify each format's load,
      show, close/skip, expiry, failure, and no-fill paths.
- [ ] Confirm the app continues to work with no network, no fill, or SDK
      initialization failure.
- [ ] Test phone UI and TV remote/focus behavior on real devices.
- [ ] Confirm privacy signals, child-directed classification, Play
      disclosures, and `app-ads.txt`.
- [ ] Turn off forced test mode only when preparing the production rollout.
      Never click live ads during integration testing.

## Official references

- [Unity Ads Android SDK integration, 4.22.0](https://docs.unity.com/en-us/ads-android/4.22.0/sdk-integration)
- [SDK installation](https://docs.unity.com/en-us/ads-android/4.22.0/sdk-integration/install-sdk)
- [SDK requirements](https://docs.unity.com/en-us/ads-android/4.22.0/sdk-integration/requirements)
- [SDK initialization](https://docs.unity.com/en-us/ads-android/4.22.0/sdk-integration/initialize-sdk)
- [Android API reference](https://docs.unity.com/en-us/ads-android/4.22.0/sdk-integration/api/android-api)
- [Deprecated Android APIs](https://docs.unity.com/en-us/ads-android/4.22.0/sdk-integration/api/android-deprecated-apis)
- [Interstitial ads](https://docs.unity.com/en-us/ads-android/4.22.0/sdk-integration/interstitial-ads)
- [Rewarded ads](https://docs.unity.com/en-us/ads-android/4.22.0/sdk-integration/rewarded-ads)
- [Banner ads](https://docs.unity.com/en-us/ads-android/4.22.0/sdk-integration/banner-ads)
- [Unity Ads developer consent](https://docs.unity.com/en-us/ads-android/4.22.0/privacy/developer-consent)
- [Test your integration](https://docs.unity.com/en-us/ads-android/4.22.0/sdk-integration/test-integration)
- [Unity Ads in mediation](https://docs.unity.com/en-us/grow/ads/mediation/unity-ads-in-mediation)
- [Unity Ads adapter for LevelPlay Android](https://docs.unity.com/en-us/grow/levelplay/sdk/android/networks/guides/unity-ads)
- [Android TV app guidance](https://developer.android.com/training/tv/get-started)
