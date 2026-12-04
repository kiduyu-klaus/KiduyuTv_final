# Start.io Ads Implementation Review

**Repository:** `KiduyuTv_final`  
**Branch/commit reviewed:** `main` / `002f89de`  
**SDK:** `com.startapp:inapp-sdk:5.3.1`  
**Review type:** Source inspection and comparison with current Start.io 5.3.1 documentation. No Gradle build or device test was run, and no source code was modified.

## Overall assessment

The app integrates Start.io as one leg of a publisher-controlled fallback system rather than as an AdMob mediation adapter. Initialization is deliberately delayed until the Google UMP consent flow and remote ad-network configuration have resolved. Start.io is then used mainly as a fallback for banners, interstitials, rewarded video, and native ads.

The central implementation is technically aligned with the current Start.io 5.3.1 examples: it uses `StartAppSDK.initParams(...).setReturnAdsEnabled(false).setCallback { ... }.init()`, the newer `BannerRequest`/`BannerCreator` path for BANNER, MREC, and COVER, `StartAppAd.loadAd()` for fullscreen inventory, `AdMode.REWARDED_VIDEO` for rewarded ads, and `VideoListener.onVideoCompleted()` for reward delivery. The SDK documentation and demo show these same patterns.[1] [2]

The most important issues are not a basic SDK API mismatch. They are lifecycle and product-integration issues around the custom fallback layer: some direct wrappers do not cancel late requests, the initialization success Toast is unsuitable for production, the consent timestamp is not always the actual consent-decision time, and the app retains helper methods for splash and return/exit ads that Start.io deprecated from SDK 5.0.2.[3] The current TV path is indirect: TV uses the shared banner dispatcher, which can reach Start.io after Unity and AdMob, but there are no active TV-specific Start.io placement calls.

## Architecture and runtime flow

### Dependency and manifest configuration

The app pins `com.startapp:inapp-sdk:5.3.1` and explicitly forces that version in Gradle. It excludes the SDK-provided JSON dependency and adds `com.startapp:json:1.0.2` explicitly. The manifest removes `StartAppInitProvider`, so Start.io cannot initialize automatically. This is intentional because the app wants UMP consent and remote configuration to complete first.

The manifest also sets:

- `MIXED_AUDIENCE=false`
- `CHILD_DIRECTED=false`
- `DISABLE_APP_WALL=true`
- `SPLASH_ENABLED=false`
- `RETURN_ADS_ENABLED=false`

`INTERNET`, `ACCESS_NETWORK_STATE`, Bluetooth, and Android advertising-ID permissions are present. The manifest removes `ACCESS_WIFI_STATE`, which is consistent with the SDK documentation’s COPPA-related guidance when the application is not supposed to use Wi-Fi state for targeting. The child-directed and mixed-audience values must still match the real audience and privacy configuration; they should not be treated as harmless defaults.

The Start.io app ID is a single hard-coded value, `207814611`, exposed through `BuildConfig.START_IO_APP_ID`. The phone and TV flavors share it. No separate Start.io app IDs, placement IDs, or flavor-specific Start.io configuration were found.

### Splash and consent sequence

`SplashActivity` creates the Compose UI first, then calls `ConsentManager.requestConsent()`. Once UMP finishes, the app waits for `AdsConfigurationManager.awaitLoaded()`. Start.io initialization is requested only if the remote configuration enables `startIo`.

`ConsentManager` first propagates consent to enabled networks, including Start.io, and then the callback starts the SDKs. `StartAppAdManager.preloadAds()` checks `AdEligibility.canRequestNetwork(..., START_IO)` before calling:

```kotlin
StartAppSDK.initParams(context.applicationContext, BuildConfig.START_IO_APP_ID)
    .setReturnAdsEnabled(false)
    .setCallback { ... }
    .init()
```

On successful initialization, the manager marks `isInitialised`, updates its `StateFlow`, applies consent again, and releases any banner or inline-ad requests that were queued while initialization was pending.

The app also retries Start.io initialization when the process returns to the foreground and after the user changes privacy settings. This is useful when remote configuration or consent was unavailable during the first launch.

### Eligibility behavior

Every Start.io request re-checks `AdEligibility.canRequestNetwork()`. The check includes the remote enable/disable flag and UMP eligibility. On Fire TV/Android TV-like devices without Google Play Services, secondary networks can be eligible after the consent flow completes even when Google’s normal `canRequestAds()` path is unavailable. This is an intentional accommodation for Fire TV, not a Start.io-specific behavior.

