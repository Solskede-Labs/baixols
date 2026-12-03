package br.com.solskedelabs.baixols.core.common

import android.content.Context
import android.os.Build
import br.com.solskedelabs.baixols.BuildConfig
import br.com.solskedelabs.baixols.core.network.NetworkStatusMonitor
import br.com.solskedelabs.baixols.core.security.LogRedactor
import br.com.solskedelabs.baixols.core.storage.MediaStorageManager
import br.com.solskedelabs.baixols.data.extractor.YtDlpExtractor
import br.com.solskedelabs.baixols.data.local.BaiXolsDatabase
import br.com.solskedelabs.baixols.data.local.SettingsDataStore
import br.com.solskedelabs.baixols.data.repository.DownloadRepositoryImpl
import br.com.solskedelabs.baixols.data.repository.LibraryRepositoryImpl
import br.com.solskedelabs.baixols.domain.repository.DownloadRepository
import br.com.solskedelabs.baixols.domain.repository.LibraryRepository
import br.com.solskedelabs.baixols.domain.repository.MediaExtractor
import br.com.solskedelabs.baixols.domain.repository.SettingsRepository
import br.com.solskedelabs.baixols.service.DownloadQueueCoordinator
import androidx.room.Room
import kotlinx.coroutines.flow.first
import java.io.File
import java.time.Instant

class AppContainer(private val appContext: Context) {

    val database: BaiXolsDatabase by lazy {
        Room.databaseBuilder(
            appContext,
            BaiXolsDatabase::class.java,
            "baixols.db",
        ).build()
    }

    val storageManager: MediaStorageManager by lazy {
        MediaStorageManager(appContext)
    }

    val networkMonitor: NetworkStatusMonitor by lazy {
        NetworkStatusMonitor(appContext)
    }

    val settingsRepository: SettingsRepository by lazy {
        SettingsDataStore(appContext)
    }

    val instagramSession = br.com.solskedelabs.baixols.core.security.InstagramSessionManager(appContext)

    val mediaExtractor: MediaExtractor by lazy {
        YtDlpExtractor(appContext, instagramSession)
    }

    val downloadRepository: DownloadRepository by lazy {
        DownloadRepositoryImpl(database.downloadJobDao())
    }

    val libraryRepository: LibraryRepository by lazy {
        LibraryRepositoryImpl(database.libraryItemDao(), storageManager)
    }

    val downloadCoordinator: DownloadQueueCoordinator by lazy {
        DownloadQueueCoordinator(
            appContext = appContext,
            extractor = mediaExtractor,
            downloadRepository = downloadRepository,
            libraryRepository = libraryRepository,
            settingsRepository = settingsRepository,
            storageManager = storageManager,
            networkMonitor = networkMonitor,
        )
    }

    val diagnosticsExporter: DiagnosticsExporter by lazy {
        DiagnosticsExporter(
            appContext = appContext,
            extractor = mediaExtractor,
            downloadRepository = downloadRepository,
            libraryRepository = libraryRepository,
            settingsRepository = settingsRepository,
            storageManager = storageManager,
        )
    }
}

class DiagnosticsExporter(
    private val appContext: Context,
    private val extractor: MediaExtractor,
    private val downloadRepository: DownloadRepository,
    private val libraryRepository: LibraryRepository,
    private val settingsRepository: SettingsRepository,
    private val storageManager: MediaStorageManager,
) {
    suspend fun exportToPrivateFile(): File {
        val diag = extractor.getDiagnostics()
        val settings = settingsRepository.settings.first()
        val jobs = downloadRepository.observeJobs().first()
        val items = libraryRepository.observeItems().first()
        val dir = File(appContext.filesDir, "diagnostics").apply { mkdirs() }
        val outFile = File(dir, "baixols-diagnostics.txt")

        val report = buildString {
            appendLine("=== BaiXols Local Diagnostics ===")
            appendLine("GeneratedAt: ${Instant.now()}")
            appendLine("App: ${BuildConfig.APP_BRAND_NAME} ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("ApplicationId: ${BuildConfig.APPLICATION_ID}")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} | SDK ${Build.VERSION.SDK_INT} (${Build.SUPPORTED_ABIS.joinToString()})")
            appendLine("PageSizeBytes: ${android.system.Os.sysconf(android.system.OsConstants._SC_PAGESIZE)}")
            appendLine("AvailableStorageBytes: ${storageManager.availableInternalBytes()}")
            appendLine()
            appendLine("=== Engine ===")
            appendLine("Initialized: ${diag.initialized}")
            appendLine("yt-dlp version: ${diag.ytdlpVersion ?: "not-initialized"}")
            appendLine("FFmpeg binary: ${diag.ffmpegAvailable}")
            appendLine("FFprobe binary: ${diag.ffprobeAvailable}")
            appendLine("QuickJS binary: ${diag.quickJsAvailable}")
            appendLine("libc++_shared binary: ${diag.libCppSharedAvailable}")
            appendLine("LastError: ${diag.lastError ?: "none"}")
            appendLine()
            appendLine("=== Settings ===")
            appendLine("Theme: ${settings.themeMode}")
            appendLine("Language: ${settings.language.tag}")
            appendLine("DefaultQuality: ${settings.defaultQuality}")
            appendLine("DefaultFormat: ${settings.defaultFormat}")
            appendLine("MaxConcurrent: ${settings.maxConcurrentDownloads}")
            appendLine("WifiOnly: ${settings.wifiOnly}")
            appendLine()
            appendLine("=== Summary ===")
            appendLine("JobsTotal: ${jobs.size}")
            appendLine("LibraryTotal: ${items.size}")
            jobs.take(15).forEach { job ->
                appendLine("Job[${job.platform}] status=${job.status} format=${job.outputFormat} err=${job.errorCode ?: "-"}")
            }
        }
        outFile.writeText(LogRedactor.redact(report))
        return outFile
    }
}
