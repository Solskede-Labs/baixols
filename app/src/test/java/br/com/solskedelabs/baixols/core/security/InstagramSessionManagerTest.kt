package br.com.solskedelabs.baixols.core.security

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import br.com.solskedelabs.baixols.data.extractor.YtDlpExtractor
import com.yausername.youtubedl_android.YoutubeDLRequest
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class InstagramSessionManagerTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val session = InstagramSessionManager(context)

    @Test fun loginRejectsSpoofedHostsSchemesAndCredentials() {
        assertTrue(session.isAllowedLoginNavigationUrl("https://www.instagram.com/accounts/login/"))
        listOf("http://instagram.com", "https://instagram.com.evil.test", "https://evil.test/instagram.com",
            "javascript:alert(1)", "https://user@instagram.com", "https://instagram.com:8443").forEach {
            assertFalse(it, session.isAllowedLoginNavigationUrl(it))
        }
    }

    @Test fun cookieExportRequiresSessionAndRejectsLineInjection() {
        assertNull(InstagramSessionManager.buildNetscapeCookiesContent("csrftoken=abc"))
        assertNull(InstagramSessionManager.buildNetscapeCookiesContent("sessionid=bad\nrow"))
        val text = InstagramSessionManager.buildNetscapeCookiesContent("sessionid=demo; csrftoken=token")!!
        assertTrue(text.contains(".instagram.com\tTRUE\t/\tTRUE"))
        assertEquals(2, text.lineSequence().count { it.startsWith(".instagram.com\t") })
    }

    @Test fun cookiesNeverAttachToOtherPlatforms() {
        try {
            assertTrue(session.saveFromWebViewCookieHeader("sessionid=test-only"))
            val extractor = YtDlpExtractor(context, session)
            listOf("https://www.youtube.com/watch?v=123", "https://www.facebook.com/watch/?v=123",
                "https://www.tiktok.com/@test/video/123", "https://instagram.com.evil.test/post").forEach {
                val request = YoutubeDLRequest(it)
                extractor.addInstagramCookies(request, it)
                assertFalse(request.buildCommand().contains("--cookies"))
            }
            val request = YoutubeDLRequest("https://www.instagram.com/p/example/")
            extractor.addInstagramCookies(request, "https://www.instagram.com/p/example/")
            assertTrue(request.buildCommand().contains("--cookies"))
        } finally { session.clearSession() }
        assertNull(session.getCookiesFileIfActive())
        assertFalse(session.isConnected.value)
    }

    @Test fun sessionSecretsAreRedacted() {
        val redacted = LogRedactor.redact("sessionid=secret; csrftoken=csrf; .instagram.com\tTRUE\t/\tTRUE\t0\tsessionid\tprivate")
        listOf("secret", "csrf;", "private").forEach { assertFalse(redacted.contains(it)) }
    }
}
