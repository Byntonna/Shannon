package com.example.shannon.data

import java.net.IDN
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.util.Locale

private val allowedHostCharsRegex = Regex("^[A-Za-z0-9.:\\-]+$")
private val validDnsLabelRegex = Regex("^[a-z0-9_]([a-z0-9_-]*[a-z0-9_])?$")

/**
 * Validates and normalizes a hostname or IPv4/IPv6 literal before passing it to network tools
 * or external system binaries.
 *
 * Rejects leading dashes, whitespace, path/shell metacharacters, and malformed labels.
 */
internal fun validateHostOrIp(rawHost: String): String {
    val host = rawHost.trim()
    if (host.isEmpty() ||
        host.length > 253 ||
        host.startsWith('-') ||
        host.startsWith('.') ||
        host.endsWith('.') ||
        host.contains("..") ||
        !allowedHostCharsRegex.matches(host)
    ) {
        throw IllegalArgumentException("Invalid host or IP address")
    }

    if (host.contains(':')) {
        // IPv6 literals must not contain dashes or invalid characters.
        if (host.contains('-') || !host.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' || it == ':' || it == '.' }) {
            throw IllegalArgumentException("Invalid host or IP address")
        }
        return host
    }

    val labels = host.split('.')
    val allLabelsValid = labels.all { label ->
        label.length in 1..63 && !label.startsWith('-') && !label.endsWith('-')
    }
    if (!allLabelsValid) {
        throw IllegalArgumentException("Invalid host or IP address")
    }
    return host
}

/**
 * Normalizes a domain name (including IDN punycode conversion) and validates DNS wire-format
 * label constraints (RFC 1035: labels 1..63 bytes, total length 1..253 bytes).
 */
internal fun normalizeAndValidateDnsDomain(rawDomain: String): String {
    val trimmed = rawDomain.trim().removeSuffix(".")
    if (trimmed.isEmpty()) {
        throw IllegalArgumentException("Invalid DNS domain")
    }

    val ascii = runCatching {
        IDN.toASCII(trimmed, IDN.ALLOW_UNASSIGNED)
    }.getOrElse {
        throw IllegalArgumentException("Invalid DNS domain", it)
    }.lowercase(Locale.US)

    if (ascii.length !in 1..253) {
        throw IllegalArgumentException("Invalid DNS domain")
    }

    val labels = ascii.split('.')
    val allLabelsValid = labels.all { label ->
        label.length in 1..63 && validDnsLabelRegex.matches(label)
    }
    if (!allLabelsValid) {
        throw IllegalArgumentException("Invalid DNS domain")
    }

    return ascii
}

/**
 * Checks whether a numeric IPv4 or IPv6 literal belongs to a private, loopback, link-local,
 * CGNAT, documentation, multicast, or otherwise reserved address range without triggering DNS.
 */
internal fun isPrivateOrReservedIp(ip: String): Boolean {
    val candidate = ip.trim().substringBefore('%')
    if (candidate.isEmpty()) return false

    if (!candidate.contains(':')) {
        val parts = candidate.split('.')
        if (parts.size != 4) return false
        val octets = parts.map { part ->
            if (part.isEmpty() || part.length > 3 || !part.all(Char::isDigit)) return false
            part.toIntOrNull()?.takeIf { it in 0..255 } ?: return false
        }
        return isReservedIpv4Bytes(octets[0], octets[1], octets[2], octets[3])
    }

    if (!candidate.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' || it == ':' || it == '.' }) {
        return false
    }

    val address = runCatching { InetAddress.getByName(candidate) }.getOrNull() ?: return false
    return when (address) {
        is Inet4Address -> {
            val b = address.address
            isReservedIpv4Bytes(
                b[0].toInt() and 0xFF,
                b[1].toInt() and 0xFF,
                b[2].toInt() and 0xFF,
                b[3].toInt() and 0xFF,
            )
        }
        is Inet6Address -> {
            if (address.isAnyLocalAddress ||
                address.isLoopbackAddress ||
                address.isLinkLocalAddress ||
                address.isSiteLocalAddress ||
                address.isMulticastAddress
            ) {
                return true
            }
            val b = address.address
            // Unique local IPv6 unicast (fc00::/7)
            if ((b[0].toInt() and 0xFE) == 0xFC) {
                return true
            }
            // IPv4-mapped IPv6 (::ffff:0:0/96)
            val isIpv4Mapped = (0..9).all { b[it] == 0.toByte() } &&
                b[10] == 0xFF.toByte() &&
                b[11] == 0xFF.toByte()
            if (isIpv4Mapped) {
                return isReservedIpv4Bytes(
                    b[12].toInt() and 0xFF,
                    b[13].toInt() and 0xFF,
                    b[14].toInt() and 0xFF,
                    b[15].toInt() and 0xFF,
                )
            }
            false
        }
        else -> false
    }
}

private fun isReservedIpv4Bytes(b0: Int, b1: Int, b2: Int, @Suppress("UNUSED_PARAMETER") b3: Int): Boolean {
    return when {
        b0 == 0 -> true // 0.0.0.0/8
        b0 == 10 -> true // 10.0.0.0/8
        b0 == 100 && (b1 and 0xC0) == 64 -> true // 100.64.0.0/10 (CGNAT)
        b0 == 127 -> true // 127.0.0.0/8
        b0 == 169 && b1 == 254 -> true // 169.254.0.0/16 (link-local)
        b0 == 172 && b1 in 16..31 -> true // 172.16.0.0/12
        b0 == 192 && b1 == 0 && b2 == 2 -> true // 192.0.2.0/24 (TEST-NET-1)
        b0 == 192 && b1 == 168 -> true // 192.168.0.0/16
        b0 == 198 && b1 == 51 && b2 == 100 -> true // 198.51.100.0/24 (TEST-NET-2)
        b0 == 203 && b1 == 0 && b2 == 113 -> true // 203.0.113.0/24 (TEST-NET-3)
        b0 >= 224 -> true // 224.0.0.0/4 multicast + 240.0.0.0/4 reserved/broadcast
        else -> false
    }
}
