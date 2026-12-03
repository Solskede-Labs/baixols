package br.com.solskedelabs.baixols

import android.content.Context
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.solskedelabs.baixols.core.common.OutputFormat
import br.com.solskedelabs.baixols.data.extractor.YtDlpExtractor
import br.com.solskedelabs.baixols.domain.model.DownloadSelection
import br.com.solskedelabs.baixols.domain.repository.DownloadRepository
import com.yausername.youtubedl_android.YoutubeDL
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

@RunWith(AndroidJUnit4::class)
class GateZeroEngineTest {

    private val tag = "BaiXolsGateZero"

    private fun appContext(): Context =
        InstrumentationRegistry.getInstrumentation().targetContext.applicationContext

    @Test
    fun gate0_runtimeAndLibrariesCheck(): Unit = runBlocking {
        val ctx = appContext()
        val extractor = YtDlpExtractor(ctx)
        val t0 = System.currentTimeMillis()
        val initRes = extractor.initialize()
        val initMs = System.currentTimeMillis() - t0
        assertTrue("Init failed: ${initRes.exceptionOrNull()}", initRes.isSuccess)

        val nativeDir = File(ctx.applicationInfo.nativeLibraryDir)
        val diag = extractor.getDiagnostics()
        val version = extractor.getEngineVersion()
        Log.i(tag, "initMs=$initMs diag=$diag version=$version")

        assertTrue("python missing", File(nativeDir, "libpython.so").exists())
        assertTrue("qjs missing", diag.quickJsAvailable)
        assertTrue("ffmpeg missing", diag.ffmpegAvailable)
        assertTrue("ffprobe missing", diag.ffprobeAvailable)
        assertTrue("libc++_shared missing", diag.libCppSharedAvailable)
        assertEquals("2026.11.23", version)

        val ffmpegOut = runFfmpegVersion(ctx)
        Log.i(tag, "ffmpeg -version: $ffmpegOut")
        assertTrue("ffmpeg failed: $ffmpegOut", ffmpegOut.startsWith("exit=0"))

        val qjsOut = runQuickJsCheck(nativeDir)
        Log.i(tag, "quickjs check: $qjsOut")
        assertTrue("quickjs failed: $qjsOut", qjsOut.startsWith("exit=0 out=42"))
    }

    @Test
    fun gate0_youtubeMetadataDownloadMuxAudioAndCancel(): Unit = runBlocking {
        val ctx = appContext()
        val extractor = YtDlpExtractor(ctx)
        assertTrue(extractor.initialize().isSuccess)

        val workDir = File(ctx.cacheDir, "gate0_yt_${System.currentTimeMillis()}").apply { mkdirs() }
        try {
            val url = "https://www.youtube.com/watch?v=YE7VzlLtp-4"
            val tMeta = System.currentTimeMillis()
            val metaRes = extractor.fetchMetadata(url)
            val metaMs = System.currentTimeMillis() - tMeta
            assertTrue("YT fetchMetadata failed: ${metaRes.exceptionOrNull()}", metaRes.isSuccess)
            val meta = metaRes.getOrThrow()
            Log.i(tag, "YT metadata ok in ${metaMs}ms title=${meta.title} author=${meta.author} dur=${meta.durationSeconds} formats=${meta.formats.size}")
            assertTrue("Expected formats", meta.formats.isNotEmpty())

            // Download MP4 <= 360p (triggers video+audio download and ffmpeg muxing)
            val mp4Job = br.com.solskedelabs.baixols.domain.model.DownloadJob(
                id = "gate0_mp4_${System.currentTimeMillis()}",
                sourceUrl = meta.canonicalUrl,
                platform = meta.platform,
                title = meta.title,
                author = meta.author,
                thumbnailUrl = meta.thumbnailUrl,
                outputFormat = OutputFormat.MP4,
                selectedFormatId = null,
                maxResolutionHeight = 360,
                includeSubtitles = false,
                subtitleLanguage = null,
                selectedIndicesCsv = null,
                status = br.com.solskedelabs.baixols.domain.model.DownloadStatus.QUEUED,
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
                createdAtEpochMs = System.currentTimeMillis(),
                updatedAtEpochMs = System.currentTimeMillis(),
            )
            val tDl = System.currentTimeMillis()
            val mp4Dir = File(workDir, "mp4").apply { mkdirs() }
            val dlRes = extractor.download(mp4Job, mp4Dir) { p ->
                Log.d(tag, "YT mp4 progress=${p.status} ${p.progressPercent}%")
            }
            val dlMs = System.currentTimeMillis() - tDl
            if (dlRes.isFailure) {
                val err = dlRes.exceptionOrNull()
                Log.e(tag, "YT mp4 failure msg=${err?.message} cause=${err?.cause?.message}")
            }
            assertTrue("YT mp4 download failed: ${dlRes.exceptionOrNull()} cause=${dlRes.exceptionOrNull()?.cause?.message}", dlRes.isSuccess)
            val mp4Out = dlRes.getOrThrow().outputs.first()
            val probeMp4 = extractor.probeMedia(mp4Out.file)
            Log.i(tag, "YT mp4 ok in ${dlMs}ms size=${mp4Out.file.length()} probe=$probeMp4")
            assertTrue("MP4 size invalid", mp4Out.file.length() > 50_000L)
            assertNotNull("ffprobe should inspect MP4", probeMp4)
            assertTrue("Expected video stream", probeMp4!!.hasVideoStream)
            assertTrue("Expected audio stream", probeMp4.hasAudioStream)

            // Audio extraction (M4A)
            val audioJob = mp4Job.copy(
                id = "gate0_audio_${System.currentTimeMillis()}",
                outputFormat = OutputFormat.M4A,
            )
            val audioDir = File(workDir, "audio").apply { mkdirs() }
            val audioRes = extractor.download(audioJob, audioDir) {}
            assertTrue("YT audio failed: ${audioRes.exceptionOrNull()}", audioRes.isSuccess)
            val audioOut = audioRes.getOrThrow().outputs.first()
            val probeAudio = extractor.probeMedia(audioOut.file)
            Log.i(tag, "YT audio ok size=${audioOut.file.length()} probe=$probeAudio")
            assertTrue("Audio size invalid", audioOut.file.length() > 10_000L)
            assertTrue("Expected audio stream", probeAudio?.hasAudioStream == true)

            // Cancellation test
            val cancelId = "gate0_cancel_${System.currentTimeMillis()}"
            val cancelJob = mp4Job.copy(id = cancelId, maxResolutionHeight = 1080)
            val cancelDir = File(workDir, "cancel").apply { mkdirs() }
            val canceled = AtomicBoolean(false)
            val latch = CountDownLatch(1)
            Thread {
                runBlocking {
                    val res = extractor.download(cancelJob, cancelDir) {}
                    if (res.isFailure) canceled.set(true)
                    latch.countDown()
                }
            }.start()
            Thread.sleep(1500)
            extractor.cancel(cancelId)
            latch.await(20, TimeUnit.SECONDS)
            Log.i(tag, "Cancel finished canceled=$canceled")
            assertTrue("Cancel did not finish", latch.count == 0L)
        } finally {
            workDir.deleteRecursively()
        }
    }

