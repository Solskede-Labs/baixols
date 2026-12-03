package br.com.solskedelabs.baixols.feature.library

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import br.com.solskedelabs.baixols.core.design.BaiXolsSpacing
import br.com.solskedelabs.baixols.core.design.LocalBaiXolsStrings
import br.com.solskedelabs.baixols.core.design.PlatformPill
import br.com.solskedelabs.baixols.core.design.formatBytesHuman
import br.com.solskedelabs.baixols.core.design.formatDurationHuman
import br.com.solskedelabs.baixols.domain.model.LibraryItem
import br.com.solskedelabs.baixols.domain.model.MediaKind
import coil3.compose.AsyncImage

enum class LibraryFilter { ALL, VIDEO, AUDIO, IMAGE }
enum class LibrarySort { NEWEST, OLDEST, NAME, SIZE }

@Composable
fun LibraryScreen(
    items: List<LibraryItem>,
    onDeleteItem: (LibraryItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalBaiXolsStrings.current
    val context = LocalContext.current

    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(LibraryFilter.ALL) }
    var sort by remember { mutableStateOf(LibrarySort.NEWEST) }
    var sortMenuExpanded by remember { mutableStateOf(false) }

    var playingItem by remember { mutableStateOf<LibraryItem?>(null) }
    var infoItem by remember { mutableStateOf<LibraryItem?>(null) }
    var deleteCandidate by remember { mutableStateOf<LibraryItem?>(null) }

    val filtered = remember(items, query, filter, sort) {
        items
            .filter { item ->
                when (filter) {
                    LibraryFilter.ALL -> true
                    LibraryFilter.VIDEO -> item.mediaKind == MediaKind.VIDEO
                    LibraryFilter.AUDIO -> item.mediaKind == MediaKind.AUDIO
                    LibraryFilter.IMAGE -> item.mediaKind == MediaKind.IMAGE
                }
            }
            .filter { item ->
                query.isBlank() ||
                    item.title.contains(query, ignoreCase = true) ||
                    (item.author?.contains(query, ignoreCase = true) == true)
            }
            .let { list ->
                when (sort) {
                    LibrarySort.NEWEST -> list.sortedByDescending { it.createdAtEpochMs }
                    LibrarySort.OLDEST -> list.sortedBy { it.createdAtEpochMs }
                    LibrarySort.NAME -> list.sortedBy { it.title.lowercase() }
                    LibrarySort.SIZE -> list.sortedByDescending { it.sizeBytes }
                }
            }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = BaiXolsSpacing.md, vertical = BaiXolsSpacing.sm),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.weight(1f),
                singleLine = true,
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                placeholder = { Text(strings.searchLibraryPlaceholder) },
                shape = RoundedCornerShape(14.dp),
            )
            Box {
                IconButton(
                    onClick = { sortMenuExpanded = true },
                    modifier = Modifier.size(BaiXolsSpacing.minTouchTarget),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Sort, contentDescription = "Ordenar")
                }
                DropdownMenu(
                    expanded = sortMenuExpanded,
                    onDismissRequest = { sortMenuExpanded = false },
                ) {
                    DropdownMenuItem(
                        text = { Text("Mais recentes") },
                        onClick = { sort = LibrarySort.NEWEST; sortMenuExpanded = false },
                    )
                    DropdownMenuItem(
                        text = { Text("Mais antigos") },
                        onClick = { sort = LibrarySort.OLDEST; sortMenuExpanded = false },
                    )
                    DropdownMenuItem(
                        text = { Text("Nome A–Z") },
                        onClick = { sort = LibrarySort.NAME; sortMenuExpanded = false },
                    )
                    DropdownMenuItem(
                        text = { Text("Maior tamanho") },
                        onClick = { sort = LibrarySort.SIZE; sortMenuExpanded = false },
                    )
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = BaiXolsSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val chips = listOf(
                LibraryFilter.ALL to strings.filterAll,
                LibraryFilter.VIDEO to strings.filterVideos,
                LibraryFilter.AUDIO to strings.filterAudios,
                LibraryFilter.IMAGE to strings.filterImages,
            )
            items(chips) { (f, label) ->
                FilterChip(
                    selected = filter == f,
                    onClick = { filter = f },
                    label = { Text(label) },
                    modifier = Modifier.heightIn(min = BaiXolsSpacing.minTouchTarget),
                )
            }
        }

        if (filtered.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(BaiXolsSpacing.xl),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = Icons.Outlined.VideoLibrary,
                    contentDescription = null,
                    modifier = Modifier.size(52.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.size(12.dp))
                Text(strings.libraryEmptyTitle, style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.size(6.dp))
                Text(
                    strings.libraryEmptyBody,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(BaiXolsSpacing.md),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(filtered, key = { it.id }) { item ->
                    LibraryItemRow(
                        item = item,
                        onPlay = { if (item.existsOnDevice) playingItem = item },
                        onShare = {
                            if (item.existsOnDevice) {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = item.mimeType
                                    putExtra(Intent.EXTRA_STREAM, Uri.parse(item.contentUri))
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, strings.share))
                            }
                        },
                        onInfo = { infoItem = item },
                        onDelete = { deleteCandidate = item },
                    )
                }
            }
        }
    }

    playingItem?.let { item ->
        MediaPreviewDialog(
            item = item,
            onDismiss = { playingItem = null },
        )
    }

    infoItem?.let { item ->
        AlertDialog(
            onDismissRequest = { infoItem = null },
            title = { Text(strings.fileInfo) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Título: ${item.title}")
                    Text("Autor: ${item.author ?: strings.authorUnavailable}")
                    Text("Plataforma: ${item.platform.displayName}")
                    Text("Formato: ${item.extension.uppercase()} (${item.mimeType})")
                    Text("Tamanho: ${formatBytesHuman(item.sizeBytes)}")
                    formatDurationHuman(item.durationSeconds)?.let { Text("Duração: $it") }
                    Text("Local: ${item.relativePath}")
                }
            },
            confirmButton = {
                TextButton(onClick = { infoItem = null }) { Text(strings.close) }
            },
        )
    }

    deleteCandidate?.let { candidate ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text(strings.deleteConfirmTitle) },
            text = { Text(strings.deleteConfirmBody) },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text(strings.cancel) }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteItem(candidate)
                        deleteCandidate = null
                    },
                ) {
                    Text(strings.confirmDelete, color = MaterialTheme.colorScheme.error)
                }
            },
        )
    }
}

