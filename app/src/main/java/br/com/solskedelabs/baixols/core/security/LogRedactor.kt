package br.com.solskedelabs.baixols.core.security

object LogRedactor {
    private val sensitiveQueryParams = Regex(
        pattern = """([?&](?:token|access_token|auth|signature|sig|key|api_key|cookie|cookies|session|sessionid|csrftoken|ds_user_id|sid|password|pass|secret|x-amz-signature)=)([^&\s]+)""",
        options = setOf(RegexOption.IGNORE_CASE),
    )

    private val embeddedCreds = Regex("""(https?://)([^/@\s]+@)""", RegexOption.IGNORE_CASE)
    private val emailRegex = Regex("""[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}""")
    private val bearerRegex = Regex("""(Bearer\s+)[A-Za-z0-9._\-]+""", RegexOption.IGNORE_CASE)

    fun redact(raw: String): String {
        return raw
            .replace(Regex("""(?i)((?:sessionid|csrftoken|ds_user_id)\s*[=\t]\s*)[^;\s]+"""), "$1[REDACTED]")
            .replace(embeddedCreds, "$1[REDACTED]@")
            .replace(sensitiveQueryParams, "$1[REDACTED]")
            .replace(bearerRegex, "$1[REDACTED]")
            .replace(emailRegex, "[EMAIL_REDACTED]")
    }
}
