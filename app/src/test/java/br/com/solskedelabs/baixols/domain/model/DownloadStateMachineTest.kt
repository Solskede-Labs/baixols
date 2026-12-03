package br.com.solskedelabs.baixols.domain.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadStateMachineTest {

    @Test
    fun `allows valid lifecycle transitions`() {
        assertTrue(DownloadStateMachine.canTransition(DownloadStatus.QUEUED, DownloadStatus.RESOLVING))
        assertTrue(DownloadStateMachine.canTransition(DownloadStatus.RESOLVING, DownloadStatus.DOWNLOADING))
        assertTrue(DownloadStateMachine.canTransition(DownloadStatus.DOWNLOADING, DownloadStatus.PROCESSING))
        assertTrue(DownloadStateMachine.canTransition(DownloadStatus.PROCESSING, DownloadStatus.FINALIZING))
        assertTrue(DownloadStateMachine.canTransition(DownloadStatus.FINALIZING, DownloadStatus.COMPLETED))
        assertTrue(DownloadStateMachine.canTransition(DownloadStatus.FAILED, DownloadStatus.QUEUED))
        assertTrue(DownloadStateMachine.canTransition(DownloadStatus.INTERRUPTED, DownloadStatus.QUEUED))
    }

    @Test
    fun `blocks invalid terminal transitions`() {
        assertFalse(DownloadStateMachine.canTransition(DownloadStatus.COMPLETED, DownloadStatus.QUEUED))
        assertFalse(DownloadStateMachine.canTransition(DownloadStatus.COMPLETED, DownloadStatus.FAILED))
        assertFalse(DownloadStateMachine.canTransition(DownloadStatus.QUEUED, DownloadStatus.COMPLETED))
    }

    @Test
    fun `requires valid uri and positive size before marking completed`() {
        assertFalse(DownloadStateMachine.canMarkCompleted(null, 1024L))
        assertFalse(DownloadStateMachine.canMarkCompleted("", 1024L))
        assertFalse(DownloadStateMachine.canMarkCompleted("content://media/external/video/1", 0L))
        assertTrue(DownloadStateMachine.canMarkCompleted("content://media/external/video/1", 4096L))
    }
}
