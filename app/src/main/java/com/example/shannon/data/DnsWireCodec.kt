package com.example.shannon.data

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.InetAddress
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.SecureRandom

internal data class DnsQueryPacket(
    val transactionId: Int,
    val bytes: ByteArray,
)

internal data class DnsParsedResponse(
    val addresses: List<String>,
    val truncated: Boolean,
)

/**
 * Hardened DNS wire-format encoder/decoder with unpredictable transaction IDs,
 * header validation, and strict bounds checking against malformed packets.
 */
internal object DnsWireCodec {
    private const val DNS_HEADER_SIZE = 12
    private const val MAX_QUESTIONS = 16
    private const val MAX_ANSWERS = 256
    private const val MAX_NAME_STEPS = 128

    private val secureRandom = SecureRandom()

    private fun nextTransactionId(): Int = secureRandom.nextInt(0x10000)

    fun buildQuery(
        domain: String,
        queryType: Int,
        transactionId: Int = nextTransactionId(),
    ): DnsQueryPacket {
        val normalizedDomain = normalizeAndValidateDnsDomain(domain)
        val txId = transactionId and 0xFFFF
        val output = ByteArrayOutputStream()
        output.write(
            byteArrayOf(
                (txId shr 8).toByte(),
                (txId and 0xFF).toByte(),
                0x01,
                0x00,
                0x00,
                0x01,
                0x00,
                0x00,
                0x00,
                0x00,
                0x00,
                0x00,
            )
        )
        normalizedDomain.split('.').forEach { label ->
            val labelBytes = label.toByteArray(Charsets.US_ASCII)
            output.write(labelBytes.size)
            output.write(labelBytes)
        }
        output.write(0x00)
        output.write(
            byteArrayOf(
                (queryType shr 8).toByte(),
                (queryType and 0xFF).toByte(),
                0x00,
                0x01,
            )
        )
        return DnsQueryPacket(
            transactionId = txId,
            bytes = output.toByteArray(),
        )
    }

    fun parseResponse(
        data: ByteArray,
        length: Int,
        expectedTransactionId: Int,
        queryType: Int,
    ): DnsParsedResponse {
        if (length < DNS_HEADER_SIZE || length > data.size) {
            throw IOException("Malformed DNS response: packet too short")
        }

        val buffer = ByteBuffer.wrap(data, 0, length).order(ByteOrder.BIG_ENDIAN)
        val responseTxId = buffer.getShort(0).toInt() and 0xFFFF
        if (responseTxId != (expectedTransactionId and 0xFFFF)) {
            throw IOException("DNS transaction ID mismatch")
        }

        val flags = buffer.getShort(2).toInt() and 0xFFFF
        if ((flags and 0x8000) == 0) {
            throw IOException("Invalid DNS response flag")
        }

        val responseCode = flags and 0x000F
        if (responseCode != 0) {
            throw IllegalStateException(responseCodeMessage(responseCode))
        }

        val truncated = (flags and 0x0200) != 0

        buffer.position(4)
        val questionCount = buffer.short.toInt() and 0xFFFF
        val answerCount = buffer.short.toInt() and 0xFFFF
        if (questionCount > MAX_QUESTIONS || answerCount > MAX_ANSWERS) {
            throw IOException("Malformed DNS response: record count out of bounds")
        }
        buffer.position(DNS_HEADER_SIZE)

        repeat(questionCount) {
            skipDnsName(buffer)
            if (buffer.remaining() < 4) {
                throw IOException("Truncated DNS question section")
            }
            buffer.position(buffer.position() + 4)
        }

        val addresses = mutableListOf<String>()
        repeat(answerCount) {
            skipDnsName(buffer)
            if (buffer.remaining() < 10) {
                if (truncated) {
                    return DnsParsedResponse(addresses = addresses.distinct(), truncated = true)
                }
                throw IOException("Truncated DNS answer header")
            }
            val type = buffer.short.toInt() and 0xFFFF
            buffer.short
            buffer.int
            val dataLength = buffer.short.toInt() and 0xFFFF
            if (dataLength > buffer.remaining()) {
                if (truncated) {
                    return DnsParsedResponse(addresses = addresses.distinct(), truncated = true)
                }
                throw IOException("Truncated DNS answer payload")
            }
            if (type == 1 && queryType == 1 && dataLength == 4) {
                val octets = ByteArray(4)
                buffer.get(octets)
                addresses += octets.joinToString(".") { (it.toInt() and 0xFF).toString() }
            } else if (type == 28 && queryType == 28 && dataLength == 16) {
                val octets = ByteArray(16)
                buffer.get(octets)
                InetAddress.getByAddress(octets).hostAddress?.let(addresses::add)
            } else {
                buffer.position(buffer.position() + dataLength)
            }
        }

        return DnsParsedResponse(
            addresses = addresses.distinct(),
            truncated = truncated,
        )
    }

    private fun skipDnsName(buffer: ByteBuffer) {
        repeat(MAX_NAME_STEPS) {
            if (!buffer.hasRemaining()) {
                throw IOException("Truncated DNS name")
            }
            val length = buffer.get().toInt() and 0xFF
            when {
                length == 0 -> return
                (length and 0xC0) == 0xC0 -> {
                    if (!buffer.hasRemaining()) {
                        throw IOException("Truncated DNS compression pointer")
                    }
                    buffer.get()
                    return
                }
                (length and 0xC0) != 0 -> {
                    throw IOException("Invalid DNS label type")
                }
                else -> {
                    if (length > buffer.remaining()) {
                        throw IOException("Truncated DNS label")
                    }
                    buffer.position(buffer.position() + length)
                }
            }
        }
        throw IOException("DNS name exceeds maximum label count")
    }

    private fun responseCodeMessage(code: Int): String {
        return when (code) {
            3 -> "NXDOMAIN"
            2 -> "SERVFAIL"
            5 -> "REFUSED"
            else -> "DNS error code $code"
        }
    }
}
