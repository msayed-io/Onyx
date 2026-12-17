package com.example.model

data class OnyxAccount(
    val id: String,
    val issuer: String,
    val accountName: String,
    val secret: String,
    val algorithm: String = "SHA-1",
    val digits: Int = 6,
    val period: Int = 30,
    val addedDate: String = "",
    val type: String = TYPE_TOTP,
    val counter: Long = 0L,
    val customIconPath: String? = null,
    val customIconVersion: Int = 0,
    val brandIconSuppressed: Boolean = false,
    val displayName: String = ""
) {
    val hasCustomPhoto: Boolean
        get() = !customIconPath.isNullOrBlank()

    /** Title shown to the user across Codes, Detail, Search, Trash, and Widgets (falls back to [issuer]). */
    val displayTitle: String
        get() = displayName.trim().ifEmpty { issuer }

    val isHotp: Boolean
        get() = type.equals(TYPE_HOTP, ignoreCase = true)

    val isSteam: Boolean
        get() = type.equals(TYPE_STEAM, ignoreCase = true)

    val isTotp: Boolean
        get() = !isHotp && !isSteam

    val effectiveDigits: Int
        get() = if (isSteam) STEAM_DIGITS else digits

    val effectivePeriod: Int
        get() = if (isSteam) 30 else period

    val badgeLetter: String
        get() = when {
            displayName.trim().isNotEmpty() -> displayName.trim().take(1).uppercase()
            issuer.equals("GitLab", ignoreCase = true) -> "GL"
            issuer.isNotBlank() -> issuer.take(1).uppercase()
            accountName.isNotBlank() -> accountName.take(1).uppercase()
            else -> "A"
        }

    companion object {
        const val TYPE_TOTP = "TOTP"
        const val TYPE_HOTP = "HOTP"
        const val TYPE_STEAM = "STEAM"
        const val STEAM_DIGITS = 5

        fun normalizeType(raw: String?): String = when (raw?.trim()?.uppercase()) {
            TYPE_HOTP -> TYPE_HOTP
            TYPE_STEAM, "STEAM_GUARD", "STEAMGUARD" -> TYPE_STEAM
            else -> TYPE_TOTP
        }
    }
}
