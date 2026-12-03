package br.com.solskedelabs.baixols.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.solskedelabs.baixols.core.common.AppContainer
import br.com.solskedelabs.baixols.core.common.MediaPlatform
import br.com.solskedelabs.baixols.core.common.OutputFormat
import br.com.solskedelabs.baixols.core.security.UrlRejectReason
import br.com.solskedelabs.baixols.core.security.UrlSecurityValidator
import br.com.solskedelabs.baixols.core.security.UrlValidationResult
import br.com.solskedelabs.baixols.domain.model.DownloadErrorCode
import br.com.solskedelabs.baixols.domain.model.DownloadJob
import br.com.solskedelabs.baixols.domain.model.DownloadSelection
import br.com.solskedelabs.baixols.domain.model.MediaKind
import br.com.solskedelabs.baixols.domain.model.MediaMetadata
import br.com.solskedelabs.baixols.domain.repository.ExtractorException
import br.com.solskedelabs.baixols.domain.repository.UserSettings
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface PreviewSheetState {
    data object Hidden : PreviewSheetState
    data class Loading(val url: String, val platform: MediaPlatform) : PreviewSheetState
    data class Ready(
        val metadata: MediaMetadata,
        val selection: DownloadSelection,
    ) : PreviewSheetState
    data class Error(val url: String, val message: String) : PreviewSheetState
}

data class HomeUiState(
    val urlInput: String = "",
    val detectedPlatform: MediaPlatform? = null,
    val inputError: String? = null,
    val previewState: PreviewSheetState = PreviewSheetState.Hidden,
    val activeJobs: List<DownloadJob> = emptyList(),
    val recentJobs: List<DownloadJob> = emptyList(),
    val settings: UserSettings = UserSettings(),
)

sealed interface HomeEvent {
    data class ShowMessage(val message: String) : HomeEvent
    data object RequestNotificationPermissionIfNeeded : HomeEvent
}

