package com.example.crypto

import android.content.Context
import com.example.brandicons.BrandIconRegistry
import com.example.model.OnyxAccount
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

/**
 * Standard unencrypted backup importer for major authenticator apps:
 *  - Aegis Authenticator (`db.entries` JSON, including `totp`, `hotp`, `steam`)
 *  - 2FAS Authenticator (`services` JSON, v3/v4)
 *  - Ente Auth (URI lines or JSON export)
 *  - Standard URI list (`otpauth://totp/...`, `otpauth://hotp/...`, `otpauth://steam/...`, `steam://...`, `otpauth-migration://...`)
 */
object CompetitorBackupImporter {

    enum class SourceFormat {
        AEGIS,
        TWO_FAS,
        ENTE_AUTH,
        URI_LIST
    }

    data class ImportOutcome(
        val format: SourceFormat,
        val accounts: List<OnyxAccount>,
        val skippedCount: Int
    )

    class ImportException(message: String) : Exception(message)

    private fun msg(ar: String, en: String): String =
        if (Locale.getDefault().language == "ar") ar else en

    fun parseBytes(bytes: ByteArray, context: Context? = null): ImportOutcome {
        if (bytes.isEmpty()) {
            throw ImportException(msg("الملف المختار فارغ", "The selected file is empty"))
        }
        val text = String(bytes, Charsets.UTF_8)
        return parseText(text, context)
    }

    fun parseText(raw: String, context: Context? = null): ImportOutcome {
        val cleaned = raw.removePrefix("\uFEFF").trim()
        if (cleaned.isEmpty()) {
            throw ImportException(msg("الملف لا يحتوي على أي بيانات صالحة", "File contains no valid data"))
        }

        if (cleaned.startsWith("{")) {
            val root = runCatching { JSONObject(cleaned) }.getOrElse {
                throw ImportException(msg("تعذّر قراءة ملف JSON: التنسيق غير صالح", "Could not parse JSON file: invalid syntax"))
            }
            return when {
                root.has("db") || (root.has("version") && root.has("header")) -> parseAegis(root)
                root.has("services") || root.has("servicesEncrypted") -> parse2Fas(root)
                else -> parseGenericJson(root, context)
            }
        }

        if (cleaned.startsWith("[")) {
            val arr = runCatching { JSONArray(cleaned) }.getOrElse {
                throw ImportException(msg("تعذّر قراءة مصفوفة JSON", "Could not parse JSON array"))
            }
            return parseJsonEntriesArray(arr, SourceFormat.ENTE_AUTH, context)
        }

        return parseUriLines(cleaned, context)
    }

    private fun parseAegis(root: JSONObject): ImportOutcome {
        val dbObj = root.optJSONObject("db")
        if (dbObj == null) {
            if (root.has("db") && root.optString("db").isNotBlank()) {
                throw ImportException(
                    msg(
                        "ملف Aegis هذا مشفّر بكلمة مرور. يُرجى تصديره من Aegis بصيغة JSON غير مشفّر أولاً ثم استيراده.",
                        "This Aegis file is encrypted. Export it from Aegis as plain unencrypted JSON first, then import it."
                    )
                )
            }
            throw ImportException(msg("بنية ملف Aegis غير مكتملة", "Incomplete Aegis backup structure"))
        }

        val entries = dbObj.optJSONArray("entries")
            ?: throw ImportException(msg("ملف Aegis لا يحتوي على قائمة حسابات", "Aegis file contains no entries"))

        val accounts = ArrayList<OnyxAccount>(entries.length())
        var skipped = 0
        val now = System.currentTimeMillis()
        val addedLabel = todayLabel()

        for (i in 0 until entries.length()) {
            val entry = entries.optJSONObject(i)
            if (entry == null) {
                skipped++
                continue
            }
            val rawType = entry.optString("type", "totp").trim().lowercase()
            val mappedType = when (rawType) {
                "totp", "" -> OnyxAccount.TYPE_TOTP
                "hotp" -> OnyxAccount.TYPE_HOTP
                "steam" -> OnyxAccount.TYPE_STEAM
                else -> {
                    skipped++
                    continue
                }
            }
            val info = entry.optJSONObject("info")
            val secret = info?.optString("secret").orEmpty().trim().uppercase().replace(" ", "")
            if (secret.isEmpty() || !TotpGenerator.isValidSecret(secret)) {
                skipped++
                continue
            }
            val rawAlgo = info?.optString("algo").takeUnless { it.isNullOrBlank() } ?: info?.optString("algorithm")
            val normalizedAlgo = if (mappedType == OnyxAccount.TYPE_STEAM) {
                "SHA-1"
            } else {
                TotpGenerator.normalizeAlgorithm(rawAlgo) ?: run {
                    skipped++
                    continue
                }
            }
            val digits = if (mappedType == OnyxAccount.TYPE_STEAM) {
                OnyxAccount.STEAM_DIGITS
            } else {
                val d = info?.optInt("digits", 6) ?: 6
                if (d in TotpGenerator.SUPPORTED_DIGITS) d else 6
            }
            val period = if (mappedType == OnyxAccount.TYPE_TOTP) {
                (info?.optInt("period", 30) ?: 30).coerceIn(1, 3600)
            } else {
                30
            }
            val counter = if (mappedType == OnyxAccount.TYPE_HOTP) {
                (info?.optLong("counter", 0L) ?: 0L).coerceAtLeast(0L)
            } else {
                0L
            }

            val rawIssuer = entry.optString("issuer").trim()
            val rawName = entry.optString("name").trim()
            val issuer = rawIssuer.ifBlank {
                if (mappedType == OnyxAccount.TYPE_STEAM) {
                    "Steam"
                } else {
                    BrandIconRegistry.inferIssuerFromAccount(rawName)?.displayName ?: rawName
                }
            }.ifBlank { "Account" }
            val accountName = rawName.ifBlank { issuer }

            accounts += OnyxAccount(
                id = "imp_aegis_${now}_$i",
                issuer = issuer,
                accountName = accountName,
                secret = secret,
                algorithm = normalizedAlgo,
                digits = digits,
                period = period,
                addedDate = addedLabel,
                type = mappedType,
                counter = counter
            )
        }

        if (accounts.isEmpty()) {
            throw ImportException(msg("لم يُعثر على حسابات مدعومة صالحة داخل ملف Aegis", "No valid supported accounts found in Aegis file"))
        }
        return ImportOutcome(SourceFormat.AEGIS, accounts, skipped)
    }

