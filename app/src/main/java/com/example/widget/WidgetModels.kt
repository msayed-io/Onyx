package com.example.widget

import com.example.brandicons.BrandIconRegistry
import com.example.model.OnyxAccount
import kotlin.math.abs

/**
 * Non-secret display projection of an [OnyxAccount] safe for widget selection UI & RemoteViews.
 * Never carries secret keys, OTP digits, algorithm, period, or counter state.
 */
data class WidgetAccountSummary(
    val id: String,
    val issuer: String,
    val accountName: String,
    val badgeLetter: String,
    val circleInitial: String,
    val accentColorArgb: Int,
    val brandId: String? = null,
    val customIconPath: String? = null,
    val customIconVersion: Int = 0,
    val brandIconSuppressed: Boolean = false
)

data class WidgetResolvedState(
    val accounts: List<WidgetAccountSummary>,
    val activeSlotIndex: Int
) {
    val activeAccount: WidgetAccountSummary?
        get() = accounts.getOrNull(activeSlotIndex) ?: accounts.firstOrNull()
}

object WidgetAccountSummaryMapper {

    // Deterministic high-contrast obsidian-harmonized palette anchored by Onyx Copper (#DA5A16).
    private val ACCENT_PALETTE = intArrayOf(
        0xFFDA5A16.toInt(), // Onyx Copper
        0xFF2563EB.toInt(), // Cobalt Blue
        0xFF16A34A.toInt(), // Emerald Green
        0xFF9333EA.toInt(), // Royal Plum
        0xFFDB2777.toInt(), // Deep Rose
        0xFF0891B2.toInt()  // Cyan Teal
    )

    fun fromAccount(account: OnyxAccount): WidgetAccountSummary {
        val displayIssuer = account.displayTitle.ifBlank { account.accountName.ifBlank { "Onyx" } }
        val badge = account.badgeLetter
        val circle = badge.take(2)
        val paletteIndex = (abs(stableHash(account.id)) % ACCENT_PALETTE.size)
        val matchedBrandId = if (!account.brandIconSuppressed) {
            BrandIconRegistry.match(account)?.id
        } else {
            null
        }
        return WidgetAccountSummary(
            id = account.id,
            issuer = displayIssuer,
            accountName = account.accountName,
            badgeLetter = badge,
            circleInitial = circle,
            accentColorArgb = ACCENT_PALETTE[paletteIndex],
            brandId = matchedBrandId,
            customIconPath = account.customIconPath,
            customIconVersion = account.customIconVersion,
            brandIconSuppressed = account.brandIconSuppressed
        )
    }

    private fun stableHash(value: String): Int {
        var h = 0x811c9dc5.toInt()
        for (ch in value) {
            h = h xor ch.code
            h *= 0x01000193
        }
        return h
    }
}
