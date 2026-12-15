package com.example.crypto

import android.util.Base64
import com.example.model.OnyxAccount
import java.io.ByteArrayOutputStream
import java.net.URLEncoder
import java.security.SecureRandom

/**
 * Encoder for Google Authenticator / standard `otpauth-migration://offline?data=...` QR codes.
 *
 * Uses the exact same Protobuf wire schema as [MigrationPayloadDecoder]:
 *   MigrationPayload {
 *     repeated OtpParameters otp_parameters = 1;
 *     int32 version = 2;       // 1
 *     int32 batch_size = 3;
 *     int32 batch_index = 4;   // 0-indexed
 *     int32 batch_id = 5;
 *   }
 *
 * Accounts are split into compact batches (default max 6 per QR code, or fewer if the
 * encoded URI would exceed [MAX_URI_LENGTH]) so every QR code remains crisp and reliably
 * scannable by Google Authenticator and other compatible authenticators.
 */
object MigrationPayloadEncoder {

    private const val PREFIX = "otpauth-migration://offline?data="
    const val MAX_ACCOUNTS_PER_BATCH = 6
    const val MAX_URI_LENGTH = 950

    data class ExportBatch(
        val uri: String,
        val accounts: List<OnyxAccount>,
        val batchIndex: Int,
        val batchSize: Int
    )

    data class ExportResult(
        val batches: List<ExportBatch>,
        val skippedCount: Int
    )

    private data class EncodedAccount(
        val account: OnyxAccount,
        val protoBytes: ByteArray
    )

    fun encode(
        accounts: List<OnyxAccount>,
        maxPerBatch: Int = MAX_ACCOUNTS_PER_BATCH,
        batchId: Int = SecureRandom().nextInt(Int.MAX_VALUE - 1) + 1
    ): ExportResult {
        val validEntries = ArrayList<EncodedAccount>(accounts.size)
        var skippedCount = 0

        for (account in accounts) {
            val encoded = encodeAccountOrNull(account)
            if (encoded == null) {
                skippedCount++
            } else {
                validEntries += EncodedAccount(account, encoded)
            }
        }

        if (validEntries.isEmpty()) {
            return ExportResult(batches = emptyList(), skippedCount = skippedCount)
        }

        val effectiveMax = maxPerBatch.coerceAtLeast(1)
        val rawGroups = ArrayList<List<EncodedAccount>>()
        var currentGroup = ArrayList<EncodedAccount>()

        for (entry in validEntries) {
            if (currentGroup.isEmpty()) {
                currentGroup.add(entry)
                continue
            }
            val candidate = ArrayList(currentGroup).apply { add(entry) }
            val candidateUriLen = estimateUriLength(candidate, batchSize = 99, batchIndex = 99, batchId = batchId)
            if (candidate.size > effectiveMax || candidateUriLen > MAX_URI_LENGTH) {
                rawGroups.add(currentGroup)
                currentGroup = ArrayList<EncodedAccount>().apply { add(entry) }
            } else {
                currentGroup.add(entry)
            }
        }
        if (currentGroup.isNotEmpty()) {
            rawGroups.add(currentGroup)
        }

        val totalBatches = rawGroups.size
        val batches = rawGroups.mapIndexed { index, group ->
            val payloadBytes = serializePayload(
                entries = group,
                batchSize = totalBatches,
                batchIndex = index,
                batchId = batchId
            )
            val b64 = Base64.encodeToString(payloadBytes, Base64.NO_WRAP)
            val urlEncoded = URLEncoder.encode(b64, "UTF-8")
            ExportBatch(
                uri = PREFIX + urlEncoded,
                accounts = group.map { it.account },
                batchIndex = index,
                batchSize = totalBatches
            )
        }

        return ExportResult(batches = batches, skippedCount = skippedCount)
    }

