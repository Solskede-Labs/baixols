package br.com.solskedelabs.baixols.core.security

import br.com.solskedelabs.baixols.core.common.MediaPlatform
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.net.URI
import java.text.Normalizer

sealed interface UrlValidationResult {
    data class Valid(
        val normalizedUrl: String,
        val host: String,
        val platform: MediaPlatform,
    ) : UrlValidationResult

    data class Invalid(val reason: UrlRejectReason) : UrlValidationResult
}

enum class UrlRejectReason {
    EMPTY,
    NO_URL_FOUND,
    UNSUPPORTED_SCHEME,
    INSECURE_HTTP_NOT_ALLOWED,
    EMBEDDED_CREDENTIALS,
    INVALID_HOST,
    PRIVATE_OR_LOCAL_ADDRESS,
    MALFORMED,
}

object UrlSecurityValidator {

    private const val MAX_INPUT_LENGTH = 4096
    private const val MAX_URL_LENGTH = 2048

    private val urlExtractRegex = Regex(
        pattern = """(https?://[^\s<>"'\]\)]+)""",
        options = setOf(RegexOption.IGNORE_CASE),
    )

    private val blockedHostnames = setOf(
        "localhost",
        "localhost.localdomain",
        "ip6-localhost",
        "ip6-loopback",
        "metadata.google.internal",
        "metadata",
    )

    private val blockedSuffixes = listOf(
        ".local",
        ".internal",
        ".localhost",
        ".home.arpa",
        ".lan",
        ".intranet",
        ".corp",
    )

    fun extractFirstUrlFromText(rawText: String?): String? {
        if (rawText.isNullOrBlank()) return null
        val bounded = rawText.trim().take(MAX_INPUT_LENGTH)
        val match = urlExtractRegex.find(bounded) ?: return null
        return match.value.trimEnd('.', ',', ';', ')', ']', '!', '?')
    }

    fun validate(rawInput: String?, allowHttpFallback: Boolean = false): UrlValidationResult {
        if (rawInput.isNullOrBlank()) return UrlValidationResult.Invalid(UrlRejectReason.EMPTY)
        val trimmed = rawInput.trim()
        if (trimmed.length > MAX_INPUT_LENGTH) {
            return UrlValidationResult.Invalid(UrlRejectReason.MALFORMED)
        }

        val schemePrefix = Regex("""^([a-zA-Z][a-zA-Z0-9+.-]*):""").find(trimmed)?.groupValues?.get(1)?.lowercase()
        val candidate = when {
            trimmed.contains("://") -> trimmed
            schemePrefix != null -> return UrlValidationResult.Invalid(UrlRejectReason.UNSUPPORTED_SCHEME)
            else -> extractFirstUrlFromText(trimmed)
                ?: return UrlValidationResult.Invalid(UrlRejectReason.NO_URL_FOUND)
        }

        if (candidate.length > MAX_URL_LENGTH) {
            return UrlValidationResult.Invalid(UrlRejectReason.MALFORMED)
        }

        val uri = try {
            URI(candidate)
        } catch (_: Exception) {
            return UrlValidationResult.Invalid(UrlRejectReason.MALFORMED)
        }

        val scheme = uri.scheme?.lowercase()
            ?: return UrlValidationResult.Invalid(UrlRejectReason.UNSUPPORTED_SCHEME)

        if (scheme != "https" && !(allowHttpFallback && scheme == "http")) {
            return if (scheme == "http") {
                UrlValidationResult.Invalid(UrlRejectReason.INSECURE_HTTP_NOT_ALLOWED)
            } else {
                UrlValidationResult.Invalid(UrlRejectReason.UNSUPPORTED_SCHEME)
            }
        }

        if (!uri.rawUserInfo.isNullOrEmpty() || candidate.substringAfter("://").substringBefore('/').contains('@')) {
            return UrlValidationResult.Invalid(UrlRejectReason.EMBEDDED_CREDENTIALS)
        }

        val host = uri.host?.lowercase()?.trimEnd('.')
            ?: return UrlValidationResult.Invalid(UrlRejectReason.INVALID_HOST)

        if (host.isBlank() || !host.contains('.')) {
            return if (host in blockedHostnames || isIpLiteral(host)) {
                UrlValidationResult.Invalid(UrlRejectReason.PRIVATE_OR_LOCAL_ADDRESS)
            } else {
                UrlValidationResult.Invalid(UrlRejectReason.INVALID_HOST)
            }
        }

        if (isBlockedHostNameOrLiteral(host)) {
            return UrlValidationResult.Invalid(UrlRejectReason.PRIVATE_OR_LOCAL_ADDRESS)
        }

        val port = uri.port
        if (port != -1 && port !in listOf(80, 443)) {
            return UrlValidationResult.Invalid(UrlRejectReason.INVALID_HOST)
        }

        return UrlValidationResult.Valid(
            normalizedUrl = uri.toASCIIString(),
            host = host,
            platform = MediaPlatform.detectFromHost(host),
        )
    }

