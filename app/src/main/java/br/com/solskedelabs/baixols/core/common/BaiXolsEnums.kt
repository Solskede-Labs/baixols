package br.com.solskedelabs.baixols.core.common

enum class MediaPlatform(val displayName: String) {
    YOUTUBE("YouTube"),
    INSTAGRAM("Instagram"),
    TIKTOK("TikTok"),
    FACEBOOK("Facebook"),
    OTHER("Outro site");

    companion object {
        fun detectFromHost(host: String): MediaPlatform {
            val h = host.lowercase().removePrefix("www.").removePrefix("m.")
            return when {
                h == "youtube.com" || h.endsWith(".youtube.com") || h == "youtu.be" || h == "youtube-nocookie.com" -> YOUTUBE
                h == "instagram.com" || h.endsWith(".instagram.com") || h == "instagr.am" -> INSTAGRAM
                h == "tiktok.com" || h.endsWith(".tiktok.com") || h == "vm.tiktok.com" || h == "vt.tiktok.com" -> TIKTOK
                h == "facebook.com" || h.endsWith(".facebook.com") || h == "fb.watch" || h == "fb.com" || h.endsWith(".fb.com") -> FACEBOOK
                else -> OTHER
            }
        }
    }
}

enum class ThemeMode(val storageValue: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromStorage(value: String?): ThemeMode =
            entries.firstOrNull { it.storageValue == value } ?: SYSTEM
    }
}

enum class AppLanguage(val tag: String) {
    PT_BR("pt-BR"),
    EN_US("en-US");

    companion object {
        fun fromTag(tag: String?): AppLanguage =
            entries.firstOrNull { it.tag.equals(tag, ignoreCase = true) } ?: PT_BR
    }
}

enum class DefaultQuality(val maxHeight: Int?) {
    BEST(null),
    Q1080(1080),
    Q720(720),
    Q480(480),
    Q360(360);

    companion object {
        fun fromMaxHeight(height: Int?): DefaultQuality =
            entries.firstOrNull { it.maxHeight == height } ?: BEST
    }
}

enum class OutputFormat(val extension: String, val isAudioOnly: Boolean) {
    MP4("mp4", false),
    M4A("m4a", true),
    MP3("mp3", true),
    ORIGINAL("auto", false);

    companion object {
        fun fromExtension(ext: String?): OutputFormat =
            entries.firstOrNull { it.name.equals(ext, ignoreCase = true) || it.extension.equals(ext, ignoreCase = true) } ?: MP4
    }
}
