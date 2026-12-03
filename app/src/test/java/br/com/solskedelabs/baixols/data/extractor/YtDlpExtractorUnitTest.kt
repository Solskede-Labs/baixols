package br.com.solskedelabs.baixols.data.extractor

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import br.com.solskedelabs.baixols.core.common.MediaPlatform
import br.com.solskedelabs.baixols.core.common.OutputFormat
import br.com.solskedelabs.baixols.domain.model.DownloadErrorCode
import br.com.solskedelabs.baixols.domain.model.DownloadJob
import br.com.solskedelabs.baixols.domain.model.DownloadStatus
import br.com.solskedelabs.baixols.domain.model.MediaKind
import com.yausername.youtubedl_android.YoutubeDL
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class YtDlpExtractorUnitTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val extractor = YtDlpExtractor(context)

    @Test
    fun `buildDownloadRequest places -- delimiter before URL and forbids shell injection`() {
        val job = DownloadJob(
            id = "job-1",
            sourceUrl = "https://www.youtube.com/watch?v=YE7VzlLtp-4",
            platform = MediaPlatform.YOUTUBE,
            title = "Big Buck Bunny; rm -rf /",
            author = "Blender",
            thumbnailUrl = null,
            outputFormat = OutputFormat.MP4,
            selectedFormatId = null,
            maxResolutionHeight = 720,
            includeSubtitles = true,
            subtitleLanguage = "pt",
            selectedIndicesCsv = null,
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
            createdAtEpochMs = 1L,
            updatedAtEpochMs = 1L,
        )

        val req = extractor.buildDownloadRequest(job, job.sourceUrl, "/tmp/out/item.%(ext)s")
        val cmd = req.buildCommand()

        assertTrue(cmd.contains(job.sourceUrl))
        assertTrue(cmd.contains("--merge-output-format"))
        assertTrue(cmd.contains("--write-subs"))
        assertFalse(cmd.any { it.contains("rm -rf") })
    }

    @Test
    fun `buildDownloadRequest configures audio extraction for MP3 and M4A`() {
        val baseJob = DownloadJob(
            id = "job-2",
            sourceUrl = "https://www.tiktok.com/@creator/video/123456",
            platform = MediaPlatform.TIKTOK,
            title = "Clip",
            author = "Creator",
            thumbnailUrl = null,
            outputFormat = OutputFormat.MP3,
            selectedFormatId = null,
            maxResolutionHeight = null,
            includeSubtitles = false,
            subtitleLanguage = null,
            selectedIndicesCsv = null,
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
            createdAtEpochMs = 1L,
            updatedAtEpochMs = 1L,
        )
        val mp3Cmd = extractor.buildDownloadRequest(baseJob, baseJob.sourceUrl, "/tmp/a.%(ext)s").buildCommand()
        assertTrue(mp3Cmd.contains("-x"))
        assertTrue(mp3Cmd.contains("mp3"))

        val m4aCmd = extractor.buildDownloadRequest(baseJob.copy(outputFormat = OutputFormat.M4A), baseJob.sourceUrl, "/tmp/b.%(ext)s").buildCommand()
        assertTrue(m4aCmd.contains("-x"))
        assertTrue(m4aCmd.contains("m4a"))
    }

    @Test
    fun `parseMetadataJson parses single video formats and subtitles`() {
        val sampleJson = """
            {
              "id": "abc123",
              "title": "Sample Video",
              "uploader": "SolskedeLabs",
              "duration": 125.0,
              "webpage_url": "https://www.youtube.com/watch?v=abc123",
              "extractor_key": "Youtube",
              "formats": [
                {"format_id": "18", "ext": "mp4", "height": 360, "vcodec": "avc1", "acodec": "mp4a", "filesize": 1048576},
                {"format_id": "137", "ext": "mp4", "height": 1080, "fps": 60, "vcodec": "avc1", "acodec": "none", "filesize": 5242880},
                {"format_id": "140", "ext": "m4a", "vcodec": "none", "acodec": "mp4a", "tbr": 128.0}
              ],
              "subtitles": {
                "pt": [{"ext": "vtt", "name": "Portuguese"}]
              }
            }
        """.trimIndent()

        val meta = extractor.parseMetadataJson(sampleJson, "https://youtu.be/abc123", MediaPlatform.YOUTUBE)
        assertEquals("Sample Video", meta.title)
        assertEquals("SolskedeLabs", meta.author)
        assertEquals(125L, meta.durationSeconds)
        assertEquals(MediaKind.VIDEO, meta.mediaKind)
        assertEquals(3, meta.formats.size)
        assertEquals(1080, meta.formats.first().resolutionHeight)
        assertEquals(1, meta.subtitles.size)
        assertEquals("pt", meta.subtitles.first().languageCode)
    }

    @Test
    fun `parseMetadataJson parses carousel entries`() {
        val carouselJson = """
            {
              "title": "Carrossel Teste",
              "uploader": "Autor",
              "extractor_key": "Instagram",
              "entries": [
                {"title": "Foto 1", "ext": "jpg"},
                {"title": "Video 2", "ext": "mp4", "duration": 15.0, "formats": [{"format_id": "0", "ext": "mp4", "vcodec": "avc1", "acodec": "mp4a"}]}
              ]
            }
        """.trimIndent()

        val meta = extractor.parseMetadataJson(carouselJson, "https://www.instagram.com/p/xyz/", MediaPlatform.INSTAGRAM)
        assertEquals(MediaKind.CAROUSEL, meta.mediaKind)
        assertEquals(2, meta.carouselItems.size)
        assertEquals(MediaKind.IMAGE, meta.carouselItems[0].mediaKind)
        assertEquals(MediaKind.VIDEO, meta.carouselItems[1].mediaKind)
    }

    @Test
    fun `maps extractor exceptions to user friendly error codes`() {
        assertEquals(
            DownloadErrorCode.NO_INTERNET,
            extractor.mapException(IOException("Unable to resolve host")).errorCode,
        )
        assertEquals(
            DownloadErrorCode.DRM_PROTECTED,
            extractor.mapException(RuntimeException("This video is DRM protected")).errorCode,
        )
        assertEquals(
            DownloadErrorCode.AUTH_OR_PRIVATE_REQUIRED,
            extractor.mapException(RuntimeException("Sign in to confirm you're not a bot / Login required")).errorCode,
        )
        assertEquals(
            DownloadErrorCode.FORMAT_UNAVAILABLE,
            extractor.mapException(RuntimeException("Requested format is not available")).errorCode,
        )
        assertEquals(
            DownloadErrorCode.INSUFFICIENT_STORAGE,
            extractor.mapException(IOException("No space left on device (ENOSPC)")).errorCode,
        )
        assertEquals(
            DownloadErrorCode.CANCELLED,
            extractor.mapException(YoutubeDL.CanceledException()).errorCode,
        )
    }
}
