package br.com.solskedelabs.baixols.domain.repository

import br.com.solskedelabs.baixols.core.common.AppLanguage
import br.com.solskedelabs.baixols.core.common.DefaultQuality
import br.com.solskedelabs.baixols.core.common.MediaPlatform
import br.com.solskedelabs.baixols.core.common.OutputFormat
import br.com.solskedelabs.baixols.core.common.ThemeMode
import br.com.solskedelabs.baixols.domain.model.DownloadErrorCode
import br.com.solskedelabs.baixols.domain.model.DownloadJob
import br.com.solskedelabs.baixols.domain.model.DownloadSelection
import br.com.solskedelabs.baixols.domain.model.DownloadStatus
import br.com.solskedelabs.baixols.domain.model.ExtractorDiagnostics
import br.com.solskedelabs.baixols.domain.model.LibraryItem
import br.com.solskedelabs.baixols.domain.model.MediaKind
import br.com.solskedelabs.baixols.domain.model.MediaMetadata
import kotlinx.coroutines.flow.Flow
import java.io.File

data class DownloadProgressUpdate(
    val status: DownloadStatus,
    val progressPercent: Float,
    val speedBytesPerSec: Long? = null,
    val downloadedBytes: Long? = null,
    val totalBytes: Long? = null,
    val etaSeconds: Long? = null,
)

data class ExtractedFileOutput(
    val file: File,
    val mediaKind: MediaKind,
    val mimeType: String,
    val extension: String,
    val durationSeconds: Long? = null,
)

data class ExtractedMediaFiles(
    val outputs: List<ExtractedFileOutput>,
    val engineVersion: String?,
)

data class MediaProbeResult(
    val hasVideoStream: Boolean,
    val hasAudioStream: Boolean,
    val videoCodec: String?,
    val audioCodec: String?,
    val durationSeconds: Long?,
    val width: Int?,
    val height: Int?,
)

class ExtractorException(
    val errorCode: DownloadErrorCode,
    override val message: String,
    cause: Throwable? = null,
) : Exception(message, cause)

interface MediaExtractor {
    suspend fun initialize(): Result<Unit>
    fun detectPlatform(url: String): MediaPlatform
    suspend fun fetchMetadata(url: String): Result<MediaMetadata>
    suspend fun download(
        job: DownloadJob,
        targetDir: File,
        onProgress: (DownloadProgressUpdate) -> Unit,
    ): Result<ExtractedMediaFiles>
    suspend fun cancel(jobId: String)
    suspend fun probeMedia(file: File): MediaProbeResult?
    suspend fun getDiagnostics(): ExtractorDiagnostics
    suspend fun getEngineVersion(): String?
}

data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val language: AppLanguage = AppLanguage.PT_BR,
    val defaultQuality: DefaultQuality = DefaultQuality.BEST,
    val defaultFormat: OutputFormat = OutputFormat.MP4,
    val maxConcurrentDownloads: Int = 1,
    val wifiOnly: Boolean = false,
)

interface DownloadRepository {
    fun observeJobs(): Flow<List<DownloadJob>>
    suspend fun getJob(id: String): DownloadJob?
    suspend fun getNextQueuedJobs(limit: Int): List<DownloadJob>
    suspend fun enqueue(metadata: MediaMetadata, selection: DownloadSelection): Result<DownloadJob>
    suspend fun updateProgress(
        id: String,
        status: DownloadStatus,
        progressPercent: Float,
        speedBytesPerSec: Long?,
        downloadedBytes: Long?,
        totalBytes: Long?,
        etaSeconds: Long?,
    )
    suspend fun markCompleted(
        id: String,
        outputUri: String,
        outputDisplayPath: String,
        mimeType: String,
        finalSizeBytes: Long,
    )
    suspend fun markFailed(id: String, errorCode: DownloadErrorCode, userMessage: String)
    suspend fun markCancelled(id: String)
    suspend fun retry(id: String): Result<DownloadJob>
    suspend fun deleteJob(id: String)
    suspend fun reconcileInterruptedOnStartup(): Int
}

interface LibraryRepository {
    fun observeItems(): Flow<List<LibraryItem>>
    suspend fun insert(item: LibraryItem)
    suspend fun delete(item: LibraryItem): Result<Unit>
    suspend fun reconcileWithStorage(): Int
}

interface SettingsRepository {
    val settings: Flow<UserSettings>
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setLanguage(language: AppLanguage)
    suspend fun setDefaultQuality(quality: DefaultQuality)
    suspend fun setDefaultFormat(format: OutputFormat)
    suspend fun setMaxConcurrentDownloads(count: Int)
    suspend fun setWifiOnly(wifiOnly: Boolean)
}
