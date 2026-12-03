package br.com.solskedelabs.baixols.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import br.com.solskedelabs.baixols.core.common.MediaPlatform
import br.com.solskedelabs.baixols.core.common.OutputFormat
import br.com.solskedelabs.baixols.domain.model.DownloadErrorCode
import br.com.solskedelabs.baixols.domain.model.DownloadJob
import br.com.solskedelabs.baixols.domain.model.DownloadStatus
import br.com.solskedelabs.baixols.domain.model.LibraryItem
import br.com.solskedelabs.baixols.domain.model.MediaKind
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "download_jobs")
data class DownloadJobEntity(
    @PrimaryKey val id: String,
    val sourceUrl: String,
    val platform: String,
    val title: String,
    val author: String?,
    val thumbnailUrl: String?,
    val outputFormat: String,
    val selectedFormatId: String?,
    val maxResolutionHeight: Int?,
    val includeSubtitles: Boolean,
    val subtitleLanguage: String?,
    val selectedIndicesCsv: String?,
    val status: String,
    val progressPercent: Float,
    val speedBytesPerSec: Long?,
    val downloadedBytes: Long?,
    val totalBytes: Long?,
    val etaSeconds: Long?,
    val outputUri: String?,
    val outputDisplayPath: String?,
    val mimeType: String?,
    val finalSizeBytes: Long?,
    val errorCode: String?,
    val errorMessageUser: String?,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
) {
    fun toDomain(): DownloadJob = DownloadJob(
        id = id,
        sourceUrl = sourceUrl,
        platform = runCatching { MediaPlatform.valueOf(platform) }.getOrDefault(MediaPlatform.OTHER),
        title = title,
        author = author,
        thumbnailUrl = thumbnailUrl,
        outputFormat = OutputFormat.fromExtension(outputFormat),
        selectedFormatId = selectedFormatId,
        maxResolutionHeight = maxResolutionHeight,
        includeSubtitles = includeSubtitles,
        subtitleLanguage = subtitleLanguage,
        selectedIndicesCsv = selectedIndicesCsv,
        status = runCatching { DownloadStatus.valueOf(status) }.getOrDefault(DownloadStatus.FAILED),
        progressPercent = progressPercent,
        speedBytesPerSec = speedBytesPerSec,
        downloadedBytes = downloadedBytes,
        totalBytes = totalBytes,
        etaSeconds = etaSeconds,
        outputUri = outputUri,
        outputDisplayPath = outputDisplayPath,
        mimeType = mimeType,
        finalSizeBytes = finalSizeBytes,
        errorCode = errorCode?.let { runCatching { DownloadErrorCode.valueOf(it) }.getOrNull() },
        errorMessageUser = errorMessageUser,
        createdAtEpochMs = createdAtEpochMs,
        updatedAtEpochMs = updatedAtEpochMs,
    )

    companion object {
        fun fromDomain(job: DownloadJob): DownloadJobEntity = DownloadJobEntity(
            id = job.id,
            sourceUrl = job.sourceUrl,
            platform = job.platform.name,
            title = job.title,
            author = job.author,
            thumbnailUrl = job.thumbnailUrl,
            outputFormat = job.outputFormat.name,
            selectedFormatId = job.selectedFormatId,
            maxResolutionHeight = job.maxResolutionHeight,
            includeSubtitles = job.includeSubtitles,
            subtitleLanguage = job.subtitleLanguage,
            selectedIndicesCsv = job.selectedIndicesCsv,
            status = job.status.name,
            progressPercent = job.progressPercent,
            speedBytesPerSec = job.speedBytesPerSec,
            downloadedBytes = job.downloadedBytes,
            totalBytes = job.totalBytes,
            etaSeconds = job.etaSeconds,
            outputUri = job.outputUri,
            outputDisplayPath = job.outputDisplayPath,
            mimeType = job.mimeType,
            finalSizeBytes = job.finalSizeBytes,
            errorCode = job.errorCode?.name,
            errorMessageUser = job.errorMessageUser,
            createdAtEpochMs = job.createdAtEpochMs,
            updatedAtEpochMs = job.updatedAtEpochMs,
        )
    }
}

