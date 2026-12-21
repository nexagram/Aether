package com.example.engine

import android.net.Uri
import android.webkit.WebResourceResponse
import java.io.ByteArrayInputStream

/**
 * Built-in privacy engine for Aether: blocks known ad/tracker domains, upgrades HTTP->HTTPS,
 * and builds anti-fingerprinting JS snippets.
 */
object PrivacyShield {

    enum class BlockResult { ALLOW, AD, TRACKER }

    private val adDomains = setOf(
        "doubleclick.net", "googlesyndication.com", "googleadservices.com",
        "adservice.google.com", "pagead2.googlesyndication.com", "tpc.googlesyndication.com",
        "adnxs.com", "adsrvr.org", "advertising.com", "rubiconproject.com",
        "pubmatic.com", "openx.net", "criteo.com", "criteo.net", "taboola.com",
        "outbrain.com", "mgid.com", "popads.net", "popcash.net", "propellerads.com",
        "adsterra.com", "exoclick.com", "trafficjunky.net", "zedo.com",
        "media.net", "casalemedia.com", "smartadserver.com", "bidswitch.net",
        "indexww.com", "yieldmo.com", "sharethrough.com", "triplelift.com",
        "an.yandex.ru", "ads.youtube.com", "googleads.g.doubleclick.net",
        "static.doubleclick.net", "ad.doubleclick.net", "ads.twitter.com",
        "ads-api.twitter.com", "ads.tiktok.com", "analytics.tiktok.com",
        "adcolony.com", "applovin.com", "unityads.unity3d.com", "mopub.com",
    )

    private val trackerDomains = setOf(
        "google-analytics.com", "googletagmanager.com", "googletagservices.com",
        "connect.facebook.net", "pixel.facebook.com", "bat.bing.com",
        "mc.yandex.ru", "metrika.yandex.ru", "top-fwz1.mail.ru",
        "hotjar.com", "fullstory.com", "mixpanel.com", "amplitude.com",
        "segment.io", "segment.com", "heapanalytics.com", "mouseflow.com",
        "crazyegg.com", "scorecardresearch.com", "quantserve.com", "newrelic.com",
        "nr-data.net", "sentry.io", "bugsnag.com", "branch.io", "appsflyer.com",
        "adjust.com", "kochava.com", "clarity.ms", "omtrdc.net", "demdex.net",
        "bluekai.com", "rlcdn.com", "agkn.com", "exelator.com", "krxd.net",
        "log.tiktokv.com", "telemetry.microsoft.com", "vortex.data.microsoft.com",
    )

    private val pathPatterns = listOf(
        "/pagead/", "/adsbygoogle", "/doubleclick/", "/adserver/",
        "/banner_ad", "/popunder", "/pixel.gif", "/telemetry/", "/track.js",
        "/beacon.js", "/analytics.js", "/gtag/js", "/fbevents.js",
    )

    fun evaluateRequest(url: String, enabled: Boolean): BlockResult {
        if (!enabled) return BlockResult.ALLOW
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return BlockResult.ALLOW
        val host = uri.host?.lowercase() ?: return BlockResult.ALLOW
        val path = uri.path?.lowercase().orEmpty()

        if (adDomains.any { host == it || host.endsWith(".$it") }) {
            return BlockResult.AD
        }
        if (trackerDomains.any { host == it || host.endsWith(".$it") }) {
            return BlockResult.TRACKER
        }
        if (pathPatterns.any { path.contains(it) }) {
            return if (path.contains("ad")) BlockResult.AD else BlockResult.TRACKER
        }
        return BlockResult.ALLOW
    }

    fun emptyBlockedResponse(): WebResourceResponse = WebResourceResponse(
        "text/plain",
        "UTF-8",
        200,
        "Blocked by Aether Shield",
        mapOf("X-Aether-Shield" to "blocked"),
        ByteArrayInputStream(ByteArray(0)),
    )

    /**
     * Upgrades plain http:// URLs to https:// when HTTPS-Only mode is active.
     */
    fun upgradeUrl(rawUrl: String, httpsOnly: Boolean): Pair<String, Boolean> {
        if (!httpsOnly) return rawUrl to false
        return if (rawUrl.startsWith("http://", ignoreCase = true)) {
            val host = runCatching { Uri.parse(rawUrl).host?.lowercase() }.getOrNull()
            // Keep localhost / LAN addresses untouched
            if (host == "localhost" || host == "127.0.0.1" || host?.startsWith("192.168.") == true) {
                rawUrl to false
            } else {
                "https://" + rawUrl.removePrefix("http://").removePrefix("HTTP://") to true
            }
        } else {
            rawUrl to false
        }
    }

    /**
     * Normalizes user omnibox input into a valid URL or search query URL.
     */
    fun resolveOmniboxInput(input: String, searchQueryUrl: String, httpsOnly: Boolean): String {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return ""
        if (trimmed.startsWith("https://", ignoreCase = true)) return trimmed
        if (trimmed.startsWith("http://", ignoreCase = true)) {
            return upgradeUrl(trimmed, httpsOnly).first
        }
        val looksLikeDomain = !trimmed.contains(' ') &&
            trimmed.contains('.') &&
            !trimmed.startsWith('.') &&
            !trimmed.endsWith('.')
        return if (looksLikeDomain) {
            "https://$trimmed"
        } else {
            searchQueryUrl + Uri.encode(trimmed)
        }
    }

    /**
     * Lightweight anti-fingerprinting JS shield injected on page load.
     */
    val antiFingerprintScript: String = """
        (function() {
          try {
            if (window.__aetherShieldApplied) return;
            window.__aetherShieldApplied = true;
            Object.defineProperty(navigator, 'doNotTrack', { get: function() { return '1'; } });
            Object.defineProperty(navigator, 'globalPrivacyControl', { get: function() { return true; } });
            if (typeof navigator.hardwareConcurrency === 'number' && navigator.hardwareConcurrency > 4) {
              Object.defineProperty(navigator, 'hardwareConcurrency', { get: function() { return 4; } });
            }
            if (typeof navigator.deviceMemory === 'number') {
              Object.defineProperty(navigator, 'deviceMemory', { get: function() { return 4; } });
            }
          } catch (e) {}
        })();
    """.trimIndent()

    fun displayHost(url: String): String {
        if (url.isBlank()) return "aether://start"
        return runCatching {
            val host = Uri.parse(url).host
            if (!host.isNullOrBlank()) host.removePrefix("www.") else url
        }.getOrDefault(url)
    }
}