    private fun parse2Fas(root: JSONObject): ImportOutcome {
        val services = root.optJSONArray("services")
        val encryptedBlob = root.optString("servicesEncrypted")
        if ((services == null || services.length() == 0) && encryptedBlob.isNotBlank()) {
            throw ImportException(
                msg(
                    "نسخة 2FAS هذه مشفّرة بكلمة مرور. يُرجى تصدير نسخة 2FAS غير مشفّرة أولاً ثم استيرادها.",
                    "This 2FAS backup is password-encrypted. Export an unencrypted 2FAS backup first, then import it."
                )
            )
        }
        if (services == null || services.length() == 0) {
            throw ImportException(msg("ملف 2FAS لا يحتوي على أي حسابات", "2FAS backup contains no services"))
        }

        val accounts = ArrayList<OnyxAccount>(services.length())
        var skipped = 0
        val now = System.currentTimeMillis()
        val addedLabel = todayLabel()

        for (i in 0 until services.length()) {
            val svc = services.optJSONObject(i)
            if (svc == null) {
                skipped++
                continue
            }
            val otp = svc.optJSONObject("otp")
            val secret = (svc.optString("secret").ifBlank { otp?.optString("secret").orEmpty() })
                .trim().uppercase().replace(" ", "")
            if (secret.isEmpty() || !TotpGenerator.isValidSecret(secret)) {
                skipped++
                continue
            }
            val rawTokenType = otp?.optString("tokenType", "TOTP").orEmpty().trim().uppercase()
            val mappedType = when (rawTokenType) {
                "", "TOTP" -> OnyxAccount.TYPE_TOTP
                "HOTP" -> OnyxAccount.TYPE_HOTP
                "STEAM" -> OnyxAccount.TYPE_STEAM
                else -> {
                    skipped++
                    continue
                }
            }
            val rawAlgo = otp?.optString("algorithm")
            val normalizedAlgo = if (mappedType == OnyxAccount.TYPE_STEAM) {
                "SHA-1"
            } else {
                TotpGenerator.normalizeAlgorithm(rawAlgo) ?: run {
                    skipped++
                    continue
                }
            }
            val rawDigits = otp?.optInt("digits", 6) ?: 6
            val resolvedType = if (mappedType == OnyxAccount.TYPE_TOTP && rawDigits == OnyxAccount.STEAM_DIGITS &&
                (svc.optString("name").equals("Steam", true) || otp?.optString("issuer").equals("Steam", true))
            ) {
                OnyxAccount.TYPE_STEAM
            } else {
                mappedType
            }
            val digits = if (resolvedType == OnyxAccount.TYPE_STEAM) {
                OnyxAccount.STEAM_DIGITS
            } else {
                if (rawDigits in TotpGenerator.SUPPORTED_DIGITS) rawDigits else 6
            }
            val period = if (resolvedType == OnyxAccount.TYPE_TOTP) {
                (otp?.optInt("period", 30) ?: 30).coerceIn(1, 3600)
            } else {
                30
            }
            val counter = if (resolvedType == OnyxAccount.TYPE_HOTP) {
                (otp?.optLong("counter", 0L) ?: 0L).coerceAtLeast(0L)
            } else {
                0L
            }

            val svcName = svc.optString("name").trim()
            val otpIssuer = otp?.optString("issuer").orEmpty().trim()
            val otpAccount = otp?.optString("account").orEmpty().trim()
            val otpLabel = otp?.optString("label").orEmpty().trim()
            val labelAfterColon = if (otpLabel.contains(":")) otpLabel.substringAfter(":").trim() else otpLabel

            val fallbackAccount = otpAccount.ifBlank { labelAfterColon }
            val issuer = otpIssuer
                .ifBlank { svcName }
                .ifBlank { BrandIconRegistry.inferIssuerFromAccount(fallbackAccount)?.displayName ?: labelAfterColon }
                .ifBlank { "Account" }
            val accountName = fallbackAccount.ifBlank { issuer }

            accounts += OnyxAccount(
                id = "imp_2fas_${now}_$i",
                issuer = issuer,
                accountName = accountName,
                secret = secret,
                algorithm = normalizedAlgo,
                digits = digits,
                period = period,
                addedDate = addedLabel,
                type = resolvedType,
                counter = counter
            )
        }

        if (accounts.isEmpty()) {
            throw ImportException(msg("لم يُعثر على حسابات مدعومة صالحة داخل ملف 2FAS", "No valid supported accounts found in 2FAS file"))
        }
        return ImportOutcome(SourceFormat.TWO_FAS, accounts, skipped)
    }

