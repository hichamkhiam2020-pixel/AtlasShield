package com.example.vpn

data class FilterDecision(
    val blocked: Boolean,
    val reason: String,
)

object DnsBlocklist {
    private val adTrackerDomains = setOf(
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "google-analytics.com",
        "app-measurement.com",
        "adservice.google.com",
        "admob.com",
        "ads.yahoo.com",
        "analytics.yahoo.com",
        "taboola.com",
        "outbrain.com",
        "criteo.com",
        "scorecardresearch.com",
        "quantserve.com",
        "applovin.com",
        "unityads.unity3d.com",
        "ironsrc.com",
        "chartboost.com",
        "mopub.com",
        "appsflyer.com",
        "adjust.com",
        "mixpanel.com",
        "amplitude.com",
        "branch.io",
        "hotjar.com",
        "segment.io",
        "flurry.com",
        "pubmatic.com",
        "rubiconproject.com",
        "openx.net",
        "adnxs.com",
        "amazon-adsystem.com",
        "media.net",
        "moatads.com",
    )

    private val malwareDomains = setOf(
        "malware.testing.google.test",
        "phishing.testing.google.test",
        "coin-hive.com",
        "coinhive.com",
        "cryptoloot.pro",
        "miner.pr0gramm.com",
        "evil-tracker.example",
    )

    private val socialTelemetryDomains = setOf(
        "graph.facebook.com",
        "connect.facebook.net",
        "pixel.facebook.com",
        "an.facebook.com",
        "ads.tiktok.com",
        "analytics.tiktok.com",
        "log-va.tiktokv.com",
        "ads-api.twitter.com",
        "analytics.twitter.com",
        "ads.linkedin.com",
        "px.ads.linkedin.com",
        "sc-analytics.appspot.com",
        "app-analytics-services.com",
    )

    private val adultDomains = setOf(
        "pornhub.com",
        "xvideos.com",
        "xnxx.com",
        "redtube.com",
        "xhamster.com",
        "onlyfans.com",
        "chaturbate.com",
    )

    fun evaluate(
        domain: String,
        blockAds: Boolean,
        blockMalware: Boolean,
        blockSocial: Boolean,
        blockAdult: Boolean,
        customBlocked: Set<String>,
        customAllowed: Set<String>,
    ): FilterDecision {
        val clean = domain.lowercase().trimEnd('.')
        if (matchesSet(clean, customAllowed)) {
            return FilterDecision(blocked = false, reason = "User Allow")
        }
        if (matchesSet(clean, customBlocked)) {
            return FilterDecision(blocked = true, reason = "Custom Rule")
        }
        if (blockMalware && matchesSet(clean, malwareDomains)) {
            return FilterDecision(blocked = true, reason = "Malware")
        }
        if (blockAds && matchesSet(clean, adTrackerDomains)) {
            return FilterDecision(blocked = true, reason = "Ads/Tracker")
        }
        if (blockSocial && matchesSet(clean, socialTelemetryDomains)) {
            return FilterDecision(blocked = true, reason = "Social Track")
        }
        if (blockAdult && matchesSet(clean, adultDomains)) {
            return FilterDecision(blocked = true, reason = "Adult Filter")
        }
        return FilterDecision(blocked = false, reason = "Forwarded")
    }

    private fun matchesSet(domain: String, ruleSet: Set<String>): Boolean {
        if (ruleSet.isEmpty()) return false
        if (domain in ruleSet) return true
        var idx = domain.indexOf('.')
        while (idx != -1 && idx + 1 < domain.length) {
            val suffix = domain.substring(idx + 1)
            if (suffix in ruleSet) return true
            idx = domain.indexOf('.', idx + 1)
        }
        return false
    }
}
