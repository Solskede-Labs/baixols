package br.com.solskedelabs.baixols.core.storage

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.MediaStore
import br.com.solskedelabs.baixols.core.security.UrlSecurityValidator
import br.com.solskedelabs.baixols.domain.model.MediaKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

data class PublishedMediaFile(
    val contentUri: Uri,
    val displayPath: String,
    val sizeBytes: Long,
)

class MediaStorageManager(private val context: Context) {

    fun stagingDirectoryForJob(jobId: String): File {
        val dir = File(context.filesDir, "downloads/staging/$jobId")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun cleanupJobStaging(jobId: String) {
        val dir = File(context.filesDir, "downloads/staging/$jobId")
        if (dir.exists()) dir.deleteRecursively()
    }

    fun availableInternalBytes(): Long {
        val stat = StatFs(context.filesDir.absolutePath)
        return stat.availableBytes
    }

    fun clearTemporaryCache(): Long {
        var reclaimed = 0L
        context.cacheDir.listFiles()?.forEach { child ->
            reclaimed += folderSize(child)
            child.deleteRecursively()
        }
        val stagingRoot = File(context.filesDir, "downloads/staging")
        if (stagingRoot.exists()) {
            reclaimed += folderSize(stagingRoot)
            stagingRoot.deleteRecursively()
        }
        return reclaimed
    }

    private fun folderSize(file: File): Long {
        if (!file.exists()) return 0L
        if (file.isFile) return file.length()
        return file.listFiles()?.sumOf { folderSize(it) } ?: 0L
    }

    suspend fun publishToMediaStore(
        sourceFile: File,
        title: String,
        mediaKind: MediaKind,
        mimeType: String,
        extension: String,
    ): Result<PublishedMediaFile> = withContext(Dispatchers.IO) {
        if (!sourceFile.exists() || !sourceFile.isFile || sourceFile.length() <= 0L) {
            return@withContext Result.failure(IOException("Arquivo temporário inválido ou vazio"))
        }

        val cleanBaseName = UrlSecurityValidator.sanitizeFileName(title, fallback = "baixols_midia", maxLength = 72)
        val cleanExt = extension.lowercase().filter { it.isLetterOrDigit() }.ifBlank { "mp4" }
        val fileName = "$cleanBaseName.$cleanExt"

        val relativeFolder = when (mediaKind) {
            MediaKind.AUDIO -> "${Environment.DIRECTORY_MUSIC}/BaiXols"
            MediaKind.IMAGE -> "${Environment.DIRECTORY_PICTURES}/BaiXols"
            MediaKind.VIDEO, MediaKind.CAROUSEL, MediaKind.PLAYLIST -> "${Environment.DIRECTORY_MOVIES}/BaiXols"
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val collection = when (mediaKind) {
                MediaKind.AUDIO -> MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                MediaKind.IMAGE -> MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                MediaKind.VIDEO, MediaKind.CAROUSEL, MediaKind.PLAYLIST ->
                    MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            }

            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                put(MediaStore.MediaColumns.RELATIVE_PATH, relativeFolder)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }

            val resolver = context.contentResolver
            val insertedUri = resolver.insert(collection, values)
                ?: return@withContext Result.failure(IOException("Falha ao criar entrada no MediaStore"))

            try {
                resolver.openOutputStream(insertedUri, "w")?.use { out ->
                    sourceFile.inputStream().use { input ->
                        input.copyTo(out, bufferSize = 64 * 1024)
                    }
                } ?: throw IOException("Não foi possível abrir stream de saída no MediaStore")

                val finalizeValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.IS_PENDING, 0)
                }
                resolver.update(insertedUri, finalizeValues, null, null)

                val verifiedSize = queryUriSize(insertedUri) ?: sourceFile.length()
                if (verifiedSize <= 0L) {
                    resolver.delete(insertedUri, null, null)
                    throw IOException("Arquivo publicado com tamanho zero")
                }

                Result.success(
                    PublishedMediaFile(
                        contentUri = insertedUri,
                        displayPath = "$relativeFolder/$fileName",
                        sizeBytes = verifiedSize,
                    )
                )
            } catch (t: Throwable) {
                runCatching { resolver.delete(insertedUri, null, null) }
                Result.failure(t)
            }
        } else {
            @Suppress("DEPRECATION")
            val baseDir = when (mediaKind) {
                MediaKind.AUDIO -> Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC)
                MediaKind.IMAGE -> Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
                else -> Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES)
            }
            val destFolder = File(baseDir, "BaiXols").apply { mkdirs() }
            var candidate = File(destFolder, fileName)
            var counter = 1
            while (candidate.exists()) {
                candidate = File(destFolder, "${cleanBaseName}_($counter).$cleanExt")
                counter++
            }
            sourceFile.copyTo(candidate, overwrite = false)
            MediaScannerConnection.scanFile(
                context,
                arrayOf(candidate.absolutePath),
                arrayOf(mimeType),
                null,
            )
            Result.success(
                PublishedMediaFile(
                    contentUri = Uri.fromFile(candidate),
                    displayPath = candidate.absolutePath,
                    sizeBytes = candidate.length(),
                )
            )
        }
    }

    fun exists(uriString: String): Boolean {
        val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return false
        return if (uri.scheme == "file") {
            uri.path?.let { File(it).exists() } ?: false
        } else {
            runCatching {
                context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { true } ?: false
            }.getOrDefault(false)
        }
    }

    fun deleteMedia(uriString: String): Boolean {
        val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return false
        return if (uri.scheme == "file") {
            uri.path?.let { File(it).delete() } ?: true
        } else {
            runCatching {
                context.contentResolver.delete(uri, null, null) > 0
            }.getOrDefault(false)
        }
    }

    private fun queryUriSize(uri: Uri): Long? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(MediaStore.MediaColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(MediaStore.MediaColumns.SIZE)
                        if (idx >= 0) cursor.getLong(idx) else null
                    } else null
                }
        }.getOrNull()
    }
}
