package com.example.crypto

import com.example.model.OnyxAccount
import java.nio.ByteBuffer
import java.util.Locale
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlin.math.pow

/**
 * RFC 6238 (TOTP), RFC 4226 (HOTP), and Steam Guard code generator.
 * No silent fallbacks: an invalid secret or parameter produces [TotpException] / `null`.
 */
object TotpGenerator {

    private const val BASE32_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"
    private const val STEAM_CHARS = "23456789BCDFGHJKMNPQRTVWXY"
    val SUPPORTED_ALGORITHMS = listOf("SHA-1", "SHA-256", "SHA-512")
    val SUPPORTED_DIGITS = listOf(6, 8)

    class TotpException(message: String) : Exception(message)

    private fun msg(ar: String, en: String): String =
        if (Locale.getDefault().language == "ar") ar else en

    /** Strict Base32 (RFC 4648) decode: whitespace/dashes ignored, any other foreign char is an error. */
    fun decodeBase32(base32: String): ByteArray {
        val sanitized = base32.trim().uppercase().replace(" ", "").replace("-", "").trimEnd('=')
        if (sanitized.isEmpty()) throw TotpException(msg("المفتاح السري فارغ", "Secret key is empty"))
        val bytes = ArrayList<Byte>(sanitized.length * 5 / 8)
        var buffer = 0
        var bitsLeft = 0
        for (c in sanitized) {
            val charIndex = BASE32_CHARS.indexOf(c)
            if (charIndex < 0) {
                throw TotpException(
                    msg(
                        "المفتاح السري يحتوي على حرف غير صالح: '$c'",
                        "Secret key contains an invalid character: '$c'"
                    )
                )
            }
            buffer = (buffer shl 5) or charIndex
            bitsLeft += 5
            if (bitsLeft >= 8) {
                bytes.add(((buffer shr (bitsLeft - 8)) and 0xFF).toByte())
                bitsLeft -= 8
            }
        }
        if (bytes.isEmpty()) throw TotpException(msg("المفتاح السري قصير جداً", "Secret key is too short"))
        return bytes.toByteArray()
    }

    /** True when [secret] decodes to at least one byte of key material. */
    fun isValidSecret(secret: String): Boolean = runCatching { decodeBase32(secret) }.isSuccess

    /** Canonical algorithm name ("SHA-1"/"SHA-256"/"SHA-512") or null if unsupported. */
    fun normalizeAlgorithm(raw: String?): String? = when (raw?.uppercase()?.replace("-", "")?.replace("_", "")) {
        null, "", "SHA1" -> "SHA-1"
        "SHA256" -> "SHA-256"
        "SHA512" -> "SHA-512"
        else -> null
    }

    /** Computes raw 31-bit dynamically truncated integer per RFC 4226 §5.3. */
    private fun computeTruncatedHmac(
        secretBase32: String,
        movingFactor: Long,
        algorithm: String = "SHA-1"
    ): Int {
        val macAlgorithm = when (normalizeAlgorithm(algorithm)) {
            "SHA-256" -> "HmacSHA256"
            "SHA-512" -> "HmacSHA512"
            "SHA-1" -> "HmacSHA1"
            else -> throw TotpException(msg("خوارزمية غير مدعومة: $algorithm", "Unsupported algorithm: $algorithm"))
        }
        val keyBytes = decodeBase32(secretBase32)
        val counterBytes = ByteBuffer.allocate(8).putLong(movingFactor).array()
        val hash = try {
            Mac.getInstance(macAlgorithm).apply { init(SecretKeySpec(keyBytes, macAlgorithm)) }.doFinal(counterBytes)
        } catch (e: Exception) {
            throw TotpException(msg("فشل حساب HMAC: ${e.message}", "HMAC calculation failed: ${e.message}"))
        }
        val offset = hash[hash.size - 1].toInt() and 0x0F
        return ((hash[offset].toInt() and 0x7F) shl 24) or
            ((hash[offset + 1].toInt() and 0xFF) shl 16) or
            ((hash[offset + 2].toInt() and 0xFF) shl 8) or
            (hash[offset + 3].toInt() and 0xFF)
    }