class HomeViewModel(
    private val container: AppContainer,
) : ViewModel() {

    private val urlInputFlow = MutableStateFlow("")
    private val inputErrorFlow = MutableStateFlow<String?>(null)
    private val previewFlow = MutableStateFlow<PreviewSheetState>(PreviewSheetState.Hidden)

    private val _events = MutableSharedFlow<HomeEvent>()
    val events = _events.asSharedFlow()

    private var inspectJob: Job? = null

    val uiState: StateFlow<HomeUiState> = combine(
        urlInputFlow,
        inputErrorFlow,
        previewFlow,
        container.downloadRepository.observeJobs(),
        container.settingsRepository.settings,
    ) { url, inputErr, preview, jobs, settings ->
        val platform = when (val v = UrlSecurityValidator.validate(url)) {
            is UrlValidationResult.Valid -> v.platform
            else -> null
        }
        HomeUiState(
            urlInput = url,
            detectedPlatform = platform,
            inputError = inputErr,
            previewState = preview,
            activeJobs = jobs.filter { it.status.isActive || it.status == br.com.solskedelabs.baixols.domain.model.DownloadStatus.QUEUED },
            recentJobs = jobs.filter { it.status.isTerminal || it.status == br.com.solskedelabs.baixols.domain.model.DownloadStatus.INTERRUPTED }.take(4),
            settings = settings,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(),
    )

    fun onUrlChanged(newValue: String) {
        urlInputFlow.value = newValue
        inputErrorFlow.value = null
    }

    fun onClearUrl() {
        urlInputFlow.value = ""
        inputErrorFlow.value = null
    }

    fun onPasteExplicit(clipboardText: String?) {
        if (clipboardText.isNullOrBlank()) {
            viewModelScope.launch {
                _events.emit(HomeEvent.ShowMessage("Nada encontrado na área de transferência."))
            }
            return
        }
        val extracted = UrlSecurityValidator.extractFirstUrlFromText(clipboardText) ?: clipboardText.trim()
        urlInputFlow.value = extracted
        inputErrorFlow.value = null
    }

    fun onSharedTextReceived(rawSharedText: String) {
        val extracted = UrlSecurityValidator.extractFirstUrlFromText(rawSharedText)
        if (extracted == null) {
            urlInputFlow.value = rawSharedText.trim().take(300)
            inputErrorFlow.value = "Não encontramos um link válido nesse compartilhamento."
            return
        }
        urlInputFlow.value = extracted
        inputErrorFlow.value = null
        inspectCurrentUrl()
    }

    fun inspectCurrentUrl() {
        val raw = urlInputFlow.value.trim()
        val validation = UrlSecurityValidator.validate(raw)
        val valid = when (validation) {
            is UrlValidationResult.Valid -> validation
            is UrlValidationResult.Invalid -> {
                inputErrorFlow.value = friendlyValidationError(validation.reason)
                return
            }
        }

        if (!container.networkMonitor.isOnline()) {
            previewFlow.value = PreviewSheetState.Error(
                url = valid.normalizedUrl,
                message = "Sem internet. Tente novamente quando estiver conectado.",
            )
            return
        }

        inspectJob?.cancel()
        previewFlow.value = PreviewSheetState.Loading(valid.normalizedUrl, valid.platform)
        inspectJob = viewModelScope.launch {
            val settings = container.settingsRepository.settings.first()
            val result = container.mediaExtractor.fetchMetadata(valid.normalizedUrl)
            result.onSuccess { metadata ->
                val defaultFormat = when (metadata.mediaKind) {
                    MediaKind.IMAGE -> OutputFormat.ORIGINAL
                    MediaKind.AUDIO -> if (settings.defaultFormat.isAudioOnly) settings.defaultFormat else OutputFormat.M4A
                    else -> settings.defaultFormat
                }
                val defaultIndices = if (metadata.carouselItems.size > 1) {
                    metadata.carouselItems.map { it.index }.toSet()
                } else emptySet()

                previewFlow.value = PreviewSheetState.Ready(
                    metadata = metadata,
                    selection = DownloadSelection(
                        outputFormat = defaultFormat,
                        selectedFormatId = null,
                        maxResolutionHeight = settings.defaultQuality.maxHeight,
                        includeSubtitles = false,
                        subtitleLanguage = metadata.subtitles.firstOrNull()?.languageCode,
                        selectedIndices = defaultIndices,
                    ),
                )
            }.onFailure { err ->
                val msg = when (err) {
                    is ExtractorException -> err.message
                    else -> "Não conseguimos acessar esse conteúdo."
                }
                previewFlow.value = PreviewSheetState.Error(valid.normalizedUrl, msg)
            }
        }
    }

    fun updateSelection(transform: (DownloadSelection) -> DownloadSelection) {
        val current = previewFlow.value as? PreviewSheetState.Ready ?: return
        previewFlow.value = current.copy(selection = transform(current.selection))
    }

    fun dismissPreview() {
        inspectJob?.cancel()
        previewFlow.value = PreviewSheetState.Hidden
    }

    fun confirmDownload() {
        val current = previewFlow.value as? PreviewSheetState.Ready ?: return
        viewModelScope.launch {
            _events.emit(HomeEvent.RequestNotificationPermissionIfNeeded)
            val result = container.downloadCoordinator.enqueueAndStart(
                metadata = current.metadata,
                selection = current.selection,
            )
            result.onSuccess {
                previewFlow.value = PreviewSheetState.Hidden
                _events.emit(HomeEvent.ShowMessage("Preparando seu download…"))
            }.onFailure { err ->
                _events.emit(
                    HomeEvent.ShowMessage(err.message ?: "Não foi possível adicionar à fila.")
                )
            }
        }
    }

    private fun friendlyValidationError(reason: UrlRejectReason): String = when (reason) {
        UrlRejectReason.EMPTY -> "Cole ou compartilhe um link."
        UrlRejectReason.NO_URL_FOUND -> "Cole um link completo começando com https://."
        UrlRejectReason.INSECURE_HTTP_NOT_ALLOWED -> "Por segurança, utilize um link com https://."
        UrlRejectReason.EMBEDDED_CREDENTIALS -> "Links com usuário ou senha embutidos não são permitidos."
        UrlRejectReason.PRIVATE_OR_LOCAL_ADDRESS -> "Endereços locais ou privados não são permitidos."
        UrlRejectReason.UNSUPPORTED_SCHEME,
        UrlRejectReason.INVALID_HOST,
        UrlRejectReason.MALFORMED -> "Esse link não parece válido. Verifique e tente novamente."
    }
}
