package com.example.crypto

import android.net.Uri
import com.example.model.OnyxAccount

/**
 * Builds standard Key-URI `otpauth://totp/...` and `otpauth://hotp/...` strings for single-account
 * QR export so any authenticator app (Onyx, Google, Microsoft, Aegis, 2FAS, Ente) can scan it.
 */
object OtpAuthUriBuilder {

    fun build(account: OnyxAccount): String {
        val issuer = account.issuer.trim()
        val accountName = account.accountName.trim()
        val label = when {
            issuer.isNotBlank() && accountName.isNotBlank() -> "$issuer:$accountName"
            issuer.isNotBlank() -> issuer
            else -> accountName
        }
        val normalizedSecret = account.secret.trim().uppercase().replace(" ", "").replace("-", "")
        val algorithmParam = when (TotpGenerator.normalizeAlgorithm(account.algorithm)) {
            "SHA-256" -> "SHA256"
            "SHA-512" -> "SHA512"
            else -> "SHA1"
        }

        val authority = if (account.isHotp) "hotp" else "totp"

        return Uri.Builder()
            .scheme("otpauth")
            .authority(authority)
            .appendPath(label)
            .appendQueryParameter("secret", normalizedSecret)
            .apply {
                if (issuer.isNotBlank()) {
                    appendQueryParameter("issuer", issuer)
                }
                appendQueryParameter("algorithm", algorithmParam)
                when {
                    account.isSteam -> {
                        appendQueryParameter("digits", OnyxAccount.STEAM_DIGITS.toString())
                        appendQueryParameter("period", "30")
                        appendQueryParameter("encoder", "steam")
                    }
                    account.isHotp -> {
                        appendQueryParameter("digits", account.digits.toString())
                        appendQueryParameter("counter", account.counter.toString())
                    }
                    else -> {
                        appendQueryParameter("digits", account.digits.toString())
                        appendQueryParameter("period", account.period.toString())
                    }
                }
            }
            .build()
            .toString()
    }
}
