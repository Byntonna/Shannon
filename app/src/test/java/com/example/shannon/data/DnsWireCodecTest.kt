package com.example.shannon.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.IOException

class DnsWireCodecTest {
    @Test
    fun buildQueryUsesRandomTransactionIdsAndValidatesDomain() {
        val packet1 = DnsWireCodec.buildQuery("Example.COM.", 1)
        val packet2 = DnsWireCodec.buildQuery("example.com", 1)

        assertEquals((packet1.transactionId shr 8).toByte(), packet1.bytes[0])
        assertEquals((packet1.transactionId and 0xFF).toByte(), packet1.bytes[1])
        assertTrue(packet1.bytes.size > 12)
        // Ensure random transaction IDs are not pinned to 0x1234 across calls
        val ids = (1..10).map { DnsWireCodec.buildQuery("example.com", 1).transactionId }.toSet()
        assertTrue(ids.size > 1)
        assertNotEquals(0x1234, ids.singleOrNull())
        assertEquals(packet1.bytes.drop(2), packet2.bytes.drop(2))
    }

    @Test
    fun parseResponseExtractsIpv4AndIpv6Addresses() {
        val txId = 0x4321
        val aPacket = buildResponsePacket(
            txId = txId,
            flags = 0x8180,
            answerType = 1,
            rdata = byteArrayOf(93, 184.toByte(), 216.toByte(), 34),
        )
        val parsedA = DnsWireCodec.parseResponse(aPacket, aPacket.size, txId, 1)
        assertFalse(parsedA.truncated)
        assertEquals(listOf("93.184.216.34"), parsedA.addresses)

        val aaaaBytes = byteArrayOf(
            0x26, 0x06, 0x28, 0x00, 0x02, 0x20, 0x00, 0x01,
            0x02, 0x48, 0x18, 0x93.toByte(), 0x25, 0xc8.toByte(), 0x19, 0x46,
        )
        val aaaaPacket = buildResponsePacket(
            txId = txId,
            flags = 0x8180,
            answerType = 28,
            rdata = aaaaBytes,
        )
        val parsedAaaa = DnsWireCodec.parseResponse(aaaaPacket, aaaaPacket.size, txId, 28)
        assertEquals(listOf("2606:2800:220:1:248:1893:25c8:1946"), parsedAaaa.addresses)
    }

    @Test
    fun parseResponseDetectsTruncatedFlag() {
        val txId = 0x2222
        val packet = buildResponsePacket(
            txId = txId,
            flags = 0x8380,
            answerType = 1,
            rdata = byteArrayOf(1, 1, 1, 1),
        )
        val parsed = DnsWireCodec.parseResponse(packet, packet.size, txId, 1)
        assertTrue(parsed.truncated)
        assertEquals(listOf("1.1.1.1"), parsed.addresses)
    }

    @Test
    fun parseResponseRejectsShortMismatchedAndMalformedPackets() {
        assertThrows(IOException::class.java) {
            DnsWireCodec.parseResponse(ByteArray(8), 8, 0x1234, 1)
        }

        val valid = buildResponsePacket(
            txId = 0x1111,
            flags = 0x8180,
            answerType = 1,
            rdata = byteArrayOf(1, 1, 1, 1),
        )
        assertThrows(IOException::class.java) {
            DnsWireCodec.parseResponse(valid, valid.size, 0x9999, 1)
        }

        val queryFlagPacket = buildResponsePacket(
            txId = 0x1111,
            flags = 0x0100,
            answerType = 1,
            rdata = byteArrayOf(1, 1, 1, 1),
        )
        assertThrows(IOException::class.java) {
            DnsWireCodec.parseResponse(queryFlagPacket, queryFlagPacket.size, 0x1111, 1)
        }

        val nxdomainPacket = buildResponsePacket(
            txId = 0x1111,
            flags = 0x8183,
            answerType = 1,
            rdata = byteArrayOf(1, 1, 1, 1),
        )
        assertThrows(IllegalStateException::class.java) {
            DnsWireCodec.parseResponse(nxdomainPacket, nxdomainPacket.size, 0x1111, 1)
        }

        // Truncated compression pointer (0xC0 without offset byte)
        val malformedName = byteArrayOf(
            0x11, 0x11, 0x81.toByte(), 0x80.toByte(),
            0x00, 0x01, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
            0xC0.toByte(),
        )
        assertThrows(IOException::class.java) {
            DnsWireCodec.parseResponse(malformedName, malformedName.size, 0x1111, 1)
        }
    }

    private fun buildResponsePacket(
        txId: Int,
        flags: Int,
        answerType: Int,
        rdata: ByteArray,
    ): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(txId shr 8)
        out.write(txId and 0xFF)
        out.write(flags shr 8)
        out.write(flags and 0xFF)
        // QDCOUNT = 1, ANCOUNT = 1, NSCOUNT = 0, ARCOUNT = 0
        out.write(byteArrayOf(0x00, 0x01, 0x00, 0x01, 0x00, 0x00, 0x00, 0x00))
        // Question: example.com, QTYPE, QCLASS = IN
        out.write(byteArrayOf(7))
        out.write("example".toByteArray(Charsets.US_ASCII))
        out.write(byteArrayOf(3))
        out.write("com".toByteArray(Charsets.US_ASCII))
        out.write(byteArrayOf(0x00))
        out.write(byteArrayOf((answerType shr 8).toByte(), (answerType and 0xFF).toByte(), 0x00, 0x01))
        // Answer: pointer 0xC00C, TYPE, CLASS=IN, TTL=60, RDLENGTH, RDATA
        out.write(byteArrayOf(0xC0.toByte(), 0x0C))
        out.write(byteArrayOf((answerType shr 8).toByte(), (answerType and 0xFF).toByte(), 0x00, 0x01))
        out.write(byteArrayOf(0x00, 0x00, 0x00, 0x3C))
        out.write(byteArrayOf((rdata.size shr 8).toByte(), (rdata.size and 0xFF).toByte()))
        out.write(rdata)
        return out.toByteArray()
    }
}
