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

    @Test
    fun declinedConsentBlocksTheFireTvFallback() {
        // UMP reports OBTAINED with canRequestAds() == false when the viewer
        // answered the form and refused. That refusal must not be mistaken for
        // a device where UMP never ran.
        listOf(
            AdsConfigurationManager.Network.START_IO,
            AdsConfigurationManager.Network.INMOBI,
            AdsConfigurationManager.Network.UNITY_ADS
        ).forEach { network ->
            assertFalse(
                AdEligibility.isNetworkEligible(
                    network = network,
                    enabled = true,
                    hasGooglePlayServices = false,
                    canRequestAds = false,
                    isFireTv = true,
                    consentFlowCompleted = true,
                    userDeclinedAds = true
                )
            )
        }
    }

    @Test
    fun declinedConsentBlocksAdMobEvenWhenUmpAllowsRequests() {
        assertFalse(
            AdEligibility.isNetworkEligible(
                network = AdsConfigurationManager.Network.ADMOB,
                enabled = true,
                hasGooglePlayServices = true,
                canRequestAds = true,
                isFireTv = false,
                consentFlowCompleted = true,
                userDeclinedAds = true
            )
        )
    }
}
