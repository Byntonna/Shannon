package com.example.shannon.presentation.model

import com.example.shannon.R
import com.example.shannon.domain.model.ConnectivityStepResult
import com.example.shannon.domain.model.ConnectivityTestResult
import com.example.shannon.domain.model.DnsAnalysisResult
import com.example.shannon.domain.model.DnsAnalysisStatus
import com.example.shannon.domain.model.SniAnalysisStatus
import com.example.shannon.domain.model.SniMitmAnalysisResult
import com.example.shannon.domain.model.TlsAnalysisHeuristicStatus
import com.example.shannon.domain.model.TlsAnalysisResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeSummaryStateTest {
    @Test
    fun suspiciousDnsElevatesSummaryToWarning() {
        val state = DiagnosticsUiState(
            dnsAnalysisResult = DnsAnalysisResult(
                domain = "example.com",
                servers = emptyList(),
                status = DnsAnalysisStatus.Suspicious,
                summary = "Suspicious DNS",
                possibleDnsBlocking = false,
                possibleDnsPoisoning = true,
                checkedAt = "12:00:00",
            ),
        )

        val summary = state.homeSummaryState()
        assertEquals(HomeSummaryTone.Warning, summary.tone)
        assertTrue(summary.reasons.any { it.titleResId == R.string.home_summary_reason_dns_suspicious_title })
    }

    @Test
    fun inconclusiveDnsYieldsNeutralSummaryWithDnsReason() {
        val state = DiagnosticsUiState(
            dnsAnalysisResult = DnsAnalysisResult(
                domain = "example.com",
                servers = emptyList(),
                status = DnsAnalysisStatus.Inconclusive,
                summary = "All resolvers failed",
                possibleDnsBlocking = false,
                possibleDnsPoisoning = false,
                checkedAt = "12:00:00",
            ),
        )

        val summary = state.homeSummaryState()
        assertEquals(HomeSummaryTone.Neutral, summary.tone)
        assertTrue(summary.reasons.any { it.titleResId == R.string.home_summary_reason_dns_inconclusive_title })
    }

    @Test
    fun errorTonePreservesConcurrentWarningReasons() {
        val state = DiagnosticsUiState(
            sniMitmAnalysisResult = SniMitmAnalysisResult(
                providers = emptyList(),
                status = SniAnalysisStatus.MitmSuspected,
                observations = emptyList(),
                checkedAt = "12:00:00",
            ),
            dnsAnalysisResult = DnsAnalysisResult(
                domain = "example.com",
                servers = emptyList(),
                status = DnsAnalysisStatus.Blocked,
                summary = "Blocked",
                possibleDnsBlocking = true,
                possibleDnsPoisoning = false,
                checkedAt = "12:00:00",
            ),
            testResult = ConnectivityTestResult(
                steps = listOf(ConnectivityStepResult("TCP", false, "Timeout")),
                checkedAt = "12:00:00",
                endpointLabel = "Cloudflare",
                endpointUrl = "https://www.cloudflare.com/cdn-cgi/trace",
                fallbackUsed = false,
            ),
        )

        val summary = state.homeSummaryState()
        assertEquals(HomeSummaryTone.Error, summary.tone)
        assertTrue(summary.reasons.any { it.titleResId == R.string.home_summary_reason_mitm_title })
        assertTrue(summary.reasons.any { it.titleResId == R.string.home_summary_reason_dns_blocked_title })
        assertTrue(summary.reasons.any { it.titleResId == R.string.home_summary_reason_connectivity_failed_title })
    }

    @Test
    fun allPositiveChecksYieldPositiveSummary() {
        val state = DiagnosticsUiState(
            testResult = ConnectivityTestResult(
                steps = listOf(ConnectivityStepResult("HTTP", true, "HTTP 204")),
                checkedAt = "12:00:00",
                endpointLabel = "Google",
                endpointUrl = "https://connectivitycheck.gstatic.com/generate_204",
                fallbackUsed = false,
            ),
            dnsAnalysisResult = DnsAnalysisResult(
                domain = "example.com",
                servers = emptyList(),
                status = DnsAnalysisStatus.Ok,
                summary = "OK",
                possibleDnsBlocking = false,
                possibleDnsPoisoning = false,
                checkedAt = "12:00:00",
            ),
            tlsAnalysisResult = TlsAnalysisResult(
                endpoints = emptyList(),
                status = TlsAnalysisHeuristicStatus.NoTlsAnomalies,
                observations = emptyList(),
                checkedAt = "12:00:00",
            ),
            sniMitmAnalysisResult = SniMitmAnalysisResult(
                providers = emptyList(),
                status = SniAnalysisStatus.Normal,
                observations = emptyList(),
                checkedAt = "12:00:00",
            ),
        )

        val summary = state.homeSummaryState()
        assertEquals(HomeSummaryTone.Positive, summary.tone)
        assertTrue(summary.reasons.any { it.titleResId == R.string.home_summary_reason_everything_ok_title })
    }
}
