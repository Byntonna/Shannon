package com.example.shannon.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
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
}
