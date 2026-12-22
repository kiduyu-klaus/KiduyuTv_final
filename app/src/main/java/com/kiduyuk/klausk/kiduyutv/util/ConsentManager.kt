package com.kiduyuk.klausk.kiduyutv.util

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.google.android.ump.ConsentForm
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.FormError
import com.google.android.ump.UserMessagingPlatform
import com.inmobi.sdk.InMobiSdk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

/**
 * Manages GDPR consent using Google's User Messaging Platform (UMP).
 * Required for EEA users before showing ads.
 *
 * After UMP resolves, Start.io receives its documented `pas` personalization
 * flag and Unity Ads receives its consent, non-behavioural, and US opt-out
 * flags. Unity also forwards the TC string, but only when UMP actually ran.
 */
object ConsentManager {

    private const val TAG = "ConsentManager"
    // Current IAB GVL v3 entry (vendor-list version 183, 2026-10-29).
    // Keep this aligned with Start.io's registered TCF vendor entry.
    private const val START_IO_TCF_VENDOR_ID = 1216

    private const val TCF_GDPR_APPLIES_KEY = "IABTCF_gdprApplies"
    private const val TCF_PURPOSE_CONSENTS_KEY = "IABTCF_PurposeConsents"
    private const val TCF_VENDOR_CONSENTS_KEY = "IABTCF_VendorConsents"
    private const val TCF_TC_STRING_KEY = "IABTCF_TCString"
    private const val US_PRIVACY_STRING_KEY = "IABUSPrivacy_String"

    /** TCF purposes gating personalized ads: storage, ad selection, measurement. */
    private val PERSONALIZATION_PURPOSE_IDS = listOf(1, 3, 4)

    @Volatile private var consentResolved = false
    @Volatile private var consentFlowCompleted = false
    @Volatile private var consentInformation: ConsentInformation? = null
    private val _consentFlowCompletedState = MutableStateFlow(false)
    val consentFlowCompletedState: StateFlow<Boolean> = _consentFlowCompletedState.asStateFlow()

    fun interface OnConsentGatheringCompleteListener {
        fun consentGatheringComplete(error: FormError?)
    }

    /**
     * Requests the latest consent information and shows a consent form if required.
     * Call from SplashActivity before initializing any ad SDK.
     *
     * After the user dismisses the form (or if no form is required), Start.io's
     * personalization flag is refreshed; Unity reads the stored TCF string.
     *
     * @param activity The calling Activity (needed to show the form).
     * @param onComplete Fires when consent has been handled — initialize ad SDKs here.
     */
    fun requestConsent(activity: Activity, onComplete: () -> Unit) {
        gatherConsent(activity) { formError ->
            if (formError != null) {
                Log.w(TAG, "Consent gathering completed with error: ${formError.message}")
            }
            if (consentResolved) {
                // Propagate refusals too: every network must learn that
                // personalization is no longer permitted, not just the ones
                // that were allowed to request before.
                propagateConsentToAllNetworks(activity)
            }
            onComplete()
        }
    }

    /**
     * Requests fresh UMP consent information on every app launch and lets UMP
     * load and show the consent form when required.
     */
    fun gatherConsent(
        activity: Activity,
        onConsentGatheringCompleteListener: OnConsentGatheringCompleteListener
    ) {
        consentFlowCompleted = false
        _consentFlowCompletedState.value = false
        val params = ConsentRequestParameters.Builder()
            .setTagForUnderAgeOfConsent(false)
            .build()

        val consentInfo = getConsentInformation(activity)

        consentInfo.requestConsentInfoUpdate(
            activity,
            params,
            {
                val consentStatusAfterUpdate = consentInfo.consentStatus
                Log.i(
                    TAG,
                    "Consent info updated: status=${consentInfo.consentStatus} " +
                        "formAvailable=${consentInfo.isConsentFormAvailable}"
                )

                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { formError ->
                    if (formError != null) {
                        Log.w(TAG, "UMP consent form flow completed with error: ${formError.message}")
                    }
                    consentResolved = formError == null || consentInfo.canRequestAds()
                    consentFlowCompleted = true
                    _consentFlowCompletedState.value = true
                    Log.i(
                        TAG,
                        "Consent form flow completed: resolved=$consentResolved " +
                            "canRequestAds=${consentInfo.canRequestAds()}"
                    )
                    if (formError == null &&
                        consentStatusAfterUpdate == ConsentInformation.ConsentStatus.REQUIRED
                    ) {
                        StartAppAdManager.recordConsentUpdate(activity)
                    }
                    onConsentGatheringCompleteListener.consentGatheringComplete(formError)
                }
            },
            { formError ->
                // UMP can report a transient update error even when its
                // persisted consent state already permits ad requests (for
                // example, outside the EEA or while the consent server is
                // temporarily unreachable). Trust UMP's authoritative
                // canRequestAds() result instead of permanently suppressing
                // all ads for the rest of this process.
                val requestsAllowed = consentInfo.canRequestAds()
                consentResolved = requestsAllowed
                consentFlowCompleted = true
                _consentFlowCompletedState.value = true
                Log.w(TAG, "Consent info update failed: ${formError.message}")
                Log.i(TAG, "Consent fallback: resolved=$consentResolved canRequestAds=$requestsAllowed")
                onConsentGatheringCompleteListener.consentGatheringComplete(formError)
            }
        )
    }

