package com.example.shannon.data

import android.content.Context
import androidx.annotation.StringRes
import com.example.shannon.R
import com.example.shannon.domain.model.PortStatus
import com.example.shannon.millisecondsText
import com.example.shannon.portScanSummaryText
import com.example.shannon.titleResId

internal interface DashboardStatusTextResolver {
    fun getString(@StringRes resId: Int): String
    fun getString(@StringRes resId: Int, vararg formatArgs: Any): String
    fun portScanSummary(openCount: Int, closedCount: Int, warningCount: Int, errorCount: Int): String
    fun milliseconds(value: Number): String
}

/**
 * Encodes home dashboard statuses as locale-independent storage tokens and decodes them
 * back into the active UI locale on load, preventing stale-language badges after locale switches.
 */
internal object DashboardStatusCodec {
    private const val PREFIX = "token:"

    const val TOKEN_OK = "${PREFIX}ok"
    const val TOKEN_NORMAL = "${PREFIX}normal"
    const val TOKEN_FAILED = "${PREFIX}failed"
    const val TOKEN_INCONCLUSIVE = "${PREFIX}inconclusive"
    const val TOKEN_DNS_VARIATION = "${PREFIX}dns_variation"
    const val TOKEN_SUSPICIOUS = "${PREFIX}suspicious"
    const val TOKEN_BLOCKED = "${PREFIX}blocked"
    const val TOKEN_TLS_CHAIN = "${PREFIX}tls_chain"
    const val TOKEN_TLS_DOWNGRADE = "${PREFIX}tls_downgrade"
    const val TOKEN_TLS_INTERCEPTION = "${PREFIX}tls_interception"
    const val TOKEN_SNI_FILTERING = "${PREFIX}sni_filtering"
    const val TOKEN_SNI_TLS_INTERCEPT = "${PREFIX}sni_tls_intercept"
    const val TOKEN_SNI_MITM = "${PREFIX}sni_mitm"
    const val TOKEN_WHITELIST_IN_ZONE = "${PREFIX}whitelist_in_zone"
    const val TOKEN_WHITELIST_OUTSIDE = "${PREFIX}whitelist_outside"
    const val TOKEN_WHITELIST_REF_BLOCKED = "${PREFIX}whitelist_ref_blocked"
    const val TOKEN_WHITELIST_INCONCLUSIVE = "${PREFIX}whitelist_inconclusive"

    fun websitesLimited(count: Int): String = "${PREFIX}websites_limited:$count"
    fun websitesUnstable(count: Int): String = "${PREFIX}websites_unstable:$count"
    fun portSingle(status: PortStatus): String = "${PREFIX}port_single:${status.name}"
    fun portSummary(openCount: Int, closedCount: Int, warningCount: Int, errorCount: Int): String =
        "${PREFIX}port_summary:$openCount,$closedCount,$warningCount,$errorCount"
    fun pingMs(avgMs: Int): String = "${PREFIX}ping_ms:$avgMs"
    fun tracerouteHops(count: Int): String = "${PREFIX}traceroute_hops:$count"
    fun stage(stageName: String): String = "${PREFIX}stage:$stageName"

    fun decode(context: Context, raw: String): String {
        val resolver = object : DashboardStatusTextResolver {
            override fun getString(resId: Int): String = context.getString(resId)
            override fun getString(resId: Int, vararg formatArgs: Any): String =
                context.getString(resId, *formatArgs)
            override fun portScanSummary(
                openCount: Int,
                closedCount: Int,
                warningCount: Int,
                errorCount: Int,
            ): String = context.portScanSummaryText(openCount, closedCount, warningCount, errorCount)
            override fun milliseconds(value: Number): String = context.millisecondsText(value)
        }
        return decode(raw, resolver)
    }

