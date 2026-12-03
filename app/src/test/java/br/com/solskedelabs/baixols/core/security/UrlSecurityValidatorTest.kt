package br.com.solskedelabs.baixols.core.security

import br.com.solskedelabs.baixols.core.common.MediaPlatform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlSecurityValidatorTest {

    @Test
    fun `validates supported platform URLs and detects platform`() {
        val cases = listOf(
            "https://www.youtube.com/watch?v=YE7VzlLtp-4" to MediaPlatform.YOUTUBE,
            "https://youtu.be/YE7VzlLtp-4" to MediaPlatform.YOUTUBE,
            "https://www.instagram.com/reel/ABC123/?igsh=xyz" to MediaPlatform.INSTAGRAM,
            "https://vm.tiktok.com/ZM123456/" to MediaPlatform.TIKTOK,
            "https://www.facebook.com/reel/1234567890" to MediaPlatform.FACEBOOK,
            "https://fb.watch/abcd1234/" to MediaPlatform.FACEBOOK,
            "https://vimeo.com/123456789" to MediaPlatform.OTHER,
        )
        cases.forEach { (url, expected) ->
            val res = UrlSecurityValidator.validate(url)
            assertTrue("Expected Valid for $url", res is UrlValidationResult.Valid)
            assertEquals(expected, (res as UrlValidationResult.Valid).platform)
        }
    }

    @Test
    fun `extracts URL cleanly from shared social text`() {
        val shared = "Olha que vídeo incrível! https://www.instagram.com/reel/C9xyz123/?igsh=abc123 confira!"
        val extracted = UrlSecurityValidator.extractFirstUrlFromText(shared)
        assertEquals("https://www.instagram.com/reel/C9xyz123/?igsh=abc123", extracted)
        assertNull(UrlSecurityValidator.extractFirstUrlFromText("texto sem nenhum link"))
    }

    @Test
    fun `rejects dangerous schemes embedded credentials and private addresses`() {
        val adversarial = listOf(
            "" to UrlRejectReason.EMPTY,
            "   " to UrlRejectReason.EMPTY,
            "file:///etc/passwd" to UrlRejectReason.UNSUPPORTED_SCHEME,
            "javascript:alert(1)" to UrlRejectReason.UNSUPPORTED_SCHEME,
            "data:text/html,<script>alert(1)</script>" to UrlRejectReason.UNSUPPORTED_SCHEME,
            "ftp://example.com/video.mp4" to UrlRejectReason.UNSUPPORTED_SCHEME,
            "http://www.youtube.com/watch?v=123" to UrlRejectReason.INSECURE_HTTP_NOT_ALLOWED,
            "https://user:secret@www.youtube.com/watch?v=123" to UrlRejectReason.EMBEDDED_CREDENTIALS,
            "https://localhost/video.mp4" to UrlRejectReason.PRIVATE_OR_LOCAL_ADDRESS,
            "https://127.0.0.1/video.mp4" to UrlRejectReason.PRIVATE_OR_LOCAL_ADDRESS,
            "https://10.0.0.5/media.mp4" to UrlRejectReason.PRIVATE_OR_LOCAL_ADDRESS,
            "https://192.168.1.10/media.mp4" to UrlRejectReason.PRIVATE_OR_LOCAL_ADDRESS,
            "https://172.16.5.2/media.mp4" to UrlRejectReason.PRIVATE_OR_LOCAL_ADDRESS,
            "https://169.254.169.254/latest/meta-data/" to UrlRejectReason.PRIVATE_OR_LOCAL_ADDRESS,
            "https://[::1]/media.mp4" to UrlRejectReason.PRIVATE_OR_LOCAL_ADDRESS,
            "https://[fe80::1]/media.mp4" to UrlRejectReason.PRIVATE_OR_LOCAL_ADDRESS,
            "https://[fc00::1]/media.mp4" to UrlRejectReason.PRIVATE_OR_LOCAL_ADDRESS,
            "https://[::ffff:127.0.0.1]/media.mp4" to UrlRejectReason.PRIVATE_OR_LOCAL_ADDRESS,
            "https://printer.local/video.mp4" to UrlRejectReason.PRIVATE_OR_LOCAL_ADDRESS,
            "https://metadata.google.internal/computeMetadata/v1/" to UrlRejectReason.PRIVATE_OR_LOCAL_ADDRESS,
            "https://example.com:8443/video.mp4" to UrlRejectReason.INVALID_HOST,
        )
        adversarial.forEach { (input, expectedReason) ->
            val res = UrlSecurityValidator.validate(input)
            assertTrue("Expected Invalid for $input", res is UrlValidationResult.Invalid)
            assertEquals("Wrong reason for $input", expectedReason, (res as UrlValidationResult.Invalid).reason)
        }
    }

    @Test
    fun `rejects oversized input`() {
        val huge = "https://example.com/" + "a".repeat(5000)
        val res = UrlSecurityValidator.validate(huge)
        assertTrue(res is UrlValidationResult.Invalid)
    }

    @Test
    fun `sanitizes filenames against path traversal and control characters`() {
        assertEquals("____etc_passwd", UrlSecurityValidator.sanitizeFileName("../../etc/passwd"))
        assertFalse(UrlSecurityValidator.sanitizeFileName("..").contains(".."))
        assertEquals("baixols_midia", UrlSecurityValidator.sanitizeFileName("..."))
        assertEquals("baixols_midia", UrlSecurityValidator.sanitizeFileName("\u0000\n\r"))
        assertEquals("CON_file", UrlSecurityValidator.sanitizeFileName("CON"))
        assertEquals("Música Brasileira_ 2026", UrlSecurityValidator.sanitizeFileName("Música Brasileira: 2026"))
    }

    @Test
    fun `redacts sensitive tokens and credentials in logs`() {
        val raw = "GET https://alice:pass123@api.example.com/v?token=secretABC&sig=xyz999 contact user@example.com Bearer tok_12345"
        val redacted = LogRedactor.redact(raw)
        assertFalse(redacted.contains("pass123"))
        assertFalse(redacted.contains("secretABC"))
        assertFalse(redacted.contains("xyz999"))
        assertFalse(redacted.contains("user@example.com"))
        assertFalse(redacted.contains("tok_12345"))
    }
}
