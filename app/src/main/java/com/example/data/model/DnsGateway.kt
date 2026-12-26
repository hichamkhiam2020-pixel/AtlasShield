package com.example.data.model

enum class GatewayCategory {
    PRIVACY,
    ADBLOCK,
    CUSTOM,
}

data class DnsGateway(
    val id: String,
    val name: String,
    val ip: String,
    val region: String,
    val countryCode: String,
    val category: GatewayCategory,
    val badges: List<String>,
    val isCustom: Boolean = false,
    val customProfileId: Long? = null,
    val isImportedConf: Boolean = false,
)

object BuiltInGateways {
    val list: List<DnsGateway> = listOf(
        DnsGateway(
            id = "cf_standard",
            name = "Cloudflare Fast",
            ip = "1.1.1.1",
            region = "Global Anycast (Low Ping)",
            countryCode = "GL",
            category = GatewayCategory.PRIVACY,
            badges = listOf("No-Logs", "Fastest"),
        ),
        DnsGateway(
            id = "cf_malware",
            name = "Cloudflare Guard",
            ip = "1.1.1.2",
            region = "Global Anycast",
            countryCode = "GL",
            category = GatewayCategory.ADBLOCK,
            badges = listOf("Malware", "No-Logs"),
        ),
        DnsGateway(
            id = "adguard_default",
            name = "AdGuard Shield",
            ip = "94.140.14.14",
            region = "Europe / Anycast",
            countryCode = "EU",
            category = GatewayCategory.ADBLOCK,
            badges = listOf("Ad-Block", "Trackers"),
        ),
        DnsGateway(
            id = "quad9_secure",
            name = "Quad9 Privacy",
            ip = "9.9.9.9",
            region = "Switzerland / Anycast",
            countryCode = "CH",
            category = GatewayCategory.PRIVACY,
            badges = listOf("Swiss", "Threat Block"),
        ),
        DnsGateway(
            id = "mullvad_dns",
            name = "Mullvad AdBlock",
            ip = "194.242.2.3",
            region = "Sweden / Europe",
            countryCode = "SE",
            category = GatewayCategory.ADBLOCK,
            badges = listOf("No-Logs", "Ad-Block"),
        ),
        DnsGateway(
            id = "google_dns",
            name = "Google Public DNS",
            ip = "8.8.8.8",
            region = "Global Anycast",
            countryCode = "US",
            category = GatewayCategory.PRIVACY,
            badges = listOf("DNSSEC", "Anycast"),
        ),
        DnsGateway(
            id = "controld_ads",
            name = "Control D Guard",
            ip = "76.76.2.2",
            region = "Canada / Anycast",
            countryCode = "CA",
            category = GatewayCategory.ADBLOCK,
            badges = listOf("Ad-Block", "Trackers"),
        ),
        DnsGateway(
            id = "opendns_home",
            name = "OpenDNS Shield",
            ip = "208.67.222.222",
            region = "United States / Global",
            countryCode = "US",
            category = GatewayCategory.PRIVACY,
            badges = listOf("Phishing", "Reliable"),
        ),
    )

    fun default(): DnsGateway = list.first()
}

data class PublicIpInfo(
    val ip: String,
    val city: String,
    val country: String,
    val countryCode: String,
    val isp: String,
    val isLoaded: Boolean = false,
    val isOffline: Boolean = false,
)
