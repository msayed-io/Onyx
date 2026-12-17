package com.example.crypto

import android.content.Context
import android.net.Uri
import com.example.R
import com.example.brandicons.BrandIconRegistry
import com.example.model.OnyxAccount
import java.util.Locale

/**
 * Full parser for Key-URI formats:
 *  - `otpauth://totp/LABEL?secret=...&issuer=...&algorithm=...&digits=...&period=...`
 *  - `otpauth://hotp/LABEL?secret=...&counter=...&issuer=...&algorithm=...&digits=...`
 *  - `otpauth://steam/LABEL?secret=...` or `otpauth://totp/...&encoder=steam` / `steam://SECRET`
 */
object OtpAuthParser {

    data class Parsed(
        val issuer: String,
        val accountName: String,
        val secret: String,
        val algorithm: String,
        val digits: Int,
        val period: Int,
        val type: String = OnyxAccount.TYPE_TOTP,
        val counter: Long = 0L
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

        // Direct steam://BASE32SECRET shortcut used by some Steam extractors & exports
        if (text.startsWith("steam://", ignoreCase = true)) {
            val rawSecret = text.substringAfter("://").substringBefore("?").trim()
            if (rawSecret.isEmpty() || !TotpGenerator.isValidSecret(rawSecret)) {
                throw ParseException(
                    context?.getString(R.string.otp_error_invalid_secret)
                        ?: if (isArabic) "المفتاح السري في الرمز ليس Base32 صالحاً" else "Secret key in code is not valid Base32"
                )
            }
            return Parsed(
                issuer = "Steam",
                accountName = "Steam Guard",
                secret = rawSecret.uppercase().replace(" ", ""),
                algorithm = "SHA-1",
                digits = OnyxAccount.STEAM_DIGITS,
                period = 30,
                type = OnyxAccount.TYPE_STEAM,
                counter = 0L
            )
        }

        if (!text.startsWith("otpauth://", ignoreCase = true)) {
            throw ParseException(
                context?.getString(R.string.otp_error_not_otpauth)
                    ?: if (isArabic) "رمز QR ليس رمز مصادقة (otpauth)" else "QR code is not an authenticator code (otpauth)"
            )
        }
        val uri = Uri.parse(text)
        val rawHostType = uri.host?.lowercase()
        val encoderParam = uri.getQueryParameter("encoder")?.lowercase()
        val digitsParam = uri.getQueryParameter("digits")

        val label = uri.path?.removePrefix("/")?.trim().orEmpty()
        val labelIssuer = if (label.contains(":")) label.substringBefore(":").trim() else ""
        val labelAccount = if (label.contains(":")) label.substringAfter(":").trim() else label
        val issuer = uri.getQueryParameter("issuer")?.trim().takeUnless { it.isNullOrEmpty() } ?: labelIssuer

        val isSteamExplicit = rawHostType == "steam" ||
            encoderParam == "steam" ||
            (rawHostType == "totp" && issuer.equals("Steam", ignoreCase = true) && digitsParam == "5")

        val resolvedType = when {
            isSteamExplicit -> OnyxAccount.TYPE_STEAM
            rawHostType == "totp" -> OnyxAccount.TYPE_TOTP
            rawHostType == "hotp" -> OnyxAccount.TYPE_HOTP
            else -> {
                val emptyLabel = context?.getString(R.string.otp_error_empty)
                    ?: if (isArabic) "فارغ" else "empty"
                val displayType = rawHostType ?: emptyLabel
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
        val algorithm = if (resolvedType == OnyxAccount.TYPE_STEAM) {
            "SHA-1"
        } else {
            TotpGenerator.normalizeAlgorithm(rawAlgorithm)
                ?: throw ParseException(
                    context?.getString(R.string.otp_error_unsupported_algorithm, rawAlgorithm ?: "")
                        ?: if (isArabic) "خوارزمية غير مدعومة: $rawAlgorithm" else "Unsupported algorithm: $rawAlgorithm"
                )
        }

        val digits = if (resolvedType == OnyxAccount.TYPE_STEAM) {
            OnyxAccount.STEAM_DIGITS
        } else {
            val parsedDigits = if (digitsParam.isNullOrBlank()) 6 else digitsParam.toIntOrNull()
                ?: throw ParseException(
                    context?.getString(R.string.otp_error_invalid_digits_param, digitsParam)
                        ?: if (isArabic) "قيمة digits غير صالحة: $digitsParam" else "Invalid digits value: $digitsParam"
                )
            if (parsedDigits !in TotpGenerator.SUPPORTED_DIGITS) {
                throw ParseException(
                    context?.getString(R.string.otp_error_unsupported_digits, parsedDigits)
                        ?: if (isArabic) "عدد الأرقام غير مدعوم: $parsedDigits (المدعوم 6 أو 8)" else "Unsupported digit count: $parsedDigits (6 or 8 supported)"
                )
            }
            parsedDigits
        }

        val period = if (resolvedType == OnyxAccount.TYPE_HOTP) {
            30
        } else if (resolvedType == OnyxAccount.TYPE_STEAM) {
            30
        } else {
            val periodParam = uri.getQueryParameter("period")
            val parsedPeriod = if (periodParam.isNullOrBlank()) 30 else periodParam.toIntOrNull()
                ?: throw ParseException(
                    context?.getString(R.string.otp_error_invalid_period_param, periodParam)
                        ?: if (isArabic) "قيمة period غير صالحة: $periodParam" else "Invalid period value: $periodParam"
                )
            if (parsedPeriod <= 0 || parsedPeriod > 3600) {
                throw ParseException(
                    context?.getString(R.string.otp_error_invalid_period_range, parsedPeriod)
                        ?: if (isArabic) "الفترة الزمنية غير صالحة: $parsedPeriod ثانية" else "Invalid time period: $parsedPeriod seconds"
                )
            }
            parsedPeriod
        }

        val counter = if (resolvedType == OnyxAccount.TYPE_HOTP) {
            val counterParam = uri.getQueryParameter("counter")
            val parsedCounter = if (counterParam.isNullOrBlank()) 0L else counterParam.toLongOrNull()
                ?: throw ParseException(
                    if (isArabic) "قيمة العدّاد غير صالحة: $counterParam" else "Invalid counter value: $counterParam"
                )
            if (parsedCounter < 0L) {
                throw ParseException(
                    if (isArabic) "قيمة العدّاد لا يمكن أن تكون سالبة" else "Counter value cannot be negative"
                )
            }
            parsedCounter
        } else {
            0L
        }

        val finalIssuer = issuer.ifEmpty {
            if (resolvedType == OnyxAccount.TYPE_STEAM) {
                "Steam"
            } else {
                BrandIconRegistry.inferIssuerFromAccount(labelAccount)?.displayName ?: labelAccount
            }
        }
        if (finalIssuer.isEmpty() && labelAccount.isEmpty()) {
            throw ParseException(
                context?.getString(R.string.otp_error_missing_label)
                    ?: if (isArabic) "الرمز لا يحتوي على اسم الخدمة أو الحساب" else "Code does not contain a service or account name"
            )
        }

        return Parsed(
            issuer = finalIssuer,
            accountName = labelAccount.ifEmpty { finalIssuer },
            secret = secret.uppercase().replace(" ", ""),
            algorithm = algorithm,
            digits = digits,
            period = period,
            type = resolvedType,
            counter = counter
        )
    }
}
