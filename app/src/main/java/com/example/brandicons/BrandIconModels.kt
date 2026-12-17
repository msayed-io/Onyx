package com.example.brandicons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.PathParser
import java.util.concurrent.ConcurrentHashMap

/**
 * A single vector path layer within a 24x24 (or custom viewport) offline brand icon.
 */
data class BrandVectorLayer(
    val pathData: String,
    val colorArgb: Long,
    val isStroke: Boolean = false,
    val strokeWidth: Float = 2f,
    val strokeCapRound: Boolean = true,
    val isEvenOdd: Boolean = false
)

/**
 * Immutable definition of a bundled offline brand icon.
 */
data class BrandIconSpec(
    val id: String,
    val displayName: String,
    val brandColorArgb: Long,
    val aliases: List<String> = emptyList(),
    val domainKeywords: List<String> = emptyList(),
    val layers: List<BrandVectorLayer>,
    val viewportSize: Float = 24f
) {
    val brandColor: Color get() = Color(brandColorArgb)
}

internal data class ParsedBrandLayer(
    val path: Path,
    val spec: BrandVectorLayer
)

internal object BrandVectorPathCache {
    private val cache = ConcurrentHashMap<String, List<ParsedBrandLayer>>()

    fun getOrParse(brand: BrandIconSpec): List<ParsedBrandLayer> {
        cache[brand.id]?.let { return it }
        val parsed = brand.layers.map { layer ->
            val path = PathParser().parsePathString(layer.pathData).toPath().apply {
                if (layer.isEvenOdd) {
                    fillType = androidx.compose.ui.graphics.PathFillType.EvenOdd
                }
            }
            ParsedBrandLayer(path = path, spec = layer)
        }
        cache[brand.id] = parsed
        return parsed
    }
}