    fun decode(raw: String, resolver: DashboardStatusTextResolver): String {
        if (!raw.startsWith(PREFIX)) {
            return PortStatus.entries.firstOrNull { it.name == raw }
                ?.let { resolver.getString(it.titleResId()) }
                ?: raw
        }

        return when (raw) {
            TOKEN_OK -> resolver.getString(R.string.status_ok)
            TOKEN_NORMAL -> resolver.getString(R.string.status_normal)
            TOKEN_FAILED -> resolver.getString(R.string.protocol_status_failed)
            TOKEN_INCONCLUSIVE -> resolver.getString(R.string.status_inconclusive)
            TOKEN_DNS_VARIATION -> resolver.getString(R.string.dns_status_variation)
            TOKEN_SUSPICIOUS -> resolver.getString(R.string.status_suspicious)
            TOKEN_BLOCKED -> resolver.getString(R.string.status_blocked)
            TOKEN_TLS_CHAIN -> resolver.getString(R.string.home_tls_status_chain)
            TOKEN_TLS_DOWNGRADE -> resolver.getString(R.string.home_tls_status_downgrade)
            TOKEN_TLS_INTERCEPTION -> resolver.getString(R.string.home_tls_status_interception)
            TOKEN_SNI_FILTERING -> resolver.getString(R.string.home_sni_status_filtering)
            TOKEN_SNI_TLS_INTERCEPT -> resolver.getString(R.string.home_sni_status_tls_intercept)
            TOKEN_SNI_MITM -> resolver.getString(R.string.home_sni_status_mitm)
            TOKEN_WHITELIST_IN_ZONE -> resolver.getString(R.string.whitelist_home_status_in_zone)
            TOKEN_WHITELIST_OUTSIDE -> resolver.getString(R.string.whitelist_home_status_outside_zone)
            TOKEN_WHITELIST_REF_BLOCKED -> resolver.getString(R.string.whitelist_home_status_reference_blocked)
            TOKEN_WHITELIST_INCONCLUSIVE -> resolver.getString(R.string.whitelist_home_status_inconclusive)
            else -> decodeParameterized(raw, resolver)
        }
    }

    private fun decodeParameterized(raw: String, resolver: DashboardStatusTextResolver): String {
        return when {
            raw.startsWith("${PREFIX}websites_limited:") -> {
                val count = raw.substringAfter("${PREFIX}websites_limited:").toIntOrNull() ?: return raw
                resolver.getString(R.string.home_websites_status_limited, count)
            }
            raw.startsWith("${PREFIX}websites_unstable:") -> {
                val count = raw.substringAfter("${PREFIX}websites_unstable:").toIntOrNull() ?: return raw
                resolver.getString(R.string.home_websites_status_unstable, count)
            }
            raw.startsWith("${PREFIX}port_single:") -> {
                val statusName = raw.substringAfter("${PREFIX}port_single:")
                PortStatus.entries.firstOrNull { it.name == statusName }
                    ?.let { resolver.getString(it.titleResId()) }
                    ?: raw
            }
            raw.startsWith("${PREFIX}port_summary:") -> {
                val counts = raw.substringAfter("${PREFIX}port_summary:").split(",")
                    .mapNotNull { it.toIntOrNull() }
                if (counts.size != 4) return raw
                resolver.portScanSummary(counts[0], counts[1], counts[2], counts[3])
            }
            raw.startsWith("${PREFIX}ping_ms:") -> {
                val avg = raw.substringAfter("${PREFIX}ping_ms:").toDoubleOrNull() ?: return raw
                resolver.milliseconds(avg)
            }
            raw.startsWith("${PREFIX}traceroute_hops:") -> {
                val count = raw.substringAfter("${PREFIX}traceroute_hops:").toIntOrNull() ?: return raw
                resolver.getString(R.string.traceroute_hops_value, count)
            }
            raw.startsWith("${PREFIX}stage:") -> {
                when (val stage = raw.substringAfter("${PREFIX}stage:")) {
                    "DNS" -> resolver.getString(R.string.stage_dns)
                    "TCP" -> resolver.getString(R.string.stage_tcp)
                    "TLS" -> resolver.getString(R.string.stage_tls)
                    "HTTP" -> resolver.getString(R.string.common_http)
                    else -> stage
                }
            }
            else -> raw
        }
    }
}
