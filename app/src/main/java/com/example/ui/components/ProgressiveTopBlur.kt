package com.example.ui.components

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * التدرّج العلوي الاحترافي الخالص لـ Jetpack Compose (Android 10 / API 29 → Android 16 / API 36).
 *
 * - بدون أي مكتبات خارجية، بدون Bitmap، بدون RenderScript، بدون GraphicsLayer.record، وبدون استهلاك للبطارية.
 * - لا يعمل في وضع السكون العلوي (scroll == 0) حتى يظل التدرّج العلوي للخلفية صافيًا ومضيئًا،
 *   ويتفعّل بسلاسة فور بدء التمرير عبر `scrollProgress` (من 0f إلى 1f).
 * - Android 13–16 (API 33–36): تمويه متدرّج حي على الـ GPU بتمريرة واحدة (AGSL RuntimeShader)
 *   مع الحفاظ على شفافية الخلفية الأصلية وتشبّع 1.15x وإرجاع فوري لباقي الشاشة.
 * - Android 10–12 (API 29–32): ذوبان حريري بـ 6 محطات بنفس RGB لون الخلفية (صفر تدرّج مظلم، 60/120fps).
 */

private const val PROGRESSIVE_TOP_BLUR_AGSL = """
uniform shader content;
uniform float2 resolution;
uniform float totalHeight;
uniform float r6;
uniform float r22;
uniform float intensity;

half4 main(float2 fragCoord) {
    // باقي الشاشة أسفل منطقة الذوبان أو عند عدم التمرير: إرجاع فوري بدون أي معالجة
    if (fragCoord.y >= totalHeight || intensity <= 0.001) {
        return content.eval(fragCoord);
    }

    float yNorm = clamp(fragCoord.y / max(totalHeight, 1.0), 0.0, 1.0);

    // التمريرة 1 (6dp): كاملة من 0%..25% ثم تتدرّج إلى 0 عند 100%
    float w1 = (1.0 - smoothstep(0.25, 1.0, yNorm)) * intensity;
    // التمريرة 2 (22dp): محصورة في أعلى 70% وتتدرّج من 0% إلى 70%
    float w2 = (1.0 - smoothstep(0.0, 0.70, yNorm)) * intensity;

    float radius = max(r6 * w1, r22 * w2);
    if (radius < 0.5) {
        return content.eval(fragCoord);
    }

    float2 maxCoord = max(resolution - float2(1.0), float2(1.0));
    half4 acc = half4(0.0);
    for (int i = 0; i < 12; i++) {
        float fi = float(i);
        float angle = fi * 2.39996323;
        float dist = sqrt((fi + 0.5) / 12.0) * radius;
        float2 offset = float2(cos(angle), sin(angle)) * dist;
        float2 clamped = clamp(fragCoord + offset, float2(0.0, 0.0), maxCoord);
        acc += content.eval(clamped);
    }

    half4 blurred = acc / 12.0;
    // تعزيز التشبّع 1.15x مع الحفاظ على صحة الـ premultiplied alpha
    half luma = dot(blurred.rgb, half3(0.2126, 0.7152, 0.0722));
    blurred.rgb = clamp(mix(half3(luma), blurred.rgb, 1.15), 0.0, blurred.a);

    half4 sharp = content.eval(fragCoord);
    float blendMask = clamp(max(w1, w2), 0.0, 1.0);
    return mix(sharp, blurred, blendMask);
}
"""

/**
 * يُضاف هذا الـ Modifier مباشرة إلى حاوية التمرير (LazyColumn أو Column).
 * - على API 33+: يطبّق التمويه المتدرّج الحي على الـ GPU فور بدء التمرير فقط (scrollProgress > 0f).
 * - على API 29–32: لا يضيف أي حمل على حاوية التمرير إطلاقًا.
 */
@Composable
fun Modifier.progressiveTopBlurContent(
    @Suppress("UNUSED_PARAMETER") backgroundColor: Color,
    topOffset: Dp,
    fadeHeight: Dp = 88.dp,
    scrollProgress: () -> Float = { 1f },
): Modifier {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        return this
    }

    val density = LocalDensity.current
    val totalHeightPx = with(density) { (topOffset + fadeHeight).toPx() }
    val r6Px = with(density) { 6.dp.toPx() }
    val r22Px = with(density) { 22.dp.toPx() }

    val shader = remember { RuntimeShader(PROGRESSIVE_TOP_BLUR_AGSL) }

    return this
        .onSizeChanged { size ->
            shader.setFloatUniform(
                "resolution",
                size.width.toFloat().coerceAtLeast(1f),
                size.height.toFloat().coerceAtLeast(1f),
            )
        }
        .graphicsLayer {
            val intensity = scrollProgress().coerceIn(0f, 1f)
            if (intensity <= 0.001f) {
                renderEffect = null
            } else {
                shader.setFloatUniform("totalHeight", totalHeightPx)
                shader.setFloatUniform("r6", r6Px)
                shader.setFloatUniform("r22", r22Px)
                shader.setFloatUniform("intensity", intensity)
                renderEffect = RenderEffect
                    .createRuntimeShaderEffect(shader, "content")
                    .asComposeRenderEffect()
            }
        }
}

/**
 * طبقة التدرّج العلوي (تُوضع في جذر Box الشاشة بـ zIndex(18f) تحت الكبسولات zIndex(20f)).
 * - غير تفاعلية تمامًا (لا تعترض أي لمس أو نقر).
 * - تظل مخفية تمامًا (alpha = 0f) عند السكون في الأعلى وتظهر بسلاسة فور التمرير.
 * - تستخدم نفس RGB لون الخلفية بألفا متدرّجة (ممنوع Color.Transparent لمنع السواد على Android 10).
 */
@Composable
fun ProgressiveTopBlurOverlay(
    backgroundColor: Color,
    topOffset: Dp,
    modifier: Modifier = Modifier,
    fadeHeight: Dp = 88.dp,
    scrollProgress: () -> Float = { 1f },
) {
    val totalHeight = topOffset + fadeHeight

    val brush = remember(backgroundColor) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // على API 33+ التمويه الحي يعمل؛ نضيف تلاشيًا خفيفًا جدًا أعلى الشاشة لإذابة الحافة العليا أثناء التمرير
            Brush.verticalGradient(
                0.00f to backgroundColor.copy(alpha = 0.55f),
                0.28f to backgroundColor.copy(alpha = 0.18f),
                0.65f to backgroundColor.copy(alpha = 0.00f),
            )
        } else {
            // على Android 10–12 (API 29–32): ذوبان حريري بـ 6 محطات بنفس RGB الخلفية (صفر سواد، صفر تعليق)
            Brush.verticalGradient(
                0.00f to backgroundColor,
                0.22f to backgroundColor.copy(alpha = 0.94f),
                0.45f to backgroundColor.copy(alpha = 0.76f),
                0.68f to backgroundColor.copy(alpha = 0.45f),
                0.86f to backgroundColor.copy(alpha = 0.16f),
                1.00f to backgroundColor.copy(alpha = 0.00f),
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(totalHeight)
            .graphicsLayer {
                alpha = scrollProgress().coerceIn(0f, 1f)
            }
            .background(brush)
    )
}