    fun hasResolvedConsent(): Boolean = consentResolved

    /** True after UMP has completed its update/form decision for this process. */
    fun hasCompletedConsentFlow(): Boolean = consentFlowCompleted

    /**
     * True when the viewer answered the UMP form and refused ad consent.
     *
     * [hasCompletedConsentFlow] cannot tell that refusal apart from a device
     * where UMP never ran at all (Fire OS without Play Services), which is why
     * the Fire TV fallback in [AdEligibility] needs this separate signal.
     */
    fun hasUserDeclinedAds(context: Context): Boolean {
        return try {
            val info = getConsentInformation(context)
            !info.canRequestAds() &&
                info.consentStatus == ConsentInformation.ConsentStatus.OBTAINED
        } catch (error: Exception) {
            Log.w(TAG, "Unable to read the consent status", error)
            false
        }
    }

    /**
     * Refreshes each network's explicit consent flags after UMP resolves.
     * Unity Ads also consumes the stored IAB TCF string directly.
     *
     * Wortise is inactive in the current app configuration and retains its own
     * consent flow if it is enabled in a future release.
     */
    private fun propagateConsentToAllNetworks(context: Context) {
        Log.i(TAG, "Propagating consent to networks using UMP's stored privacy signals")

        // ── StartApp ──────────────────────────────────────────────────────
        // Applied explicitly rather than left to SDK initialisation, so a consent
        // change reaches a Start.io SDK that is already running.
        StartAppAdManager.applyConsent(context)

        // ── Unity Ads ─────────────────────────────────────────────────────
        // The SDK forwards the TC string, but it is only written when UMP runs.
        // Explicit flags keep Unity contextual on devices where UMP cannot run.
        UnityAdManager.applyConsent(context)

        // InMobi 11.5.x automatically reads UMP's TCF/GPP CMP signals at
        // initialization; update the in-memory GDPR signal when privacy options
        // change during the same process.
        InMobiAdManager.updateConsent(context)

        // ── Wortise ───────────────────────────────────────────────────────
        // Wortise runs its own consent CMP after SDK initialization.
        Log.i(TAG, "Wortise consent is requested after SDK initialization.")
    }

    /**
     * Checks if ads can be requested based on consent status.
     */
    fun canRequestAds(context: Context): Boolean {
        return try {
            val info = getConsentInformation(context)
            info.canRequestAds()
        } catch (e: Exception) {
            Log.w(TAG, "Error checking consent status: ${e.message}")
            false
        }
    }

    /** Builds the GDPR object required by InMobiSdk.init/updateGDPRConsent. */
    fun getInMobiConsentObject(context: Context): JSONObject? {
        return try {
            val preferences = umpPreferences(context)
            val gdprApplies = preferences.all[TCF_GDPR_APPLIES_KEY]?.toString()
                ?: return null
            val consent = JSONObject()
                .put(InMobiSdk.IM_GDPR_CONSENT_GDPR_APPLIES, gdprApplies)
            val tcString = preferences.all[TCF_TC_STRING_KEY]?.toString().orEmpty()
            if (tcString.isNotBlank()) {
                consent.put(InMobiSdk.IM_GDPR_CONSENT_IAB, tcString)
                consent.put(InMobiSdk.IM_GDPR_CONSENT_AVAILABLE, true)
            } else {
                consent.put(InMobiSdk.IM_GDPR_CONSENT_AVAILABLE, false)
            }
            consent
        } catch (error: Exception) {
            Log.w(TAG, "Unable to build InMobi GDPR consent object", error)
            null
        }
    }

    /**
     * Returns true when UMP requires the app to expose a privacy options entry point.
     */
    fun isPrivacyOptionsRequired(context: Context): Boolean {
        return try {
            val info = getConsentInformation(context)
            info.privacyOptionsRequirementStatus ==
                    ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        } catch (e: Exception) {
            Log.w(TAG, "Error checking privacy options status: ${e.message}")
            false
        }
    }

    /**
     * Shows the Google UMP privacy options form.
     */
    fun showPrivacyOptionsForm(
        activity: Activity,
        onConsentFormDismissedListener: ConsentForm.OnConsentFormDismissedListener? = null
    ) {
        consentFlowCompleted = false
        _consentFlowCompletedState.value = false
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { formError ->
            consentResolved = canRequestAds(activity)
            consentFlowCompleted = true
            _consentFlowCompletedState.value = true
            if (formError != null) {
                Log.w(TAG, "Privacy options form error: ${formError.message}")
            } else {
                StartAppAdManager.recordConsentUpdate(activity)
            }
            propagateConsentToAllNetworks(activity)
            // The viewer just resolved consent in-app, so initialise the ad SDKs
            // now rather than waiting for the next process foreground.
            AdManager.retryInitIfEligible(activity)
            StartAppAdManager.retryInitIfEligible(activity)
            InMobiAdManager.retryInitIfEligible(activity)
            if (canRequestAds(activity)) {
                UnityAdManager.preloadAds(activity)
                // Wortise retry is temporarily disabled.
            }
            onConsentFormDismissedListener?.onConsentFormDismissed(formError)
        }
    }