@Composable
private fun LibraryItemRow(
    item: LibraryItem,
    onPlay: () -> Unit,
    onShare: () -> Unit,
    onInfo: () -> Unit,
    onDelete: () -> Unit,
) {
    val strings = LocalBaiXolsStrings.current
    Surface(
        onClick = onPlay,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    modifier = Modifier
                        .size(width = 86.dp, height = 62.dp)
                        .clip(RoundedCornerShape(10.dp)),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    if (!item.thumbnailUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = item.thumbnailUrl,
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                        )
                    } else {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = when (item.mediaKind) {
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
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PlatformPill(platform = item.platform)
                        Text(
                            text = "${item.extension.uppercase()} • ${formatBytesHuman(item.sizeBytes)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (!item.existsOnDevice) {
                        Text(
                            text = strings.fileMissingNotice,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                IconButton(
                    onClick = onPlay,
                    enabled = item.existsOnDevice,
                    modifier = Modifier.size(BaiXolsSpacing.minTouchTarget),
                ) {
                    Icon(Icons.Outlined.PlayArrow, contentDescription = strings.play)
                }
                IconButton(
                    onClick = onShare,
                    enabled = item.existsOnDevice,
                    modifier = Modifier.size(BaiXolsSpacing.minTouchTarget),
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = strings.share)
                }
                IconButton(
                    onClick = onInfo,
                    modifier = Modifier.size(BaiXolsSpacing.minTouchTarget),
                ) {
                    Icon(Icons.Outlined.Info, contentDescription = strings.fileInfo)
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

@Composable
private fun MediaPreviewDialog(
    item: LibraryItem,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .clip(RoundedCornerShape(20.dp)),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(BaiXolsSpacing.minTouchTarget),
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = "Fechar")
                    }
                }

                if (item.mediaKind == MediaKind.IMAGE) {
                    AsyncImage(
                        model = Uri.parse(item.contentUri),
                        contentDescription = item.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(4f / 3f),
                    )
                } else {
                    val exoPlayer = remember(item.contentUri) {
                        ExoPlayer.Builder(context).build().apply {
                            setMediaItem(MediaItem.fromUri(Uri.parse(item.contentUri)))
                            prepare()
                            playWhenReady = true
                        }
                    }
                    DisposableEffect(exoPlayer) {
                        onDispose {
                            exoPlayer.release()
                        }
                    }
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                player = exoPlayer
                                useController = true
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f),
                    )
                }
            }
        }
    }
}
