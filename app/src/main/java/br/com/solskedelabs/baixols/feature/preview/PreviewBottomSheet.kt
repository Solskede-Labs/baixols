package br.com.solskedelabs.baixols.feature.preview

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.solskedelabs.baixols.core.common.OutputFormat
import br.com.solskedelabs.baixols.core.design.BaiXolsSpacing
import br.com.solskedelabs.baixols.core.design.LocalBaiXolsStrings
import br.com.solskedelabs.baixols.core.design.PlatformPill
import br.com.solskedelabs.baixols.core.design.formatBytesHuman
import br.com.solskedelabs.baixols.core.design.formatDurationHuman
import br.com.solskedelabs.baixols.domain.model.DownloadSelection
import br.com.solskedelabs.baixols.domain.model.MediaKind
import br.com.solskedelabs.baixols.domain.model.MediaMetadata
import br.com.solskedelabs.baixols.feature.home.PreviewSheetState
import coil3.compose.AsyncImage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreviewBottomSheet(
    state: PreviewSheetState,
    instagramSession: br.com.solskedelabs.baixols.core.security.InstagramSessionManager,
    onDismiss: () -> Unit,
    onRetry: () -> Unit,
    onUpdateSelection: ((DownloadSelection) -> DownloadSelection) -> Unit,
    onConfirmDownload: () -> Unit,
) {
    if (state is PreviewSheetState.Hidden) return

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        when (state) {
            is PreviewSheetState.Loading -> PreviewLoadingContent(
                state = state,
                onCancel = onDismiss,
            )
            is PreviewSheetState.Error -> Column {
                if ((br.com.solskedelabs.baixols.core.security.UrlSecurityValidator.validate(state.url) as? br.com.solskedelabs.baixols.core.security.UrlValidationResult.Valid)?.platform == br.com.solskedelabs.baixols.core.common.MediaPlatform.INSTAGRAM) {
                    br.com.solskedelabs.baixols.feature.settings.InstagramSessionControls(instagramSession)
                }
                PreviewErrorContent(
                message = state.message,
                onRetry = onRetry,
                onClose = onDismiss,
            )
            }
            is PreviewSheetState.Ready -> PreviewReadyContent(
                metadata = state.metadata,
                selection = state.selection,
                onUpdateSelection = onUpdateSelection,
                onConfirmDownload = onConfirmDownload,
                onDismiss = onDismiss,
            )
            PreviewSheetState.Hidden -> Unit
        }
    }
}

