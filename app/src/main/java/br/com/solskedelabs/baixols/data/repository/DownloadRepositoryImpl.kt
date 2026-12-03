package br.com.solskedelabs.baixols.data.repository

import br.com.solskedelabs.baixols.core.common.OutputFormat
import br.com.solskedelabs.baixols.data.local.DownloadJobDao
import br.com.solskedelabs.baixols.data.local.DownloadJobEntity
import br.com.solskedelabs.baixols.domain.model.DownloadErrorCode
import br.com.solskedelabs.baixols.domain.model.DownloadJob
import br.com.solskedelabs.baixols.domain.model.DownloadSelection
import br.com.solskedelabs.baixols.domain.model.DownloadStateMachine
import br.com.solskedelabs.baixols.domain.model.DownloadStatus
import br.com.solskedelabs.baixols.domain.model.MediaMetadata
import br.com.solskedelabs.baixols.domain.repository.DownloadRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class DownloadRepositoryImpl(
    private val dao: DownloadJobDao,
) : DownloadRepository {

    override fun observeJobs(): Flow<List<DownloadJob>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun getJob(id: String): DownloadJob? = dao.getById(id)?.toDomain()

    override suspend fun getNextQueuedJobs(limit: Int): List<DownloadJob> =
        dao.getNextQueued(limit).map { it.toDomain() }

    override suspend fun enqueue(
        metadata: MediaMetadata,
        selection: DownloadSelection,
    ): Result<DownloadJob> {
        val existing = dao.findActiveDuplicate(metadata.canonicalUrl, selection.outputFormat.name)
        if (existing != null) {
            return Result.failure(IllegalStateException("Este download já está na fila."))
        }
        val now = System.currentTimeMillis()
        val job = DownloadJob(
            id = UUID.randomUUID().toString(),
            sourceUrl = metadata.canonicalUrl,
            platform = metadata.platform,
            title = metadata.title,
            author = metadata.author,
            thumbnailUrl = metadata.thumbnailUrl,
            outputFormat = selection.outputFormat,
            selectedFormatId = selection.selectedFormatId,
            maxResolutionHeight = selection.maxResolutionHeight,
            includeSubtitles = selection.includeSubtitles,
            subtitleLanguage = selection.subtitleLanguage,
            selectedIndicesCsv = selection.selectedIndices.sorted().takeIf { it.isNotEmpty() }?.joinToString(","),
            status = DownloadStatus.QUEUED,
            progressPercent = 0f,
            speedBytesPerSec = null,
            downloadedBytes = null,
            totalBytes = null,
            etaSeconds = null,
            outputUri = null,
            outputDisplayPath = null,
            mimeType = null,
            finalSizeBytes = null,
            errorCode = null,
            errorMessageUser = null,
            createdAtEpochMs = now,
            updatedAtEpochMs = now,
        )
        dao.upsert(DownloadJobEntity.fromDomain(job))
        return Result.success(job)
    }

    override suspend fun updateProgress(
        id: String,
        status: DownloadStatus,
        progressPercent: Float,
        speedBytesPerSec: Long?,
        downloadedBytes: Long?,
        totalBytes: Long?,
        etaSeconds: Long?,
    ) {
        val current = dao.getById(id)?.toDomain() ?: return
        if (!DownloadStateMachine.canTransition(current.status, status)) return
        val updated = current.copy(
            status = status,
            progressPercent = progressPercent.coerceIn(0f, 100f),
            speedBytesPerSec = speedBytesPerSec,
            downloadedBytes = downloadedBytes,
            totalBytes = totalBytes,
            etaSeconds = etaSeconds,
            errorCode = null,
            errorMessageUser = null,
            updatedAtEpochMs = System.currentTimeMillis(),
        )
        dao.upsert(DownloadJobEntity.fromDomain(updated))
    }

    override suspend fun markCompleted(
        id: String,
        outputUri: String,
        outputDisplayPath: String,
        mimeType: String,
        finalSizeBytes: Long,
    ) {
        val current = dao.getById(id)?.toDomain() ?: return
        if (!DownloadStateMachine.canMarkCompleted(outputUri, finalSizeBytes)) {
            markFailed(id, DownloadErrorCode.FILE_INTEGRITY_FAILED, "Não foi possível confirmar o arquivo salvo.")
            return
        }
        val updated = current.copy(
            status = DownloadStatus.COMPLETED,
            progressPercent = 100f,
            speedBytesPerSec = null,
            etaSeconds = 0L,
            outputUri = outputUri,
            outputDisplayPath = outputDisplayPath,
            mimeType = mimeType,
            finalSizeBytes = finalSizeBytes,
            errorCode = null,
            errorMessageUser = null,
            updatedAtEpochMs = System.currentTimeMillis(),
        )
        dao.upsert(DownloadJobEntity.fromDomain(updated))
    }

    override suspend fun markFailed(id: String, errorCode: DownloadErrorCode, userMessage: String) {
        val current = dao.getById(id)?.toDomain() ?: return
        if (current.status == DownloadStatus.COMPLETED || current.status == DownloadStatus.CANCELLED) return
        val updated = current.copy(
            status = DownloadStatus.FAILED,
            speedBytesPerSec = null,
            etaSeconds = null,
            errorCode = errorCode,
            errorMessageUser = userMessage,
            updatedAtEpochMs = System.currentTimeMillis(),
        )
        dao.upsert(DownloadJobEntity.fromDomain(updated))
    }

    override suspend fun markCancelled(id: String) {
        val current = dao.getById(id)?.toDomain() ?: return
        if (current.status == DownloadStatus.COMPLETED) return
        val updated = current.copy(
            status = DownloadStatus.CANCELLED,
            speedBytesPerSec = null,
            etaSeconds = null,
            errorCode = DownloadErrorCode.CANCELLED,
            errorMessageUser = null,
            updatedAtEpochMs = System.currentTimeMillis(),
        )
        dao.upsert(DownloadJobEntity.fromDomain(updated))
    }

    override suspend fun retry(id: String): Result<DownloadJob> {
        val current = dao.getById(id)?.toDomain()
            ?: return Result.failure(IllegalArgumentException("Download não encontrado"))
        if (!DownloadStateMachine.canTransition(current.status, DownloadStatus.QUEUED)) {
            return Result.failure(IllegalStateException("Este item não pode ser reiniciado agora."))
        }
        val updated = current.copy(
            status = DownloadStatus.QUEUED,
            progressPercent = 0f,
            speedBytesPerSec = null,
            downloadedBytes = null,
            totalBytes = null,
            etaSeconds = null,
            errorCode = null,
            errorMessageUser = null,
            updatedAtEpochMs = System.currentTimeMillis(),
        )
        dao.upsert(DownloadJobEntity.fromDomain(updated))
        return Result.success(updated)
    }

    override suspend fun deleteJob(id: String) {
        dao.deleteById(id)
    }

    override suspend fun reconcileInterruptedOnStartup(): Int {
        val stuck = dao.getActiveJobs()
        val now = System.currentTimeMillis()
        stuck.forEach { entity ->
            dao.upsert(
                entity.copy(
                    status = DownloadStatus.INTERRUPTED.name,
                    speedBytesPerSec = null,
                    etaSeconds = null,
                    errorMessageUser = "Download interrompido antes de concluir.",
                    updatedAtEpochMs = now,
                )
            )
        }
        return stuck.size
    }
}
