package com.speedrunmobile.core.common

object InputValidation {
    private val apiKeyRegex = Regex("^[A-Za-z0-9]{8,250}$")

    /** speedrun.com API keys are alphanumeric; docs recommend allowing up to 250 chars. */
    fun isValidApiKey(key: String): Boolean = apiKeyRegex.matches(key.trim())

    /** Search queries are trimmed and limited to keep URLs sane. */
    fun sanitizeQuery(query: String, maxLength: Int = 100): String =
        query.trim().replace(Regex("\\s+"), " ").take(maxLength)

    fun sanitizeName(name: String, maxLength: Int = 80): String =
        name.replace(Regex("[\\p{Cntrl}]"), "").trim().take(maxLength)
}