    private fun parseGenericJson(root: JSONObject, context: Context?): ImportOutcome {
        val candidateArray = root.optJSONArray("codes")
            ?: root.optJSONArray("items")
            ?: root.optJSONArray("accounts")
            ?: root.optJSONArray("entries")
        if (candidateArray != null) {
            return parseJsonEntriesArray(candidateArray, SourceFormat.ENTE_AUTH, context)
        }
        throw ImportException(
            msg(
                "صيغة ملف JSON غير معروفة. الصيغ المدعومة: Aegis، 2FAS، Ente Auth، وقوائم URI.",
                "Unrecognized JSON backup format. Supported: Aegis, 2FAS, Ente Auth, and URI lists."
            )
        )
    }

    private fun parseJsonEntriesArray(
        arr: JSONArray,
        format: SourceFormat,
        context: Context?
    ): ImportOutcome {
        val accounts = ArrayList<OnyxAccount>(arr.length())
        var skipped = 0
        val now = System.currentTimeMillis()
        val addedLabel = todayLabel()

        for (i in 0 until arr.length()) {
            val item = arr.opt(i)
            when (item) {
                is String -> {
                    val trimmed = item.trim()
                    if (MigrationPayloadDecoder.isMigrationUri(trimmed)) {
                        runCatching { MigrationPayloadDecoder.decode(trimmed) }
                            .onSuccess { res ->
                                accounts += res.accounts
                                skipped += res.skipped
                            }
                            .onFailure { skipped++ }
                    } else {
                        runCatching { OtpAuthParser.parse(trimmed, context) }
                            .onSuccess { parsed ->
                                accounts += parsed.toOnyxAccount("imp_ente_${now}_$i", addedLabel)
                            }
                            .onFailure { skipped++ }
                    }
                }
                is JSONObject -> {
                    val rawUri = item.optString("rawUri").ifBlank { item.optString("uri") }.trim()
                    if (rawUri.isNotEmpty()) {
                        runCatching { OtpAuthParser.parse(rawUri, context) }
                            .onSuccess { parsed ->
                                accounts += parsed.toOnyxAccount("imp_ente_${now}_$i", addedLabel)
                            }
                            .onFailure { skipped++ }
                        continue
                    }
                    val secret = item.optString("secret").trim().uppercase().replace(" ", "")
                    if (secret.isEmpty() || !TotpGenerator.isValidSecret(secret)) {
                        skipped++
                        continue
                    }
                    val rawType = item.optString("type", OnyxAccount.TYPE_TOTP)
                    val mappedType = OnyxAccount.normalizeType(rawType)
                    val algo = if (mappedType == OnyxAccount.TYPE_STEAM) {
                        "SHA-1"
                    } else {
                        TotpGenerator.normalizeAlgorithm(
                            item.optString("algorithm").ifBlank { item.optString("algo") }
                        ) ?: run { skipped++; continue }
                    }
                    val rawDigits = item.optInt("digits", 6)
                    val digits = if (mappedType == OnyxAccount.TYPE_STEAM) {
                        OnyxAccount.STEAM_DIGITS
                    } else {
                        if (rawDigits in TotpGenerator.SUPPORTED_DIGITS) rawDigits else 6
                    }
                    val period = if (mappedType == OnyxAccount.TYPE_TOTP) {
                        item.optInt("period", 30).coerceIn(1, 3600)
                    } else {
                        30
                    }
                    val counter = if (mappedType == OnyxAccount.TYPE_HOTP) {
                        item.optLong("counter", 0L).coerceAtLeast(0L)
                    } else {
                        0L
                    }
                    val rawEntryName = item.optString("name").trim()
                    val rawAccountCandidate = item.optString("accountName").trim()
                        .ifBlank { item.optString("account").trim() }
                        .ifBlank { rawEntryName }
                    val issuer = item.optString("issuer").trim()
                        .ifBlank { rawEntryName }
                        .ifBlank { BrandIconRegistry.inferIssuerFromAccount(rawAccountCandidate)?.displayName.orEmpty() }
                        .ifBlank { "Account" }
                    val accountName = rawAccountCandidate.ifBlank { issuer }

                    accounts += OnyxAccount(
                        id = "imp_ente_${now}_$i",
                        issuer = issuer,
                        accountName = accountName,
                        secret = secret,
                        algorithm = algo,
                        digits = digits,
                        period = period,
                        addedDate = addedLabel,
                        type = mappedType,
                        counter = counter
                    )
                }
                else -> skipped++
            }
        }

        if (accounts.isEmpty()) {
            throw ImportException(msg("لم يُعثر على حسابات صالحة للاستيراد داخل الملف", "No valid accounts found to import in file"))
        }
        return ImportOutcome(format, accounts, skipped)
    }

