package com.example.shannon.presentation

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.shannon.ShannonApplication
import androidx.lifecycle.viewModelScope
import com.example.shannon.R
import com.example.shannon.data.AppSettingsStore
import com.example.shannon.data.DashboardStatusCodec
import com.example.shannon.data.HomeDashboardStatusStore
import com.example.shannon.millisecondsText
import com.example.shannon.portScanSummaryText
import com.example.shannon.titleResId
import com.example.shannon.domain.model.AppLanguage
import com.example.shannon.domain.model.AppSettings
import com.example.shannon.domain.model.AppThemeMode
import com.example.shannon.domain.model.ConnectivityTargetPreset
import com.example.shannon.domain.model.DnsAnalysisResult
import com.example.shannon.domain.model.DnsAnalysisStatus
import com.example.shannon.domain.model.HomeDashboardStatus
import com.example.shannon.domain.model.HomeDashboardStatusKey
import com.example.shannon.domain.model.HomeDashboardStatusTone
import com.example.shannon.domain.model.NetworkDiagnosticReport
import com.example.shannon.domain.model.PortScanIpVersion
import com.example.shannon.domain.model.PortScanResult
import com.example.shannon.domain.model.PortScanTransport
import com.example.shannon.domain.model.PortStatus
import com.example.shannon.domain.model.PingPacketState
import com.example.shannon.domain.model.PingPacketStatus
import com.example.shannon.domain.model.PingResult
import com.example.shannon.domain.model.ReportFormat
import com.example.shannon.domain.model.SniAnalysisStatus
import com.example.shannon.domain.model.SniMitmAnalysisResult
import com.example.shannon.domain.model.TlsAnalysisHeuristicStatus
import com.example.shannon.domain.model.TlsAnalysisResult
import com.example.shannon.domain.model.TracerouteResult
import com.example.shannon.domain.model.WhitelistZoneCheckResult
import com.example.shannon.domain.model.WhitelistZoneVerdict
import com.example.shannon.domain.model.WebsiteAccessibilityOutcome
import com.example.shannon.domain.model.WebsiteAccessibilityPreset
import com.example.shannon.domain.model.WebsiteAccessibilityResult
import com.example.shannon.domain.model.WebsiteAccessibilityTarget
import com.example.shannon.domain.model.toOutcome
import com.example.shannon.domain.usecase.ExportReportUseCase
import com.example.shannon.domain.usecase.ReadNetworkOverviewUseCase
import com.example.shannon.domain.usecase.RunPingUseCase
import com.example.shannon.domain.usecase.RunConnectivityTestUseCase
import com.example.shannon.domain.usecase.RunDnsAnalysisUseCase
import com.example.shannon.domain.usecase.RunProtocolAnalysisUseCase
import com.example.shannon.domain.usecase.RunSniMitmAnalysisUseCase
import com.example.shannon.domain.usecase.RunTlsAnalysisUseCase
import com.example.shannon.domain.usecase.RunTracerouteUseCase
import com.example.shannon.domain.usecase.RunWhitelistZoneCheckUseCase
import com.example.shannon.domain.usecase.RunWebsiteAccessibilityTestUseCase
import com.example.shannon.domain.usecase.ScanPortUseCase
import com.example.shannon.presentation.model.DiagnosticsDestination
import com.example.shannon.presentation.model.DiagnosticsUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.io.File
import kotlin.math.roundToInt

