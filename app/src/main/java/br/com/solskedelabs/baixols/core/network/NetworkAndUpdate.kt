package br.com.solskedelabs.baixols.core.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import br.com.solskedelabs.baixols.BuildConfig
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

class NetworkStatusMonitor(private val context: Context) {

    fun isOnline(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    fun isUnmeteredWifi(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ||
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }
}

@Serializable
data class ReleaseUpdateManifest(
    val versionName: String,
    val versionCode: Int,
    val channel: String,
    val apkUrl: String,
    val sha256: String,
    val sizeBytes: Long,
    val changelog: String,
    val publishedAt: String,
    val minSupportedVersionCode: Int = 1,
)

sealed interface UpdateCheckResult {
    data object Disabled : UpdateCheckResult
    data object UpToDate : UpdateCheckResult
    data class Available(val manifest: ReleaseUpdateManifest) : UpdateCheckResult
    data class Invalid(val reason: String) : UpdateCheckResult
}

object UpdateManifestValidator {
    private val json = Json { ignoreUnknownKeys = true }
    private val sha256Regex = Regex("^[a-fA-F0-9]{64}$")
    private const val ALLOWED_HOST = "solskedelabs.com.br"

    fun parseAndValidate(
        rawJson: String,
        currentVersionCode: Int = BuildConfig.VERSION_CODE,
    ): UpdateCheckResult {
        val manifest = try {
            json.decodeFromString<ReleaseUpdateManifest>(rawJson.removePrefix("\uFEFF"))
        } catch (e: Exception) {
            return UpdateCheckResult.Invalid("Manifesto JSON inválido")
        }

        val apkUri = runCatching { java.net.URI(manifest.apkUrl) }.getOrNull()
            ?: return UpdateCheckResult.Invalid("URL do APK inválida")

        if (!apkUri.scheme.equals("https", ignoreCase = true) || apkUri.rawUserInfo != null || (apkUri.port != -1 && apkUri.port != 443)) {
            return UpdateCheckResult.Invalid("URL do APK deve usar HTTPS")
        }
        val host = apkUri.host?.lowercase() ?: ""
        if (host != ALLOWED_HOST && !host.endsWith(".$ALLOWED_HOST")) {
            return UpdateCheckResult.Invalid("Origem do APK não autorizada: $host")
        }
        if (!sha256Regex.matches(manifest.sha256)) {
            return UpdateCheckResult.Invalid("Hash SHA-256 inválido no manifesto")
        }
        if (manifest.sizeBytes <= 0L) {
            return UpdateCheckResult.Invalid("Tamanho de APK inválido")
        }
        if (manifest.versionCode <= currentVersionCode) {
            return UpdateCheckResult.UpToDate
        }
        return UpdateCheckResult.Available(manifest)
    }
}
