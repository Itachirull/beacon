package app.beacon.core.singbox

import app.beacon.core.model.DnsMode
import app.beacon.core.model.RoutingMode
import app.beacon.core.model.RoutingSettings
import app.beacon.core.parser.ProfileInputParser
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.assertFalse

class SingBoxConfigBuilderTest {
    private val parser = ProfileInputParser(clock = { 42L })
    private val builder = SingBoxConfigBuilder()
    private val json = Json.parseToJsonElement(
        builder.build(
            parser.parse(
                "vless://11111111-1111-1111-1111-111111111111@example.com:443" +
                    "?security=reality&sni=apple.com&fp=chrome&pbk=pubkey&sid=abcd#Main"
            ),
            SingBoxConfigSettings(dnsMode = DnsMode.Google, ipv6Enabled = true)
        )
    ).jsonObject

    @Test
    fun buildsTunInbound() {
        val inbound = json["inbounds"]!!.jsonArray.first().jsonObject

        assertEquals("tun", inbound["type"]!!.jsonPrimitive.content)
        assertEquals("mixed", inbound["stack"]!!.jsonPrimitive.content)
        assertTrue(inbound["address"]!!.jsonArray.size == 2)
        assertEquals(true, inbound["endpoint_independent_nat"]!!.jsonPrimitive.content.toBoolean())
        assertEquals("5m", inbound["udp_timeout"]!!.jsonPrimitive.content)
    }

    @Test
    fun buildsMixedInbound() {
        val profile = parser.parse(
            "vless://11111111-1111-1111-1111-111111111111@example.com:443" +
                "?security=reality&sni=apple.com&pbk=pubkey#Main"
        )
        val mixedJson = Json.parseToJsonElement(
            builder.build(profile, SingBoxConfigSettings(inboundMode = InboundMode.Mixed))
        ).jsonObject
        val inbound = mixedJson["inbounds"]!!.jsonArray.first().jsonObject

        assertEquals("mixed", inbound["type"]!!.jsonPrimitive.content)
        assertEquals("127.0.0.1", inbound["listen"]!!.jsonPrimitive.content)
        assertEquals("2080", inbound["listen_port"]!!.jsonPrimitive.content)
    }

    @Test
    fun buildsVlessRealityOutbound() {
        val outbound = json["outbounds"]!!.jsonArray.first().jsonObject
        val tls = outbound["tls"]!!.jsonObject
        val reality = tls["reality"]!!.jsonObject

        assertEquals("vless", outbound["type"]!!.jsonPrimitive.content)
        assertEquals("example.com", outbound["server"]!!.jsonPrimitive.content)
        assertEquals("bootstrap", outbound["domain_resolver"]!!.jsonPrimitive.content)
        assertEquals("apple.com", tls["server_name"]!!.jsonPrimitive.content)
        assertEquals("pubkey", reality["public_key"]!!.jsonPrimitive.content)
    }

    @Test
    fun buildsWarpEndpointAndRoutesGemini() {
        val profile = parser.parse(
            "vless://11111111-1111-1111-1111-111111111111@example.com:443" +
                "?security=reality&sni=apple.com&pbk=pubkey#Main"
        )
        val warpJson = Json.parseToJsonElement(
            builder.build(
                profile,
                SingBoxConfigSettings(
                    inboundMode = InboundMode.Mixed,
                    warpEnabled = true,
                    warpPrivateKey = "private",
                    warpLocalAddressV4 = "172.16.0.2",
                    warpPeerPublicKey = "peer",
                    warpEndpoint = "162.159.192.1:2408",
                    warpReserved = listOf(1, 2, 3),
                    routing = RoutingSettings(warpDomains = listOf("google.com"))
                )
            )
        ).jsonObject
        val endpoint = warpJson["endpoints"]!!.jsonArray.first().jsonObject
        val peer = endpoint["peers"]!!.jsonArray.first().jsonObject
        val warpRule = warpJson["route"]!!.jsonObject["rules"]!!.jsonArray[4].jsonObject

        assertEquals("wireguard", endpoint["type"]!!.jsonPrimitive.content)
        assertEquals("proxy", endpoint["detour"]!!.jsonPrimitive.content)
        assertEquals("162.159.192.1", peer["address"]!!.jsonPrimitive.content)
        assertEquals(listOf(1, 2, 3), peer["reserved"]!!.jsonArray.map { it.jsonPrimitive.int })
        assertEquals("google.com", warpRule["domain_suffix"]!!.jsonArray.first().jsonPrimitive.content)
        assertEquals("warp", warpRule["outbound"]!!.jsonPrimitive.content)
    }

