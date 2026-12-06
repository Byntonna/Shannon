package com.example.shannon.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigInteger
import java.security.Principal
import java.security.PublicKey
import java.security.cert.X509Certificate
import java.util.Date
import javax.security.auth.x500.X500Principal

class CertificateHostnameVerifierTest {
    @Test
    fun matchesPatternEnforcesSingleLabelWildcardsAndRfcRules() {
        assertTrue(CertificateHostnameVerifier.matchesPattern("example.com", "example.com"))
        assertTrue(CertificateHostnameVerifier.matchesPattern("WWW.Example.COM.", "www.example.com"))
        assertTrue(CertificateHostnameVerifier.matchesPattern("www.example.com", "*.example.com"))

        // Multi-level subdomains must NOT match single-label wildcard
        assertFalse(CertificateHostnameVerifier.matchesPattern("a.b.example.com", "*.example.com"))
        // Apex domain must NOT match wildcard
        assertFalse(CertificateHostnameVerifier.matchesPattern("example.com", "*.example.com"))
        // Overly broad TLD wildcard must be rejected
        assertFalse(CertificateHostnameVerifier.matchesPattern("example.com", "*.com"))
        // Mid-label or multi-wildcard patterns must be rejected
        assertFalse(CertificateHostnameVerifier.matchesPattern("foo.example.com", "f*.example.com"))
        assertFalse(CertificateHostnameVerifier.matchesPattern("a.b.example.com", "*.*.example.com"))
    }

    @Test
    fun matchesIgnoresCommonNameWhenSansArePresent() {
        val certWithSans = StubX509Certificate(
            dn = "CN=example.com, O=Example",
            sans = mutableListOf(mutableListOf<Any>(2, "other.example.com")),
        )
        assertFalse(CertificateHostnameVerifier.matches("example.com", certWithSans))
        assertTrue(CertificateHostnameVerifier.matches("other.example.com", certWithSans))
    }

    @Test
    fun matchesFallsBackToCommonNameOnlyWhenSansAreAbsent() {
        val certWithoutSans = StubX509Certificate(
            dn = "O=Example Org, CN=api.example.com",
            sans = null,
        )
        assertTrue(CertificateHostnameVerifier.matches("api.example.com", certWithoutSans))
        assertFalse(CertificateHostnameVerifier.matches("www.example.com", certWithoutSans))
    }

    private class StubX509Certificate(
        private val dn: String,
        private val sans: MutableCollection<MutableList<*>>?,
    ) : X509Certificate() {
        override fun getSubjectAlternativeNames(): MutableCollection<MutableList<*>>? = sans
        override fun getSubjectX500Principal(): X500Principal = X500Principal(dn)

        override fun getEncoded(): ByteArray = ByteArray(0)
        override fun verify(key: PublicKey?) = Unit
        override fun verify(key: PublicKey?, sigProvider: String?) = Unit
        override fun toString(): String = dn
        override fun getPublicKey(): PublicKey = throw UnsupportedOperationException()
        override fun hasUnsupportedCriticalExtension(): Boolean = false
        override fun getCriticalExtensionOIDs(): MutableSet<String> = mutableSetOf()
        override fun getNonCriticalExtensionOIDs(): MutableSet<String> = mutableSetOf()
        override fun getExtensionValue(oid: String?): ByteArray? = null
        override fun checkValidity() = Unit
        override fun checkValidity(date: Date?) = Unit
        override fun getVersion(): Int = 3
        override fun getSerialNumber(): BigInteger = BigInteger.ONE
        override fun getIssuerDN(): Principal = X500Principal(dn)
        override fun getSubjectDN(): Principal = X500Principal(dn)
        override fun getNotBefore(): Date = Date(0)
        override fun getNotAfter(): Date = Date(Long.MAX_VALUE)
        override fun getTBSCertificate(): ByteArray = ByteArray(0)
        override fun getSignature(): ByteArray = ByteArray(0)
        override fun getSigAlgName(): String = "SHA256withRSA"
        override fun getSigAlgOID(): String = "1.2.840.113549.1.1.11"
        override fun getSigAlgParams(): ByteArray? = null
        override fun getIssuerUniqueID(): BooleanArray? = null
        override fun getSubjectUniqueID(): BooleanArray? = null
        override fun getKeyUsage(): BooleanArray? = null
        override fun getBasicConstraints(): Int = -1
    }
}
