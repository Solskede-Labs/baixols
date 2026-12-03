package br.com.solskedelabs.baixols.service

import android.content.Context
import br.com.solskedelabs.baixols.core.network.NetworkStatusMonitor
import br.com.solskedelabs.baixols.core.storage.MediaStorageManager
import br.com.solskedelabs.baixols.domain.model.DownloadErrorCode
import br.com.solskedelabs.baixols.domain.model.DownloadJob
import br.com.solskedelabs.baixols.domain.model.DownloadSelection
import br.com.solskedelabs.baixols.domain.model.DownloadStatus
import br.com.solskedelabs.baixols.domain.model.LibraryItem
import br.com.solskedelabs.baixols.domain.model.MediaMetadata
import br.com.solskedelabs.baixols.domain.repository.DownloadRepository
import br.com.solskedelabs.baixols.domain.repository.ExtractorException
import br.com.solskedelabs.baixols.domain.repository.LibraryRepository
import br.com.solskedelabs.baixols.domain.repository.MediaExtractor
import br.com.solskedelabs.baixols.domain.repository.SettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class DownloadQueueCoordinator(
    private val appContext: Context,
    private val extractor: MediaExtractor,
    private val downloadRepository: DownloadRepository,
    private val libraryRepository: LibraryRepository,
    private val settingsRepository: SettingsRepository,
    private val storageManager: MediaStorageManager,
    private val networkMonitor: NetworkStatusMonitor,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val scheduleMutex = Mutex()
    private val activeJobs = ConcurrentHashMap<String, Job>()

    @Volatile
    private var engineUpdating = false

    fun reconcileOnStartup() {
        scope.launch {
            downloadRepository.reconcileInterruptedOnStartup()
            libraryRepository.reconcileWithStorage()
            triggerQueue()
        }
    }

    suspend fun enqueueAndStart(
        metadata: MediaMetadata,
        selection: DownloadSelection,
    ): Result<DownloadJob> {
        val result = downloadRepository.enqueue(metadata, selection)
        if (result.isSuccess) {
            triggerQueue()
        }
        return result
    }

    suspend fun retryAndStart(jobId: String): Result<DownloadJob> {
        val result = downloadRepository.retry(jobId)
        if (result.isSuccess) {
            triggerQueue()
        }
        return result
    }

    fun cancel(jobId: String) {
        scope.launch {
            activeJobs.remove(jobId)?.cancel()
            extractor.cancel(jobId)
            downloadRepository.markCancelled(jobId)
            storageManager.cleanupJobStaging(jobId)
            DownloadForegroundService.notifyCancelled(appContext, jobId)
            triggerQueue()
        }
    }

    fun hasActiveWork(): Boolean = activeJobs.isNotEmpty()

    fun setEngineUpdating(updating: Boolean) {
        engineUpdating = updating
    }

    fun triggerQueue() {
        scope.launch {
            scheduleNextJobs()
        }
    }

    private suspend fun scheduleNextJobs() {
        if (engineUpdating) return
        scheduleMutex.withLock {
            if (engineUpdating) return
            val settings = settingsRepository.settings.first()
            val maxConcurrent = settings.maxConcurrentDownloads.coerceIn(1, 2)
            val availableSlots = (maxConcurrent - activeJobs.size).coerceAtLeast(0)
            if (availableSlots == 0) return

            val queued = downloadRepository.getNextQueuedJobs(availableSlots)
            if (queued.isEmpty()) {
                if (activeJobs.isEmpty()) {
                    DownloadForegroundService.stop(appContext)
                }
                return
            }

            for (job in queued) {
                if (activeJobs.containsKey(job.id)) continue
                val coroutineJob = scope.launch {
                    executeJob(job, settings.wifiOnly)
                }
                activeJobs[job.id] = coroutineJob
                coroutineJob.invokeOnCompletion {
                    activeJobs.remove(job.id)
                    triggerQueue()
                }
            }
        }
    }

    private suspend fun executeJob(job: DownloadJob, wifiOnly: Boolean) {
        val stagingDir = storageManager.stagingDirectoryForJob(job.id)
        try {
            if (!networkMonitor.isOnline()) {
                downloadRepository.markFailed(
                    job.id,
                    DownloadErrorCode.NO_INTERNET,
                    "Sem internet. Tente novamente quando estiver conectado.",
                )
                DownloadForegroundService.notifyFailed(appContext, job.id, job.title, "Sem internet.")
                return
            }

            if (wifiOnly && !networkMonitor.isUnmeteredWifi()) {
                downloadRepository.markFailed(
                    job.id,
                    DownloadErrorCode.WIFI_REQUIRED,
                    "Download pausado porque a opção Somente Wi-Fi está ativada.",
                )
                DownloadForegroundService.notifyFailed(appContext, job.id, job.title, "Somente Wi-Fi ativo.")
                return
            }

            if (storageManager.availableInternalBytes() < MIN_FREE_BYTES) {
                downloadRepository.markFailed(
                    job.id,
                    DownloadErrorCode.INSUFFICIENT_STORAGE,
                    "Espaço insuficiente no aparelho para salvar o arquivo.",
                )
                DownloadForegroundService.notifyFailed(appContext, job.id, job.title, "Espaço insuficiente.")
                return
            }

            DownloadForegroundService.startOrUpdate(appContext, job.id, job.title, 0f)
            downloadRepository.updateProgress(
                id = job.id,
                status = DownloadStatus.RESOLVING,
                progressPercent = 0f,
                speedBytesPerSec = null,
                downloadedBytes = null,
                totalBytes = null,
                etaSeconds = null,
            )

            val extractedResult = extractor.download(job, stagingDir) { progress ->
                DownloadForegroundService.startOrUpdate(
                    appContext,
                    job.id,
                    job.title,
                    progress.progressPercent,
                )
                scope.launch {
                    downloadRepository.updateProgress(
                        id = job.id,
                        status = progress.status,
                        progressPercent = progress.progressPercent,
                        speedBytesPerSec = progress.speedBytesPerSec,
                        downloadedBytes = progress.downloadedBytes,
                        totalBytes = progress.totalBytes,
                        etaSeconds = progress.etaSeconds,
                    )
                }
            }

            val extracted = extractedResult.getOrElse { throwable ->
                if (throwable is CancellationException) throw throwable
                val mapped = (throwable as? ExtractorException)
                    ?: ExtractorException(DownloadErrorCode.UNKNOWN, "Não conseguimos concluir o download.")
                if (mapped.errorCode == DownloadErrorCode.CANCELLED) {
                    downloadRepository.markCancelled(job.id)
                } else {
                    downloadRepository.markFailed(job.id, mapped.errorCode, mapped.message)
                    DownloadForegroundService.notifyFailed(appContext, job.id, job.title, mapped.message)
                }
                return
            }

            downloadRepository.updateProgress(
                id = job.id,
                status = DownloadStatus.FINALIZING,
                progressPercent = 98f,
                speedBytesPerSec = null,
                downloadedBytes = null,
                totalBytes = null,
                etaSeconds = 0L,
            )

            var primaryUri: String? = null
            var primaryPath: String? = null
            var primaryMime: String? = null
            var totalPublishedSize = 0L

            extracted.outputs.forEachIndexed { idx, output ->
                val itemTitle = if (extracted.outputs.size > 1) {
                    "${job.title} (${idx + 1})"
                } else {
                    job.title
                }
                val published = storageManager.publishToMediaStore(
                    sourceFile = output.file,
                    title = itemTitle,
                    mediaKind = output.mediaKind,
                    mimeType = output.mimeType,
                    extension = output.extension,
                ).getOrThrow()

                if (primaryUri == null) {
                    primaryUri = published.contentUri.toString()
                    primaryPath = published.displayPath
                    primaryMime = output.mimeType
                }
                totalPublishedSize += published.sizeBytes

                libraryRepository.insert(
                    LibraryItem(
                        id = UUID.randomUUID().toString(),
                        jobId = job.id,
                        title = itemTitle,
                        author = job.author,
                        platform = job.platform,
                        mediaKind = output.mediaKind,
                        mimeType = output.mimeType,
                        extension = output.extension,
                        sizeBytes = published.sizeBytes,
                        durationSeconds = output.durationSeconds,
                        contentUri = published.contentUri.toString(),
                        relativePath = published.displayPath,
                        thumbnailUrl = job.thumbnailUrl,
                        createdAtEpochMs = System.currentTimeMillis(),
                        existsOnDevice = true,
                    )
                )
            }

            downloadRepository.markCompleted(
                id = job.id,
                outputUri = primaryUri.orEmpty(),
                outputDisplayPath = primaryPath.orEmpty(),
                mimeType = primaryMime ?: "video/mp4",
                finalSizeBytes = totalPublishedSize,
            )
            DownloadForegroundService.notifyCompleted(appContext, job.id, job.title)
        } catch (_: CancellationException) {
            downloadRepository.markCancelled(job.id)
        } catch (_: Throwable) {
            downloadRepository.markFailed(
                job.id,
                DownloadErrorCode.UNKNOWN,
                "Não foi possível finalizar o download.",
            )
            DownloadForegroundService.notifyFailed(
                appContext,
                job.id,
                job.title,
                "Não foi possível finalizar o download.",
            )
        } finally {
            storageManager.cleanupJobStaging(job.id)
        }
    }

    companion object {
        private const val MIN_FREE_BYTES = 50L * 1024L * 1024L
    }
}