    @Test
    fun routesPrivateNetworkDirectly() {
        val route = json["route"]!!.jsonObject
        val privateRule = route["rules"]!!.jsonArray[2].jsonObject

        assertEquals("route", privateRule["action"]!!.jsonPrimitive.content)
        assertEquals("direct", privateRule["outbound"]!!.jsonPrimitive.content)
        assertEquals("10.0.0.0/8", privateRule["ip_cidr"]!!.jsonArray[1].jsonPrimitive.content)
        assertEquals("remote", route["default_domain_resolver"]!!.jsonPrimitive.content)
        assertEquals("proxy", route["final"]!!.jsonPrimitive.content)
    }

    @Test
    fun doesNotInjectHiddenRuOrWarpRulesFromBuilder() {
        val profile = parser.parse(
            "vless://11111111-1111-1111-1111-111111111111@example.com:443" +
                "?security=reality&sni=apple.com&pbk=pubkey#Main"
        )
        val cleanJson = Json.parseToJsonElement(
            builder.build(
                profile,
                SingBoxConfigSettings(
                    warpEnabled = true,
                    warpPrivateKey = "private",
                    warpLocalAddressV4 = "172.16.0.2",
                    warpPeerPublicKey = "peer",
                    warpEndpoint = "162.159.192.1:2408",
                    routing = RoutingSettings()
                )
            )
        ).jsonObject

        val dnsRules = cleanJson["dns"]!!.jsonObject["rules"]!!.jsonArray
        val routeRules = cleanJson["route"]!!.jsonObject["rules"]!!.jsonArray

        assertTrue(dnsRules.none { rule -> rule.jsonObject["domain_suffix"]?.jsonArray?.any { it.jsonPrimitive.content == "ru" } == true })
        assertTrue(routeRules.none { rule -> rule.jsonObject["domain_suffix"]?.jsonArray?.any { it.jsonPrimitive.content == "ru" } == true })
        assertTrue(routeRules.none { rule -> rule.jsonObject["domain_suffix"]?.jsonArray?.any { it.jsonPrimitive.content == "google.com" } == true })
    }

    @Test
    fun usesRouteActionsForSniffAndDns() {
        val rules = json["route"]!!.jsonObject["rules"]!!.jsonArray

        assertEquals("sniff", rules[0].jsonObject["action"]!!.jsonPrimitive.content)
        assertEquals("hijack-dns", rules[1].jsonObject["action"]!!.jsonPrimitive.content)
    }

    @Test
    fun buildsNewDnsServerFormat() {
        val servers = json["dns"]!!.jsonObject["servers"]!!.jsonArray
        val bootstrap = servers[0].jsonObject
        val remote = servers[1].jsonObject

        assertEquals("udp", bootstrap["type"]!!.jsonPrimitive.content)
        assertEquals("1.1.1.1", bootstrap["server"]!!.jsonPrimitive.content)
        assertNull(bootstrap["detour"])
        assertEquals("https", remote["type"]!!.jsonPrimitive.content)
        assertEquals("dns.google", remote["server"]!!.jsonPrimitive.content)
        assertEquals("bootstrap", remote["domain_resolver"]!!.jsonPrimitive.content)
    }

