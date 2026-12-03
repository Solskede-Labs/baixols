package br.com.solskedelabs.baixols.domain.model

object DownloadStateMachine {

    private val allowedTransitions: Map<DownloadStatus, Set<DownloadStatus>> = mapOf(
        DownloadStatus.QUEUED to setOf(
            DownloadStatus.RESOLVING,
            DownloadStatus.CANCELLED,
            DownloadStatus.FAILED,
            DownloadStatus.INTERRUPTED,
        ),
        DownloadStatus.RESOLVING to setOf(
            DownloadStatus.DOWNLOADING,
            DownloadStatus.CANCELLED,
            DownloadStatus.FAILED,
            DownloadStatus.INTERRUPTED,
        ),
        DownloadStatus.DOWNLOADING to setOf(
            DownloadStatus.PROCESSING,
            DownloadStatus.FINALIZING,
            DownloadStatus.CANCELLED,
            DownloadStatus.FAILED,
            DownloadStatus.INTERRUPTED,
        ),
        DownloadStatus.PROCESSING to setOf(
            DownloadStatus.FINALIZING,
            DownloadStatus.CANCELLED,
            DownloadStatus.FAILED,
            DownloadStatus.INTERRUPTED,
        ),
        DownloadStatus.FINALIZING to setOf(
            DownloadStatus.COMPLETED,
            DownloadStatus.FAILED,
            DownloadStatus.INTERRUPTED,
        ),
        DownloadStatus.COMPLETED to emptySet(),
        DownloadStatus.FAILED to setOf(
            DownloadStatus.QUEUED,
            DownloadStatus.CANCELLED,
        ),
        DownloadStatus.CANCELLED to setOf(
            DownloadStatus.QUEUED,
        ),
        DownloadStatus.INTERRUPTED to setOf(
            DownloadStatus.QUEUED,
            DownloadStatus.CANCELLED,
            DownloadStatus.FAILED,
        ),
    )

    fun canTransition(from: DownloadStatus, to: DownloadStatus): Boolean {
        if (from == to) return true
        return allowedTransitions[from]?.contains(to) == true
    }

    fun assertTransition(from: DownloadStatus, to: DownloadStatus) {
        require(canTransition(from, to)) {
            "Transição inválida de estado de download: $from -> $to"
        }
    }

    /**
     * Ensures COMPLETED is only reachable with a non-empty output URI and positive size.
     */
    fun canMarkCompleted(outputUri: String?, finalSizeBytes: Long?): Boolean {
        return !outputUri.isNullOrBlank() && (finalSizeBytes ?: 0L) > 0L
    }
}
