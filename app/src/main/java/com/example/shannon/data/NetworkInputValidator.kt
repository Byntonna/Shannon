package com.example.shannon.data

import java.net.IDN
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