The important consequence is that Start.io does not initialize merely because its dependency is present. It needs all of the following at the relevant time:

1. The remote Start.io network flag must be enabled.
2. The UMP/Fire TV eligibility path must allow secondary-network requests.
3. Start.io initialization must have completed before a direct request can render.
4. The current Activity/container must still be valid when the asynchronous callback arrives.

## Active placement paths

### Banners

The active shared banner path is in `BannerFallbackDispatcher` and runs in this order:

1. Unity
2. AdMob
3. Start.io
4. InMobi

Start.io therefore is not the primary banner provider despite preview text and some comments saying “Start.io primary.” The dispatcher gives Start.io a five-second timeout. On success it calls `finish()` and preserves the created view. On failure or timeout it clears the container and proceeds to InMobi. Per-container request state prevents a late Start.io callback from replacing a later provider’s banner.

This path is used by both `BannerAdView` on mobile and `TvBannerAdView` on TV. The phone and TV wrappers select different AdMob unit IDs, but the Start.io fallback itself uses the same app ID and the same banner request code. The TV wrapper adds D-pad focus behavior around the shared host; it does not provide a Start.io-specific TV presentation.

The direct `StartAppBannerAdView` wrapper exists but no active screen call site was found. It starts a Start.io request directly inside `AndroidView` creation and removes child views on disposal, but it does not cancel or invalidate the manager’s queued/asynchronous request. This makes it unsafe as a standalone reusable component if the Composable leaves the screen before initialization or before `BannerRequest.load()` returns.

### MREC and COVER

`StartAppMrecAdView` and `StartAppCoverAdView` are thin wrappers around `StartAppAdManager.loadInlineAd()`, using `BannerFormat.MREC` and `BannerFormat.COVER`. The manager uses the documented advanced `BannerRequest` flow and passes `AdPreferences` when an ad tag is supplied. The official placement guide identifies MREC as 300×250 and Cover as a 1200×628/7-style format.[2] [4]

No active call site for either wrapper was found in the current source tree. They are available API components, not currently used placements. Their `DisposableEffect` removes the child views, but it has the same cancellation problem as the direct banner wrapper: the underlying request is not represented by a cancellable request token, and a pending initialization action captures the Activity and container.

The wrappers also use `heightIn(min = 250.dp)` and `heightIn(min = 157.dp)`. Those are layout minimums rather than strict SDK-size enforcement. They may be reasonable visual reservations, but actual creative dimensions and aspect ratio should be verified on physical phone and TV devices.

### Interstitials

`InterstitialFallbackDispatcher` uses this sequence:

1. A ready Unity interstitial, waiting up to 1.5 seconds.
2. Start.io loaded on demand, with a 2.5-second load timeout.
3. A ready InMobi interstitial.
4. AdMob, with a bounded readiness wait.

The Start.io call creates a new `StartAppAd`, loads it, and only calls `showAd()` after `onReceiveAd()`. It uses `AdDisplayListener` and records the shared fullscreen cooldown only from `adDisplayed()`. `adHidden()` completes the fallback chain; `adNotDisplayed()` and exceptions report the ad as unavailable.

This is a deliberate low-latency design. It does not wait indefinitely for Start.io inventory, and it does not launch a competing provider after Start.io has begun showing. The trade-off is that available inventory arriving after the short timeout is ignored and the transition proceeds without Start.io.

### Rewarded video

`RewardedFallbackDispatcher` uses Unity first, then Start.io, then InMobi and AdMob. If no rewarded inventory is ready, the existing product policy may fall back to a standard interstitial. That standard interstitial does not invoke `onRewarded`, so the user can see an ad without receiving the reward. This is a product choice that should be clearly communicated by the UI; it is not equivalent to a rewarded ad.

The Start.io rewarded path correctly uses:

```kotlin
ad.setVideoListener(object : VideoListener {
    override fun onVideoCompleted() { ... }
})
ad.loadAd(StartAppAd.AdMode.REWARDED_VIDEO, listener)
```

The official demo requires `AdMode.REWARDED_VIDEO` and a `VideoListener` completion callback before showing the ad.[1] The implementation guards reward delivery with `AtomicBoolean`, so the reward should be delivered at most once.

