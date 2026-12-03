package br.com.solskedelabs.baixols.core.security

import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebStorage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.net.URI

/**
 * Gerencia cookies opcionais de sessão do Instagram exclusivamente no armazenamento privado do aparelho.
 *
 * Garantias de segurança e privacidade:
 * - O BaiXols nunca solicita, lê ou armazena senha do usuário; a autenticação ocorre diretamente
 *   na página oficial HTTPS do Instagram em um WebView isolado do próprio aplicativo.
 * - Os cookies são gravados apenas em noBackupFilesDir (excluído de backups) com permissão privada 0600.
 * - O arquivo de cookies é utilizado exclusivamente para URLs da plataforma INSTAGRAM.
 */
class InstagramSessionManager(private val appContext: Context) {

    private val sessionDir: File by lazy {
        File(appContext.noBackupFilesDir, "session").apply {
            if (!exists()) mkdirs()
        }
    }

    private val cookiesFile: File by lazy {
        File(sessionDir, "instagram_cookies.txt")
    }

    private val _isConnected = MutableStateFlow(checkFileHasSession(cookiesFile))
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    fun getCookiesFileIfActive(): File? {
        val f = cookiesFile
        return if (f.exists() && f.length() > 0L && checkFileHasSession(f)) f else null
    }

    fun isAllowedLoginNavigationUrl(rawUrl: String?): Boolean {
        if (rawUrl.isNullOrBlank()) return false
        val uri = runCatching { URI(rawUrl) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        if (uri.rawUserInfo != null || (uri.port != -1 && uri.port != 443)) return false
        val host = uri.host?.lowercase()?.trimEnd('.') ?: return false
        return ALLOWED_LOGIN_HOSTS.any { allowed ->
            host == allowed || host.endsWith(".$allowed")
        }
    }

    fun saveFromWebViewCookieHeader(rawCookieHeader: String?): Boolean {
        val netscapeContent = buildNetscapeCookiesContent(rawCookieHeader) ?: return false
        writePrivateCookieFile(netscapeContent)
        val active = checkFileHasSession(cookiesFile)
        _isConnected.value = active
        return active
    }

    fun syncFromSystemCookieManager(): Boolean {
        val manager = runCatching { CookieManager.getInstance() }.getOrNull() ?: return false
        manager.flush()
        val combined = listOfNotNull(
            manager.getCookie("https://www.instagram.com"),
            manager.getCookie("https://instagram.com"),
        ).joinToString("; ")
        return saveFromWebViewCookieHeader(combined)
    }

    fun clearSession() {
        runCatching {
            if (cookiesFile.exists()) {
                // Overwrite before deleting to avoid stale plaintext remnants
                cookiesFile.writeText("")
                cookiesFile.delete()
            }
        }
        runCatching {
            val manager = CookieManager.getInstance()
            manager.removeAllCookies(null)
            manager.flush()
        }
        runCatching {
            WebStorage.getInstance().deleteAllData()
        }
        _isConnected.value = false
    }

    private fun writePrivateCookieFile(content: String) {
        if (!sessionDir.exists()) sessionDir.mkdirs()
        val tmp = File(sessionDir, "instagram_cookies.tmp")
        tmp.writeText(content, Charsets.UTF_8)
        tmp.setReadable(false, false)
        tmp.setReadable(true, true)
        tmp.setWritable(false, false)
        tmp.setWritable(true, true)
        if (cookiesFile.exists()) cookiesFile.delete()
        if (!tmp.renameTo(cookiesFile)) {
            tmp.copyTo(cookiesFile, overwrite = true)
            tmp.delete()
        }
        cookiesFile.setReadable(false, false)
        cookiesFile.setReadable(true, true)
        cookiesFile.setWritable(false, false)
        cookiesFile.setWritable(true, true)
    }

    companion object {
        private val ALLOWED_LOGIN_HOSTS = setOf(
            "instagram.com",
            "facebook.com",
        )

        private val SAFE_COOKIE_NAME = Regex("^[A-Za-z0-9_.-]{1,128}$")

        fun buildNetscapeCookiesContent(rawCookieHeader: String?): String? {
            if (rawCookieHeader.isNullOrBlank()) return null
            val parsed = linkedMapOf<String, String>()
            rawCookieHeader.split(';').forEach { pair ->
                val idx = pair.indexOf('=')
                if (idx <= 0) return@forEach
                val name = pair.substring(0, idx).trim()
                val value = pair.substring(idx + 1).trim()
                if (!SAFE_COOKIE_NAME.matches(name)) return@forEach
                if (value.isEmpty() || value.any { it == '\n' || it == '\r' || it == '\t' || it == '\u0000' }) {
                    return@forEach
                }
                parsed[name] = value
            }

            if (!parsed.containsKey("sessionid")) return null

            val expiryEpoch = (System.currentTimeMillis() / 1000L) + 60L * 60L * 24L * 90L
            return buildString {
                appendLine("# Netscape HTTP Cookie File")
                appendLine("# BaiXols local-only Instagram session")
                parsed.forEach { (name, value) ->
                    appendLine(".instagram.com\tTRUE\t/\tTRUE\t$expiryEpoch\t$name\t$value")
                }
            }
        }

        private fun checkFileHasSession(file: File): Boolean {
            if (!file.exists() || file.length() == 0L) return false
            return runCatching {
                file.readLines().any { line ->
                    !line.startsWith("#") && line.contains("\tsessionid\t")
                }
            }.getOrDefault(false)
        }
    }
}