    /** RFC 4226 HOTP generator. */
    fun generateHotp(
        secretBase32: String,
        counter: Long,
        digits: Int = 6,
        algorithm: String = "SHA-1"
    ): String {
        if (counter < 0L) throw TotpException(msg("قيمة العدّاد غير صالحة: $counter", "Invalid counter: $counter"))
        if (digits !in SUPPORTED_DIGITS) throw TotpException(msg("عدد أرقام غير مدعوم: $digits", "Unsupported digit count: $digits"))
        val binary = computeTruncatedHmac(secretBase32, counter, algorithm)
        val otp = binary % 10.0.pow(digits).toInt()
        return otp.toString().padStart(digits, '0')
    }

    /** RFC 6238 TOTP generator. */
    fun generateTotp(
        secretBase32: String,
        timeSeconds: Long = System.currentTimeMillis() / 1000L,
        period: Int = 30,
        digits: Int = 6,
        algorithm: String = "SHA-1"
    ): String {
        if (period <= 0) throw TotpException(msg("فترة غير صالحة: $period", "Invalid period: $period"))
        val timeStep = Math.floorDiv(timeSeconds, period.toLong())
        return generateHotp(secretBase32, timeStep, digits, algorithm)
    }

    /** Steam Guard 5-character alphanumeric TOTP (HmacSHA1, 30s period, 26-char Steam alphabet). */
    fun generateSteam(
        secretBase32: String,
        timeSeconds: Long = System.currentTimeMillis() / 1000L
    ): String {
        val timeStep = Math.floorDiv(timeSeconds, 30L)
        var codeInt = computeTruncatedHmac(secretBase32, timeStep, "SHA-1").toLong() and 0x7FFFFFFFL
        val sb = StringBuilder(OnyxAccount.STEAM_DIGITS)
        repeat(OnyxAccount.STEAM_DIGITS) {
            sb.append(STEAM_CHARS[(codeInt % STEAM_CHARS.length).toInt()])
            codeInt /= STEAM_CHARS.length
        }
        return sb.toString()
    }

    /** Null-returning TOTP variant for UI code paths. */
    fun generateTotpOrNull(
        secretBase32: String,
        timeSeconds: Long,
        period: Int,
        digits: Int,
        algorithm: String
    ): String? = try {
        generateTotp(secretBase32, timeSeconds, period, digits, algorithm)
    } catch (_: Exception) {
        null
    }

    /** Null-returning unified generator supporting TOTP, HOTP, and Steam Guard. */
    fun generateCodeForAccountOrNull(
        account: OnyxAccount,
        timeSeconds: Long = System.currentTimeMillis() / 1000L
    ): String? = try {
        when {
            account.isSteam -> generateSteam(account.secret, timeSeconds)
            account.isHotp -> generateHotp(account.secret, account.counter, account.digits, account.algorithm)
            else -> generateTotp(account.secret, timeSeconds, account.period, account.digits, account.algorithm)
        }
    } catch (_: Exception) {
        null
    }

    fun formatCodeWithDot(code: String): String = when (code.length) {
        6 -> "${code.substring(0, 3)} · ${code.substring(3, 6)}"
        8 -> "${code.substring(0, 4)} · ${code.substring(4, 8)}"
        else -> code
    }

    fun getRemainingSeconds(period: Int = 30, currentTimeSeconds: Long = System.currentTimeMillis() / 1000L): Int {
        if (period <= 0) return 0
        val rem = period - (currentTimeSeconds % period).toInt()
        return if (rem == 0) period else rem
    }

    fun getProgressFraction(period: Int = 30, currentTimeSeconds: Long = System.currentTimeMillis() / 1000L): Float {
        if (period <= 0) return 0f
        return getRemainingSeconds(period, currentTimeSeconds).toFloat() / period.toFloat()
    }
}
