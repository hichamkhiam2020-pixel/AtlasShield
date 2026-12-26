package com.example

import com.example.data.repository.AtlasRepository
import com.example.vpn.DnsBlocklist
import com.example.vpn.DnsPacketHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VpnCoreUnitTest {

    @Test
    fun `ipv4 validation accepts valid addresses and rejects invalid ones`() {
        assertTrue(AtlasRepository.isValidIpv4("1.1.1.1"))
        assertTrue(AtlasRepository.isValidIpv4("94.140.14.14"))
        assertTrue(AtlasRepository.isValidIpv4("255.255.255.0"))
        assertFalse(AtlasRepository.isValidIpv4("256.1.1.1"))
        assertFalse(AtlasRepository.isValidIpv4("1.1.1"))
        assertFalse(AtlasRepository.isValidIpv4("dns.google"))
        assertFalse(AtlasRepository.isValidIpv4(""))
    }

    @Test
    fun `wireguard conf parser extracts dns and endpoint`() {
        val sample = """
            [Interface]
            PrivateKey = dummykey=
            Address = 10.66.66.2/32
            DNS = 9.9.9.9, 1.1.1.1

            [Peer]
            PublicKey = serverkey=
            Endpoint = vpn.example.net:51820
        """.trimIndent()
        val (dns, endpoint, _) = AtlasRepository.extractEndpointFromWireGuardConf(sample)
        assertEquals("9.9.9.9", dns)
        assertEquals("vpn.example.net:51820", endpoint)
    }

    @Test
    fun `dns blocklist respects allow override and category toggles`() {
        val blockedAd = DnsBlocklist.evaluate(
            domain = "ads.doubleclick.net",
            blockAds = true,
            blockMalware = true,
            blockSocial = false,
            blockAdult = false,
            customBlocked = emptySet(),
            customAllowed = emptySet(),
        )
        assertTrue(blockedAd.blocked)

        val overriddenAllow = DnsBlocklist.evaluate(
            domain = "ads.doubleclick.net",
            blockAds = true,
            blockMalware = true,
            blockSocial = false,
            blockAdult = false,
            customBlocked = emptySet(),
            customAllowed = setOf("doubleclick.net"),
        )
        assertFalse(overriddenAllow.blocked)

        val customBlock = DnsBlocklist.evaluate(
            domain = "sub.tracker.local",
            blockAds = false,
            blockMalware = false,
            blockSocial = false,
            blockAdult = false,
            customBlocked = setOf("tracker.local"),
            customAllowed = emptySet(),
        )
        assertTrue(customBlock.blocked)
    }

    @Test
    fun `dns packet parser extracts domain and builds valid nxdomain response`() {
        val qname = byteArrayOf(
            7, 'e'.code.toByte(), 'x'.code.toByte(), 'a'.code.toByte(), 'm'.code.toByte(),
            'p'.code.toByte(), 'l'.code.toByte(), 'e'.code.toByte(),
            3, 'c'.code.toByte(), 'o'.code.toByte(), 'm'.code.toByte(),
            0,
            0, 1, // QTYPE A
            0, 1, // QCLASS IN
        )
        val dnsHeader = ByteArray(12).apply {
            this[0] = 0x12; this[1] = 0x34 // TX ID
            this[2] = 0x01; this[3] = 0x00 // RD=1
            this[4] = 0x00; this[5] = 0x01 // QDCOUNT=1
        }
        val dnsPayload = dnsHeader + qname
        val udpLen = 8 + dnsPayload.size
        val totalLen = 20 + udpLen
        val packet = ByteArray(totalLen)
        packet[0] = 0x45.toByte()
        packet[2] = ((totalLen ushr 8) and 0xFF).toByte()
        packet[3] = (totalLen and 0xFF).toByte()
        packet[9] = 17 // UDP
        // src IP 10.8.0.2, dst IP 1.1.1.1
        packet[12] = 10; packet[13] = 8; packet[14] = 0; packet[15] = 2
        packet[16] = 1; packet[17] = 1; packet[18] = 1; packet[19] = 1
        // src port 54321, dst port 53
        packet[20] = (54321 ushr 8).toByte(); packet[21] = (54321 and 0xFF).toByte()
        packet[22] = 0; packet[23] = 53
        packet[24] = ((udpLen ushr 8) and 0xFF).toByte(); packet[25] = (udpLen and 0xFF).toByte()
        System.arraycopy(dnsPayload, 0, packet, 28, dnsPayload.size)

        val parsed = DnsPacketHelper.parseIpv4UdpDnsRequest(packet, packet.size)
        assertNotNull(parsed)
        assertEquals("example.com", parsed!!.domain)
        assertEquals(53, parsed.dstPort)
        assertEquals(54321, parsed.srcPort)

        val nx = DnsPacketHelper.buildNxDomainDnsResponse(parsed)
        assertEquals(0x81.toByte(), nx[2])
        assertEquals(0x83.toByte(), nx[3])

        val respPacket = DnsPacketHelper.buildIpv4UdpResponsePacket(parsed, nx)
        // Verify swapped IP addresses and ports
        assertEquals(1.toByte(), respPacket[12])
        assertEquals(10.toByte(), respPacket[16])
        assertEquals(53, ((respPacket[20].toInt() and 0xFF) shl 8) or (respPacket[21].toInt() and 0xFF))
        assertEquals(54321, ((respPacket[22].toInt() and 0xFF) shl 8) or (respPacket[23].toInt() and 0xFF))
    }
}
