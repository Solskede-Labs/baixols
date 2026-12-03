package br.com.solskedelabs.baixols.core.network

import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateManifestValidatorTest {

    private val validSha = "a".repeat(64)

    @Test
    fun `accepts valid official https manifest with newer versionCode`() {
        val json = """
            {
              "versionName": "1.1.0",
              "versionCode": 2,
              "channel": "stable",
              "apkUrl": "https://solskedelabs.com.br/baixols/releases/BaiXols-1.1.0.apk",
              "sha256": "$validSha",
              "sizeBytes": 12345678,
              "changelog": "Melhorias gerais",
              "publishedAt": "2026-12-15T12:00:00Z"
            }
        """.trimIndent()

        val result = UpdateManifestValidator.parseAndValidate(json, currentVersionCode = 1)
        assertTrue(result is UpdateCheckResult.Available)
    }

    @Test
    fun `rejects non-https or untrusted host or bad sha256`() {
        val badHost = """
            {
              "versionName": "1.1.0",
              "versionCode": 2,
              "channel": "stable",
              "apkUrl": "https://evil.example.com/BaiXols.apk",
              "sha256": "$validSha",
              "sizeBytes": 1000,
              "changelog": "x",
              "publishedAt": "2026-12-15"
            }
        """.trimIndent()
        assertTrue(UpdateManifestValidator.parseAndValidate(badHost, 1) is UpdateCheckResult.Invalid)

        val badHttp = badHost.replace("https://evil.example.com", "http://solskedelabs.com.br")
        assertTrue(UpdateManifestValidator.parseAndValidate(badHttp, 1) is UpdateCheckResult.Invalid)

        val badHash = badHost
            .replace("evil.example.com", "solskedelabs.com.br")
            .replace(validSha, "not-a-sha256")
        assertTrue(UpdateManifestValidator.parseAndValidate(badHash, 1) is UpdateCheckResult.Invalid)
    }

    @Test
    fun `returns UpToDate when versionCode is not newer`() {
        val json = """
            {
              "versionName": "1.0.0",
              "versionCode": 1,
              "channel": "stable",
              "apkUrl": "https://solskedelabs.com.br/baixols/releases/BaiXols-1.0.0.apk",
              "sha256": "$validSha",
              "sizeBytes": 1000,
              "changelog": "Inicial",
              "publishedAt": "2026-12-01"
            }
        """.trimIndent()
        assertTrue(UpdateManifestValidator.parseAndValidate(json, currentVersionCode = 1) is UpdateCheckResult.UpToDate)
    }
    @Test
    fun `rejects embedded credentials and nonstandard ports and accepts BOM`() {
        val manifest = """{"versionName":"1.0.1","versionCode":3,"channel":"stable","apkUrl":"https://solskedelabs.com.br/app.apk","sha256":"$validSha","sizeBytes":1000,"changelog":"x","publishedAt":"2026-12-01"}"""
        assertTrue(UpdateManifestValidator.parseAndValidate("\uFEFF" + manifest, 2) is UpdateCheckResult.Available)
        assertTrue(UpdateManifestValidator.parseAndValidate(manifest.replace("https://solskedelabs", "https://user:pass@solskedelabs"), 2) is UpdateCheckResult.Invalid)
        assertTrue(UpdateManifestValidator.parseAndValidate(manifest.replace(".com.br/app", ".com.br:8443/app"), 2) is UpdateCheckResult.Invalid)
    }

}