There are two cautions. First, the callback is suppressed if `settled` has already become true. That is normally correct because a reward should be delivered only after the video completes, but runtime testing should confirm Start.io’s callback ordering on every target device. Second, all fullscreen formats share a two-minute `FullscreenAdPolicy` cooldown. A Start.io interstitial, Unity interstitial, InMobi fullscreen ad, AdMob fullscreen ad, or app-open impression can therefore suppress a subsequent Start.io rewarded request. This is intentional frequency control, but it can make the rewarded button appear to do nothing unless the UI explains that the cooldown is active.

### Native ads

The active native dispatcher rotates among AdMob, Start.io, and InMobi. Start.io is not always first. `NativeAdFallbackDispatcher` increments a process-level starting index for each placement, then advances only when the selected provider fails.

The Start.io native implementation matches the documented flow:

- `NativeAdPreferences().setAdsNumber(1)`
- `setAutoBitmapDownload(true)`
- `setPrimaryImageSize(2)` for 150×150 imagery
- `StartAppNativeAd.loadAd(...)`
- read the first `NativeAdDetails`
- call `registerViewForInteraction()` on an Android `View`
- call `unregisterView()` on disposal

The official documentation specifically says the native view must be registered for interaction and that `IntrinsicSize.Max` is important for a clickable Compose layout.[1] The app uses `IntrinsicSize.Max` and does register an interaction view, which is a strong part of this integration.

The native component is active in the mobile Settings screen and through `SectionNativeAd` placements. It is not directly used as a TV-only component in the source tree. TV screens can still use the shared native dispatcher if their common screen code includes `SectionNativeAd`, but no TV-specific Start.io native implementation or D-pad interaction design was found.

The native interaction view is a transparent/focusable Android `View` layered over the Compose content. This should be tested carefully on TV because focus, click interception, and accessibility behavior can differ from touch devices. The code handles center/Enter key events, but it does not visibly indicate focus on the ad itself.

### Splash and exit/return helpers

`StartAppAdManager` still exposes:

- `showSplash(activity, savedInstanceState)` using `StartAppAd.showSplash(...)`
- `showExitAd(activity)` using `StartAppAd.onBackPressed(...)`

No call sites were found for either method. The manifest also disables splash and return ads. More importantly, Start.io’s current placement guide says splash and return ads were deprecated from Android SDK 5.0.2, and the changelog records `NAPP_SPLASH` and `INAPP_RETURN` deprecation in 5.0.2.[3] These methods are dead and misleading in a 5.3.1 integration. They should be removed or isolated behind a clearly documented legacy compatibility layer rather than retained as apparently supported features.

## Consent and privacy review

The app passes Start.io’s documented `pas` flag through `StartAppSDK.setUserConsent(context, "pas", timestamp, personalized)`. It also forwards the UMP `IABUSPrivacy_String` through `StartAppSDK.getExtras(context)`. Start.io’s current integration documentation explicitly documents both the `pas` consent API and the `IABUSPrivacy_String` extra.[1]

The app calculates personalization as follows when `IABTCF_gdprApplies` is `1`:

- TCF purposes 1, 3, and 4 must be allowed.
- The Start.io vendor bit must be allowed.
- The vendor ID is hard-coded as 1216.

The vendor ID is currently corroborated by public TCF vendor lists as Start.io Inc, but hard-coding a vendor bit position is inherently maintenance-sensitive because vendor lists and CMP storage formats can change. Verify the ID against the live UMP/TCF Global Vendor List whenever the CMP or SDK is upgraded.[5]

The main implementation weakness is the timestamp. `applyConsent()` creates and persists the current timestamp if no timestamp exists, before it necessarily knows when the user made a consent decision. Start.io’s documentation says the timestamp should represent the specific time consent was given.[1] `recordConsentUpdate()` corrects the timestamp for some required-form flows and privacy-options changes, but existing consent, no-form, error, and some first-run paths can still use the synthetic initial timestamp. Store the timestamp at the actual UMP decision point, and do not create a consent timestamp merely because Start.io is being initialized.

Also verify that the deployed UMP message actually includes Start.io as a vendor and exposes the relevant purposes. A global `canRequestAds()` result is not by itself proof that Start.io may receive personalized advertising signals.

## Confirmed issues and recommendations