@Composable
private fun PreviewLoadingContent(
    state: PreviewSheetState.Loading,
    onCancel: () -> Unit,
) {
    val strings = LocalBaiXolsStrings.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = BaiXolsSpacing.lg, vertical = BaiXolsSpacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        PlatformPill(platform = state.platform)
        CircularProgressIndicator()
        Text(
            text = strings.preparingDownload,
            style = MaterialTheme.typography.titleMedium,
        )
        TextButton(
            onClick = onCancel,
            modifier = Modifier.heightIn(min = BaiXolsSpacing.minTouchTarget),
        ) {
            Text(strings.cancel)
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun PreviewErrorContent(
    message: String,
    onRetry: () -> Unit,
    onClose: () -> Unit,
) {
    val strings = LocalBaiXolsStrings.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = BaiXolsSpacing.lg, vertical = BaiXolsSpacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            imageVector = Icons.Outlined.ErrorOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(40.dp),
        )
        Text(
            text = message,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedButton(
                onClick = onClose,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = BaiXolsSpacing.minTouchTarget),
            ) {
                Text(strings.close)
            }
            Button(
                onClick = onRetry,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = BaiXolsSpacing.minTouchTarget),
            ) {
                Text(strings.tryAgain)
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PreviewReadyContent(
    metadata: MediaMetadata,
    selection: DownloadSelection,
    onUpdateSelection: ((DownloadSelection) -> DownloadSelection) -> Unit,
    onConfirmDownload: () -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalBaiXolsStrings.current
    var showAdvanced by remember { mutableStateOf(false) }

    val availableHeights = remember(metadata.formats) {
        metadata.formats
            .filter { it.hasVideo && (it.resolutionHeight ?: 0) > 0 }
            .mapNotNull { it.resolutionHeight }
            .distinct()
            .sortedDescending()
    }

    val selectedEstimateBytes = remember(metadata.formats, selection) {
        if (selection.selectedFormatId != null) {
            metadata.formats.firstOrNull { it.formatId == selection.selectedFormatId }?.filesizeBytes
        } else if (selection.outputFormat.isAudioOnly) {
            metadata.formats.firstOrNull { !it.hasVideo && it.hasAudio }?.filesizeBytes
        } else {
            val targetH = selection.maxResolutionHeight
            metadata.formats
                .filter { it.hasVideo && (targetH == null || (it.resolutionHeight ?: 0) <= targetH) }
                .maxByOrNull { it.resolutionHeight ?: 0 }
                ?.filesizeBytes
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = BaiXolsSpacing.md, vertical = BaiXolsSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                modifier = Modifier
                    .size(width = 112.dp, height = 78.dp)
                    .clip(RoundedCornerShape(12.dp)),
                color = MaterialTheme.colorScheme.surfaceVariant,
            ) {
                if (!metadata.thumbnailUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = metadata.thumbnailUrl,
                        contentDescription = metadata.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = when (metadata.mediaKind) {
                                MediaKind.AUDIO -> Icons.Outlined.AudioFile
                                MediaKind.IMAGE -> Icons.Outlined.Image
                                else -> Icons.Outlined.Movie
                            },
                            contentDescription = null,
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PlatformPill(platform = metadata.platform)
                    formatDurationHuman(metadata.durationSeconds)?.let { dur ->
                        Text(
                            text = dur,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    text = metadata.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = metadata.author ?: strings.authorUnavailable,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Format selection (dynamically tailored to actual media kind)
        Text(text = strings.formatLabel, style = MaterialTheme.typography.labelLarge)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val formatChoices = when (metadata.mediaKind) {
                MediaKind.IMAGE -> listOf(OutputFormat.ORIGINAL to "Imagem")
                MediaKind.AUDIO -> listOf(
                    OutputFormat.M4A to "Áudio (M4A)",
                    OutputFormat.MP3 to "Áudio (MP3)",
                )
                else -> listOf(
                    OutputFormat.MP4 to "Vídeo (MP4)",
                    OutputFormat.M4A to "Áudio (M4A)",
                    OutputFormat.MP3 to "Áudio (MP3)",
                )
            }
            formatChoices.forEach { (fmt, label) ->
                FilterChip(
                    selected = selection.outputFormat == fmt,
                    onClick = {
                        onUpdateSelection { it.copy(outputFormat = fmt, selectedFormatId = null) }
                    },
                    label = { Text(label) },
                    modifier = Modifier.heightIn(min = BaiXolsSpacing.minTouchTarget),
                )
            }
        }

        // Honest quality + size summary
        val qualitySummary = when {
            metadata.mediaKind == MediaKind.IMAGE -> "Melhor resolução disponível"
            selection.outputFormat.isAudioOnly -> "Melhor áudio compatível"
            selection.maxResolutionHeight != null -> "Até ${selection.maxResolutionHeight}p"
            availableHeights.isNotEmpty() -> "Melhor disponível (${availableHeights.first()}p)"
            else -> "Melhor qualidade compatível"
        }
        val sizeSummary = formatBytesHuman(selectedEstimateBytes).ifBlank { strings.sizeUnavailable }
        Text(
            text = "$qualitySummary • $sizeSummary",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        // Carousel / Playlist item selector when multiple entries exist
        if (metadata.carouselItems.size > 1) {
            HorizontalDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${strings.itemsInPost} (${metadata.carouselItems.size})",
                    style = MaterialTheme.typography.labelLarge,
                )
                TextButton(
                    onClick = {
                        val allIndices = metadata.carouselItems.map { it.index }.toSet()
                        val next = if (selection.selectedIndices.size == allIndices.size) {
                            setOf(metadata.carouselItems.first().index)
                        } else allIndices
                        onUpdateSelection { it.copy(selectedIndices = next) }
                    },
                    modifier = Modifier.heightIn(min = BaiXolsSpacing.minTouchTarget),
                ) {
                    Text(strings.selectAll)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                metadata.carouselItems.take(15).forEach { item ->
                    val checked = item.index in selection.selectedIndices
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = BaiXolsSpacing.minTouchTarget)
                            .clickable {
                                onUpdateSelection { sel ->
                                    val updated = sel.selectedIndices.toMutableSet()
                                    if (checked && updated.size > 1) {
                                        updated.remove(item.index)
                                    } else {
                                        updated.add(item.index)
                                    }
                                    sel.copy(selectedIndices = updated)
                                }
                            },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = checked, onCheckedChange = null)
                        Text(
                            text = item.title ?: "Item ${item.index}",
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    }
                }
            }
        }

        // Collapsible advanced options (only showing genuine capabilities)
        if (availableHeights.isNotEmpty() || metadata.subtitles.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = BaiXolsSpacing.minTouchTarget)
                    .clickable { showAdvanced = !showAdvanced },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = strings.advancedOptions,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Icon(
                    imageVector = if (showAdvanced) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = strings.advancedOptions,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }

            AnimatedVisibility(visible = showAdvanced) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (availableHeights.isNotEmpty() && !selection.outputFormat.isAudioOnly) {
                        Text(text = strings.qualityLabel, style = MaterialTheme.typography.labelLarge)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterChip(
                                selected = selection.maxResolutionHeight == null && selection.selectedFormatId == null,
                                onClick = {
                                    onUpdateSelection { it.copy(maxResolutionHeight = null, selectedFormatId = null) }
                                },
                                label = { Text("Melhor") },
                                modifier = Modifier.heightIn(min = BaiXolsSpacing.minTouchTarget),
                            )
                            availableHeights.take(6).forEach { h ->
                                FilterChip(
                                    selected = selection.maxResolutionHeight == h,
                                    onClick = {
                                        onUpdateSelection { it.copy(maxResolutionHeight = h, selectedFormatId = null) }
                                    },
                                    label = { Text("${h}p") },
                                    modifier = Modifier.heightIn(min = BaiXolsSpacing.minTouchTarget),
                                )
                            }
                        }
                    }

                    if (metadata.subtitles.isNotEmpty() && !selection.outputFormat.isAudioOnly) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = BaiXolsSpacing.minTouchTarget),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(strings.includeSubtitles, style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = selection.includeSubtitles,
                                onCheckedChange = { enabled ->
                                    onUpdateSelection { it.copy(includeSubtitles = enabled) }
                                },
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = BaiXolsSpacing.minTouchTarget),
            ) {
                Text(strings.cancel)
            }
            Button(
                onClick = onConfirmDownload,
                modifier = Modifier
                    .weight(1.6f)
                    .heightIn(min = BaiXolsSpacing.minTouchTarget),
            ) {
                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(8.dp))
                Text(strings.downloadNow)
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
    }
}
