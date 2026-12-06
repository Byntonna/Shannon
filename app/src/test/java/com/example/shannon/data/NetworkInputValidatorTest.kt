package com.example.shannon.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkInputValidatorTest {
    @Test
    fun validateHostOrIpAcceptsValidHostnamesAndIps() {
        assertEquals("example.com", validateHostOrIp(" example.com "))
        assertEquals("1.1.1.1", validateHostOrIp("1.1.1.1"))
        assertEquals("2606:4700:4700::1111", validateHostOrIp("2606:4700:4700::1111"))
        assertEquals("::1", validateHostOrIp("::1"))
        assertEquals("sub-1.example.org", validateHostOrIp("sub-1.example.org"))
    }

    @Test
    fun validateHostOrIpRejectsFlagsAndCommandInjectionInputs() {
        assertThrows(IllegalArgumentException::class.java) { validateHostOrIp("-f") }
        assertThrows(IllegalArgumentException::class.java) { validateHostOrIp("-i 0.001 1.1.1.1") }
        assertThrows(IllegalArgumentException::class.java) { validateHostOrIp("1.1.1.1; id") }
        assertThrows(IllegalArgumentException::class.java) { validateHostOrIp("host\n-f") }
        assertThrows(IllegalArgumentException::class.java) { validateHostOrIp("") }
        assertThrows(IllegalArgumentException::class.java) { validateHostOrIp("example..com") }
        assertThrows(IllegalArgumentException::class.java) { validateHostOrIp("-bad.example.com") }
        assertThrows(IllegalArgumentException::class.java) { validateHostOrIp("bad-.example.com") }
    }

    @Test
    fun normalizeAndValidateDnsDomainNormalizesAndValidatesLabels() {
        assertEquals("example.com", normalizeAndValidateDnsDomain(" EXAMPLE.COM. "))
        assertEquals("xn--e1afmkfd.xn--p1ai", normalizeAndValidateDnsDomain("пример.рф"))
        assertEquals("_dmarc.example.com", normalizeAndValidateDnsDomain("_dmarc.example.com"))
    }

    @Test
    fun normalizeAndValidateDnsDomainRejectsMalformedDomains() {
        assertThrows(IllegalArgumentException::class.java) { normalizeAndValidateDnsDomain("") }
        assertThrows(IllegalArgumentException::class.java) { normalizeAndValidateDnsDomain(".") }
        assertThrows(IllegalArgumentException::class.java) { normalizeAndValidateDnsDomain("example..com") }
        assertThrows(IllegalArgumentException::class.java) { normalizeAndValidateDnsDomain("-bad.example.com") }
        assertThrows(IllegalArgumentException::class.java) {
            normalizeAndValidateDnsDomain("${"a".repeat(64)}.example.com")
        }
    }

    @Test
    fun isPrivateOrReservedIpDetectsIpv4AndIpv6ReservedRanges() {
        assertTrue(isPrivateOrReservedIp("0.0.0.0"))
        assertTrue(isPrivateOrReservedIp("10.0.0.1"))
        assertTrue(isPrivateOrReservedIp("100.64.0.1"))
        assertTrue(isPrivateOrReservedIp("127.0.0.1"))
        assertTrue(isPrivateOrReservedIp("169.254.1.1"))
        assertTrue(isPrivateOrReservedIp("172.16.0.1"))
        assertTrue(isPrivateOrReservedIp("172.31.255.254"))
        assertTrue(isPrivateOrReservedIp("192.0.2.1"))
        assertTrue(isPrivateOrReservedIp("192.168.1.1"))
        assertTrue(isPrivateOrReservedIp("198.51.100.1"))
        assertTrue(isPrivateOrReservedIp("203.0.113.1"))
        assertTrue(isPrivateOrReservedIp("224.0.0.1"))
        assertTrue(isPrivateOrReservedIp("255.255.255.255"))

        assertFalse(isPrivateOrReservedIp("1.1.1.1"))
        assertFalse(isPrivateOrReservedIp("8.8.8.8"))
        assertFalse(isPrivateOrReservedIp("172.15.255.254"))
        assertFalse(isPrivateOrReservedIp("172.32.0.1"))
        assertFalse(isPrivateOrReservedIp("100.128.0.1"))

        assertTrue(isPrivateOrReservedIp("::"))
        assertTrue(isPrivateOrReservedIp("::1"))
        assertTrue(isPrivateOrReservedIp("fc00::1"))
        assertTrue(isPrivateOrReservedIp("fd12:3456:789a::1"))
        assertTrue(isPrivateOrReservedIp("fe80::1"))
        assertTrue(isPrivateOrReservedIp("ff02::1"))
        assertTrue(isPrivateOrReservedIp("::ffff:127.0.0.1"))
        assertTrue(isPrivateOrReservedIp("::ffff:192.168.0.1"))

        assertFalse(isPrivateOrReservedIp("2606:4700:4700::1111"))
        assertFalse(isPrivateOrReservedIp("2001:4860:4860::8888"))
        // Non-IP strings must return false without DNS lookup
        assertFalse(isPrivateOrReservedIp("localhost"))
        assertFalse(isPrivateOrReservedIp("example.com"))
    }
}
