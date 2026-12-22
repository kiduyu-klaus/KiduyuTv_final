package com.kiduyuk.klausk.kiduyutv.util

import android.content.Context
import android.util.Log
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import io.github.edsuns.adfilter.AdFilter

/**
 * Process-wide full EasyList-compatible filtering for WebViews.
 *
 * The native engine evaluates the complete WebResourceRequest, including the
 * document origin and resource context. It also supports cosmetic filters and
 * scriptlets, which the legacy domain-only AdvancedAdBlocker cannot parse.
 * AdvancedAdBlocker remains available as a fallback for callers that have not
 * migrated to this API yet.
 */
object FullEasyListEngine {
    private const val TAG = "FullEasyListEngine"
    private const val SUBSCRIPTION_PREFS = "full_easylist_engine"
    private const val SUBSCRIPTION_VERSION_KEY = "subscription_version"
    private const val SUBSCRIPTION_VERSION = 1

    private val FILTER_SUBSCRIPTIONS = listOf(
        "EasyList" to "https://easylist.to/easylist/easylist.txt",
        "EasyPrivacy" to "https://easylist.to/easylist/easyprivacy.txt",
        "Fanboy Annoyance" to "https://secure.fanboy.co.nz/fanboy-annoyance.txt",
        "AdGuard Mobile Ads" to "https://filters.adtidy.org/extension/chromium/filters/11.txt"
    )

    @Volatile
    private var engine: AdFilter? = null

    @Synchronized
    fun initialize(context: Context): Boolean {
        if (engine != null) return true

        return runCatching {
            val created = AdFilter.create(context.applicationContext)
            val preferences = context.getSharedPreferences(SUBSCRIPTION_PREFS, Context.MODE_PRIVATE)
            val installedVersion = preferences.getInt(SUBSCRIPTION_VERSION_KEY, 0)
            if (!created.hasInstallation || installedVersion < SUBSCRIPTION_VERSION) {
                FILTER_SUBSCRIPTIONS.forEach { (name, url) ->
                    val subscription = created.viewModel.addFilter(name, url)
                    created.viewModel.download(subscription.id)
                    Log.i(TAG, "Queued filter download: $name")
                }
                preferences.edit()
                    .putInt(SUBSCRIPTION_VERSION_KEY, SUBSCRIPTION_VERSION)
                    .apply()
            }
            engine = created
            true
        }.onFailure { error ->
            Log.w(TAG, "Full EasyList engine unavailable; using fallback", error)
        }.getOrDefault(false)
    }

    fun isAvailable(): Boolean = engine != null

    fun setupWebView(webView: WebView) {
        engine?.setupWebView(webView)
    }

    fun shouldIntercept(
        webView: WebView,
        request: WebResourceRequest
    ): WebResourceResponse? {
        val activeEngine = engine ?: return null
        return runCatching {
            activeEngine.shouldIntercept(webView, request).resourceResponse
        }.onFailure { error ->
            Log.w(TAG, "Full EasyList request matching failed for ${request.url}", error)
        }.getOrNull()
    }

    fun shouldBlock(webView: WebView, request: WebResourceRequest): Boolean {
        val activeEngine = engine ?: return false
        return runCatching {
            activeEngine.shouldIntercept(webView, request).shouldBlock
        }.onFailure { error ->
            Log.w(TAG, "Full EasyList navigation matching failed for ${request.url}", error)
        }.getOrDefault(false)
    }

    fun performScript(webView: WebView?, url: String?) {
        val activeEngine = engine ?: return
        runCatching {
            activeEngine.performScript(webView, url)
        }.onFailure { error ->
            Log.w(TAG, "Full EasyList page filtering failed for $url", error)
        }
    }
}
