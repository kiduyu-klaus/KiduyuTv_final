package com.kiduyuk.klausk.kiduyutv.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdEligibilityTest {

    @Test
    fun admobRequiresConsentAndGooglePlayServices() {
        assertFalse(
            AdEligibility.isNetworkEligible(
                network = AdsConfigurationManager.Network.ADMOB,
                enabled = true,
                hasGooglePlayServices = false,
                canRequestAds = true,
                isFireTv = false,
                consentFlowCompleted = true
            )
        )
        assertFalse(
            AdEligibility.isNetworkEligible(
                network = AdsConfigurationManager.Network.ADMOB,
                enabled = true,
                hasGooglePlayServices = true,
                canRequestAds = false,
                isFireTv = true,
                consentFlowCompleted = true
            )
        )
    }

    @Test
    fun secondaryNetworkOnFireTvRequiresCompletedConsentFlow() {
        assertFalse(
            AdEligibility.isNetworkEligible(
                network = AdsConfigurationManager.Network.START_IO,
                enabled = true,
                hasGooglePlayServices = false,
                canRequestAds = false,
                isFireTv = true,
                consentFlowCompleted = false
            )
        )
        assertTrue(
            AdEligibility.isNetworkEligible(
                network = AdsConfigurationManager.Network.START_IO,
                enabled = true,
                hasGooglePlayServices = false,
                canRequestAds = false,
                isFireTv = true,
                consentFlowCompleted = true
            )
        )
        assertFalse(
            AdEligibility.isNetworkEligible(
                network = AdsConfigurationManager.Network.START_IO,
                enabled = true,
                hasGooglePlayServices = false,
                canRequestAds = false,
                isFireTv = false,
                consentFlowCompleted = true
            )
        )
    }

    @Test
    fun disabledNetworkIsNeverEligible() {
        assertFalse(
            AdEligibility.isNetworkEligible(
                network = AdsConfigurationManager.Network.INMOBI,
                enabled = false,
                hasGooglePlayServices = true,
                canRequestAds = true,
                isFireTv = false,
                consentFlowCompleted = true
            )
        )
    }
}