    @Test
    fun addsCustomRoutingRules() {
        val profile = parser.parse(
            "vless://11111111-1111-1111-1111-111111111111@example.com:443" +
                "?security=reality&sni=apple.com&pbk=pubkey#Main"
        )
        val customJson = Json.parseToJsonElement(
            builder.build(
                profile,
                SingBoxConfigSettings(
                    routing = RoutingSettings(
                        mode = RoutingMode.ProxyAllExcept,
                        exceptionDomains = listOf("example.org"),
                        exceptionCidrs = listOf("10.10.10.0/24"),
                        androidPackages = listOf("org.example.app"),
                    ),
                    platform = RoutingPlatform.Android
                )
            )
        ).jsonObject

        val route = customJson["route"]!!.jsonObject
        val rules = route["rules"]!!.jsonArray
        val packageRule = rules[4].jsonObject
        val domainRule = rules[5].jsonObject
        val cidrRule = rules[6].jsonObject

        assertEquals("true", route["find_process"]!!.jsonPrimitive.content)
        assertEquals("local", route["default_domain_resolver"]!!.jsonPrimitive.content)
        assertEquals("org.example.app", packageRule["package_name"]!!.jsonArray.first().jsonPrimitive.content)
        assertEquals("direct", packageRule["outbound"]!!.jsonPrimitive.content)
        assertEquals("example.org", domainRule["domain_suffix"]!!.jsonArray.first().jsonPrimitive.content)
        assertEquals("direct", domainRule["outbound"]!!.jsonPrimitive.content)
        assertEquals("10.10.10.0/24", cidrRule["ip_cidr"]!!.jsonArray.first().jsonPrimitive.content)
        assertEquals("direct", cidrRule["outbound"]!!.jsonPrimitive.content)
    }

    @Test
    fun splitsDomainAndCidrIntoSeparateRules() {
        val profile = parser.parse(
            "vless://11111111-1111-1111-1111-111111111111@example.com:443" +
                "?security=reality&sni=apple.com&pbk=pubkey#Main"
        )
        val customJson = Json.parseToJsonElement(
            builder.build(
                profile,
                SingBoxConfigSettings(
                    routing = RoutingSettings(
                        mode = RoutingMode.DirectAllExcept,
                        exceptionDomains = listOf("example.org"),
                        exceptionCidrs = listOf("203.0.113.0/24")
                    )
                )
            )
        ).jsonObject

        val rules = customJson["route"]!!.jsonObject["rules"]!!.jsonArray
        val domainRule = rules[4].jsonObject
        val cidrRule = rules[5].jsonObject

        assertEquals("example.org", domainRule["domain_suffix"]!!.jsonArray.first().jsonPrimitive.content)
        assertNull(domainRule["ip_cidr"])
        assertEquals("203.0.113.0/24", cidrRule["ip_cidr"]!!.jsonArray.first().jsonPrimitive.content)
        assertNull(cidrRule["domain_suffix"])
    }

    @Test
    fun routingDefaultsContainNoBuiltInDomainPolicies() {
        val defaults = RoutingSettings.defaults()

        assertEquals(RoutingMode.ProxyAllExcept, defaults.mode)
        assertTrue(defaults.exceptionDomains.isNotEmpty())
        assertTrue(defaults.warpDomains.isEmpty())
        assertTrue(defaults.exceptionCidrs.isEmpty())
        assertFalse(RoutingSettings.builtInLocalCidrs().isEmpty())
    }

    @Test
    fun doesNotForceAllUdpToWarp() {
        val profile = parser.parse(
            "vless://11111111-1111-1111-1111-111111111111@example.com:443" +
                "?security=reality&sni=apple.com&pbk=pubkey#Main"
        )
        val warpJson = Json.parseToJsonElement(
            builder.build(
                profile,
                SingBoxConfigSettings(
                    warpEnabled = true,
                    warpPrivateKey = "private",
                    warpLocalAddressV4 = "172.16.0.2",
                    warpPeerPublicKey = "peer",
                    warpEndpoint = "162.159.192.1:2408",
                    routing = RoutingSettings()
                )
            )
        ).jsonObject

        val routeRules = warpJson["route"]!!.jsonObject["rules"]!!.jsonArray
        assertTrue(routeRules.none { rule ->
            val obj = rule.jsonObject
            obj["network"]?.let {
                it.jsonPrimitive.content == "udp" && obj["outbound"]?.jsonPrimitive?.content == "warp"
            } == true
        })
    }

