package com.example.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.Shapes
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.tan

/**
 * Apple iOS continuous rounded-corner (G2 squircle) [CornerBasedShape].
 *
 * Unlike geometric circular corners (which jump from 0 curvature to 1/R at the tangent point),
 * iOS continuous corners ease gently out of each straight edge along a smooth lead-in cubic
 * (`p ≈ 1.52866 * R`, `θ = 22.5°`), transition through a central circular arc, and ease back
 * into the adjacent straight edge—eliminating visual "pinches" on cards and bottom sheets.
 *
 * When a radius approaches half an edge length (e.g. pill/capsule buttons), smoothing scales
 * down automatically to 0 so the end-cap smoothly becomes a pure semicircle with zero clipping.
 */
class AppleContinuousRoundedShape(
    topStart: CornerSize = CornerSize(0.dp),
    topEnd: CornerSize = CornerSize(0.dp),
    bottomEnd: CornerSize = CornerSize(0.dp),
    bottomStart: CornerSize = CornerSize(0.dp)
) : CornerBasedShape(topStart, topEnd, bottomEnd, bottomStart) {

    constructor(all: Dp) : this(
        CornerSize(all),
        CornerSize(all),
        CornerSize(all),
        CornerSize(all)
    )

    constructor(
        topStart: Dp = 0.dp,
        topEnd: Dp = 0.dp,
        bottomEnd: Dp = 0.dp,
        bottomStart: Dp = 0.dp
    ) : this(
        CornerSize(topStart),
        CornerSize(topEnd),
        CornerSize(bottomEnd),
        CornerSize(bottomStart)
    )

    override fun copy(
        topStart: CornerSize,
        topEnd: CornerSize,
        bottomEnd: CornerSize,
        bottomStart: CornerSize
    ): CornerBasedShape = AppleContinuousRoundedShape(topStart, topEnd, bottomEnd, bottomStart)

    override fun createOutline(
        size: Size,
        topStart: Float,
        topEnd: Float,
        bottomEnd: Float,
        bottomStart: Float,
        layoutDirection: LayoutDirection
    ): Outline {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return Outline.Generic(Path())

        val isRtl = layoutDirection == LayoutDirection.Rtl
        val tl = (if (isRtl) topEnd else topStart).coerceAtLeast(0f)
        val tr = (if (isRtl) topStart else topEnd).coerceAtLeast(0f)
        val br = (if (isRtl) bottomStart else bottomEnd).coerceAtLeast(0f)
        val bl = (if (isRtl) bottomEnd else bottomStart).coerceAtLeast(0f)

        fun availAlong(rSelf: Float, rNeighbor: Float, edgeLen: Float): Float {
            if (rSelf <= 0f) return 0f
            val sum = rSelf + rNeighbor
            return if (sum > 0f) edgeLen * (rSelf / sum) else edgeLen
        }

        data class CornerSpec(
            val r: Float,
            val pH: Float,
            val pV: Float,
            val thetaRad: Float,
            val tanHalfTheta: Float
        )

        fun specFor(r: Float, availH: Float, availV: Float): CornerSpec {
            if (r <= 0.01f) return CornerSpec(0f, 0f, 0f, 0f, 0f)
            val minAvail = min(availH, availV)
            val ts = ((minAvail / r - 1f) / EXTRA_RATIO).coerceIn(0f, 1f)
            val p = r * (1f + EXTRA_RATIO * ts)
            val thetaRad = (MAX_THETA_DEG * ts) * (PI.toFloat() / 180f)
            val tanHalf = tan(thetaRad * 0.5f)
            return CornerSpec(
                r = r,
                pH = p.coerceAtMost(availH),
                pV = p.coerceAtMost(availV),
                thetaRad = thetaRad,
                tanHalfTheta = tanHalf
            )
        }

        val tlSpec = specFor(tl, availAlong(tl, tr, w), availAlong(tl, bl, h))
        val trSpec = specFor(tr, availAlong(tr, tl, w), availAlong(tr, br, h))
        val brSpec = specFor(br, availAlong(br, bl, w), availAlong(br, tr, h))
        val blSpec = specFor(bl, availAlong(bl, br, w), availAlong(bl, tl, h))

        val path = Path().apply {
            moveTo(tlSpec.pH, 0f)

            // --- TOP-RIGHT CORNER ---
            if (trSpec.r > 0f) {
                val r = trSpec.r
                val sinT = sin(trSpec.thetaRad)
                val cosT = cos(trSpec.thetaRad)
                val p0x = w - trSpec.pH
                val p1x = w - r + r * sinT
                val p1y = r - r * cosT
                val c2x = w - r + r * trSpec.tanHalfTheta
                val c1x = p0x + (c2x - p0x) * 0.60f

                lineTo(p0x, 0f)
                if (trSpec.thetaRad > 0.001f) {
                    cubicTo(c1x, 0f, c2x, 0f, p1x, p1y)
                }
                val sweepDeg = 90f - 2f * (trSpec.thetaRad * 180f / PI.toFloat())
                val startDeg = -90f + (trSpec.thetaRad * 180f / PI.toFloat())
                arcTo(
                    rect = Rect(w - 2f * r, 0f, w, 2f * r),
                    startAngleDegrees = startDeg,
                    sweepAngleDegrees = sweepDeg,
                    forceMoveTo = false
                )
                val p3y = trSpec.pV
                val c3y = r - r * trSpec.tanHalfTheta
                val c4y = p3y - (p3y - c3y) * 0.60f
                if (trSpec.thetaRad > 0.001f) {
                    cubicTo(w, c3y, w, c4y, w, p3y)
                }
            } else {
                lineTo(w, 0f)
            }

            // --- BOTTOM-RIGHT CORNER ---
            if (brSpec.r > 0f) {
                val r = brSpec.r
                val sinT = sin(brSpec.thetaRad)
                val cosT = cos(brSpec.thetaRad)
                val p0y = h - brSpec.pV
                val p1x = w - r + r * cosT
                val p1y = h - r + r * sinT
                val c2y = h - r + r * brSpec.tanHalfTheta
                val c1y = p0y + (c2y - p0y) * 0.60f

                lineTo(w, p0y)
                if (brSpec.thetaRad > 0.001f) {
                    cubicTo(w, c1y, w, c2y, p1x, p1y)
                }
                val sweepDeg = 90f - 2f * (brSpec.thetaRad * 180f / PI.toFloat())
                val startDeg = 0f + (brSpec.thetaRad * 180f / PI.toFloat())
                arcTo(
                    rect = Rect(w - 2f * r, h - 2f * r, w, h),
                    startAngleDegrees = startDeg,
                    sweepAngleDegrees = sweepDeg,
                    forceMoveTo = false
                )
                val p3x = w - brSpec.pH
                val c3x = w - r + r * brSpec.tanHalfTheta
                val c4x = p3x - (p3x - c3x) * 0.60f
                if (brSpec.thetaRad > 0.001f) {
                    cubicTo(c3x, h, c4x, h, p3x, h)
                }
            } else {
                lineTo(w, h)
            }

            // --- BOTTOM-LEFT CORNER ---
            if (blSpec.r > 0f) {
                val r = blSpec.r
                val sinT = sin(blSpec.thetaRad)
                val cosT = cos(blSpec.thetaRad)
                val p0x = blSpec.pH
                val p1x = r - r * sinT
                val p1y = h - r + r * cosT
                val c2x = r - r * blSpec.tanHalfTheta
                val c1x = p0x + (c2x - p0x) * 0.60f

                lineTo(p0x, h)
                if (blSpec.thetaRad > 0.001f) {
                    cubicTo(c1x, h, c2x, h, p1x, p1y)
                }
                val sweepDeg = 90f - 2f * (blSpec.thetaRad * 180f / PI.toFloat())
                val startDeg = 90f + (blSpec.thetaRad * 180f / PI.toFloat())
                arcTo(
                    rect = Rect(0f, h - 2f * r, 2f * r, h),
                    startAngleDegrees = startDeg,
                    sweepAngleDegrees = sweepDeg,
                    forceMoveTo = false
                )
                val p3y = h - blSpec.pV
                val c3y = h - r + r * blSpec.tanHalfTheta
                val c4y = p3y - (p3y - c3y) * 0.60f
                if (blSpec.thetaRad > 0.001f) {
                    cubicTo(0f, c3y, 0f, c4y, 0f, p3y)
                }
            } else {
                lineTo(0f, h)
            }

            // --- TOP-LEFT CORNER ---
            if (tlSpec.r > 0f) {
                val r = tlSpec.r
                val sinT = sin(tlSpec.thetaRad)
                val cosT = cos(tlSpec.thetaRad)
                val p0y = tlSpec.pV
                val p1x = r - r * cosT
                val p1y = r - r * sinT
                val c2y = r - r * tlSpec.tanHalfTheta
                val c1y = p0y + (c2y - p0y) * 0.60f

                lineTo(0f, p0y)
                if (tlSpec.thetaRad > 0.001f) {
                    cubicTo(0f, c1y, 0f, c2y, p1x, p1y)
                }
                val sweepDeg = 90f - 2f * (tlSpec.thetaRad * 180f / PI.toFloat())
                val startDeg = 180f + (tlSpec.thetaRad * 180f / PI.toFloat())
                arcTo(
                    rect = Rect(0f, 0f, 2f * r, 2f * r),
                    startAngleDegrees = startDeg,
                    sweepAngleDegrees = sweepDeg,
                    forceMoveTo = false
                )
                val p3x = tlSpec.pH
                val c3x = r - r * tlSpec.tanHalfTheta
                val c4x = p3x - (p3x - c3x) * 0.60f
                if (tlSpec.thetaRad > 0.001f) {
                    cubicTo(c3x, 0f, c4x, 0f, p3x, 0f)
                }
            } else {
                lineTo(0f, 0f)
            }

            close()
        }
        return Outline.Generic(path)
    }

    private companion object {
        const val EXTRA_RATIO = 0.52866f
        const val MAX_THETA_DEG = 22.5f
    }
}