    private fun estimateUriLength(
        entries: List<EncodedAccount>,
        batchSize: Int,
        batchIndex: Int,
        batchId: Int
    ): Int {
        val payloadBytes = serializePayload(entries, batchSize, batchIndex, batchId)
        val b64Len = ((payloadBytes.size + 2) / 3) * 4
        // Worst-case modest expansion for URL-encoding (+, /, =)
        return PREFIX.length + b64Len + (b64Len / 10)
    }

    private fun encodeAccountOrNull(account: OnyxAccount): ByteArray? {
        val secretBytes = runCatching { TotpGenerator.decodeBase32(account.secret) }.getOrNull()
            ?: return null
        if (secretBytes.isEmpty()) return null

        val issuerTrimmed = account.issuer.trim()
        val accountTrimmed = account.accountName.trim()
        val labelName = when {
            issuerTrimmed.isNotBlank() && accountTrimmed.isNotBlank() &&
                !accountTrimmed.startsWith("$issuerTrimmed:") -> "$issuerTrimmed:$accountTrimmed"
            accountTrimmed.isNotBlank() -> accountTrimmed
            else -> issuerTrimmed
        }

        val algorithmEnum = when (TotpGenerator.normalizeAlgorithm(account.algorithm)) {
            "SHA-256" -> 2
            "SHA-512" -> 3
            else -> 1 // SHA-1
        }
        val digitsEnum = if (account.digits == 8) 2 else 1
        val otpTypeEnum = if (account.isHotp) 1 else 2 // 1 = HOTP, 2 = TOTP

        val out = ByteArrayOutputStream()
        // 1: bytes secret
        writeLengthDelimited(out, 1, secretBytes)
        // 2: string name
        if (labelName.isNotEmpty()) {
            writeLengthDelimited(out, 2, labelName.toByteArray(Charsets.UTF_8))
        }
        // 3: string issuer
        if (issuerTrimmed.isNotEmpty()) {
            writeLengthDelimited(out, 3, issuerTrimmed.toByteArray(Charsets.UTF_8))
        }
        // 4: Algorithm algorithm
        writeVarintField(out, 4, algorithmEnum.toLong())
        // 5: DigitCount digits
        writeVarintField(out, 5, digitsEnum.toLong())
        // 6: OtpType type
        writeVarintField(out, 6, otpTypeEnum.toLong())
        // 7: int64 counter (HOTP)
        if (account.isHotp) {
            writeVarintField(out, 7, account.counter.coerceAtLeast(0L))
        }
        return out.toByteArray()
    }

    private fun serializePayload(
        entries: List<EncodedAccount>,
        batchSize: Int,
        batchIndex: Int,
        batchId: Int
    ): ByteArray {
        val out = ByteArrayOutputStream()
        for (entry in entries) {
            writeLengthDelimited(out, 1, entry.protoBytes)
        }
        // 2: int32 version = 1
        writeVarintField(out, 2, 1L)
        // 3: int32 batch_size
        writeVarintField(out, 3, batchSize.toLong())
        // 4: int32 batch_index
        writeVarintField(out, 4, batchIndex.toLong())
        // 5: int32 batch_id
        writeVarintField(out, 5, batchId.toLong())
        return out.toByteArray()
    }

    private fun writeLengthDelimited(out: ByteArrayOutputStream, field: Int, data: ByteArray) {
        writeVarint(out, ((field shl 3) or WIRE_LEN).toLong())
        writeVarint(out, data.size.toLong())
        out.write(data)
    }

    private fun writeVarintField(out: ByteArrayOutputStream, field: Int, value: Long) {
        writeVarint(out, ((field shl 3) or WIRE_VARINT).toLong())
        writeVarint(out, value)
    }

    private fun writeVarint(out: ByteArrayOutputStream, initialValue: Long) {
        var v = initialValue
        while ((v and 0x7FL.inv()) != 0L) {
            out.write(((v and 0x7FL) or 0x80L).toInt())
            v = v ushr 7
        }
        out.write((v and 0x7FL).toInt())
    }

    private const val WIRE_VARINT = 0
    private const val WIRE_LEN = 2
}