### High priority

**Remove the deprecated splash/return implementation.** The methods are unused, disabled in the manifest, and deprecated by the current SDK line. Keeping them increases maintenance and creates a false impression that the app supports Start.io splash or exit ads.

**Add cancellation or generation invalidation to direct inline wrappers.** `StartAppBannerAdView` and `StartAppInlineAdView` remove their container on disposal but do not cancel a pending `BannerRequest` or a queued initialization action. A late callback can attempt to add a view to a detached container or retain an Activity longer than intended. The shared `BannerFallbackDispatcher` already has a per-container cancellation design; direct wrappers should use the same request-state abstraction, or the direct wrappers should be removed in favor of the shared dispatcher.

**Fix consent timestamp persistence.** Record the timestamp only after UMP has completed a consent decision or after the privacy-options form changes the decision. Keep the `pas` boolean and timestamp as one logically consistent update.

### Medium priority

**Remove the production Toast from initialization.** `"Start.io initialized successfully"` is displayed as a `Toast.LENGTH_LONG` on every successful initialization. It is noisy on phones and especially inappropriate on TV. Keep the log entry and expose diagnostics only through debug logging or an internal ad-debug screen.

**Make all terminal callbacks consistently main-threaded.** Most asynchronous branches use `runOnMain`, but early eligibility and cooldown exits call callbacks directly. The current dispatchers generally enter on the main thread, so this may not fail today, but the manager API should guarantee callback thread behavior rather than relying on callers.

**Add lifecycle checks to queued requests.** Pending initialization actions capture `Activity`, `ViewGroup`, and callback closures. Before executing a queued request, verify that the Activity is not finishing/destroyed and that the container is still attached or still represents the current request generation.

**Clarify the standard-interstitial fallback for rewarded requests.** If the product intentionally allows a non-rewarded ad when rewarded inventory is unavailable, the UI and analytics should distinguish “rewarded unavailable; standard interstitial shown” from a genuine reward flow. Otherwise, remove that fallback to avoid user confusion.

### Lower priority

**Correct stale comments and preview labels.** The shared banner order is Unity → AdMob → Start.io → InMobi, and the native dispatcher rotates AdMob → Start.io → InMobi. Comments claiming Start.io is primary are inaccurate.

**Add Start.io-specific runtime tests.** Test initialization after consent, denied personalization with contextual ads still allowed, Fire TV without Google Play Services, process recreation, Activity destruction during initialization, banner timeout followed by InMobi, late Start.io callbacks, native disposal, fullscreen cooldown, and reward callback ordering.

**Decide whether direct Start.io placement components are needed.** MREC, COVER, and the direct banner wrapper are currently unused. Removing unused public components reduces surface area. If they are retained for future placements, document ownership, cancellation, expected dimensions, and TV focus behavior.

**Verify the single shared app ID strategy.** A shared Start.io app ID can be intentional, but confirm in the Start.io portal that both phone and TV traffic is permitted and that reporting can distinguish the form factors. The source contains no Start.io-specific TV app or placement configuration.

## Final conclusion

The Start.io SDK integration is substantially correct at the API level for version 5.3.1. The app uses the documented initialization, banner, native, interstitial, and rewarded patterns, and the custom fallback dispatchers include useful timeout and stale-callback protection.

The highest-value improvements are architectural: remove deprecated splash/return code, make all direct inline requests cancellable, correct consent timestamp handling, remove the initialization Toast, and test the shared cooldown and reward semantics on actual phone and TV/Fire TV devices. Start.io is currently a fallback provider rather than a primary provider, and MREC/COVER plus direct banner wrappers are defined but not actively placed.

## References

[1]: https://support.start.io/hc/en-us/articles/360014774799-Integration-via-Maven "Start.io Android SDK 5.3.1 Integration via Maven"

[2]: https://github.com/StartApp-SDK/android-sdk-demo "Start.io Android SDK Demo"

[3]: https://support.start.io/hc/en-us/articles/5813405015442-Android-SDK-Change-Log "Start.io Android SDK Change Log"

[4]: https://support.start.io/hc/en-us/articles/360010475814-A-Guide-to-Our-Ad-Types-Placements "Start.io Ad Types and Placements"

[5]: https://developers.bidmachine.io/sdk/general/tcf-vendors "TCF Vendor List showing Start.io vendor 1216"
