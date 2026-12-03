package br.com.solskedelabs.baixols.data.extractor

import android.content.Context
import br.com.solskedelabs.baixols.core.common.MediaPlatform
import br.com.solskedelabs.baixols.core.common.OutputFormat
import br.com.solskedelabs.baixols.core.security.LogRedactor
import br.com.solskedelabs.baixols.core.security.UrlSecurityValidator
import br.com.solskedelabs.baixols.core.security.UrlValidationResult
import br.com.solskedelabs.baixols.domain.model.CarouselItem
import br.com.solskedelabs.baixols.domain.model.DownloadErrorCode
import br.com.solskedelabs.baixols.domain.model.DownloadJob
import br.com.solskedelabs.baixols.domain.model.DownloadStatus
import br.com.solskedelabs.baixols.domain.model.ExtractorDiagnostics
import br.com.solskedelabs.baixols.domain.model.MediaFormatOption
import br.com.solskedelabs.baixols.domain.model.MediaKind
import br.com.solskedelabs.baixols.domain.model.MediaMetadata
import br.com.solskedelabs.baixols.domain.model.SubtitleTrack
import br.com.solskedelabs.baixols.domain.repository.DownloadProgressUpdate
import br.com.solskedelabs.baixols.domain.repository.ExtractedFileOutput
import br.com.solskedelabs.baixols.domain.repository.ExtractedMediaFiles
import br.com.solskedelabs.baixols.domain.repository.ExtractorException
import br.com.solskedelabs.baixols.domain.repository.MediaExtractor
import br.com.solskedelabs.baixols.domain.repository.MediaProbeResult
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLException
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.io.File
import java.util.concurrent.TimeUnit