    @Test
    fun rejectsQuicBeforeProxyRulesWhenProxyIsTcpOnly() {
        val profile = parser.parse(
            "vless://11111111-1111-1111-1111-111111111111@example.com:443" +
                "?security=reality&sni=apple.com&pbk=pubkey&flow=xtls-rprx-vision&sid=abcd#Main"
        )
        val customJson = Json.parseToJsonElement(
            builder.build(
                profile,
                SingBoxConfigSettings(
                    routing = RoutingSettings(
                        mode = RoutingMode.DirectAllExcept,
                        exceptionDomains = listOf("2ip.ru"),
                        desktopProcesses = listOf("Telegram.exe")
                    ),
                    platform = RoutingPlatform.Desktop
                )
            )
        ).jsonObject

        val rules = customJson["route"]!!.jsonObject["rules"]!!.jsonArray
        val processRejectRule = rules[4].jsonObject
        val domainRejectRule = rules[5].jsonObject
        val processProxyRule = rules[6].jsonObject
        val domainProxyRule = rules[7].jsonObject

        assertEquals("quic", processRejectRule["protocol"]!!.jsonArray.first().jsonPrimitive.content)
        assertEquals("Telegram.exe", processRejectRule["process_name"]!!.jsonArray.first().jsonPrimitive.content)
        assertEquals("reject", processRejectRule["action"]!!.jsonPrimitive.content)
        assertEquals("quic", domainRejectRule["protocol"]!!.jsonArray.first().jsonPrimitive.content)
        assertEquals("2ip.ru", domainRejectRule["domain_suffix"]!!.jsonArray.first().jsonPrimitive.content)
        assertEquals("reject", domainRejectRule["action"]!!.jsonPrimitive.content)
        assertEquals("Telegram.exe", processProxyRule["process_name"]!!.jsonArray.first().jsonPrimitive.content)
        assertEquals("proxy", processProxyRule["outbound"]!!.jsonPrimitive.content)
        assertEquals("2ip.ru", domainProxyRule["domain_suffix"]!!.jsonArray.first().jsonPrimitive.content)
        assertEquals("proxy", domainProxyRule["outbound"]!!.jsonPrimitive.content)
    }

    @Test
    fun doesNotRejectQuicWhenProxySupportsUdp() {
        val profile = parser.parse(
            "vless://11111111-1111-1111-1111-111111111111@example.com:443" +
                "?security=reality&sni=apple.com&pbk=pubkey#Main"
        )
        val customJson = Json.parseToJsonElement(
            builder.build(
                profile,
                SingBoxConfigSettings(
                    routing = RoutingSettings(
                        mode = RoutingMode.DirectAllExcept,
                        exceptionDomains = listOf("2ip.ru")
                    )
                )
            )
        ).jsonObject

        val rules = customJson["route"]!!.jsonObject["rules"]!!.jsonArray
        assertTrue(rules.none { rule ->
            val obj = rule.jsonObject
            obj["action"]?.jsonPrimitive?.content == "reject" &&
                obj["domain_suffix"]?.jsonArray?.any { it.jsonPrimitive.content == "2ip.ru" } == true
        })
    }

    @Test
    fun customDnsServersAreWrittenIntoConfig() {
        val profile = sampleProfile()

        val config = Json.parseToJsonElement(
            builder.build(
                profile,
                SingBoxConfigSettings(
                    customDnsServers = listOf("9.9.9.9", "https://dns.google/dns-query")
                )
            )
        ).jsonObject

        val servers = config["dns"]!!.jsonObject["servers"]!!.jsonArray
        val bootstrap = servers.first { it.jsonObject["tag"]?.jsonPrimitive?.content == "bootstrap" }.jsonObject
        val remote = servers.first { it.jsonObject["tag"]?.jsonPrimitive?.content == "remote" }.jsonObject

        assertEquals("9.9.9.9", bootstrap["server"]!!.jsonPrimitive.content)
        assertEquals("9.9.9.9", remote["server"]!!.jsonPrimitive.content)
        assertEquals("udp", remote["type"]!!.jsonPrimitive.content)
    }

    private fun sampleProfile() = parser.parse(
        "vless://11111111-1111-1111-1111-111111111111@example.com:443" +
            "?security=reality&sni=apple.com&fp=chrome&pbk=pubkey&sid=abcd#Main"
    )
}
