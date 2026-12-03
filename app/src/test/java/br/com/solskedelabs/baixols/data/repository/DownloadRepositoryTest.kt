package br.com.solskedelabs.baixols.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import br.com.solskedelabs.baixols.core.common.MediaPlatform
import br.com.solskedelabs.baixols.core.common.OutputFormat
import br.com.solskedelabs.baixols.data.local.BaiXolsDatabase
import br.com.solskedelabs.baixols.domain.model.DownloadSelection
import br.com.solskedelabs.baixols.domain.model.DownloadStatus
import br.com.solskedelabs.baixols.domain.model.MediaKind
import br.com.solskedelabs.baixols.domain.model.MediaMetadata
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DownloadRepositoryTest {

    private lateinit var db: BaiXolsDatabase
    private lateinit var repo: DownloadRepositoryImpl

    private val sampleMeta = MediaMetadata(
        sourceUrl = "https://www.youtube.com/watch?v=YE7VzlLtp-4",
        canonicalUrl = "https://www.youtube.com/watch?v=YE7VzlLtp-4",
        platform = MediaPlatform.YOUTUBE,
        title = "Big Buck Bunny",
        author = "Blender",
        durationSeconds = 597L,
        thumbnailUrl = null,
        mediaKind = MediaKind.VIDEO,
        formats = emptyList(),
    )

    @Before
    fun setUp() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(ctx, BaiXolsDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = DownloadRepositoryImpl(db.downloadJobDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `prevents accidental duplicate active download`() = runBlocking {
        val first = repo.enqueue(sampleMeta, DownloadSelection(outputFormat = OutputFormat.MP4))
        assertTrue(first.isSuccess)

        val duplicate = repo.enqueue(sampleMeta, DownloadSelection(outputFormat = OutputFormat.MP4))
        assertTrue(duplicate.isFailure)

        // Different output format is allowed
        val audio = repo.enqueue(sampleMeta, DownloadSelection(outputFormat = OutputFormat.M4A))
        assertTrue(audio.isSuccess)
    }

    @Test
    fun `reconciles active jobs to INTERRUPTED on startup`() = runBlocking {
        val job = repo.enqueue(sampleMeta, DownloadSelection(outputFormat = OutputFormat.MP4)).getOrThrow()
        repo.updateProgress(job.id, DownloadStatus.RESOLVING, 0f, null, null, null, null)
        repo.updateProgress(job.id, DownloadStatus.DOWNLOADING, 42f, 1000L, 420L, 1000L, 5L)

        val reconciled = repo.reconcileInterruptedOnStartup()
        assertEquals(1, reconciled)

        val after = repo.getJob(job.id)
        assertEquals(DownloadStatus.INTERRUPTED, after?.status)

        val retried = repo.retry(job.id)
        assertTrue(retried.isSuccess)
        assertEquals(DownloadStatus.QUEUED, retried.getOrNull()?.status)
    }

    @Test
    fun `cannot mark completed without valid uri and positive size`() = runBlocking {
        val job = repo.enqueue(sampleMeta, DownloadSelection()).getOrThrow()
        repo.updateProgress(job.id, DownloadStatus.RESOLVING, 0f, null, null, null, null)
        repo.updateProgress(job.id, DownloadStatus.DOWNLOADING, 100f, null, 100L, 100L, 0L)
        repo.updateProgress(job.id, DownloadStatus.FINALIZING, 99f, null, 100L, 100L, 0L)
        repo.markCompleted(job.id, "", "Movies/BaiXols/test.mp4", "video/mp4", 0L)

        val after = repo.getJob(job.id)
        assertEquals(DownloadStatus.FAILED, after?.status)
    }
}
