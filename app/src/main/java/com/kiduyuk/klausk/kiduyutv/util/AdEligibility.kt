package com.kiduyuk.klausk.kiduyutv.util

import android.content.Context
import android.util.Log
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability

/**
 * The single eligibility decision used before advertising SDKs load or display
 * inventory. The authorized user's opt-out suppresses all ad networks, and
 * unresolved or denied UMP eligibility still fails closed.
 */
object AdEligibility {
    private const val TAG = "AdEligibility"
    @Volatile private var googlePlayServicesAvailable: Boolean? = null

    fun canRequestAds(context: Context): Boolean {
        if (SettingsManager(context).isAdsDisabled()) {
            Log.i(TAG, "Ad request suppressed by the authorized user's ad preference")
            return false
        }
        val allowed = try {
            ConsentManager.canRequestAds(context).also { consentAllowsRequests ->
                if (!consentAllowsRequests) {
                    Log.i(TAG, "Ad request suppressed because UMP does not allow requests")
                }
            }
        } catch (error: Exception) {
            Log.w(TAG, "Unable to evaluate ad eligibility", error)
            false
        }
        return allowed
    }

    /**
     * Determines whether non-AdMob networks may request ads.
     *
     * Fire OS may not provide Google Play Services, so a completed UMP flow
     * can exist without Google Mobile Ads reporting canRequestAds(). Secondary
     * networks use their non-personalized mode in that case. AdMob continues
     * to use [canRequestAds] and is never enabled by this method.
     *
     * A viewer who answered the form and refused consent is not covered by
     * that exception: the missing Play Services, not the refusal, is what the
     * fallback exists for.
     */
    fun canRequestSecondaryAds(context: Context): Boolean {
        if (SettingsManager(context).isAdsDisabled()) return false
        return try {
            if (ConsentManager.hasUserDeclinedAds(context)) {
                Log.i(TAG, "Secondary ad request suppressed because the viewer declined consent")
                return false
            }
            canRequestAds(context) ||
                (UpdateUtil.isFireTvDevice(context) && ConsentManager.hasCompletedConsentFlow())
        } catch (error: Exception) {
            Log.w(TAG, "Unable to evaluate secondary ad eligibility", error)
            false
        }
    }

    fun canRequestNetwork(
        context: Context,
        network: AdsConfigurationManager.Network
    ): Boolean {
        if (SettingsManager(context).isAdsDisabled()) return false
        if (!AdsConfigurationManager.isEnabled(network)) return false
        return isNetworkEligible(
            context = context,
            network = network,
            canRequest = canRequestAds(context)
        )
    }

    fun canRequestAnyNetwork(context: Context): Boolean {
        if (SettingsManager(context).isAdsDisabled()) return false
        val enabledNetworks = AdsConfigurationManager.Network.values()
            .filter { AdsConfigurationManager.isEnabled(it) }
        if (enabledNetworks.isEmpty()) return false

        val canRequest = canRequestAds(context)
        val fireTv = !canRequest && UpdateUtil.isFireTvDevice(context)
        val consentCompleted = fireTv && ConsentManager.hasCompletedConsentFlow()
        val hasGooglePlayServices = canRequest &&
            (AdsConfigurationManager.Network.ADMOB in enabledNetworks) &&
            hasGooglePlayServices(context)
        val userDeclined = ConsentManager.hasUserDeclinedAds(context)
        return enabledNetworks.any { network ->
            isNetworkEligible(
                network = network,
                enabled = true,
                hasGooglePlayServices = hasGooglePlayServices,
                canRequestAds = canRequest,
                isFireTv = fireTv && network != AdsConfigurationManager.Network.ADMOB,
                consentFlowCompleted = consentCompleted,
                userDeclinedAds = userDeclined
            )
        }
    }

    private fun isNetworkEligible(
        context: Context,
        network: AdsConfigurationManager.Network,
        canRequest: Boolean
    ): Boolean {
        val isFireTv = !canRequest &&
            network != AdsConfigurationManager.Network.ADMOB &&
            UpdateUtil.isFireTvDevice(context)
        val consentCompleted = isFireTv && ConsentManager.hasCompletedConsentFlow()
        return isNetworkEligible(
            network = network,
            enabled = true,
            hasGooglePlayServices = network != AdsConfigurationManager.Network.ADMOB ||
                (canRequest && hasGooglePlayServices(context)),
            canRequestAds = canRequest,
            isFireTv = isFireTv,
            consentFlowCompleted = consentCompleted,
            userDeclinedAds = ConsentManager.hasUserDeclinedAds(context)
        )
    }

    private fun hasGooglePlayServices(context: Context): Boolean {
        googlePlayServicesAvailable?.let { return it }
        return synchronized(this) {
            googlePlayServicesAvailable ?: run {
                val available = try {
                    GoogleApiAvailability.getInstance()
                        .isGooglePlayServicesAvailable(context.applicationContext) ==
                        ConnectionResult.SUCCESS
                } catch (error: Exception) {
                    Log.w(TAG, "Unable to check Google Play Services availability", error)
                    false
                }
                googlePlayServicesAvailable = available
                available
            }
        }
    }

    internal fun isNetworkEligible(
        network: AdsConfigurationManager.Network,
        enabled: Boolean,
        hasGooglePlayServices: Boolean,
        canRequestAds: Boolean,
        isFireTv: Boolean,
        consentFlowCompleted: Boolean,
        userDeclinedAds: Boolean = false
    ): Boolean {
        if (!enabled) return false
        // A refusal is final for every network. The Fire TV exception below
        // exists for devices where UMP cannot run, not for a viewer who
        // answered the form and said no.
        if (userDeclinedAds) return false
        return when (network) {
            AdsConfigurationManager.Network.ADMOB -> canRequestAds && hasGooglePlayServices
            else -> canRequestAds || (isFireTv && consentFlowCompleted)
        }
    }
}