    @Test
    fun gate0_errorHandlingInvalidUrl(): Unit = runBlocking {
        val ctx = appContext()
        val extractor = YtDlpExtractor(ctx)
        extractor.initialize()
        val res = extractor.fetchMetadata("https://invalid.baixols.example.invalid/nonexistent-video-xyz")
        assertTrue("Expected failure for invalid URL", res.isFailure)
        Log.i(tag, "Error handling verified: ${res.exceptionOrNull()?.message}")
    }

    @Test
    fun gate0_probePublicInstagramTikTokFacebook(): Unit = runBlocking {
        val ctx = appContext()
        val extractor = YtDlpExtractor(ctx)
        assertTrue(extractor.initialize().isSuccess)

        val probes = listOf(
            "YouTubeShorts" to "https://www.youtube.com/shorts/dQw4w9WgXcQ",
            "Instagram" to "https://www.instagram.com/nasa/",
            "TikTok" to "https://www.tiktok.com/@tiktok/video/7106594312292453675",
            "Facebook" to "https://www.facebook.com/watch/?v=10153231379946729",
        )
        for ((name, url) in probes) {
            val t0 = System.currentTimeMillis()
            val res = extractor.fetchMetadata(url)
            val dt = System.currentTimeMillis() - t0
            if (res.isSuccess) {
                val m = res.getOrThrow()
                Log.i(tag, "PROBE $name VERIFIED in ${dt}ms title=${m.title} formats=${m.formats.size} items=${m.carouselItems.size}")
            } else {
                Log.w(tag, "PROBE $name BLOCKED_OR_FAILED in ${dt}ms reason=${res.exceptionOrNull()?.message} cause=${res.exceptionOrNull()?.cause?.message?.take(200)}")
            }
        }
        Unit
    }

    private fun runFfmpegVersion(ctx: Context): String {
        val baseDir = File(ctx.noBackupFilesDir, YoutubeDL.baseName)
        val ffmpeg = File(ctx.applicationInfo.nativeLibraryDir, "libffmpeg.so")
        val pb = ProcessBuilder(ffmpeg.absolutePath, "-version").redirectErrorStream(true)
        val pythonLib = File(baseDir, "packages/python/usr/lib").absolutePath
        val ffmpegLib = File(baseDir, "packages/ffmpeg/usr/lib").absolutePath
        pb.environment()["LD_LIBRARY_PATH"] = "$pythonLib:$ffmpegLib:${ctx.applicationInfo.nativeLibraryDir}"
        val p = pb.start()
        val out = p.inputStream.bufferedReader().readText()
        val code = p.waitFor()
        return "exit=$code out=${out.lines().take(2).joinToString(" | ")}"
    }

    private fun runQuickJsCheck(nativeDir: File): String {
        val qjs = File(nativeDir, "libqjs.so")
        val pb = ProcessBuilder(qjs.absolutePath, "-e", "console.log(40+2)").redirectErrorStream(true)
        val p = pb.start()
        val out = p.inputStream.bufferedReader().readText().trim()
        val code = p.waitFor()
        return "exit=$code out=$out"
    }
}