class NetworkDiagnosticsViewModel(
    private val appContext: Context,
    private val readNetworkOverview: ReadNetworkOverviewUseCase,
    private val runConnectivityTest: RunConnectivityTestUseCase,
    private val runWebsiteAccessibilityTest: RunWebsiteAccessibilityTestUseCase,
    private val runWhitelistZoneCheck: RunWhitelistZoneCheckUseCase,
    private val runDnsAnalysis: RunDnsAnalysisUseCase,
    private val runProtocolAnalysis: RunProtocolAnalysisUseCase,
    private val runTlsAnalysis: RunTlsAnalysisUseCase,
    private val runSniMitmAnalysis: RunSniMitmAnalysisUseCase,
    private val scanPort: ScanPortUseCase,
    private val runPing: RunPingUseCase,
    private val runTraceroute: RunTracerouteUseCase,
    private val exportDiagnosticReport: ExportReportUseCase,
    private val homeDashboardStatusStore: HomeDashboardStatusStore,
    private val appSettingsStore: AppSettingsStore,
) : ViewModel() {
    companion object {
        private const val MaxPingPacketCount = 50
    }

    val appSettings: StateFlow<AppSettings> = appSettingsStore.settings

    private val _uiState = MutableStateFlow(DiagnosticsUiState())
    val uiState: StateFlow<DiagnosticsUiState> = _uiState.asStateFlow()

    private var overviewJob: Job? = null
    private var connectivityJob: Job? = null
    private var websiteJob: Job? = null
    private var whitelistJob: Job? = null
    private var dnsJob: Job? = null
    private var protocolJob: Job? = null
    private var tlsJob: Job? = null
    private var sniJob: Job? = null
    private var portScanJob: Job? = null
    private var pingJob: Job? = null
    private var tracerouteJob: Job? = null
    private var homeSummaryJob: Job? = null
    private var lastObservedLocaleTags: String? = null

    init {
        refreshOverview()
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    homeDashboardStatusStore.loadStatuses()
                }
            }.onSuccess { statuses ->
                _uiState.update { it.copy(persistedHomeStatuses = statuses + it.persistedHomeStatuses) }
            }
        }
    }

    fun openScreen(destination: DiagnosticsDestination) {
        _uiState.update { state ->
            if (destination == state.currentScreen) {
                state
            } else {
                state.copy(
                    currentScreen = destination,
                    backStack = if (destination == DiagnosticsDestination.Home) {
                        emptyList()
                    } else {
                        state.backStack + state.currentScreen
                    },
                )
            }
        }
        when (destination) {
            DiagnosticsDestination.Home -> Unit
            DiagnosticsDestination.HomeSummary -> Unit
            DiagnosticsDestination.Overview -> refreshOverview()
            DiagnosticsDestination.DnsAnalysis -> {
                if (_uiState.value.dnsAnalysisResult == null && !_uiState.value.isRunningDnsAnalysis) {
                    launchDnsAnalysis()
                }
            }
            DiagnosticsDestination.ProtocolAnalysis -> {
                if (_uiState.value.protocolAnalysisResult == null &&
                    !_uiState.value.isRunningProtocolAnalysis
                ) {
                    launchProtocolAnalysis()
                }
            }
            DiagnosticsDestination.TlsAnalysis -> {
                if (_uiState.value.tlsAnalysisResult == null &&
                    !_uiState.value.isRunningTlsAnalysis
                ) {
                    launchTlsAnalysis()
                }
            }
            DiagnosticsDestination.SniMitmAnalysis -> {
                if (_uiState.value.sniMitmAnalysisResult == null &&
                    !_uiState.value.isRunningSniMitmAnalysis
                ) {
                    launchSniMitmAnalysis()
                }
            }
            DiagnosticsDestination.PortScan -> Unit
            DiagnosticsDestination.PingDiagnostics -> Unit
            DiagnosticsDestination.TracerouteDiagnostics -> Unit
            DiagnosticsDestination.ReportExport -> Unit
            DiagnosticsDestination.Settings -> Unit
            DiagnosticsDestination.About -> Unit
            DiagnosticsDestination.WhitelistZoneCheck -> {
                if (_uiState.value.whitelistZoneCheckResult == null &&
                    !_uiState.value.isRunningWhitelistZoneCheck
                ) {
                    launchWhitelistZoneCheck()
                }
            }
            DiagnosticsDestination.WebsiteAccessibility -> {
                if (_uiState.value.websiteAccessibilityResults.isEmpty() &&
                    !_uiState.value.isRunningWebsiteAccessibility
                ) {
                    launchWebsiteAccessibilityTest()
                }
            }
            DiagnosticsDestination.ConnectivityTest -> {
                if (_uiState.value.testResult == null && !_uiState.value.isRunning) {
                    launchConnectivityTest()
                }
            }
        }
    }

    fun updateDnsAnalysisDomain(domain: String) {
        dnsJob?.cancel()
        _uiState.update {
            it.copy(
                dnsAnalysisDomain = domain,
                dnsAnalysisResult = null,
                isRunningDnsAnalysis = false,
            )
        }
    }

    fun launchHomeSummaryCheck() {
        if (_uiState.value.isRunningHomeSummaryCheck) return

        connectivityJob?.cancel()
        websiteJob?.cancel()
        whitelistJob?.cancel()
        dnsJob?.cancel()
        tlsJob?.cancel()
        sniJob?.cancel()

        homeSummaryJob = viewModelScope.launch {
            try {
                _uiState.update {
                    it.copy(
                        isRunningHomeSummaryCheck = true,
                        isRunning = true,
                        isRunningWebsiteAccessibility = true,
                        isRunningWhitelistZoneCheck = true,
                        isRunningDnsAnalysis = true,
                        isRunningTlsAnalysis = true,
                        isRunningSniMitmAnalysis = true,
                    )
                }

                val initialState = _uiState.value
                val websiteTargets = summaryWebsiteTargets(initialState)

                val probeResults = coroutineScope {
                    val overviewDeferred = async { safeRun { readNetworkOverview() } }
                    val connectivityDeferred = async {
                        safeRun { runConnectivityTest(initialState.selectedTargetPreset) }
                    }
                    val websiteDeferred = async {
                        safeRun { runWebsiteAccessibilityTest(websiteTargets) }
                    }
                    val whitelistDeferred = async { safeRun { runWhitelistZoneCheck() } }
                    val dnsDeferred = async {
                        safeRun { runDnsAnalysis(initialState.dnsAnalysisDomain) }
                    }
                    val tlsDeferred = async { safeRun { runTlsAnalysis() } }
                    val sniDeferred = async { safeRun { runSniMitmAnalysis() } }

                    SummaryProbeResults(
                        overview = overviewDeferred.await(),
                        connectivity = connectivityDeferred.await(),
                        websites = websiteDeferred.await(),
                        whitelist = whitelistDeferred.await(),
                        dns = dnsDeferred.await(),
                        tls = tlsDeferred.await(),
                        sni = sniDeferred.await(),
                    )
                }

                _uiState.update { state ->
                    state.copy(
                        overview = probeResults.overview ?: state.overview,
                        testResult = probeResults.connectivity ?: state.testResult,
                        websiteAccessibilityResults = probeResults.websites ?: state.websiteAccessibilityResults,
                        whitelistZoneCheckResult = probeResults.whitelist ?: state.whitelistZoneCheckResult,
                        dnsAnalysisResult = probeResults.dns ?: state.dnsAnalysisResult,
                        tlsAnalysisResult = probeResults.tls ?: state.tlsAnalysisResult,
                        sniMitmAnalysisResult = probeResults.sni ?: state.sniMitmAnalysisResult,
                    )
                }

                probeResults.connectivity?.let { persistHomeStatus(connectivityDashboardStatus(it)) }
                if (!probeResults.websites.isNullOrEmpty()) {
                    persistHomeStatus(websiteDashboardStatus(probeResults.websites))
                }
                probeResults.whitelist?.let { persistHomeStatus(whitelistDashboardStatus(it)) }
                probeResults.dns?.let { persistHomeStatus(dnsDashboardStatus(it)) }
                probeResults.tls?.let { persistHomeStatus(tlsDashboardStatus(it)) }
                probeResults.sni?.let { persistHomeStatus(sniDashboardStatus(it)) }
            } finally {
                _uiState.update {
                    it.copy(
                        isRunning = false,
                        isRunningWebsiteAccessibility = false,
                        isRunningWhitelistZoneCheck = false,
                        isRunningDnsAnalysis = false,
                        isRunningTlsAnalysis = false,
                        isRunningSniMitmAnalysis = false,
                        isRunningHomeSummaryCheck = false,
                    )
                }
            }
        }
    }

    fun launchDnsAnalysis() {
        if (_uiState.value.isRunningDnsAnalysis) return
        dnsJob = viewModelScope.launch {
            _uiState.update { it.copy(isRunningDnsAnalysis = true) }
            try {
                val result = runDnsAnalysis(_uiState.value.dnsAnalysisDomain)
                _uiState.update { it.copy(dnsAnalysisResult = result) }
                persistHomeStatus(dnsDashboardStatus(result))
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Keep UI responsive without crashing on transient resolver failures.
            } finally {
                _uiState.update { it.copy(isRunningDnsAnalysis = false) }
            }
        }
    }

    fun goBack() {
        _uiState.update { state ->
            val previous = state.backStack.lastOrNull() ?: DiagnosticsDestination.Home
            state.copy(
                currentScreen = previous,
                backStack = state.backStack.dropLast(1),
            )
        }
    }

    fun launchProtocolAnalysis() {
        if (_uiState.value.isRunningProtocolAnalysis) return
        protocolJob = viewModelScope.launch {
            _uiState.update { it.copy(isRunningProtocolAnalysis = true) }
            try {
                val result = runProtocolAnalysis()
                _uiState.update { it.copy(protocolAnalysisResult = result) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Avoid uncaught coroutine crashes on unexpected socket errors.
            } finally {
                _uiState.update { it.copy(isRunningProtocolAnalysis = false) }
            }
        }
    }

    fun launchTlsAnalysis() {
        if (_uiState.value.isRunningTlsAnalysis) return
        tlsJob = viewModelScope.launch {
            _uiState.update { it.copy(isRunningTlsAnalysis = true) }
            try {
                val result = runTlsAnalysis()
                _uiState.update { it.copy(tlsAnalysisResult = result) }
                persistHomeStatus(tlsDashboardStatus(result))
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Avoid uncaught coroutine crashes on unexpected TLS errors.
            } finally {
                _uiState.update { it.copy(isRunningTlsAnalysis = false) }
            }
        }
    }

    fun launchSniMitmAnalysis() {
        if (_uiState.value.isRunningSniMitmAnalysis) return
        sniJob = viewModelScope.launch {
            _uiState.update { it.copy(isRunningSniMitmAnalysis = true) }
            try {
                val result = runSniMitmAnalysis()
                _uiState.update { it.copy(sniMitmAnalysisResult = result) }
                persistHomeStatus(sniDashboardStatus(result))
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Avoid uncaught coroutine crashes on unexpected SNI errors.
            } finally {
                _uiState.update { it.copy(isRunningSniMitmAnalysis = false) }
            }
        }
    }

    fun updatePortScanHost(host: String) {
        portScanJob?.cancel()
        _uiState.update {
            it.copy(
                portScanHost = host,
                portScanResults = emptyList(),
                portScanError = null,
                isRunningPortScan = false,
            )
        }
    }

    fun updatePortScanInput(value: String) {
        portScanJob?.cancel()
        _uiState.update {
            it.copy(
                portScanInput = value,
                portScanResults = emptyList(),
                portScanError = null,
                isRunningPortScan = false,
            )
        }
    }

    fun updatePortScanTransport(transport: PortScanTransport) {
        portScanJob?.cancel()
        _uiState.update {
            it.copy(
                portScanTransport = transport,
                portScanResults = emptyList(),
                portScanError = null,
                isRunningPortScan = false,
            )
        }
    }

    fun updatePortScanIpVersion(ipVersion: PortScanIpVersion) {
        portScanJob?.cancel()
        _uiState.update {
            it.copy(
                portScanIpVersion = ipVersion,
                portScanResults = emptyList(),
                portScanError = null,
                isRunningPortScan = false,
            )
        }
    }

    fun launchSinglePortScan() {
        if (_uiState.value.isRunningPortScan) return
        val host = _uiState.value.portScanHost.trim()
        val port = _uiState.value.portScanInput.trim().toIntOrNull()
        val transport = _uiState.value.portScanTransport
        val ipVersion = _uiState.value.portScanIpVersion
        if (host.isBlank()) {
            _uiState.update { it.copy(portScanError = appContext.getString(R.string.error_host_required)) }
            return
        }
        if (port == null) {
            _uiState.update { it.copy(portScanError = appContext.getString(R.string.error_port_must_be_number)) }
            return
        }
        portScanJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isRunningPortScan = true,
                    portScanError = null,
                )
            }
            try {
                val result = scanPort(host, port, transport, ipVersion)
                _uiState.update { it.copy(portScanResults = listOf(result)) }
                persistHomeStatus(portScanDashboardStatus(listOf(result)))
            } catch (e: CancellationException) {
                throw e
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(portScanError = error.message ?: appContext.getString(R.string.error_port_scan_failed))
                }
                persistHomeStatus(
                    errorDashboardStatus(
                        key = HomeDashboardStatusKey.PortScan,
                        text = appContext.getString(R.string.protocol_status_failed),
                    )
                )
            } finally {
                _uiState.update { it.copy(isRunningPortScan = false) }
            }
        }
    }

    fun launchQuickPortScan() {
        if (_uiState.value.isRunningPortScan) return
        val host = _uiState.value.portScanHost.trim()
        val transport = _uiState.value.portScanTransport
        val ipVersion = _uiState.value.portScanIpVersion
        if (host.isBlank()) {
            _uiState.update { it.copy(portScanError = appContext.getString(R.string.error_host_required)) }
            return
        }
        portScanJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isRunningPortScan = true,
                    portScanError = null,
                )
            }
            try {
                val results = withContext(Dispatchers.IO) {
                    coroutineScope {
                        QuickScanPorts.map { port ->
                            async { scanPort(host, port, transport, ipVersion) }
                        }.awaitAll().sortedBy { it.port }
                    }
                }
                _uiState.update { it.copy(portScanResults = results) }
                persistHomeStatus(portScanDashboardStatus(results))
            } catch (e: CancellationException) {
                throw e
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(portScanError = error.message ?: appContext.getString(R.string.error_quick_scan_failed))
                }
                persistHomeStatus(
                    errorDashboardStatus(
                        key = HomeDashboardStatusKey.PortScan,
                        text = appContext.getString(R.string.protocol_status_failed),
                    )
                )
            } finally {
                _uiState.update { it.copy(isRunningPortScan = false) }
            }
        }
    }

    fun updatePingHost(host: String) {
        pingJob?.cancel()
        _uiState.update {
            it.copy(
                pingHost = host,
                pingPacketStatuses = emptyList(),
                pingResult = null,
                pingError = null,
                isRunningPing = false,
            )
        }
    }

    fun updatePingPacketCountInput(value: String) {
        pingJob?.cancel()
        val sanitized = value.filter(Char::isDigit).take(3)
        _uiState.update {
            it.copy(
                pingPacketCountInput = sanitized,
                pingPacketStatuses = emptyList(),
                pingResult = null,
                pingError = null,
                isRunningPing = false,
            )
        }
    }

    fun launchPing() {
        if (_uiState.value.isRunningPing) return
        val initialState = _uiState.value
        val host = initialState.pingHost
        val packetCount = initialState.pingPacketCountInput.toIntOrNull() ?: 5
        val normalizedHost = host.trim().ifBlank { "1.1.1.1" }
        if (packetCount <= 0) {
            _uiState.update { it.copy(pingError = appContext.getString(R.string.error_packet_count_positive)) }
            return
        }
        if (packetCount > MaxPingPacketCount) {
            _uiState.update {
                it.copy(pingError = appContext.getString(R.string.error_packet_count_max, MaxPingPacketCount))
            }
            return
        }
        pingJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isRunningPing = true,
                    pingResult = null,
                    pingError = null,
                    pingPacketStatuses = (1..packetCount).map { packetNumber ->
                        PingPacketStatus(
                            sequenceNumber = packetNumber,
                            state = PingPacketState.Pending,
                        )
                    },
                )
            }

            try {
                val latencies = mutableListOf<Double>()
                var terminalError: String? = null

                repeat(packetCount) { index ->
                    val sequenceNumber = index + 1
                    try {
                        val packetResult = runPing(host, 1)
                        val latency = packetResult.avgLatencyMs
                        latencies += latency
                        _uiState.update { state ->
                            state.copy(
                                pingPacketStatuses = state.pingPacketStatuses.map { packet ->
                                    if (packet.sequenceNumber == sequenceNumber) {
                                        packet.copy(
                                            state = PingPacketState.Reply,
                                            latencyMs = latency,
                                            detail = appContext.millisecondsText(latency),
                                        )
                                    } else {
                                        packet
                                    }
                                }
                            )
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (error: Exception) {
                        val message = error.message ?: appContext.getString(R.string.error_packet_failed)
                        val packetState = if (
                            message.contains("No successful ping replies", ignoreCase = true)
                        ) {
                            PingPacketState.Lost
                        } else {
                            PingPacketState.Error
                        }
                        terminalError = terminalError ?: message
                        _uiState.update { state ->
                            state.copy(
                                pingPacketStatuses = state.pingPacketStatuses.map { packet ->
                                    if (packet.sequenceNumber == sequenceNumber) {
                                        packet.copy(
                                            state = packetState,
                                            detail = message,
                                        )
                                    } else {
                                        packet
                                    }
                                }
                            )
                        }
                    }
                }

                if (latencies.isNotEmpty()) {
                    val result = PingResult.fromLatencies(
                        host = normalizedHost,
                        packetsSent = packetCount,
                        latencies = latencies,
                    )
                    _uiState.update { it.copy(pingResult = result) }
                    persistHomeStatus(pingDashboardStatus(result))
                } else {
                    _uiState.update {
                        it.copy(pingError = terminalError ?: appContext.getString(R.string.error_ping_failed))
                    }
                    persistHomeStatus(
                        errorDashboardStatus(
                            key = HomeDashboardStatusKey.PingDiagnostics,
                            text = appContext.getString(R.string.protocol_status_failed),
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(pingError = error.message ?: appContext.getString(R.string.error_ping_failed))
                }
            } finally {
                _uiState.update { it.copy(isRunningPing = false) }
            }
        }
    }

    fun updateTracerouteHost(host: String) {
        tracerouteJob?.cancel()
        _uiState.update {
            it.copy(
                tracerouteHost = host,
                tracerouteError = null,
                isRunningTraceroute = false,
            )
        }
    }

    fun launchTraceroute() {
        if (_uiState.value.isRunningTraceroute) return
        tracerouteJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isRunningTraceroute = true,
                    tracerouteError = null,
                )
            }
            try {
                val result = runTraceroute(_uiState.value.tracerouteHost)
                _uiState.update { it.copy(tracerouteResult = result) }
                persistHomeStatus(tracerouteDashboardStatus(result))
            } catch (e: CancellationException) {
                throw e
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        tracerouteError = error.message ?: appContext.getString(R.string.error_traceroute_failed),
                    )
                }
                persistHomeStatus(
                    errorDashboardStatus(
                        key = HomeDashboardStatusKey.TracerouteDiagnostics,
                        text = appContext.getString(R.string.protocol_status_failed),
                    )
                )
            } finally {
                _uiState.update { it.copy(isRunningTraceroute = false) }
            }
        }
    }

    fun setIncludeSensitiveReportData(include: Boolean) {
        _uiState.update { it.copy(includeSensitiveReportData = include) }
    }

    fun exportReport(format: ReportFormat) {
        if (_uiState.value.isExportingReport) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isExportingReport = true,
                    reportError = null,
                    pendingSharedReportPath = null,
                    pendingSharedReportFormat = null,
                )
            }
            val report = snapshotReport(_uiState.value)
            try {
                val path = exportDiagnosticReport(report, format)
                _uiState.update {
                    it.copy(
                        lastReportFormat = format,
                        exportedReportName = File(path).name,
                        pendingSharedReportPath = path,
                        pendingSharedReportFormat = format,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        reportError = error.message ?: appContext.getString(R.string.error_report_export_failed),
                    )
                }
            } finally {
                _uiState.update { it.copy(isExportingReport = false) }
            }
        }
    }

    fun onReportShareHandled(error: String? = null) {
        _uiState.update {
            it.copy(
                pendingSharedReportPath = null,
                pendingSharedReportFormat = null,
                reportError = error ?: it.reportError,
            )
        }
    }

    fun refreshOverview() {
        overviewJob?.cancel()
        overviewJob = viewModelScope.launch {
            try {
                val overview = readNetworkOverview()
                _uiState.update { it.copy(overview = overview) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Keep previous overview state on transient errors.
            }
        }
    }

    fun launchConnectivityTest() {
        if (_uiState.value.isRunning) return
        connectivityJob = viewModelScope.launch {
            _uiState.update { it.copy(isRunning = true) }
            try {
                val overview = readNetworkOverview()
                _uiState.update { it.copy(overview = overview) }
                val result = runConnectivityTest(_uiState.value.selectedTargetPreset)
                _uiState.update { it.copy(testResult = result) }
                persistHomeStatus(connectivityDashboardStatus(result))
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Avoid crashing UI on unexpected connectivity probe failures.
            } finally {
                _uiState.update { it.copy(isRunning = false) }
            }
        }
    }

    fun selectTargetPreset(targetPreset: ConnectivityTargetPreset) {
        connectivityJob?.cancel()
        _uiState.update {
            if (it.selectedTargetPreset == targetPreset) {
                it.copy(isRunning = false)
            } else {
                it.copy(
                    selectedTargetPreset = targetPreset,
                    testResult = null,
                    isRunning = false,
                )
            }
        }
    }

    fun launchWebsiteAccessibilityTest() {
        if (_uiState.value.isRunningWebsiteAccessibility) return
        websiteJob = viewModelScope.launch {
            val state = _uiState.value
            val targets = if (state.selectedWebsitePreset == WebsiteAccessibilityPreset.Custom) {
                state.customWebsiteTargets
            } else {
                state.selectedWebsitePreset.targets
            }.distinctBy { it.url }
            if (targets.isEmpty()) {
                _uiState.update {
                    it.copy(
                        websiteAccessibilityResults = emptyList(),
                        isRunningWebsiteAccessibility = false,
                    )
                }
                return@launch
            }
            _uiState.update { it.copy(isRunningWebsiteAccessibility = true) }
            try {
                val results = runWebsiteAccessibilityTest(targets)
                _uiState.update { it.copy(websiteAccessibilityResults = results) }
                if (results.isNotEmpty()) {
                    persistHomeStatus(websiteDashboardStatus(results))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Avoid crashing UI on unexpected website probe errors.
            } finally {
                _uiState.update { it.copy(isRunningWebsiteAccessibility = false) }
            }
        }
    }

    fun launchWhitelistZoneCheck() {
        if (_uiState.value.isRunningWhitelistZoneCheck) return
        whitelistJob = viewModelScope.launch {
            _uiState.update { it.copy(isRunningWhitelistZoneCheck = true) }
            try {
                val result = runWhitelistZoneCheck()
                _uiState.update { it.copy(whitelistZoneCheckResult = result) }
                persistHomeStatus(whitelistDashboardStatus(result))
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Avoid crashing UI on unexpected whitelist probe errors.
            } finally {
                _uiState.update { it.copy(isRunningWhitelistZoneCheck = false) }
            }
        }
    }

    fun selectWebsitePreset(preset: WebsiteAccessibilityPreset) {
        websiteJob?.cancel()
        _uiState.update {
            if (it.selectedWebsitePreset == preset) {
                it.copy(isRunningWebsiteAccessibility = false)
            } else {
                it.copy(
                    selectedWebsitePreset = preset,
                    websiteAccessibilityResults = emptyList(),
                    isRunningWebsiteAccessibility = false,
                )
            }
        }
    }

    fun updateCustomWebsiteInput(value: String) {
        _uiState.update { it.copy(customWebsiteInput = value) }
    }

    fun addCustomWebsiteTarget() {
        val normalized = normalizeWebsiteTarget(_uiState.value.customWebsiteInput) ?: return
        websiteJob?.cancel()
        _uiState.update {
            if (it.customWebsiteTargets.any { target -> target.url == normalized.url }) {
                it.copy(
                    customWebsiteInput = "",
                    selectedWebsitePreset = WebsiteAccessibilityPreset.Custom,
                    isRunningWebsiteAccessibility = false,
                )
            } else {
                it.copy(
                    customWebsiteInput = "",
                    selectedWebsitePreset = WebsiteAccessibilityPreset.Custom,
                    customWebsiteTargets = it.customWebsiteTargets + normalized,
                    websiteAccessibilityResults = emptyList(),
                    isRunningWebsiteAccessibility = false,
                )
            }
        }
    }

    fun removeCustomWebsiteTarget(url: String) {
        websiteJob?.cancel()
        _uiState.update {
            it.copy(
                customWebsiteTargets = it.customWebsiteTargets.filterNot { target -> target.url == url },
                websiteAccessibilityResults = emptyList(),
                isRunningWebsiteAccessibility = false,
            )
        }
    }

    private fun normalizeWebsiteTarget(input: String): WebsiteAccessibilityTarget? {
        val trimmed = input.trim()
        if (trimmed.isBlank() || trimmed.any { it.isWhitespace() || it.isISOControl() }) {
            return null
        }
        val normalizedUrl = if (
            trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
        val parsed = normalizedUrl.toHttpUrlOrNull() ?: return null
        val host = parsed.host.takeIf { it.isNotBlank() } ?: return null
        return WebsiteAccessibilityTarget(
            name = host,
            url = parsed.toString(),
        )
    }

    private fun summaryWebsiteTargets(state: DiagnosticsUiState): List<WebsiteAccessibilityTarget> {
        val rawTargets = when {
            state.selectedWebsitePreset == WebsiteAccessibilityPreset.Custom &&
                state.customWebsiteTargets.isNotEmpty() -> state.customWebsiteTargets
            state.selectedWebsitePreset == WebsiteAccessibilityPreset.Custom ->
                WebsiteAccessibilityPreset.Baseline.targets
            else -> state.selectedWebsitePreset.targets
        }
        return rawTargets.distinctBy { it.url }
    }

    private suspend inline fun <T> safeRun(crossinline block: suspend () -> T): T? {
        return try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    private data class SummaryProbeResults(
        val overview: com.example.shannon.domain.model.NetworkOverview?,
        val connectivity: com.example.shannon.domain.model.ConnectivityTestResult?,
        val websites: List<WebsiteAccessibilityResult>?,
        val whitelist: WhitelistZoneCheckResult?,
        val dns: DnsAnalysisResult?,
        val tls: TlsAnalysisResult?,
        val sni: SniMitmAnalysisResult?,
    )

    private fun snapshotReport(state: DiagnosticsUiState): NetworkDiagnosticReport {
        return NetworkDiagnosticReport(
            overview = state.overview,
            connectivityTest = state.testResult,
            dnsAnalysis = state.dnsAnalysisResult,
            protocolAnalysis = state.protocolAnalysisResult,
            tlsAnalysis = state.tlsAnalysisResult,
            sniMitmAnalysis = state.sniMitmAnalysisResult,
            websiteAccessibilityResults = state.websiteAccessibilityResults,
            whitelistZoneCheck = state.whitelistZoneCheckResult,
            pingResult = state.pingResult,
            tracerouteResult = state.tracerouteResult,
            timestamp = System.currentTimeMillis(),
            includeSensitiveNetworkDetails = state.includeSensitiveReportData,
        )
    }

    private fun persistHomeStatus(status: HomeDashboardStatus) {
        _uiState.update {
            it.copy(
                persistedHomeStatuses = it.persistedHomeStatuses + (status.key to status),
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            homeDashboardStatusStore.saveStatus(status)
        }
    }

    private fun connectivityDashboardStatus(result: com.example.shannon.domain.model.ConnectivityTestResult): HomeDashboardStatus {
        val failedStep = result.steps.firstOrNull { !it.success }
        return if (failedStep == null) {
            HomeDashboardStatus(
                key = HomeDashboardStatusKey.ConnectivityTest,
                text = appContext.getString(R.string.status_ok),
                tone = HomeDashboardStatusTone.Positive,
                storageToken = DashboardStatusCodec.TOKEN_OK,
            )
        } else {
            HomeDashboardStatus(
                key = HomeDashboardStatusKey.ConnectivityTest,
                text = failedStep.stage,
                tone = HomeDashboardStatusTone.Warning,
                storageToken = DashboardStatusCodec.stage(failedStep.stage),
            )
        }
    }

    private fun websiteDashboardStatus(results: List<WebsiteAccessibilityResult>): HomeDashboardStatus {
        val limitedCount = results.count { it.status.toOutcome() == WebsiteAccessibilityOutcome.Limited }
        val unstableCount = results.count { it.status.toOutcome() == WebsiteAccessibilityOutcome.Unstable }
        val (text, tone, token) = when {
            limitedCount > 0 -> Triple(
                appContext.getString(R.string.home_websites_status_limited, limitedCount),
                HomeDashboardStatusTone.Error,
                DashboardStatusCodec.websitesLimited(limitedCount),
            )
            unstableCount > 0 -> Triple(
                appContext.getString(R.string.home_websites_status_unstable, unstableCount),
                HomeDashboardStatusTone.Warning,
                DashboardStatusCodec.websitesUnstable(unstableCount),
            )
            else -> Triple(
                appContext.getString(R.string.status_ok),
                HomeDashboardStatusTone.Positive,
                DashboardStatusCodec.TOKEN_OK,
            )
        }
        return HomeDashboardStatus(
            key = HomeDashboardStatusKey.WebsiteAccessibility,
            text = text,
            tone = tone,
            storageToken = token,
        )
    }

    private fun whitelistDashboardStatus(result: WhitelistZoneCheckResult): HomeDashboardStatus {
        val (text, tone, token) = when (result.verdict) {
            WhitelistZoneVerdict.InWhitelistZone -> Triple(
                appContext.getString(R.string.whitelist_home_status_in_zone),
                HomeDashboardStatusTone.Error,
                DashboardStatusCodec.TOKEN_WHITELIST_IN_ZONE,
            )
            WhitelistZoneVerdict.OutsideWhitelistZone -> Triple(
                appContext.getString(R.string.whitelist_home_status_outside_zone),
                HomeDashboardStatusTone.Positive,
                DashboardStatusCodec.TOKEN_WHITELIST_OUTSIDE,
            )
            WhitelistZoneVerdict.NoWhitelistDetectedButReferenceBlocked -> Triple(
                appContext.getString(R.string.whitelist_home_status_reference_blocked),
                HomeDashboardStatusTone.Warning,
                DashboardStatusCodec.TOKEN_WHITELIST_REF_BLOCKED,
            )
            WhitelistZoneVerdict.Inconclusive -> Triple(
                appContext.getString(R.string.whitelist_home_status_inconclusive),
                HomeDashboardStatusTone.Neutral,
                DashboardStatusCodec.TOKEN_WHITELIST_INCONCLUSIVE,
            )
        }
        return HomeDashboardStatus(
            key = HomeDashboardStatusKey.WhitelistZoneCheck,
            text = text,
            tone = tone,
            storageToken = token,
        )
    }

    private fun dnsDashboardStatus(result: DnsAnalysisResult): HomeDashboardStatus {
        val (text, tone, token) = when (result.status) {
            DnsAnalysisStatus.Ok -> Triple(
                appContext.getString(R.string.status_ok),
                HomeDashboardStatusTone.Positive,
                DashboardStatusCodec.TOKEN_OK,
            )
            DnsAnalysisStatus.CdnVariation -> Triple(
                appContext.getString(R.string.dns_status_variation),
                HomeDashboardStatusTone.Neutral,
                DashboardStatusCodec.TOKEN_DNS_VARIATION,
            )
            DnsAnalysisStatus.Suspicious -> Triple(
                appContext.getString(R.string.status_suspicious),
                HomeDashboardStatusTone.Warning,
                DashboardStatusCodec.TOKEN_SUSPICIOUS,
            )
            DnsAnalysisStatus.Blocked -> Triple(
                appContext.getString(R.string.status_blocked),
                HomeDashboardStatusTone.Error,
                DashboardStatusCodec.TOKEN_BLOCKED,
            )
            DnsAnalysisStatus.Inconclusive -> Triple(
                appContext.getString(R.string.status_inconclusive),
                HomeDashboardStatusTone.Neutral,
                DashboardStatusCodec.TOKEN_INCONCLUSIVE,
            )
        }
        return HomeDashboardStatus(
            key = HomeDashboardStatusKey.DnsAnalysis,
            text = text,
            tone = tone,
            storageToken = token,
        )
    }

    private fun tlsDashboardStatus(result: TlsAnalysisResult): HomeDashboardStatus {
        val (text, tone, token) = when (result.status) {
            TlsAnalysisHeuristicStatus.NoTlsAnomalies -> Triple(
                appContext.getString(R.string.status_ok),
                HomeDashboardStatusTone.Positive,
                DashboardStatusCodec.TOKEN_OK,
            )
            TlsAnalysisHeuristicStatus.UnusualCertificateChain -> Triple(
                appContext.getString(R.string.home_tls_status_chain),
                HomeDashboardStatusTone.Warning,
                DashboardStatusCodec.TOKEN_TLS_CHAIN,
            )
            TlsAnalysisHeuristicStatus.TlsDowngradeSuspected -> Triple(
                appContext.getString(R.string.home_tls_status_downgrade),
                HomeDashboardStatusTone.Warning,
                DashboardStatusCodec.TOKEN_TLS_DOWNGRADE,
            )
            TlsAnalysisHeuristicStatus.TlsInterceptionSuspected -> Triple(
                appContext.getString(R.string.home_tls_status_interception),
                HomeDashboardStatusTone.Warning,
                DashboardStatusCodec.TOKEN_TLS_INTERCEPTION,
            )
            TlsAnalysisHeuristicStatus.Inconclusive -> Triple(
                appContext.getString(R.string.status_inconclusive),
                HomeDashboardStatusTone.Neutral,
                DashboardStatusCodec.TOKEN_INCONCLUSIVE,
            )
        }
        return HomeDashboardStatus(
            key = HomeDashboardStatusKey.TlsAnalysis,
            text = text,
            tone = tone,
            storageToken = token,
        )
    }

    private fun sniDashboardStatus(result: SniMitmAnalysisResult): HomeDashboardStatus {
        val (text, tone, token) = when (result.status) {
            SniAnalysisStatus.Normal -> Triple(
                appContext.getString(R.string.status_normal),
                HomeDashboardStatusTone.Positive,
                DashboardStatusCodec.TOKEN_NORMAL,
            )
            SniAnalysisStatus.SniFilteringSuspected -> Triple(
                appContext.getString(R.string.home_sni_status_filtering),
                HomeDashboardStatusTone.Warning,
                DashboardStatusCodec.TOKEN_SNI_FILTERING,
            )
            SniAnalysisStatus.TlsInterceptionSuspected -> Triple(
                appContext.getString(R.string.home_sni_status_tls_intercept),
                HomeDashboardStatusTone.Warning,
                DashboardStatusCodec.TOKEN_SNI_TLS_INTERCEPT,
            )
            SniAnalysisStatus.MitmSuspected -> Triple(
                appContext.getString(R.string.home_sni_status_mitm),
                HomeDashboardStatusTone.Error,
                DashboardStatusCodec.TOKEN_SNI_MITM,
            )
            SniAnalysisStatus.Inconclusive -> Triple(
                appContext.getString(R.string.status_inconclusive),
                HomeDashboardStatusTone.Neutral,
                DashboardStatusCodec.TOKEN_INCONCLUSIVE,
            )
        }
        return HomeDashboardStatus(
            key = HomeDashboardStatusKey.SniMitmAnalysis,
            text = text,
            tone = tone,
            storageToken = token,
        )
    }

    private fun portScanDashboardStatus(results: List<PortScanResult>): HomeDashboardStatus {
        if (results.size == 1) {
            val result = results.single()
            return HomeDashboardStatus(
                key = HomeDashboardStatusKey.PortScan,
                text = appContext.getString(result.status.titleResId()),
                tone = when (result.status) {
                    PortStatus.OPEN -> HomeDashboardStatusTone.Positive
                    PortStatus.CLOSED -> HomeDashboardStatusTone.Error
                    PortStatus.FILTERED,
                    PortStatus.TIMEOUT -> HomeDashboardStatusTone.Warning
                    PortStatus.ERROR -> HomeDashboardStatusTone.Neutral
                },
                storageToken = DashboardStatusCodec.portSingle(result.status),
            )
        }
        val openCount = results.count { it.status == PortStatus.OPEN }
        val closedCount = results.count { it.status == PortStatus.CLOSED }
        val warningCount = results.count { it.status == PortStatus.FILTERED || it.status == PortStatus.TIMEOUT }
        val errorCount = results.count { it.status == PortStatus.ERROR }
        val text = appContext.portScanSummaryText(openCount, closedCount, warningCount, errorCount)
        val tone = when {
            openCount == results.size -> HomeDashboardStatusTone.Positive
            openCount > 0 -> HomeDashboardStatusTone.Warning
            closedCount == results.size -> HomeDashboardStatusTone.Error
            else -> HomeDashboardStatusTone.Neutral
        }
        return HomeDashboardStatus(
            key = HomeDashboardStatusKey.PortScan,
            text = text,
            tone = tone,
            storageToken = DashboardStatusCodec.portSummary(openCount, closedCount, warningCount, errorCount),
        )
    }

    private fun pingDashboardStatus(result: PingResult): HomeDashboardStatus {
        val avg = result.avgLatencyMs.roundToInt()
        val tone = when {
            avg <= 60 -> HomeDashboardStatusTone.Positive
            avg <= 150 -> HomeDashboardStatusTone.Neutral
            else -> HomeDashboardStatusTone.Warning
        }
        return HomeDashboardStatus(
            key = HomeDashboardStatusKey.PingDiagnostics,
            text = appContext.millisecondsText(avg),
            tone = tone,
            storageToken = DashboardStatusCodec.pingMs(avg),
        )
    }

    private fun tracerouteDashboardStatus(result: TracerouteResult): HomeDashboardStatus {
        return HomeDashboardStatus(
            key = HomeDashboardStatusKey.TracerouteDiagnostics,
            text = appContext.getString(R.string.traceroute_hops_value, result.hops.size),
            tone = HomeDashboardStatusTone.Neutral,
            storageToken = DashboardStatusCodec.tracerouteHops(result.hops.size),
        )
    }

    private fun errorDashboardStatus(
        key: HomeDashboardStatusKey,
        text: String,
    ): HomeDashboardStatus {
        return HomeDashboardStatus(
            key = key,
            text = text,
            tone = HomeDashboardStatusTone.Error,
            storageToken = DashboardStatusCodec.TOKEN_FAILED,
        )
    }

    fun setThemeMode(mode: AppThemeMode) {
        appSettingsStore.setThemeMode(mode)
    }

    fun setDynamicColor(enabled: Boolean) {
        appSettingsStore.setDynamicColor(enabled)
    }

    fun setLanguage(language: AppLanguage, hostContext: Context) {
        appSettingsStore.setLanguage(language, hostContext)
    }

    fun onLocaleChanged(localeTags: String) {
        if (lastObservedLocaleTags == null) {
            lastObservedLocaleTags = localeTags
            return
        }
        if (lastObservedLocaleTags != localeTags) {
            lastObservedLocaleTags = localeTags
            reloadPersistedStatuses()
            refreshOverview()
        }
    }

    fun reloadPersistedStatuses() {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    homeDashboardStatusStore.loadStatuses()
                }
            }.onSuccess { statuses ->
                _uiState.update { it.copy(persistedHomeStatuses = statuses) }
            }
        }
    }

    class Factory(
        private val applicationContext: Context,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val appContainer = (applicationContext as ShannonApplication).appContainer
            return NetworkDiagnosticsViewModel(
                appContext = applicationContext,
                readNetworkOverview = appContainer.readNetworkOverview,
                runConnectivityTest = appContainer.runConnectivityTest,
                runWebsiteAccessibilityTest = appContainer.runWebsiteAccessibilityTest,
                runWhitelistZoneCheck = appContainer.runWhitelistZoneCheck,
                runDnsAnalysis = appContainer.runDnsAnalysis,
                runProtocolAnalysis = appContainer.runProtocolAnalysis,
                runTlsAnalysis = appContainer.runTlsAnalysis,
                runSniMitmAnalysis = appContainer.runSniMitmAnalysis,
                scanPort = appContainer.scanPort,
                runPing = appContainer.runPing,
                runTraceroute = appContainer.runTraceroute,
                exportDiagnosticReport = appContainer.exportDiagnosticReport,
                homeDashboardStatusStore = appContainer.dashboardStatusStore,
                appSettingsStore = appContainer.appSettingsStore,
            ) as T
        }
    }
}

private val QuickScanPorts = listOf(22, 80, 443, 8080, 8443)