    fun validateDnsResolution(host: String): Boolean {
        if (isBlockedHostNameOrLiteral(host)) return false
        return try {
            val addresses = InetAddress.getAllByName(host)
            addresses.isNotEmpty() && addresses.none { isDisallowedAddress(it) }
        } catch (_: Exception) {
            // Do not crash on offline DNS checks; extractor will surface network error cleanly.
            true
        }
    }

    fun isBlockedHostNameOrLiteral(rawHost: String): Boolean {
        val host = rawHost.lowercase().removeSurrounding("[", "]").trimEnd('.')
        if (host in blockedHostnames) return true
        if (blockedSuffixes.any { host.endsWith(it) }) return true
        if (isIpLiteral(host)) {
            return try {
                val addr = InetAddress.getByName(host)
                isDisallowedAddress(addr)
            } catch (_: Exception) {
                true
            }
        }
        return false
    }

    private fun isIpLiteral(host: String): Boolean {
        val clean = host.removeSurrounding("[", "]")
        val ipv4 = Regex("""^\d{1,3}(\.\d{1,3}){3}$""")
        return ipv4.matches(clean) || clean.contains(':')
    }

    fun isDisallowedAddress(address: InetAddress): Boolean {
        if (address.isAnyLocalAddress ||
            address.isLoopbackAddress ||
            address.isLinkLocalAddress ||
            address.isSiteLocalAddress ||
            address.isMulticastAddress
        ) {
            return true
        }
        val bytes = address.address
        return when (address) {
            is Inet4Address -> isDisallowedIpv4(bytes)
            is Inet6Address -> isDisallowedIpv6(bytes)
            else -> true
        }
    }

    private fun isDisallowedIpv4(b: ByteArray): Boolean {
        if (b.size != 4) return true
        val o0 = b[0].toInt() and 0xFF
        val o1 = b[1].toInt() and 0xFF
        return when {
            o0 == 0 -> true // 0.0.0.0/8
            o0 == 10 -> true // 10.0.0.0/8
            o0 == 100 && o1 in 64..127 -> true // CGNAT 100.64.0.0/10
            o0 == 127 -> true // 127.0.0.0/8
            o0 == 169 && o1 == 254 -> true // Link-local / Cloud metadata 169.254.0.0/16
            o0 == 172 && o1 in 16..31 -> true // 172.16.0.0/12
            o0 == 192 && o1 == 0 && (b[2].toInt() and 0xFF) == 0 -> true // 192.0.0.0/24
            o0 == 192 && o1 == 168 -> true // 192.168.0.0/16
            o0 == 198 && o1 in 18..19 -> true // Benchmark 198.18.0.0/15
            o0 >= 224 -> true // Multicast / reserved
            else -> false
        }
    }

    private fun isDisallowedIpv6(b: ByteArray): Boolean {
        if (b.size != 16) return true
        val b0 = b[0].toInt() and 0xFF
        // fc00::/7 Unique Local Addresses
        if ((b0 and 0xFE) == 0xFC) return true
        // fe80::/10 Link-local
        if (b0 == 0xFE && ((b[1].toInt() and 0xC0) == 0x80)) return true
        // ::ffff:0:0/96 IPv4-mapped IPv6
        val isIpv4Mapped = (0..9).all { b[it] == 0.toByte() } &&
            b[10] == 0xFF.toByte() && b[11] == 0xFF.toByte()
        if (isIpv4Mapped) {
            return isDisallowedIpv4(b.copyOfRange(12, 16))
        }
        return false
    }

    fun sanitizeFileName(raw: String?, fallback: String = "baixols_midia", maxLength: Int = 96): String {
        if (raw.isNullOrBlank()) return fallback
        val normalized = Normalizer.normalize(raw, Normalizer.Form.NFC)
        val cleaned = normalized
            .replace(Regex("[\\u0000-\\u001F\\u007F]"), "")
            .replace(Regex("""[\\/:*?"<>|]"""), "_")
            .replace("..", "_")
            .replace(Regex("\\s+"), " ")
            .trim()
            .trim('.')
            .take(maxLength)
            .trim()
            .trim('.')

        if (cleaned.isBlank() || cleaned.trim('_', '.').isBlank()) return fallback
        val reserved = setOf("CON", "PRN", "AUX", "NUL", "COM1", "LPT1")
        return if (cleaned.uppercase() in reserved) "${cleaned}_file" else cleaned
    }
}