@Entity(tableName = "library_items")
data class LibraryItemEntity(
    @PrimaryKey val id: String,
    val jobId: String,
    val title: String,
    val author: String?,
    val platform: String,
    val mediaKind: String,
    val mimeType: String,
    val extension: String,
    val sizeBytes: Long,
    val durationSeconds: Long?,
    val contentUri: String,
    val relativePath: String,
    val thumbnailUrl: String?,
    val createdAtEpochMs: Long,
    val existsOnDevice: Boolean,
) {
    fun toDomain(): LibraryItem = LibraryItem(
        id = id,
        jobId = jobId,
        title = title,
        author = author,
        platform = runCatching { MediaPlatform.valueOf(platform) }.getOrDefault(MediaPlatform.OTHER),
        mediaKind = runCatching { MediaKind.valueOf(mediaKind) }.getOrDefault(MediaKind.VIDEO),
        mimeType = mimeType,
        extension = extension,
        sizeBytes = sizeBytes,
        durationSeconds = durationSeconds,
        contentUri = contentUri,
        relativePath = relativePath,
        thumbnailUrl = thumbnailUrl,
        createdAtEpochMs = createdAtEpochMs,
        existsOnDevice = existsOnDevice,
    )

    companion object {
        fun fromDomain(item: LibraryItem): LibraryItemEntity = LibraryItemEntity(
            id = item.id,
            jobId = item.jobId,
            title = item.title,
            author = item.author,
            platform = item.platform.name,
            mediaKind = item.mediaKind.name,
            mimeType = item.mimeType,
            extension = item.extension,
            sizeBytes = item.sizeBytes,
            durationSeconds = item.durationSeconds,
            contentUri = item.contentUri,
            relativePath = item.relativePath,
            thumbnailUrl = item.thumbnailUrl,
            createdAtEpochMs = item.createdAtEpochMs,
            existsOnDevice = item.existsOnDevice,
        )
    }
}

@Dao
interface DownloadJobDao {
    @Query("SELECT * FROM download_jobs ORDER BY createdAtEpochMs DESC")
    fun observeAll(): Flow<List<DownloadJobEntity>>

    @Query("SELECT * FROM download_jobs WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): DownloadJobEntity?

    @Query("SELECT * FROM download_jobs WHERE sourceUrl = :url AND outputFormat = :format AND status IN ('QUEUED','RESOLVING','DOWNLOADING','PROCESSING','FINALIZING') LIMIT 1")
    suspend fun findActiveDuplicate(url: String, format: String): DownloadJobEntity?

    @Query("SELECT * FROM download_jobs WHERE status = 'QUEUED' ORDER BY createdAtEpochMs ASC LIMIT :limit")
    suspend fun getNextQueued(limit: Int): List<DownloadJobEntity>

    @Query("SELECT * FROM download_jobs WHERE status IN ('RESOLVING','DOWNLOADING','PROCESSING','FINALIZING')")
    suspend fun getActiveJobs(): List<DownloadJobEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DownloadJobEntity)

    @Query("DELETE FROM download_jobs WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface LibraryItemDao {
    @Query("SELECT * FROM library_items ORDER BY createdAtEpochMs DESC")
    fun observeAll(): Flow<List<LibraryItemEntity>>

    @Query("SELECT * FROM library_items")
    suspend fun getAllOnce(): List<LibraryItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: LibraryItemEntity)

    @Query("UPDATE library_items SET existsOnDevice = :exists WHERE id = :id")
    suspend fun updateExists(id: String, exists: Boolean)

    @Query("DELETE FROM library_items WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Database(
    entities = [DownloadJobEntity::class, LibraryItemEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class BaiXolsDatabase : RoomDatabase() {
    abstract fun downloadJobDao(): DownloadJobDao
    abstract fun libraryItemDao(): LibraryItemDao
}
