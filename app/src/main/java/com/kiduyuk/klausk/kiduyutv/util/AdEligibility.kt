package com.kiduyuk.klausk.kiduyutv.util

import android.content.Context
import android.util.Log

/**
 * The single consent eligibility decision used before advertising SDKs load
 * or display inventory. Product ad preferences do not disable ad serving;
 * unresolved or denied UMP eligibility still fails closed.
 */
object AdEligibility {
    private const val TAG = "AdEligibility"

    fun canRequestAds(context: Context): Boolean {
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
     */
    fun canRequestSecondaryAds(context: Context): Boolean {
        return try {
            canRequestAds(context) ||
                (UpdateUtil.isFireTvDevice(context) && ConsentManager.hasCompletedConsentFlow())
        } catch (error: Exception) {
            Log.w(TAG, "Unable to evaluate secondary ad eligibility", error)
            false
        }
    }
}