    private fun parseUriLines(cleaned: String, context: Context?): ImportOutcome {
        val lines = cleaned.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") && !it.startsWith("//") }
            .toList()

        val looksLikeEnte = cleaned.contains("ente", ignoreCase = true) ||
            cleaned.contains("codeDisplay=", ignoreCase = true)

        val accounts = ArrayList<OnyxAccount>(lines.size)
        var skipped = 0
        val now = System.currentTimeMillis()
        val addedLabel = todayLabel()

        lines.forEachIndexed { index, line ->
            when {
                MigrationPayloadDecoder.isMigrationUri(line) -> {
                    runCatching { MigrationPayloadDecoder.decode(line) }
                        .onSuccess { res ->
                            accounts += res.accounts
                            skipped += res.skipped
                        }
                        .onFailure { skipped++ }
                }
                line.startsWith("otpauth://", ignoreCase = true) ||
                    line.startsWith("steam://", ignoreCase = true) -> {
                    runCatching { OtpAuthParser.parse(line, context) }
                        .onSuccess { parsed ->
                            accounts += parsed.toOnyxAccount("imp_uri_${now}_$index", addedLabel)
                        }
                        .onFailure { skipped++ }
                }
                else -> skipped++
            }
        }

        if (accounts.isEmpty()) {
            throw ImportException(
                msg(
                    "لم يُعثر على رموز صالحة في الملف. الصيغ المدعومة: Aegis، 2FAS، Ente Auth، وقوائم otpauth URI.",
                    "No valid codes found in file. Supported formats: Aegis, 2FAS, Ente Auth, and otpauth URI lists."
                )
            )
        }
        return ImportOutcome(
            format = if (looksLikeEnte) SourceFormat.ENTE_AUTH else SourceFormat.URI_LIST,
            accounts = accounts,
            skippedCount = skipped
        )
    }

    private fun OtpAuthParser.Parsed.toOnyxAccount(id: String, addedLabel: String): OnyxAccount =
        OnyxAccount(
            id = id,
            issuer = issuer,
            accountName = accountName,
            secret = secret,
            algorithm = algorithm,
            digits = digits,
            period = period,
            addedDate = addedLabel,
            type = type,
            counter = counter
        )

    private fun todayLabel(): String {
        val locale = Locale.getDefault()
        val pattern = if (locale.language == "ar") "d MMMM yyyy" else "MMM d, yyyy"
        return SimpleDateFormat(pattern, locale).format(Date())
    }
}
