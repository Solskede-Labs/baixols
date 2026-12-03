package br.com.solskedelabs.baixols.feature.settings

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import br.com.solskedelabs.baixols.BuildConfig
import br.com.solskedelabs.baixols.core.common.AppContainer
import br.com.solskedelabs.baixols.core.common.AppLanguage
import br.com.solskedelabs.baixols.core.common.DefaultQuality
import br.com.solskedelabs.baixols.core.common.OutputFormat
import br.com.solskedelabs.baixols.core.common.ThemeMode
import br.com.solskedelabs.baixols.core.design.BaiXolsSpacing
import br.com.solskedelabs.baixols.core.design.LocalBaiXolsStrings
import br.com.solskedelabs.baixols.core.design.formatBytesHuman
import br.com.solskedelabs.baixols.domain.model.ExtractorDiagnostics
import br.com.solskedelabs.baixols.domain.repository.UserSettings
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    container: AppContainer,
    settings: UserSettings,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalBaiXolsStrings.current
    val context = LocalContext.current
    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
    val scope = rememberCoroutineScope()

    var diagnostics by remember { mutableStateOf<ExtractorDiagnostics?>(null) }
    var showLicensesDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        diagnostics = container.mediaExtractor.getDiagnostics()
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(BaiXolsSpacing.md),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            SettingsCard(title = strings.settingsAppearance) {
                Text(strings.settingsTheme, style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        ThemeMode.SYSTEM to strings.themeSystem,
                        ThemeMode.LIGHT to strings.themeLight,
                        ThemeMode.DARK to strings.themeDark,
                    ).forEach { (mode, label) ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { scope.launch { container.settingsRepository.setThemeMode(mode) } },
                            label = { Text(label) },
                            modifier = Modifier.heightIn(min = BaiXolsSpacing.minTouchTarget),
                        )
                    }
                }
                Text(strings.settingsLanguage, style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        AppLanguage.PT_BR to "Português (Brasil)",
                        AppLanguage.EN_US to "English (US)",
                    ).forEach { (lang, label) ->
                        FilterChip(
                            selected = settings.language == lang,
                            onClick = { scope.launch { container.settingsRepository.setLanguage(lang) } },
                            label = { Text(label) },
                            modifier = Modifier.heightIn(min = BaiXolsSpacing.minTouchTarget),
                        )
                    }
                }
            }
        }

        item {
            SettingsCard(title = "Instagram") {
                br.com.solskedelabs.baixols.feature.settings.InstagramSessionControls(container.instagramSession)
            }
        }
        item {
            SettingsCard(title = strings.settingsDownloads) {
                Text(strings.settingsDefaultQuality, style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        DefaultQuality.BEST to "Melhor",
                        DefaultQuality.Q1080 to "1080p",
                        DefaultQuality.Q720 to "720p",
                        DefaultQuality.Q480 to "480p",
                        DefaultQuality.Q360 to "360p",
                    ).forEach { (q, label) ->
                        FilterChip(
                            selected = settings.defaultQuality == q,
                            onClick = { scope.launch { container.settingsRepository.setDefaultQuality(q) } },
                            label = { Text(label) },
                            modifier = Modifier.heightIn(min = BaiXolsSpacing.minTouchTarget),
                        )
                    }
                }

                Text(strings.settingsDefaultFormat, style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(OutputFormat.MP4, OutputFormat.M4A, OutputFormat.MP3).forEach { fmt ->
                        FilterChip(
                            selected = settings.defaultFormat == fmt,
                            onClick = { scope.launch { container.settingsRepository.setDefaultFormat(fmt) } },
                            label = { Text(fmt.name) },
                            modifier = Modifier.heightIn(min = BaiXolsSpacing.minTouchTarget),
                        )
                    }
                }

                Text(strings.settingsConcurrent, style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1, 2).forEach { count ->
                        FilterChip(
                            selected = settings.maxConcurrentDownloads == count,
                            onClick = {
                                scope.launch { container.settingsRepository.setMaxConcurrentDownloads(count) }
                            },
                            label = { Text("$count") },
                            modifier = Modifier.heightIn(min = BaiXolsSpacing.minTouchTarget),
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = BaiXolsSpacing.minTouchTarget),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(strings.settingsWifiOnly, style = MaterialTheme.typography.bodyLarge)
                    Switch(
                        checked = settings.wifiOnly,
                        onCheckedChange = { enabled ->
                            scope.launch { container.settingsRepository.setWifiOnly(enabled) }
                        },
                    )
                }
            }
        }

        item {
            SettingsCard(title = strings.settingsStorage) {
                Text(
                    text = "Vídeos: Movies/BaiXols\nÁudios: Music/BaiXols\nImagens: Pictures/BaiXols",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = {
                        val freed = container.storageManager.clearTemporaryCache()
                        val formatted = formatBytesHuman(freed).ifBlank { "0 B" }
                        onShowMessage("Cache limpo ($formatted liberados).")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = BaiXolsSpacing.minTouchTarget),
                ) {
                    Text(strings.settingsClearCache)
                }
            }
        }

        item {
            SettingsCard(title = strings.settingsEngine) {
                val diag = diagnostics
                Text(
                    text = buildString {
                        appendLine("yt-dlp: ${diag?.ytdlpVersion ?: "sob demanda"}")
                        appendLine("FFmpeg: ${if (diag?.ffmpegAvailable == true) "disponível" else "indisponível"}")
                        appendLine("QuickJS (EJS): ${if (diag?.quickJsAvailable == true) "disponível" else "indisponível"}")
                    }.trim(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val file = container.diagnosticsExporter.exportToPrivateFile()
                            val uri = FileProvider.getUriForFile(
                                context,
                                "${BuildConfig.APPLICATION_ID}.fileprovider",
                                file,
                            )
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(share, strings.settingsExportDiagnostics))
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = BaiXolsSpacing.minTouchTarget),
                ) {
                    Text(strings.settingsExportDiagnostics)
                }
            }
        }

        item {
            SettingsCard(title = strings.settingsAbout) {
                br.com.solskedelabs.baixols.core.design.BaiXolsWordmark(showSlogan = true)
                TextButton(onClick = { uriHandler.openUri(BuildConfig.DEVELOPER_URL) }) { Text("solskedelabs.com.br ↗") }
                Text(
                    text = "${BuildConfig.APP_BRAND_NAME} ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    style = MaterialTheme.typography.bodyMedium,
                )
                br.com.solskedelabs.baixols.core.design.AppUpdatePrompt(manual = true)
                Text(
                    text = if (settings.language == AppLanguage.EN_US) "Official updates from solskedelabs.com.br" else "Atualizações oficiais de solskedelabs.com.br",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { showPrivacyDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = BaiXolsSpacing.minTouchTarget),
                    ) {
                        Text(strings.settingsPrivacy)
                    }
                    OutlinedButton(
                        onClick = { showLicensesDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = BaiXolsSpacing.minTouchTarget),
                    ) {
                        Text(strings.settingsLicenses)
                    }
                }
            }
        }
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text(strings.settingsPrivacy) },
            text = {
                Text(
                    if (settings.language == AppLanguage.EN_US)
                        "BaiXols has no ads, telemetry or backend. Instagram sign-in is optional and happens on its official website. Session cookies stay in this app and can be deleted in Settings. Platforms receive the requests needed to access media."
                    else "O BaiXols não tem anúncios, telemetria ou backend. O login no Instagram é opcional e ocorre no site oficial. Os cookies da sessão ficam neste app e podem ser apagados nas Configurações. As plataformas recebem as requisições necessárias para acessar as mídias."
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text(strings.close) }
            },
        )
    }

    if (showLicensesDialog) {
        AlertDialog(
            onDismissRequest = { showLicensesDialog = false },
            title = { Text(strings.settingsLicenses) },
            text = {
                Text(
                    "Principais componentes open source:\n" +
                        "• youtubedl-android (GPL-3.0)\n" +
                        "• yt-dlp & yt-dlp-ejs (The Unlicense)\n" +
                        "• FFmpeg (LGPL-2.1+ / GPL)\n" +
                        "• QuickJS (MIT)\n" +
                        "• AndroidX Jetpack, Room, Media3, Coil, OkHttp (Apache-2.0)\n\n" +
                        "Consulte THIRD_PARTY_NOTICES.md e LICENSE_COMPLIANCE.md no repositório oficial."
                )
            },
            confirmButton = {
                TextButton(onClick = { showLicensesDialog = false }) { Text(strings.close) }
            },
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(BaiXolsSpacing.md),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.size(2.dp))
            content()
        }
    }
}
