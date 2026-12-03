package br.com.solskedelabs.baixols.core.network

import br.com.solskedelabs.baixols.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

object AppUpdateChecker {
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS).readTimeout(8, TimeUnit.SECONDS)
        .callTimeout(12, TimeUnit.SECONDS).followRedirects(false).followSslRedirects(false).build()

    suspend fun check(): UpdateCheckResult = withContext(Dispatchers.IO) {
        if (!BuildConfig.APP_UPDATE_CHECK_ENABLED) return@withContext UpdateCheckResult.Disabled
        try {
            client.newCall(Request.Builder().url(BuildConfig.UPDATE_MANIFEST_URL).build()).execute().use { response ->
                if (response.code == 404) return@withContext UpdateCheckResult.Invalid("Canal de atualização ainda não publicado.")
                if (!response.isSuccessful) return@withContext UpdateCheckResult.Invalid("Não foi possível consultar atualizações agora.")
                val body = response.body ?: return@withContext UpdateCheckResult.Invalid("Resposta vazia.")
                val bytes = body.byteStream().use { input ->
                    val out = java.io.ByteArrayOutputStream()
                    val buffer = ByteArray(8192)
                    while (out.size() <= 262144) {
                        val count = input.read(buffer, 0, minOf(buffer.size, 262145 - out.size()))
                        if (count < 0) break
                        out.write(buffer, 0, count)
                    }
                    out.toByteArray()
                }
                if (bytes.size > 262144) return@withContext UpdateCheckResult.Invalid("Manifesto de atualização inválido.")
                UpdateManifestValidator.parseAndValidate(bytes.toString(Charsets.UTF_8))
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            UpdateCheckResult.Invalid("Sem conexão com o canal de atualização. Tente novamente depois.")
        }
    }
}
