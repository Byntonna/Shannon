package com.example.shannon.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.shannon.R
import com.example.shannon.sectionTitleResId
import com.example.shannon.titleResId
import com.example.shannon.domain.model.ReportFormat

@Composable
fun ReportExportScreen(
    isExporting: Boolean,
    lastFormat: ReportFormat?,
    exportedReportName: String?,
    error: String?,
    includeSensitiveData: Boolean,
    availableSections: List<String>,
    onSetIncludeSensitiveData: (Boolean) -> Unit,
    onExport: (ReportFormat) -> Unit,
) {
    val context = LocalContext.current
    var showSensitiveConfirmDialog by rememberSaveable { mutableStateOf(false) }

    if (showSensitiveConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showSensitiveConfirmDialog = false },
            title = {
                Text(context.getString(R.string.report_sensitive_confirm_title))
            },
            text = {
                Text(context.getString(R.string.report_sensitive_confirm_message))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSensitiveConfirmDialog = false
                        onSetIncludeSensitiveData(true)
                    },
                ) {
                    Text(context.getString(R.string.report_sensitive_confirm_enable))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showSensitiveConfirmDialog = false },
                ) {
                    Text(context.getString(R.string.report_sensitive_confirm_cancel))
                }
            },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DiagnosticsSectionSurface(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Text(
                text = context.getString(R.string.report_export_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = context.getString(
                    R.string.report_export_available_sections,
                    availableSections.joinToString { section ->
                        sectionTitleResId(section)?.let(context::getString) ?: section
                    },
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = context.getString(R.string.report_include_sensitive_title),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = context.getString(R.string.report_include_sensitive_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = includeSensitiveData,
                    onCheckedChange = { checked ->
                        if (checked) {
                            showSensitiveConfirmDialog = true
                        } else {
                            onSetIncludeSensitiveData(false)
                        }
                    },
                    enabled = !isExporting,
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ReportFormat.entries.forEach { format ->
                    Button(
                        onClick = { onExport(format) },
                        enabled = !isExporting,
                    ) {
                        Text(context.getString(R.string.report_export_share_format, context.getString(format.titleResId())))
                    }
                }
            }
            if (isExporting) {
                CircularProgressIndicator()
            }
            lastFormat?.let { format ->
                Text(
                    text = context.getString(R.string.report_export_last_export, context.getString(format.titleResId())),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            exportedReportName?.let { reportName ->
                Text(
                    text = context.getString(R.string.report_export_prepared_file, reportName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            error?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}
