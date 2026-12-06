package com.example.shannon.data

import java.security.cert.X509Certificate
import java.util.Locale

/**
 * RFC 6125-compliant hostname verification for diagnostic certificate inspection.
 *
 * When DNS Subject Alternative Names (SANs) are present, only SAN entries are evaluated
 * (no fallback to Common Name). Wildcards are restricted to a single left-most label
 * and require at least two domain labels after the wildcard prefix.
 */
internal object CertificateHostnameVerifier {
    fun matches(host: String, certificate: X509Certificate): Boolean {
        val dnsSans = certificate.subjectAlternativeNames
            ?.mapNotNull { entry ->
                val type = entry.getOrNull(0) as? Int
                if (type == 2) entry.getOrNull(1) as? String else null
            }
            .orEmpty()

        if (dnsSans.isNotEmpty()) {
            return dnsSans.any { pattern -> matchesPattern(host, pattern) }
        }

        val commonName = extractCommonName(certificate.subjectX500Principal.name)
        return commonName.isNotEmpty() && matchesPattern(host, commonName)
    }

    fun matchesPattern(rawHost: String, rawPattern: String): Boolean {
        val host = rawHost.trim().lowercase(Locale.US).removeSuffix(".")
        val pattern = rawPattern.trim().lowercase(Locale.US).removeSuffix(".")
        if (host.isEmpty() || pattern.isEmpty()) {
            return false
        }

        if ('*' in pattern) {
            if (!pattern.startsWith("*.") || pattern.indexOf('*', startIndex = 2) != -1) {
                return false
            }
            val suffix = pattern.removePrefix("*.")
            if (suffix.isEmpty() || suffix.startsWith('.') || !suffix.contains('.')) {
                return false
            }
            if (!host.endsWith(".$suffix")) {
                return false
            }
            val leftLabel = host.removeSuffix(".$suffix")
            return leftLabel.isNotEmpty() && !leftLabel.contains('.')
        }

        return host == pattern
    }

    fun extractCommonName(dn: String): String {
        val parts = mutableListOf<String>()
        val current = StringBuilder()
        var escaped = false
        var inQuotes = false

        for (ch in dn) {
            when {
                escaped -> {
                    current.append(ch)
                    escaped = false
                }
                ch == '\\' -> {
                    escaped = true
                }
                ch == '"' -> {
                    inQuotes = !inQuotes
                }
                ch == ',' && !inQuotes -> {
                    parts += current.toString().trim()
                    current.clear()
                }
                else -> current.append(ch)
            }
        }
        if (current.isNotEmpty()) {
            parts += current.toString().trim()
        }

        return parts
            .firstOrNull { it.startsWith("CN=", ignoreCase = true) }
            ?.substringAfter("=")
            ?.trim()
            .orEmpty()
    }
}
