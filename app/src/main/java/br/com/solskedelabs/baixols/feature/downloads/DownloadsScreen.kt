package br.com.solskedelabs.baixols.feature.downloads

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DownloadDone
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.solskedelabs.baixols.core.design.BaiXolsSpacing
import br.com.solskedelabs.baixols.core.design.LocalBaiXolsStrings
import br.com.solskedelabs.baixols.core.design.PlatformPill
import br.com.solskedelabs.baixols.core.design.formatBytesHuman
import br.com.solskedelabs.baixols.domain.model.DownloadJob
import br.com.solskedelabs.baixols.domain.model.DownloadStatus

@Composable
fun DownloadsScreen(
    jobs: List<DownloadJob>,
    onCancelJob: (String) -> Unit,
    onRetryJob: (String) -> Unit,
    onDeleteJob: (String) -> Unit,
    onOpenLibrary: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalBaiXolsStrings.current

    if (jobs.isEmpty()) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(BaiXolsSpacing.xl),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Icons.Outlined.DownloadDone,
                contentDescription = null,
                modifier = Modifier.size(52.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.size(12.dp))
            Text(text = strings.downloadsEmptyTitle, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.size(6.dp))
            Text(
                text = strings.downloadsEmptyBody,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(BaiXolsSpacing.md),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(jobs, key = { it.id }) { job ->
            DownloadJobCard(
                job = job,
                onCancel = { onCancelJob(job.id) },
                onRetry = { onRetryJob(job.id) },
                onDelete = { onDeleteJob(job.id) },
                onOpenLibrary = onOpenLibrary,
            )
        }
    }
}

@Composable
private fun DownloadJobCard(
    job: DownloadJob,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onDelete: () -> Unit,
    onOpenLibrary: () -> Unit,
) {
    val strings = LocalBaiXolsStrings.current
    val statusText = when (job.status) {
        DownloadStatus.QUEUED -> strings.statusQueued
        DownloadStatus.RESOLVING -> strings.statusResolving
        DownloadStatus.DOWNLOADING -> "${strings.statusDownloading} (${job.progressPercent.toInt()}%)"
        DownloadStatus.PROCESSING -> strings.statusProcessing
        DownloadStatus.FINALIZING -> strings.statusFinalizing
        DownloadStatus.COMPLETED -> strings.statusCompleted
        DownloadStatus.FAILED -> job.errorMessageUser ?: strings.statusFailed
        DownloadStatus.CANCELLED -> strings.statusCancelled
        DownloadStatus.INTERRUPTED -> strings.statusInterrupted
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = job.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.size(8.dp))
                PlatformPill(platform = job.platform)
            }

            if (job.status.isActive || job.status == DownloadStatus.QUEUED) {
                if (job.status == DownloadStatus.DOWNLOADING && job.progressPercent > 0f) {
                    LinearProgressIndicator(
                        progress = { (job.progressPercent / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }

            val metrics = buildList {
                val speed = formatBytesHuman(job.speedBytesPerSec)
                if (speed.isNotBlank()) add("$speed/s")
                val dl = formatBytesHuman(job.downloadedBytes)
                val total = formatBytesHuman(job.totalBytes ?: job.finalSizeBytes)
                if (dl.isNotBlank() && total.isNotBlank()) {
                    add("$dl / $total")
                } else if (total.isNotBlank()) {
                    add(total)
                }
                val eta = job.etaSeconds
                if (eta != null && eta > 0L && job.status == DownloadStatus.DOWNLOADING) {
                    add("~${eta}s")
                }
            }.joinToString(" • ")

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when (job.status) {
                    DownloadStatus.COMPLETED -> Icon(
                        Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    DownloadStatus.FAILED, DownloadStatus.INTERRUPTED -> Icon(
                        Icons.Outlined.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp),
                    )
                    else -> Unit
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (job.status == DownloadStatus.FAILED) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                    if (metrics.isNotBlank()) {
                        Text(
                            text = metrics,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (job.status.isActive || job.status == DownloadStatus.QUEUED) {
                    OutlinedButton(
                        onClick = onCancel,
                        modifier = Modifier.heightIn(min = BaiXolsSpacing.minTouchTarget),
                    ) {
                        Icon(Icons.Outlined.Cancel, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(strings.cancel)
                    }
                } else {
                    if (job.status == DownloadStatus.FAILED ||
                        job.status == DownloadStatus.CANCELLED ||
                        job.status == DownloadStatus.INTERRUPTED
                    ) {
                        OutlinedButton(
                            onClick = onRetry,
                            modifier = Modifier.heightIn(min = BaiXolsSpacing.minTouchTarget),
                        ) {
                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(strings.tryAgain)
                        }
                        Spacer(modifier = Modifier.size(8.dp))
                    }
                    if (job.status == DownloadStatus.COMPLETED) {
                        OutlinedButton(
                            onClick = onOpenLibrary,
                            modifier = Modifier.heightIn(min = BaiXolsSpacing.minTouchTarget),
                        ) {
                            Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(strings.navLibrary)
                        }
                        Spacer(modifier = Modifier.size(4.dp))
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(BaiXolsSpacing.minTouchTarget),
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = strings.delete)
                    }
                }
            }
        }
    }
}