/**
 * Apple iOS 26 / 27 concentric continuous corner-radius design tokens.
 * Outer sheet (38dp) -> grouped card / inset sheet container (26dp) -> inner badge (12dp).
 */
object OnyxShapes {
    /** Outer grouped cards (OTP list, Settings sections, Backup sections, Details, Dialogs): 26dp continuous squircle */
    val Card: CornerBasedShape = AppleContinuousRoundedShape(26.dp)

    /** Bottom sheet top corners matching modern hardware bezel concentricity: 38dp continuous top */
    val BottomSheet: CornerBasedShape = AppleContinuousRoundedShape(topStart = 38.dp, topEnd = 38.dp)

    /** Grouped action container inside bottom sheets (inset 20dp, concentric & matching capsule Cancel arc): 26dp continuous */
    val SheetOptionGroup: CornerBasedShape = AppleContinuousRoundedShape(26.dp)

    /** Concentric inner icon badges / pill chips nested inside 26dp cards (`max(10, 26 - 14)`): 12dp continuous */
    val InnerBadge: CornerBasedShape = AppleContinuousRoundedShape(12.dp)

    /** Subtle small code pill inside math flow cards */
    val MicroChip: CornerBasedShape = AppleContinuousRoundedShape(8.dp)

    /** Full capsule / pill controls (buttons, floating headers, search bar, toasts) */
    val Capsule: CornerBasedShape = CircleShape
}

val OnyxMaterialShapes = Shapes(
    extraSmall = OnyxShapes.MicroChip,
    small = OnyxShapes.InnerBadge,
    medium = OnyxShapes.Card,
    large = OnyxShapes.Card,
    extraLarge = OnyxShapes.BottomSheet
)