class YtDlpExtractor(
    private val appContext: Context,
    private val instagramSession: br.com.solskedelabs.baixols.core.security.InstagramSessionManager =
        br.com.solskedelabs.baixols.core.security.InstagramSessionManager(appContext),
) : MediaExtractor {

    private val initMutex = Mutex()
    private val json = Json { ignoreUnknownKeys = true }

    @Volatile
    private var initialized = false

    @Volatile
    private var lastErrorMessage: String? = null

    override suspend fun initialize(): Result<Unit> = withContext(Dispatchers.IO) {
        if (initialized) return@withContext Result.success(Unit)
        initMutex.withLock {
            if (initialized) return@withContext Result.success(Unit)
            var stage = "arquivos do motor"
            runCatching {
                // Install the known bundled engine before upstream tries its raw-resource fallback.
                ensureBundledYtDlpUpToDate()
                stage = "Python / yt-dlp"
                YoutubeDL.getInstance().init(appContext)
                stage = "FFmpeg"
                FFmpeg.getInstance().init(appContext)
                stage = "bibliotecas nativas"
                ensureFfmpegLibCppShared()
                initialized = true
                lastErrorMessage = null
            }.onFailure { err ->
                val causes = generateSequence(err) { it.cause }.take(6)
                    .joinToString(" → ") { "${it.javaClass.simpleName}: ${it.message.orEmpty()}" }
                lastErrorMessage = LogRedactor.redact("$stage: $causes").take(1500)
            }
        }
    }

    override fun detectPlatform(url: String): MediaPlatform {
        return when (val v = UrlSecurityValidator.validate(url)) {
            is UrlValidationResult.Valid -> v.platform
            is UrlValidationResult.Invalid -> MediaPlatform.OTHER
        }
    }

    override suspend fun fetchMetadata(url: String): Result<MediaMetadata> = withContext(Dispatchers.IO) {
        val valid = when (val validation = UrlSecurityValidator.validate(url)) {
            is UrlValidationResult.Valid -> validation
            is UrlValidationResult.Invalid -> {
                return@withContext Result.failure(
                    ExtractorException(
                        errorCode = DownloadErrorCode.INVALID_URL,
                        message = "Esse link não parece válido ou seguro.",
                    )
                )
            }
        }

        if (!UrlSecurityValidator.validateDnsResolution(valid.host)) {
            return@withContext Result.failure(
                ExtractorException(
                    errorCode = DownloadErrorCode.INVALID_URL,
                    message = "Esse endereço não pode ser acessado por segurança.",
                )
            )
        }

        val initResult = initialize()
        if (initResult.isFailure) {
            return@withContext Result.failure(
                ExtractorException(
                    errorCode = DownloadErrorCode.UNKNOWN,
                    message = "Falha ao iniciar o motor. ${lastErrorMessage.orEmpty().take(350)}",
                    cause = initResult.exceptionOrNull(),
                )
            )
        }

        try {
            val request = YoutubeDLRequest(valid.normalizedUrl).apply {
            addInstagramCookies(this, valid.normalizedUrl)
                addOption("--no-config")
                addOption("--dump-single-json")
                addOption("--no-warnings")
                addOption("--skip-download")
                addOption("--socket-timeout", "20")
                addOption("--retries", "2")
                addOption("--playlist-items", "1-20")
            }
            val response = YoutubeDL.getInstance().execute(request, "meta_${System.nanoTime()}", null)
            val parsed = parseMetadataJson(response.out, valid.normalizedUrl, valid.platform)
            Result.success(parsed)
        } catch (t: Throwable) {
            val mapped = mapException(t)
            lastErrorMessage = LogRedactor.redact(t.message ?: t.javaClass.simpleName)
            Result.failure(mapped)
        }
    }

    override suspend fun download(
        job: DownloadJob,
        targetDir: File,
        onProgress: (DownloadProgressUpdate) -> Unit,
    ): Result<ExtractedMediaFiles> = withContext(Dispatchers.IO) {
        val valid = when (val validation = UrlSecurityValidator.validate(job.sourceUrl)) {
            is UrlValidationResult.Valid -> validation
            is UrlValidationResult.Invalid -> {
                return@withContext Result.failure(
                    ExtractorException(DownloadErrorCode.INVALID_URL, "Link inválido ou não permitido.")
                )
            }
        }

        val initResult = initialize()
        if (initResult.isFailure) {
            return@withContext Result.failure(
                ExtractorException(
                    DownloadErrorCode.UNKNOWN,
                    "Não foi possível iniciar o motor de download.",
                    initResult.exceptionOrNull(),
                )
            )
        }

        if (!targetDir.exists()) targetDir.mkdirs()

        try {
            onProgress(DownloadProgressUpdate(DownloadStatus.DOWNLOADING, 0f))

            val outputTemplate = File(targetDir, "item_%(autonumber)s_%(id)s.%(ext)s").absolutePath
            val request = buildDownloadRequest(job, valid.normalizedUrl, outputTemplate)

            val response = YoutubeDL.getInstance().execute(request, job.id) { progress, eta, line ->
                val lower = line.lowercase()
                val status = when {
                    lower.contains("[merger]") ||
                        lower.contains("[extractaudio]") ||
                        lower.contains("ffmpeg") ||
                        lower.contains("[embedthumbnail]") -> DownloadStatus.PROCESSING
                    else -> DownloadStatus.DOWNLOADING
                }
                val parsedSpeed = parseSpeedBytesPerSec(line)
                val parsedTotal = parseTotalBytes(line)
                val parsedDownloaded = if (parsedTotal != null && progress > 0f) {
                    ((progress / 100f) * parsedTotal).toLong()
                } else null

                onProgress(
                    DownloadProgressUpdate(
                        status = status,
                        progressPercent = if (progress >= 0f) progress else 0f,
                        speedBytesPerSec = parsedSpeed,
                        downloadedBytes = parsedDownloaded,
                        totalBytes = parsedTotal,
                        etaSeconds = if (eta >= 0L) eta else null,
                    )
                )
            }

            if (response.exitCode != 0) {
                throw YoutubeDLException(response.err.ifBlank { "Erro na execução do download" })
            }

            val producedFiles = targetDir.listFiles()
                ?.filter { it.isFile && it.length() > 0L && !it.name.endsWith(".part") && !it.name.endsWith(".ytdl") }
                ?.sortedBy { it.name }
                .orEmpty()

            if (producedFiles.isEmpty()) {
                throw ExtractorException(
                    DownloadErrorCode.FILE_INTEGRITY_FAILED,
                    "Nenhum arquivo válido foi gerado.",
                )
            }

            val outputs = producedFiles.map { file ->
                val ext = file.extension.lowercase()
                val kind = classifyFileKind(ext, job.outputFormat)
                val mime = mimeTypeForExtension(ext, kind)
                val probe = if (kind == MediaKind.VIDEO || kind == MediaKind.AUDIO) probeMedia(file) else null
                if (kind == MediaKind.VIDEO && probe != null && !probe.hasVideoStream && !probe.hasAudioStream) {
                    throw ExtractorException(
                        DownloadErrorCode.FILE_INTEGRITY_FAILED,
                        "O arquivo baixado parece estar corrompido.",
                    )
                }
                ExtractedFileOutput(
                    file = file,
                    mediaKind = kind,
                    mimeType = mime,
                    extension = ext,
                    durationSeconds = probe?.durationSeconds,
                )
            }

            Result.success(
                ExtractedMediaFiles(
                    outputs = outputs,
                    engineVersion = getEngineVersion(),
                )
            )
        } catch (t: Throwable) {
            val mapped = mapException(t)
            lastErrorMessage = LogRedactor.redact(t.message ?: t.javaClass.simpleName)
            Result.failure(mapped)
        }
    }

    override suspend fun cancel(jobId: String) {
        withContext(Dispatchers.IO) {
            runCatching {
                YoutubeDL.getInstance().destroyProcessById(jobId)
            }
        }
    }

    override suspend fun probeMedia(file: File): MediaProbeResult? = withContext(Dispatchers.IO) {
        if (!file.exists() || !file.isFile) return@withContext null
        val ffprobe = File(appContext.applicationInfo.nativeLibraryDir, "libffprobe.so")
        if (!ffprobe.exists()) return@withContext null

        val baseDir = File(appContext.noBackupFilesDir, YoutubeDL.baseName)
        val pythonLibDir = File(baseDir, "packages/python/usr/lib").absolutePath
        val ffmpegLibDir = File(baseDir, "packages/ffmpeg/usr/lib").absolutePath
        val pb = ProcessBuilder(
            ffprobe.absolutePath,
            "-v", "error",
            "-show_entries", "stream=codec_type,codec_name,width,height:format=duration",
            "-of", "json",
            file.absolutePath,
        ).redirectErrorStream(true)
        pb.environment()["LD_LIBRARY_PATH"] = "$pythonLibDir:$ffmpegLibDir:${appContext.applicationInfo.nativeLibraryDir}"

        return@withContext runCatching {
            val process = pb.start()
            val finished = process.waitFor(12, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                return@runCatching null
            }
            if (process.exitValue() != 0) return@runCatching null
            val out = process.inputStream.bufferedReader().readText()
            val root = json.parseToJsonElement(out).jsonObject
            val streams = root["streams"]?.jsonArray.orEmpty()
            var hasVideo = false
            var hasAudio = false
            var vCodec: String? = null
            var aCodec: String? = null
            var width: Int? = null
            var height: Int? = null

            for (elem in streams) {
                val obj = elem.jsonObject
                when (obj["codec_type"]?.jsonPrimitive?.contentOrNull) {
                    "video" -> {
                        hasVideo = true
                        if (vCodec == null) vCodec = obj["codec_name"]?.jsonPrimitive?.contentOrNull
                        if (width == null) width = obj["width"]?.jsonPrimitive?.intOrNull
                        if (height == null) height = obj["height"]?.jsonPrimitive?.intOrNull
                    }
                    "audio" -> {
                        hasAudio = true
                        if (aCodec == null) aCodec = obj["codec_name"]?.jsonPrimitive?.contentOrNull
                    }
                }
            }
            val duration = root["format"]?.jsonObject?.get("duration")?.jsonPrimitive?.doubleOrNull?.toLong()
            MediaProbeResult(
                hasVideoStream = hasVideo,
                hasAudioStream = hasAudio,
                videoCodec = vCodec,
                audioCodec = aCodec,
                durationSeconds = duration,
                width = width,
                height = height,
            )
        }.getOrNull()
    }

    override suspend fun getDiagnostics(): ExtractorDiagnostics = withContext(Dispatchers.IO) {
        val nativeDir = File(appContext.applicationInfo.nativeLibraryDir)
        ExtractorDiagnostics(
            initialized = initialized,
            ytdlpVersion = getEngineVersion(),
            ffmpegAvailable = File(nativeDir, "libffmpeg.so").exists(),
            ffprobeAvailable = File(nativeDir, "libffprobe.so").exists(),
            quickJsAvailable = File(nativeDir, "libqjs.so").exists(),
            libCppSharedAvailable = File(nativeDir, "libc++_shared.so").exists(),
            lastError = lastErrorMessage,
        )
    }

    override suspend fun getEngineVersion(): String? = withContext(Dispatchers.IO) {
        val reported = runCatching { YoutubeDL.getInstance().version(appContext) }.getOrNull()
        if (!reported.isNullOrBlank()) return@withContext reported
        val baseDir = File(appContext.noBackupFilesDir, YoutubeDL.baseName)
        val python = File(appContext.applicationInfo.nativeLibraryDir, "libpython.so")
        val ytdlp = File(baseDir, "yt-dlp/yt-dlp")
        if (!python.exists() || !ytdlp.exists()) return@withContext null
        runCatching {
            val pb = ProcessBuilder(python.absolutePath, ytdlp.absolutePath, "--version").redirectErrorStream(true)
            pb.environment()["LD_LIBRARY_PATH"] = File(baseDir, "packages/python/usr/lib").absolutePath
            pb.environment()["PYTHONHOME"] = File(baseDir, "packages/python/usr").absolutePath
            val proc = pb.start()
            proc.waitFor(8, TimeUnit.SECONDS)
            proc.inputStream.bufferedReader().readText().trim().takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    private fun ensureBundledYtDlpUpToDate() {
        val assetVersion = runCatching {
            appContext.assets.open("engine/yt-dlp.version").bufferedReader().use { it.readText().trim() }
        }.getOrNull() ?: return

        val ytdlpDir = File(appContext.noBackupFilesDir, "${YoutubeDL.baseName}/${YoutubeDL.ytdlpDirName}")
        if (!ytdlpDir.exists()) ytdlpDir.mkdirs()
        val marker = File(ytdlpDir, ".baixols_version")
        val targetBin = File(ytdlpDir, YoutubeDL.ytdlpBin)
        val currentMarker = if (marker.exists()) marker.readText().trim() else null

        if (currentMarker != assetVersion || !targetBin.exists() || targetBin.length() == 0L) {
            val temp = File(ytdlpDir, "yt-dlp.tmp")
            appContext.assets.open("engine/yt-dlp").use { input ->
                temp.outputStream().use { output -> input.copyTo(output, bufferSize = 64 * 1024) }
            }
            if (targetBin.exists()) targetBin.delete()
            if (!temp.renameTo(targetBin)) {
                temp.copyTo(targetBin, overwrite = true)
                temp.delete()
            }
            targetBin.setExecutable(true, true)
            marker.writeText(assetVersion)
        }
    }

    private fun ensureFfmpegLibCppShared() {
        val sourceLib = File(appContext.applicationInfo.nativeLibraryDir, "libc++_shared.so")
        if (!sourceLib.exists()) return
        val ffmpegUsrLib = File(appContext.noBackupFilesDir, "${YoutubeDL.baseName}/packages/ffmpeg/usr/lib")
        if (!ffmpegUsrLib.exists()) ffmpegUsrLib.mkdirs()
        val destLib = File(ffmpegUsrLib, "libc++_shared.so")
        if (!destLib.exists() || destLib.length() != sourceLib.length()) {
            sourceLib.copyTo(destLib, overwrite = true)
        }
    }

    internal fun addInstagramCookies(request: YoutubeDLRequest, url: String) {
        val valid = UrlSecurityValidator.validate(url)
        if (valid is UrlValidationResult.Valid && valid.platform == MediaPlatform.INSTAGRAM) {
            instagramSession.getCookiesFileIfActive()?.let { request.addOption("--cookies", it.absolutePath) }
        }
    }

    internal fun buildDownloadRequest(
        job: DownloadJob,
        validatedUrl: String,
        outputTemplate: String,
    ): YoutubeDLRequest {
        return YoutubeDLRequest(validatedUrl).apply {
            addInstagramCookies(this, validatedUrl)
            addOption("--no-warnings")
            addOption("--no-config")
            addOption("--newline")
            addOption("--socket-timeout", "25")
            addOption("--retries", "3")
            addOption("--fragment-retries", "3")
            addOption("--no-mtime")
            addOption("--restrict-filenames")

            val indices = job.selectedIndicesCsv
            if (!indices.isNullOrBlank()) {
                addOption("--playlist-items", indices)
            } else {
                addOption("--no-playlist")
            }

            when (job.outputFormat) {
                OutputFormat.MP3 -> {
                    addOption("-x")
                    addOption("--audio-format", "mp3")
                    addOption("--audio-quality", "0")
                }
                OutputFormat.M4A -> {
                    addOption("-x")
                    addOption("--audio-format", "m4a")
                    addOption("--audio-quality", "0")
                }
                OutputFormat.MP4 -> {
                    val formatExpr = when {
                        !job.selectedFormatId.isNullOrBlank() -> "${job.selectedFormatId}+bestaudio[ext=m4a]/${job.selectedFormatId}+bestaudio/${job.selectedFormatId}"
                        job.maxResolutionHeight != null ->
                            "bestvideo[height<=${job.maxResolutionHeight}][ext=mp4]+bestaudio[ext=m4a]/bestvideo[height<=${job.maxResolutionHeight}]+bestaudio/best[height<=${job.maxResolutionHeight}][ext=mp4]/best[height<=${job.maxResolutionHeight}]"
                        else ->
                            "bestvideo[ext=mp4]+bestaudio[ext=m4a]/bestvideo+bestaudio/best[ext=mp4]/best"
                    }
                    addOption("-f", formatExpr)
                    addOption("--merge-output-format", "mp4")
                }
                OutputFormat.ORIGINAL -> {
                    if (!job.selectedFormatId.isNullOrBlank()) {
                        addOption("-f", job.selectedFormatId)
                    } else if (job.maxResolutionHeight != null) {
                        addOption("-f", "bestvideo[height<=${job.maxResolutionHeight}]+bestaudio/best[height<=${job.maxResolutionHeight}]/best")
                    }
                }
            }

            if (job.includeSubtitles && !job.outputFormat.isAudioOnly) {
                addOption("--write-subs")
                addOption("--write-auto-subs")
                val lang = job.subtitleLanguage?.takeIf { it.matches(Regex("^[a-zA-Z0-9_-]{2,12}$")) } ?: "pt,en"
                addOption("--sub-langs", lang)
                if (job.outputFormat == OutputFormat.MP4) {
                    addOption("--embed-subs")
                }
            }

            addOption("-o", outputTemplate)
        }
    }

    internal fun parseMetadataJson(
        rawJson: String,
        sourceUrl: String,
        detectedPlatform: MediaPlatform,
    ): MediaMetadata {
        val root = json.parseToJsonElement(rawJson).jsonObject
        val entries = root["entries"] as? JsonArray
        val isPlaylistOrCarousel = entries != null && entries.isNotEmpty()

        val firstEntry = if (isPlaylistOrCarousel) {
            entries.firstOrNull()?.jsonObject
        } else null

        val title = root["title"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: root["fulltitle"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: firstEntry?.get("title")?.jsonPrimitive?.contentOrNull
            ?: "Mídia (${detectedPlatform.displayName})"

        val author = root["uploader"]?.jsonPrimitive?.contentOrNull
            ?: root["channel"]?.jsonPrimitive?.contentOrNull
            ?: root["creator"]?.jsonPrimitive?.contentOrNull
            ?: firstEntry?.get("uploader")?.jsonPrimitive?.contentOrNull

        val duration = root["duration"]?.jsonPrimitive?.doubleOrNull?.toLong()
            ?: firstEntry?.get("duration")?.jsonPrimitive?.doubleOrNull?.toLong()

        val thumbnail = root["thumbnail"]?.jsonPrimitive?.contentOrNull
            ?: firstEntry?.get("thumbnail")?.jsonPrimitive?.contentOrNull

        val canonicalUrl = root["webpage_url"]?.jsonPrimitive?.contentOrNull
            ?.takeIf { UrlSecurityValidator.validate(it) is UrlValidationResult.Valid }
            ?: sourceUrl

        val extractorKey = root["extractor_key"]?.jsonPrimitive?.contentOrNull
        val isLive = root["is_live"]?.jsonPrimitive?.booleanOrNull ?: false

        val formatSource = if (isPlaylistOrCarousel && root["formats"] == null) firstEntry else root
        val formats = parseFormats(formatSource?.get("formats") as? JsonArray)
        val subtitles = parseSubtitles(formatSource)

        val carouselItems = if (isPlaylistOrCarousel) {
            entries.mapIndexedNotNull { idx, element ->
                val obj = element as? JsonObject ?: return@mapIndexedNotNull null
                val itemFormats = obj["formats"] as? JsonArray
                val itemExt = obj["ext"]?.jsonPrimitive?.contentOrNull?.lowercase()
                val itemKind = when {
                    itemExt in setOf("jpg", "jpeg", "png", "webp") -> MediaKind.IMAGE
                    itemExt in setOf("mp3", "m4a", "opus", "aac", "ogg") -> MediaKind.AUDIO
                    itemFormats?.isEmpty() != false && itemExt == null -> MediaKind.IMAGE
                    else -> MediaKind.VIDEO
                }
                CarouselItem(
                    index = idx + 1,
                    title = obj["title"]?.jsonPrimitive?.contentOrNull ?: "Item ${idx + 1}",
                    thumbnailUrl = obj["thumbnail"]?.jsonPrimitive?.contentOrNull,
                    mediaKind = itemKind,
                    durationSeconds = obj["duration"]?.jsonPrimitive?.doubleOrNull?.toLong(),
                    sourceUrl = obj["webpage_url"]?.jsonPrimitive?.contentOrNull,
                )
            }
        } else emptyList()

        val ext = root["ext"]?.jsonPrimitive?.contentOrNull?.lowercase()
        val mediaKind = when {
            carouselItems.size > 1 && (extractorKey?.contains("Youtube", ignoreCase = true) == true) -> MediaKind.PLAYLIST
            carouselItems.size > 1 -> MediaKind.CAROUSEL
            ext in setOf("jpg", "jpeg", "png", "webp") -> MediaKind.IMAGE
            formats.isNotEmpty() && formats.none { it.hasVideo } && formats.any { it.hasAudio } -> MediaKind.AUDIO
            else -> MediaKind.VIDEO
        }

        return MediaMetadata(
            sourceUrl = sourceUrl,
            canonicalUrl = canonicalUrl,
            platform = detectedPlatform,
            title = title,
            author = author,
            durationSeconds = duration,
            thumbnailUrl = thumbnail,
            mediaKind = mediaKind,
            formats = formats,
            carouselItems = carouselItems,
            subtitles = subtitles,
            isLive = isLive,
            extractorKey = extractorKey,
        )
    }

    private fun parseFormats(array: JsonArray?): List<MediaFormatOption> {
        if (array == null) return emptyList()
        val parsed = array.mapNotNull { elem ->
            val obj = elem as? JsonObject ?: return@mapNotNull null
            val formatId = obj["format_id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
            val ext = obj["ext"]?.jsonPrimitive?.contentOrNull?.lowercase() ?: "mp4"
            if (ext == "mhtml") return@mapNotNull null
            val vcodec = obj["vcodec"]?.jsonPrimitive?.contentOrNull
            val acodec = obj["acodec"]?.jsonPrimitive?.contentOrNull
            val hasVideo = !vcodec.isNullOrBlank() && vcodec != "none"
            val hasAudio = !acodec.isNullOrBlank() && acodec != "none"
            val height = obj["height"]?.jsonPrimitive?.intOrNull
            val fps = obj["fps"]?.jsonPrimitive?.doubleOrNull?.toInt()
            val tbr = obj["tbr"]?.jsonPrimitive?.doubleOrNull
            val filesize = obj["filesize"]?.jsonPrimitive?.longOrNull
                ?: obj["filesize_approx"]?.jsonPrimitive?.longOrNull

            val label = buildString {
                if (hasVideo && height != null) {
                    append("${height}p")
                    if (fps != null && fps > 30) append(" ${fps}fps")
                } else if (hasAudio) {
                    append("Áudio")
                } else {
                    append(ext.uppercase())
                }
                append(" (${ext.uppercase()})")
                if (hasVideo && !hasAudio) append(" • vídeo")
            }

            MediaFormatOption(
                formatId = formatId,
                label = label,
                extension = ext,
                resolutionHeight = height,
                fps = fps,
                vcodec = vcodec,
                acodec = acodec,
                tbrKbps = tbr,
                filesizeBytes = filesize,
                hasVideo = hasVideo,
                hasAudio = hasAudio,
            )
        }
        return parsed
            .sortedWith(
                compareByDescending<MediaFormatOption> { it.hasVideo }
                    .thenByDescending { it.resolutionHeight ?: 0 }
                    .thenByDescending { it.hasAudio }
                    .thenByDescending { it.tbrKbps ?: 0.0 }
            )
    }

    private fun parseSubtitles(obj: JsonObject?): List<SubtitleTrack> {
        if (obj == null) return emptyList()
        val result = mutableListOf<SubtitleTrack>()
        fun collect(node: JsonObject?, auto: Boolean) {
            node?.forEach { (lang, value) ->
                if (lang == "live_chat") return@forEach
                val tracks = value as? JsonArray ?: return@forEach
                val first = tracks.firstOrNull()?.jsonObject
                val name = first?.get("name")?.jsonPrimitive?.contentOrNull ?: lang
                val ext = first?.get("ext")?.jsonPrimitive?.contentOrNull ?: "vtt"
                result.add(SubtitleTrack(lang, name, ext, auto))
            }
        }
        collect(obj["subtitles"] as? JsonObject, false)
        collect(obj["automatic_captions"] as? JsonObject, true)
        return result.distinctBy { it.languageCode }.take(20)
    }

    internal fun mapException(throwable: Throwable): ExtractorException {
        if (throwable is ExtractorException) return throwable
        if (throwable is YoutubeDL.CanceledException) {
            return ExtractorException(DownloadErrorCode.CANCELLED, "Download cancelado.", throwable)
        }
        val msg = (throwable.message ?: "").lowercase()
        val (code, userMessage) = when {
            msg.contains("unable to resolve host") ||
                msg.contains("failed to establish a new connection") ||
                msg.contains("network is unreachable") ||
                msg.contains("temporary failure in name resolution") ->
                DownloadErrorCode.NO_INTERNET to "Sem internet. Tente novamente quando estiver conectado."

            msg.contains("timed out") || msg.contains("timeout") ->
                DownloadErrorCode.TIMEOUT to "A conexão demorou demais. Tente novamente em instantes."

            msg.contains("drm") || msg.contains("widevine") ->
                DownloadErrorCode.DRM_PROTECTED to "Este conteúdo possui proteção DRM e não pode ser baixado."

            msg.contains("login required") ||
                msg.contains("sign in") ||
                msg.contains("private") ||
                msg.contains("cookies") ||
                msg.contains("401") ||
                msg.contains("403") ->
                DownloadErrorCode.AUTH_OR_PRIVATE_REQUIRED to "Este conteúdo exige login ou acesso privado e não está disponível."

            msg.contains("requested format is not available") ||
                msg.contains("no video formats found") ->
                DownloadErrorCode.FORMAT_UNAVAILABLE to "Esse formato não está disponível para este conteúdo."

            msg.contains("no space left") || msg.contains("enospc") ->
                DownloadErrorCode.INSUFFICIENT_STORAGE to "Espaço insuficiente no aparelho para salvar o arquivo."

            msg.contains("ffmpeg") || msg.contains("libc++_shared") || msg.contains("cannot link executable") ->
                DownloadErrorCode.PROCESSING_FAILED to "Não foi possível finalizar o processamento da mídia."

            msg.contains("video unavailable") ||
                msg.contains("404") ||
                msg.contains("not found") ||
                msg.contains("removed") ||
                msg.contains("unsupported url") ->
                DownloadErrorCode.CONTENT_UNAVAILABLE to "Não conseguimos acessar esse conteúdo."

            else ->
                DownloadErrorCode.UNKNOWN to "Não conseguimos concluir o download deste link agora."
        }
        return ExtractorException(code, userMessage, throwable)
    }

    private fun classifyFileKind(ext: String, outputFormat: OutputFormat): MediaKind {
        return when {
            outputFormat.isAudioOnly || ext in setOf("mp3", "m4a", "aac", "opus", "ogg", "wav", "flac") -> MediaKind.AUDIO
            ext in setOf("jpg", "jpeg", "png", "webp", "gif") -> MediaKind.IMAGE
            else -> MediaKind.VIDEO
        }
    }

    private fun mimeTypeForExtension(ext: String, kind: MediaKind): String = when (ext) {
        "mp4" -> "video/mp4"
        "webm" -> if (kind == MediaKind.AUDIO) "audio/webm" else "video/webm"
        "mkv" -> "video/x-matroska"
        "m4a" -> "audio/mp4"
        "mp3" -> "audio/mpeg"
        "opus", "ogg" -> "audio/ogg"
        "jpg", "jpeg" -> "image/jpeg"
        "png" -> "image/png"
        "webp" -> "image/webp"
        else -> when (kind) {
            MediaKind.AUDIO -> "audio/*"
            MediaKind.IMAGE -> "image/*"
            else -> "video/*"
        }
    }

    private fun parseSpeedBytesPerSec(line: String): Long? {
        val m = Regex("""at\s+([\d.]+)\s*([KMG]?i?B)/s""", RegexOption.IGNORE_CASE).find(line) ?: return null
        val value = m.groupValues[1].toDoubleOrNull() ?: return null
        val mult = unitMultiplier(m.groupValues[2])
        return (value * mult).toLong()
    }

    private fun parseTotalBytes(line: String): Long? {
        val m = Regex("""of\s+~?\s*([\d.]+)\s*([KMG]?i?B)""", RegexOption.IGNORE_CASE).find(line) ?: return null
        val value = m.groupValues[1].toDoubleOrNull() ?: return null
        val mult = unitMultiplier(m.groupValues[2])
        return (value * mult).toLong()
    }

    private fun unitMultiplier(unit: String): Double = when (unit.uppercase()) {
        "B" -> 1.0
        "KB" -> 1_000.0
        "KIB" -> 1_024.0
        "MB" -> 1_000_000.0
        "MIB" -> 1_048_576.0
        "GB" -> 1_000_000_000.0
        "GIB" -> 1_073_741_824.0
        else -> 1.0
    }
}