    /**
     * Start.io's `pas` flag is true only when UMP records both the relevant
     * TCF purposes and Start.io's own vendor consent. Missing consent data
     * fails closed for personalization while ad requests remain eligible.
     */
    fun canShowStartIoPersonalizedAds(context: Context): Boolean {
        return try {
            val preferences = umpPreferences(context)
            when (preferences.all[TCF_GDPR_APPLIES_KEY]?.toString()) {
                // Start.io's own guidance requires this flag for GDPR-covered users.
                // Outside GDPR, no affirmative consent flag is required by that guidance.
                "0" -> return true
                "1" -> Unit
                else -> return false
            }

            val vendorConsents = preferences.all[TCF_VENDOR_CONSENTS_KEY]?.toString().orEmpty()
            val startIoVendorAllowed = vendorConsents.getOrNull(START_IO_TCF_VENDOR_ID - 1) == '1'
            val personalized = hasPersonalizationPurposes(preferences) && startIoVendorAllowed
            if (!personalized) {
                Log.i(TAG, "Start.io personalization denied by UMP purpose/vendor consent")
            }
            personalized
        } catch (e: Exception) {
            Log.w(TAG, "Unable to read Start.io TCF consent from UMP state", e)
            false
        }
    }

    /**
     * Consent flags for Unity Ads 4.21.
     *
     * The SDK has no consent-mode object; it exposes the `userConsent`,
     * `nonBehavioral` and `userOptOut` properties, and separately forwards the
     * TC string. The TC string is only written when UMP runs, so these flags are
     * what keep Unity contextual on devices where UMP cannot run at all.
     */
    data class UnityConsentSignals(
        val userConsent: Boolean,
        val nonBehavioral: Boolean,
        val userOptOut: Boolean
    )

    /**
     * Builds Unity's consent flags from UMP's stored privacy state.
     * Personalization fails closed to contextual ads whenever UMP recorded no
     * affirmative decision.
     */
    fun unityConsentSignals(context: Context): UnityConsentSignals {
        val optedOut = hasOptedOutOfSale(context)
        val personalized = !optedOut && canShowPersonalizedAds(context)
        return UnityConsentSignals(
            userConsent = personalized,
            nonBehavioral = !personalized,
            userOptOut = optedOut
        )
    }

    private fun canShowPersonalizedAds(context: Context): Boolean {
        return try {
            val preferences = umpPreferences(context)
            when (preferences.all[TCF_GDPR_APPLIES_KEY]?.toString()) {
                "1" -> hasPersonalizationPurposes(preferences)
                "0" -> true
                else -> false
            }
        } catch (error: Exception) {
            Log.w(TAG, "Unable to read TCF personalization consent", error)
            false
        }
    }

    private fun hasPersonalizationPurposes(preferences: SharedPreferences): Boolean {
        val purposeConsents = preferences.all[TCF_PURPOSE_CONSENTS_KEY]?.toString().orEmpty()
        return PERSONALIZATION_PURPOSE_IDS.all { purposeId ->
            purposeConsents.getOrNull(purposeId - 1) == '1'
        }
    }

    /**
     * True when the IAB US Privacy string records a sale opt-out.
     * The format is `1YNN`, where position three is the opt-out-of-sale flag.
     */
    private fun hasOptedOutOfSale(context: Context): Boolean {
        return try {
            val usPrivacy = umpPreferences(context).all[US_PRIVACY_STRING_KEY]?.toString().orEmpty()
            usPrivacy.length >= 3 && usPrivacy[2].equals('Y', ignoreCase = true)
        } catch (error: Exception) {
            Log.w(TAG, "Unable to read the US privacy string", error)
            false
        }
    }

    /** UMP writes its IAB privacy signals into this preferences file. */
    private fun umpPreferences(context: Context): SharedPreferences =
        context.getSharedPreferences("${context.packageName}_preferences", Context.MODE_PRIVATE)

    /**
     * Resets consent status (for testing purposes).
     */
    fun resetConsent(context: Context) {
        try {
            val info = getConsentInformation(context)
            info.reset()
            consentResolved = false
            consentFlowCompleted = false
            _consentFlowCompletedState.value = false
            Log.i(TAG, "Consent reset")
        } catch (e: Exception) {
            Log.w(TAG, "Error resetting consent: ${e.message}")
        }
    }

    private fun getConsentInformation(context: Context): ConsentInformation {
        consentInformation?.let { return it }
        return synchronized(this) {
            consentInformation ?: UserMessagingPlatform.getConsentInformation(
                context.applicationContext
            ).also { consentInformation = it }
        }
    }

}
