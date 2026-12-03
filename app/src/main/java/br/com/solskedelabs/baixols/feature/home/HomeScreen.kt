package br.com.solskedelabs.baixols.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.solskedelabs.baixols.core.common.MediaPlatform
import br.com.solskedelabs.baixols.core.design.BaiXolsSpacing
import br.com.solskedelabs.baixols.core.design.LocalBaiXolsStrings
import br.com.solskedelabs.baixols.core.design.PlatformPill
import br.com.solskedelabs.baixols.domain.model.DownloadJob
import br.com.solskedelabs.baixols.domain.model.DownloadStatus

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onUrlChanged: (String) -> Unit,
    onClearUrl: () -> Unit,
    onPasteExplicit: (String?) -> Unit,
    onDownloadClick: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenLibrary: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalBaiXolsStrings.current
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val inspectLink = { keyboard?.hide(); onDownloadClick() }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = BaiXolsSpacing.md, vertical = BaiXolsSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(BaiXolsSpacing.md),
    ) {
        item {
            Column(
                modifier = Modifier.padding(bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    strings.homeEyebrow,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, letterSpacing = 1.2.sp),
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(strings.slogan, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                Text(strings.homeIntro, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = strings.linkPlaceholder,
                            style = MaterialTheme.typography.titleMedium,
                        )
                        uiState.detectedPlatform?.let { platform ->
                            PlatformPill(platform = platform)
                        }
                    }

                    OutlinedTextField(
                        value = uiState.urlInput,
                        onValueChange = onUrlChanged,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = { Text("https://...") },
                        isError = uiState.inputError != null,
                        supportingText = uiState.inputError?.let { err -> { Text(err) } },
                        trailingIcon = {
                            if (uiState.urlInput.isNotEmpty()) {
                                IconButton(
                                    onClick = onClearUrl,
                                    modifier = Modifier.size(BaiXolsSpacing.minTouchTarget),
                                ) {
                                    Icon(Icons.Outlined.Clear, contentDescription = strings.clear)
                                }
                            }
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Go,
                        ),
                        keyboardActions = KeyboardActions(onGo = { inspectLink() }),
                        shape = RoundedCornerShape(14.dp),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = { onPasteExplicit(clipboard.getText()?.text) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Outlined.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(strings.paste)
                        }
                        Button(
                            onClick = inspectLink,
                            enabled = uiState.urlInput.isNotBlank(),
                            modifier = Modifier
                                .weight(1.5f)
                                .heightIn(min = 50.dp),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(strings.download)
                        }
                    }
                    Text(strings.previewHint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings.supportedPlatformsTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        MediaPlatform.YOUTUBE,
                        MediaPlatform.INSTAGRAM,
                        MediaPlatform.TIKTOK,
                        MediaPlatform.FACEBOOK,
                    ).forEach { platform ->
                        PlatformPill(platform = platform)
                    }
                }
            }
        }

        if (uiState.activeJobs.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(strings.activeDownloads, style = MaterialTheme.typography.titleMedium)
                    TextButton(
                        onClick = onOpenDownloads,
                        modifier = Modifier.heightIn(min = BaiXolsSpacing.minTouchTarget),
                    ) {
                        Text(strings.navDownloads)
                    }
                }
            }
            items(uiState.activeJobs, key = { "active_${it.id}" }) { job ->
                HomeJobRow(job = job, onClick = onOpenDownloads)
            }
        }

        if (uiState.recentJobs.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(strings.recentDownloads, style = MaterialTheme.typography.titleMedium)
                    TextButton(
                        onClick = onOpenLibrary,
                        modifier = Modifier.heightIn(min = BaiXolsSpacing.minTouchTarget),
                    ) {
                        Text(strings.navLibrary)
                    }
                }
            }
            items(uiState.recentJobs, key = { "recent_${it.id}" }) { job ->
                HomeJobRow(
                    job = job,
                    onClick = {
                        if (job.status == DownloadStatus.COMPLETED) onOpenLibrary() else onOpenDownloads()
                    },
                )
            }
        } else if (uiState.activeJobs.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(18.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(BaiXolsSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = strings.homeEmptyTitle,
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                        Text(
                            text = strings.homeEmptyBody,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = strings.shareTip,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
        item {
            Text(
                strings.localPromise,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 12.dp),
            )
        }
    }
}

@Composable
private fun HomeJobRow(
    job: DownloadJob,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = job.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.size(8.dp))
                PlatformPill(platform = job.platform)
            }
            if (job.status.isActive || job.status == DownloadStatus.QUEUED) {
                LinearProgressIndicator(
                    progress = { (job.progressPercent / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Text(
                text = when (job.status) {
                    DownloadStatus.COMPLETED -> "Prontinho! Salvo (${job.outputFormat.name})"
                    DownloadStatus.FAILED -> job.errorMessageUser ?: "Não concluído"
                    DownloadStatus.CANCELLED -> "Cancelado"
                    DownloadStatus.INTERRUPTED -> "Interrompido"
                    DownloadStatus.QUEUED -> "Na fila"
                    DownloadStatus.RESOLVING -> "Preparando…"
                    DownloadStatus.DOWNLOADING -> "Baixando ${job.progressPercent.toInt()}%"
                    DownloadStatus.PROCESSING -> "Processando…"
                    DownloadStatus.FINALIZING -> "Salvando…"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
