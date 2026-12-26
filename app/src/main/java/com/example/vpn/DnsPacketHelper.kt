package com.example.vpn

data class ParsedDnsRequest(
    val domain: String,
    val ipHeaderLen: Int,
    val srcIp: ByteArray,
    val dstIp: ByteArray,
    val srcPort: Int,
    val dstPort: Int,
    val dnsPayload: ByteArray,
    val questionEndOffset: Int, // offset relative to dnsPayload
)

object DnsPacketHelper {
    private const val IPV4_VERSION = 4
    private const val PROTO_UDP = 17
    private const val DNS_PORT = 53
    private const val UDP_HEADER_LEN = 8
    private const val DNS_HEADER_LEN = 12

    fun parseIpv4UdpDnsRequest(packet: ByteArray, length: Int): ParsedDnsRequest? {
        if (length < 20 + UDP_HEADER_LEN + DNS_HEADER_LEN) return null
        val version = (packet[0].toInt() ushr 4) and 0x0F
        if (version != IPV4_VERSION) return null
        val ihl = (packet[0].toInt() and 0x0F) * 4
        if (ihl < 20 || length < ihl + UDP_HEADER_LEN + DNS_HEADER_LEN) return null
        val protocol = packet[9].toInt() and 0xFF
        if (protocol != PROTO_UDP) return null

        val srcPort = readUInt16(packet, ihl)
        val dstPort = readUInt16(packet, ihl + 2)
        if (dstPort != DNS_PORT) return null

        val udpLength = readUInt16(packet, ihl + 4)
        val dnsOffset = ihl + UDP_HEADER_LEN
        val dnsLength = udpLength - UDP_HEADER_LEN
        if (dnsLength < DNS_HEADER_LEN || dnsOffset + dnsLength > length) return null

        val dnsPayload = packet.copyOfRange(dnsOffset, dnsOffset + dnsLength)
        val domainResult = parseQueryName(dnsPayload, DNS_HEADER_LEN) ?: return null
        val (domain, qnameEnd) = domainResult
        // Question section ends after QNAME + QTYPE (2 bytes) + QCLASS (2 bytes)
        val questionEnd = (qnameEnd + 4).coerceAtMost(dnsPayload.size)

        val srcIp = packet.copyOfRange(12, 16)
        val dstIp = packet.copyOfRange(16, 20)
        return ParsedDnsRequest(
            domain = domain,
            ipHeaderLen = ihl,
            srcIp = srcIp,
            dstIp = dstIp,
            srcPort = srcPort,
            dstPort = dstPort,
            dnsPayload = dnsPayload,
            questionEndOffset = questionEnd,
        )
    }

    /**
     * Builds an NXDOMAIN response DNS payload for a blocked domain query.
     */
    fun buildNxDomainDnsResponse(request: ParsedDnsRequest): ByteArray {
        val len = request.questionEndOffset
        val response = request.dnsPayload.copyOfRange(0, len)
        if (response.size < DNS_HEADER_LEN) return response
        // Flags: QR=1, Opcode=0, AA=0, TC=0, RD=copy(bit 0 of byte 2), RA=1, Z=0, RCODE=3 (NXDOMAIN)
        val rd = request.dnsPayload[2].toInt() and 0x01
        response[2] = (0x80 or rd).toByte()
        response[3] = 0x83.toByte()
        // ANCOUNT, NSCOUNT, ARCOUNT = 0
        response[6] = 0; response[7] = 0
        response[8] = 0; response[9] = 0
        response[10] = 0; response[11] = 0
        return response
    }

    /**
     * Wraps a DNS response payload inside a valid IPv4 + UDP packet with swapped addresses & ports.
     */
    fun buildIpv4UdpResponsePacket(request: ParsedDnsRequest, dnsResponse: ByteArray): ByteArray {
        val ipHeaderLen = 20
        val udpLen = UDP_HEADER_LEN + dnsResponse.size
        val totalLen = ipHeaderLen + udpLen
        val out = ByteArray(totalLen)

        // IPv4 Header
        out[0] = 0x45.toByte() // Version 4, IHL 5 (20 bytes)
        out[1] = 0x00 // TOS
        writeUInt16(out, 2, totalLen)
        out[4] = 0x00; out[5] = 0x00 // ID
        out[6] = 0x40; out[7] = 0x00 // Don't Fragment
        out[8] = 64.toByte() // TTL
        out[9] = PROTO_UDP.toByte()
        out[10] = 0x00; out[11] = 0x00 // Checksum placeholder

        // Swap src and dst IPs
        System.arraycopy(request.dstIp, 0, out, 12, 4)
        System.arraycopy(request.srcIp, 0, out, 16, 4)

        val ipChecksum = computeIpv4Checksum(out, ipHeaderLen)
        writeUInt16(out, 10, ipChecksum)

        // UDP Header (swap src and dst ports)
        writeUInt16(out, ipHeaderLen, request.dstPort)
        writeUInt16(out, ipHeaderLen + 2, request.srcPort)
        writeUInt16(out, ipHeaderLen + 4, udpLen)
        // Optional UDP checksum for IPv4 = 0
        writeUInt16(out, ipHeaderLen + 6, 0)

        System.arraycopy(dnsResponse, 0, out, ipHeaderLen + UDP_HEADER_LEN, dnsResponse.size)
        return out
    }

    private fun parseQueryName(dns: ByteArray, startOffset: Int): Pair<String, Int>? {
        val labels = mutableListOf<String>()
        var offset = startOffset
        var guard = 0
        while (offset < dns.size && guard < 64) {
            guard++
            val labelLen = dns[offset].toInt() and 0xFF
            if (labelLen == 0) {
                if (labels.isEmpty()) return null
                return labels.joinToString(".") to (offset + 1)
            }
            // Do not chase compression pointers in questions (rare in standard queries)
            if ((labelLen and 0xC0) != 0) return null
            offset++
            if (offset + labelLen > dns.size) return null
            val label = String(dns, offset, labelLen, Charsets.US_ASCII)
            labels.add(label)
            offset += labelLen
        }
        return null
    }

    private fun computeIpv4Checksum(header: ByteArray, length: Int): Int {
        var sum = 0L
        var i = 0
        while (i < length) {
            if (i == 10) {
                i += 2
                continue
            }
            val word = ((header[i].toInt() and 0xFF) shl 8) or (header[i + 1].toInt() and 0xFF)
            sum += word
            i += 2
        }
        while ((sum shr 16) != 0L) {
            sum = (sum and 0xFFFF) + (sum shr 16)
        }
        return sum.inv().toInt() and 0xFFFF
    }

    private fun readUInt16(buf: ByteArray, offset: Int): Int =
        ((buf[offset].toInt() and 0xFF) shl 8) or (buf[offset + 1].toInt() and 0xFF)

    private fun writeUInt16(buf: ByteArray, offset: Int, value: Int) {
        buf[offset] = ((value ushr 8) and 0xFF).toByte()
        buf[offset + 1] = (value and 0xFF).toByte()
    }
}
