package com.example.crypto

import android.content.Context
import android.net.Uri
import com.example.R
import java.util.Locale

/**
 * Full parser for Key-URI format `otpauth://totp/LABEL?secret=...&issuer=...&algorithm=...&digits=...&period=...`
 * (https://github.com/google/google-authenticator/wiki/Key-Uri-Format).
 *
 * Only TOTP is accepted; HOTP, migration payloads and anything malformed are rejected with a
 * localized error so the UI can show it.
 */
object OtpAuthParser {

    data class Parsed(
        val issuer: String,
        val accountName: String,
        val secret: String,
        val algorithm: String,
        val digits: Int,
        val period: Int
    )

    class ParseException(message: String) : Exception(message)

    fun parse(raw: String, context: Context? = null): Parsed {
        val isArabic = Locale.getDefault().language == "ar"
        val text = raw.trim()
        if (text.startsWith("otpauth-migration://", ignoreCase = true)) {
            throw ParseException(
                context?.getString(R.string.otp_error_migration_qr)
                    ?: if (isArabic) "هذا رمز نقل من Google Authenticator وليس حساباً واحداً. أضف الحساب من رمز QR الخاص بالخدمة نفسها."
                    else "This is a Google Authenticator transfer code, not a single account. Scan the QR code from the service itself."
            )
        }
        if (!text.startsWith("otpauth://", ignoreCase = true)) {
            throw ParseException(
                context?.getString(R.string.otp_error_not_otpauth)
                    ?: if (isArabic) "رمز QR ليس رمز مصادقة (otpauth)" else "QR code is not an authenticator code (otpauth)"
            )
        }
        val uri = Uri.parse(text)
        val type = uri.host?.lowercase()
        when (type) {
            "totp" -> Unit
            "hotp" -> throw ParseException(
                context?.getString(R.string.otp_error_hotp_unsupported)
                    ?: if (isArabic) "رموز HOTP (العدّاد) غير مدعومة، Onyx يدعم TOTP فقط"
                    else "HOTP (counter-based) codes aren't supported; Onyx supports TOTP only"
            )
            else -> {
                val emptyLabel = context?.getString(R.string.otp_error_empty)
                    ?: if (isArabic) "فارغ" else "empty"
                val displayType = type ?: emptyLabel
                throw ParseException(
                    context?.getString(R.string.otp_error_unknown_type, displayType)
                        ?: if (isArabic) "نوع otpauth غير معروف: $displayType" else "Unknown otpauth type: $displayType"
                )
            }
        }

        val secret = uri.getQueryParameter("secret")?.trim().orEmpty()
        if (secret.isEmpty()) {
            throw ParseException(
                context?.getString(R.string.otp_error_missing_secret)
                    ?: if (isArabic) "الرمز لا يحتوي على مفتاح سري (secret)" else "Code does not contain a secret key"
            )
        }
        if (!TotpGenerator.isValidSecret(secret)) {
            throw ParseException(
                context?.getString(R.string.otp_error_invalid_secret)
                    ?: if (isArabic) "المفتاح السري في الرمز ليس Base32 صالحاً" else "Secret key in code is not valid Base32"
            )
        }

        val rawAlgorithm = uri.getQueryParameter("algorithm")
        val algorithm = TotpGenerator.normalizeAlgorithm(rawAlgorithm)
            ?: throw ParseException(
                context?.getString(R.string.otp_error_unsupported_algorithm, rawAlgorithm ?: "")
                    ?: if (isArabic) "خوارزمية غير مدعومة: $rawAlgorithm" else "Unsupported algorithm: $rawAlgorithm"
            )

        val digitsParam = uri.getQueryParameter("digits")
        val digits = if (digitsParam.isNullOrBlank()) 6 else digitsParam.toIntOrNull()
            ?: throw ParseException(
                context?.getString(R.string.otp_error_invalid_digits_param, digitsParam)
                    ?: if (isArabic) "قيمة digits غير صالحة: $digitsParam" else "Invalid digits value: $digitsParam"
            )
        if (digits !in TotpGenerator.SUPPORTED_DIGITS) {
            throw ParseException(
                context?.getString(R.string.otp_error_unsupported_digits, digits)
                    ?: if (isArabic) "عدد الأرقام غير مدعوم: $digits (المدعوم 6 أو 8)" else "Unsupported digit count: $digits (6 or 8 supported)"
            )
        }

        val periodParam = uri.getQueryParameter("period")
        val period = if (periodParam.isNullOrBlank()) 30 else periodParam.toIntOrNull()
            ?: throw ParseException(
                context?.getString(R.string.otp_error_invalid_period_param, periodParam)
                    ?: if (isArabic) "قيمة period غير صالحة: $periodParam" else "Invalid period value: $periodParam"
            )
        if (period <= 0 || period > 3600) {
            throw ParseException(
                context?.getString(R.string.otp_error_invalid_period_range, period)
                    ?: if (isArabic) "الفترة الزمنية غير صالحة: $period ثانية" else "Invalid time period: $period seconds"
            )
        }

        // Label: "Issuer:account" or just "account" (URL-decoded by Uri.path).
        val label = uri.path?.removePrefix("/")?.trim().orEmpty()
        val labelIssuer = if (label.contains(":")) label.substringBefore(":").trim() else ""
        val labelAccount = if (label.contains(":")) label.substringAfter(":").trim() else label
        val issuer = uri.getQueryParameter("issuer")?.trim().takeUnless { it.isNullOrEmpty() } ?: labelIssuer
        if (issuer.isEmpty() && labelAccount.isEmpty()) {
            throw ParseException(
                context?.getString(R.string.otp_error_missing_label)
                    ?: if (isArabic) "الرمز لا يحتوي على اسم الخدمة أو الحساب" else "Code does not contain a service or account name"
            )
        }

        return Parsed(
            issuer = issuer.ifEmpty { labelAccount },
            accountName = labelAccount,
            secret = secret.uppercase().replace(" ", ""),
            algorithm = algorithm,
            digits = digits,
            period = period
        )
    }
}
