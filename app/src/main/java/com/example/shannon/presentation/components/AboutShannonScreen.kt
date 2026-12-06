package com.example.shannon.presentation.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.pm.PackageInfoCompat
import com.example.shannon.R
import com.example.shannon.ui.theme.ShannonTheme

private const val ShannonGithubUrl = "https://github.com/Byntonna/Shannon"
private const val ShannonGithubDisplay = "github.com/Byntonna/Shannon"

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AboutShannonScreen() {
    val context = LocalContext.current
    val clipboardManager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    val uriHandler = LocalUriHandler.current
    val packageInfo = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0)
    }.getOrNull()
    val versionName = packageInfo?.versionName.orEmpty().ifBlank { "1.0" }
    val versionCode = packageInfo?.let { PackageInfoCompat.getLongVersionCode(it) } ?: 1L

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_launcher_monochrome),
                    contentDescription = stringResource(R.string.about_logo_content_description),
                    modifier = Modifier.size(64.dp),
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                ),
            )
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
                Text(
                    text = "v$versionName",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Medium,
                    ),
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
            Text(
                text = stringResource(R.string.about_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AboutSectionHeader(stringResource(R.string.about_build_and_links))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                AboutInfoCard(
                    iconRes = R.drawable.ic_internet,
                    badgeContainer = MaterialTheme.colorScheme.secondaryContainer,
                    badgeTint = MaterialTheme.colorScheme.onSecondaryContainer,
                    title = stringResource(R.string.about_github),
                    subtitle = ShannonGithubDisplay,
                    subtitleColor = MaterialTheme.colorScheme.primary,
                    supportingText = stringResource(R.string.about_link_hint),
                    shape = diagnosticsGroupItemShape(index = 0, size = 2),
                    onClick = {
                        runCatching {
                            uriHandler.openUri(ShannonGithubUrl)
                        }.onFailure {
                            Toast.makeText(
                                context,
                                context.getString(R.string.about_open_link_failed),
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    },
                    onLongClick = {
                        clipboardManager?.setPrimaryClip(ClipData.newPlainText("GitHub", ShannonGithubUrl))
                        Toast.makeText(
                            context,
                            context.getString(R.string.about_github_copied),
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                )
                AboutInfoCard(
                    iconRes = R.drawable.ic_information_outline,
                    badgeContainer = MaterialTheme.colorScheme.secondaryContainer,
                    badgeTint = MaterialTheme.colorScheme.onSecondaryContainer,
                    title = stringResource(R.string.about_version),
                    subtitle = stringResource(R.string.about_version_format, versionName, versionCode),
                    shape = diagnosticsGroupItemShape(index = 1, size = 2),
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AboutSectionHeader(stringResource(R.string.about_principles_title))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                AboutInfoCard(
                    iconRes = R.drawable.ic_locked,
                    badgeContainer = MaterialTheme.colorScheme.primaryContainer,
                    badgeTint = MaterialTheme.colorScheme.onPrimaryContainer,
                    title = stringResource(R.string.about_privacy_title),
                    subtitle = stringResource(R.string.about_privacy_summary),
                    shape = diagnosticsGroupItemShape(index = 0, size = 2),
                )
                AboutInfoCard(
                    iconRes = R.drawable.ic_hub,
                    badgeContainer = MaterialTheme.colorScheme.primaryContainer,
                    badgeTint = MaterialTheme.colorScheme.onPrimaryContainer,
                    title = stringResource(R.string.about_heuristics_title),
                    subtitle = stringResource(R.string.about_heuristics_summary),
                    shape = diagnosticsGroupItemShape(index = 1, size = 2),
                )
            }
        }
    }
}

@Composable
private fun AboutSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium.copy(
            fontWeight = FontWeight.SemiBold,
        ),
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AboutInfoCard(
    iconRes: Int,
    badgeContainer: Color,
    badgeTint: Color,
    title: String,
    subtitle: String,
    shape: RoundedCornerShape,
    subtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    supportingText: String? = null,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
) {
    val interactiveModifier = if (onClick != null || onLongClick != null) {
        Modifier.combinedClickable(
            onClick = { onClick?.invoke() },
            onLongClick = onLongClick,
        )
    } else {
        Modifier
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        shape = shape,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(interactiveModifier)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(badgeContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = badgeTint,
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = subtitleColor,
                )
                if (supportingText != null) {
                    Text(
                        text = supportingText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AboutShannonScreenPreview() {
    ShannonTheme {
        AboutShannonScreen()
    }
}
