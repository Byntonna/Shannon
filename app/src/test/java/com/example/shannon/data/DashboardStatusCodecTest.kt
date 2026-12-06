package com.example.shannon.data

import com.example.shannon.R
import com.example.shannon.domain.model.PortStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class DashboardStatusCodecTest {
    private val resolver = object : DashboardStatusTextResolver {
        override fun getString(resId: Int): String = when (resId) {
            R.string.status_ok -> "OK"
            R.string.status_normal -> "Normal"
            R.string.protocol_status_failed -> "Failed"
            R.string.status_inconclusive -> "Inconclusive"
            R.string.dns_status_variation -> "CDN variation"
            R.string.status_suspicious -> "Suspicious"
            R.string.status_blocked -> "Blocked"
            R.string.home_tls_status_chain -> "Chain"
            R.string.home_tls_status_downgrade -> "Downgrade"
            R.string.home_tls_status_interception -> "Interception"
            R.string.home_sni_status_filtering -> "SNI filtering"
            R.string.home_sni_status_tls_intercept -> "TLS intercept"
            R.string.home_sni_status_mitm -> "MITM"
            R.string.whitelist_home_status_in_zone -> "In whitelist zone"
            R.string.whitelist_home_status_outside_zone -> "Not detected"
            R.string.whitelist_home_status_reference_blocked -> "Filtering likely"
            R.string.whitelist_home_status_inconclusive -> "Status unclear"
            R.string.port_status_open -> "Open"
            R.string.port_status_closed -> "Closed"
            R.string.port_status_filtered -> "Filtered"
            R.string.port_status_timeout -> "Timeout"
            R.string.port_status_error -> "Error"
            R.string.stage_dns -> "DNS"
            R.string.stage_tcp -> "TCP"
            R.string.stage_tls -> "TLS"
            R.string.common_http -> "HTTP"
            else -> "res-$resId"
        }

        override fun getString(resId: Int, vararg formatArgs: Any): String = when (resId) {
            R.string.home_websites_status_limited -> "${formatArgs[0]} limited"
            R.string.home_websites_status_unstable -> "${formatArgs[0]} unstable"
            R.string.traceroute_hops_value -> "${formatArgs[0]} hops"
            else -> "res-$resId(${formatArgs.joinToString()})"
        }

        override fun portScanSummary(
            openCount: Int,
            closedCount: Int,
            warningCount: Int,
            errorCount: Int,
        ): String = "$openCount/$closedCount/$warningCount/$errorCount"

        override fun milliseconds(value: Number): String = "${value.toInt()} ms"
    }

    @Test
    fun decodesAllSimpleAndParameterizedTokens() {
        assertEquals("OK", DashboardStatusCodec.decode(DashboardStatusCodec.TOKEN_OK, resolver))
        assertEquals("Normal", DashboardStatusCodec.decode(DashboardStatusCodec.TOKEN_NORMAL, resolver))
        assertEquals("Failed", DashboardStatusCodec.decode(DashboardStatusCodec.TOKEN_FAILED, resolver))
        assertEquals("Inconclusive", DashboardStatusCodec.decode(DashboardStatusCodec.TOKEN_INCONCLUSIVE, resolver))
        assertEquals("CDN variation", DashboardStatusCodec.decode(DashboardStatusCodec.TOKEN_DNS_VARIATION, resolver))
        assertEquals("Suspicious", DashboardStatusCodec.decode(DashboardStatusCodec.TOKEN_SUSPICIOUS, resolver))
        assertEquals("Blocked", DashboardStatusCodec.decode(DashboardStatusCodec.TOKEN_BLOCKED, resolver))
        assertEquals("Chain", DashboardStatusCodec.decode(DashboardStatusCodec.TOKEN_TLS_CHAIN, resolver))
        assertEquals("Downgrade", DashboardStatusCodec.decode(DashboardStatusCodec.TOKEN_TLS_DOWNGRADE, resolver))
        assertEquals("Interception", DashboardStatusCodec.decode(DashboardStatusCodec.TOKEN_TLS_INTERCEPTION, resolver))
        assertEquals("SNI filtering", DashboardStatusCodec.decode(DashboardStatusCodec.TOKEN_SNI_FILTERING, resolver))
        assertEquals("TLS intercept", DashboardStatusCodec.decode(DashboardStatusCodec.TOKEN_SNI_TLS_INTERCEPT, resolver))
        assertEquals("MITM", DashboardStatusCodec.decode(DashboardStatusCodec.TOKEN_SNI_MITM, resolver))
        assertEquals("In whitelist zone", DashboardStatusCodec.decode(DashboardStatusCodec.TOKEN_WHITELIST_IN_ZONE, resolver))
        assertEquals("Not detected", DashboardStatusCodec.decode(DashboardStatusCodec.TOKEN_WHITELIST_OUTSIDE, resolver))
        assertEquals("Filtering likely", DashboardStatusCodec.decode(DashboardStatusCodec.TOKEN_WHITELIST_REF_BLOCKED, resolver))
        assertEquals("Status unclear", DashboardStatusCodec.decode(DashboardStatusCodec.TOKEN_WHITELIST_INCONCLUSIVE, resolver))

        assertEquals("3 limited", DashboardStatusCodec.decode(DashboardStatusCodec.websitesLimited(3), resolver))
        assertEquals("2 unstable", DashboardStatusCodec.decode(DashboardStatusCodec.websitesUnstable(2), resolver))
        assertEquals("Open", DashboardStatusCodec.decode(DashboardStatusCodec.portSingle(PortStatus.OPEN), resolver))
        assertEquals("2/1/1/0", DashboardStatusCodec.decode(DashboardStatusCodec.portSummary(2, 1, 1, 0), resolver))
        assertEquals("42 ms", DashboardStatusCodec.decode(DashboardStatusCodec.pingMs(42), resolver))
        assertEquals("7 hops", DashboardStatusCodec.decode(DashboardStatusCodec.tracerouteHops(7), resolver))
        assertEquals("TLS", DashboardStatusCodec.decode(DashboardStatusCodec.stage("TLS"), resolver))
    }

    @Test
    fun fallsBackGracefullyForLegacyAndMalformedTokens() {
        assertEquals("Open", DashboardStatusCodec.decode("OPEN", resolver))
        assertEquals("Custom legacy text", DashboardStatusCodec.decode("Custom legacy text", resolver))
        assertEquals("token:websites_limited:abc", DashboardStatusCodec.decode("token:websites_limited:abc", resolver))
        assertEquals("token:port_summary:1,2", DashboardStatusCodec.decode("token:port_summary:1,2", resolver))
        assertEquals("token:unknown_future_token", DashboardStatusCodec.decode("token:unknown_future_token", resolver))
    }
}
