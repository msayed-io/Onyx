# التدرّج العلوي الاحترافي لـ Jetpack Compose (Android 10 – Android 16 / API 29–36) — ملف تسليم

نسخة هندسية مخصّصة بالكامل لـ **Jetpack Compose** من **Android 10 (API 29)** حتى **Android 16 (API 36)**، مبنية **حرفيًا** على المواصفة البصرية لملف `progressive-top-blur.md`:
- تمريرتان حقيقيتان: `6.dp` (من `0%..25%` إلى `100%`) + `22.dp` (في أعلى `70%` فقط من `0%` إلى `100%`) مع تشبّع `1.15f`.
- **بدون مكتبات خارجية** (لا `Haze` ولا `AndroidView` يعترض اللمس).
- **بدون أي تدرّج مظلم** و**بدون خط فاصل تحت الكبسولات**.

---

## 1) لماذا فشلت المحاولات السابقة على Jetpack Compose (الأسباب الجذرية الخمسة)
1. **استخدام `Haze` أو fallback بـ `tint` / `backgroundColor`:** عند فشل الالتقاط أو سقوط الـ API على Android 10، يُرسم لون خفيف/رمادي ثابت بدل التمويه الحقيقي.
2. **استخدام `AndroidView` (`target.draw(softwareCanvas)`):** في Jetpack Compose، المحتوى يُرسم على `RenderNode` عتادي؛ لذا `target.draw(softwareCanvas)` يلتقط فراغًا أو صورة ثابتة لا تتحدث أثناء التمرير، كما قد يعترض `AndroidView` اللمس.
3. **الخط الفاصل الحاد تحت الكبسولات:** وضع `LazyColumn` أسفل الهيدر داخل `Column` أو داخل `Scaffold` دون تمرير `contentPadding` للـ `LazyColumn` يمنع المحتوى من المرور خلف الكبسولات، فيظهر خط قطع حاد.
4. **تغطية الكبسولات أو اعتراض اللمس:** وضع طبقة التدرّج بعد الكبسولات في `Box` دون `zIndex(18f)` مقابل `zIndex(20f)`، أو ترك خلفية صلبة على `TopAppBar`.
5. **التدرّج المظلم (`Color.Transparent` = `0x00000000`):** في أندرويد، `Color.Transparent` قيمته أسود شفاف؛ التدرّج إليه من خلفية فاتحة يُنتج لونًا رماديًا مظلمًا.

---

## 2) الهيكل الإلزامي للشاشة في Jetpack Compose (يُطبَّق في جذر كل شاشة)
```kotlin
val contentLayer = rememberGraphicsLayer()
val listState = rememberLazyListState()
val topOffset = WindowInsets.statusBars.asPaddingValues()
    .calculateTopPadding()
    .coerceAtLeast(14.dp)

Box(modifier = Modifier.fillMaxSize().background(bgColor)) {
    // 1. المحتوى التمريري: يملأ الشاشة كلها ويمر خلف الكبسولات (يمنع الخط الفاصل)
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .drawWithContent {
                contentLayer.record {
                    this@drawWithContent.drawContent()
                }
                drawLayer(contentLayer)
            },
        contentPadding = PaddingValues(top = topOffset + 88.dp),
    ) {
        // عناصر الشاشة...
    }

    // 2. طبقة التدرّج العلوي: تحت الكبسولات (18f) وفوق المحتوى، غير تفاعلية 100%
    ProgressiveTopBlur(
        contentLayer = contentLayer,
        scrollKey = listState.firstVisibleItemIndex * 10_000 + listState.firstVisibleItemScrollOffset,
        backgroundColor = bgColor,
        topOffset = topOffset,
        modifier = Modifier
            .align(Alignment.TopCenter)
            .zIndex(18f),
    )

    // 3. الكبسولات: أعلى طبقة (20f)، بدون أي خلفية صلبة خلفها
    TopCapsulesBar(
        modifier = Modifier
            .align(Alignment.TopCenter)
            .padding(top = topOffset)
            .zIndex(20f),
    )
}
```
> **ملاحظة للشاشات التي تستخدم `Column(Modifier.verticalScroll(scrollState))`:** مرّر `scrollKey = scrollState.value`، واستخدم `Modifier.padding(top = topOffset + 88.dp)` في أول عنصر داخل الـ `Column` بدل قصّ الـ `Column` نفسه.

---

## 3) الكود الحرفي الكامل — `ProgressiveTopBlur.kt` (Compose Pure، API 29–36)
انسخ هذا الملف كما هو في مشروعك (يتطلب Compose UI `1.7.0+` لوجود `rememberGraphicsLayer()`):

```kotlin
import android.graphics.Bitmap
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.Shader
import android.os.Build
import android.provider.Settings
import android.renderscript.Allocation
import android.renderscript.Element
import android.renderscript.RenderScript
import android.renderscript.ScriptIntrinsicBlur
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * التدرّج العلوي الاحترافي لـ Jetpack Compose (Android 10 / API 29 → Android 16 / API 36).
 * - تمريرة 1: 6.dp + saturate(1.15) بقناع (0%..25% -> 100%)
 * - تمريرة 2: 22.dp + saturate(1.15) في أعلى 70% فقط بقناع (0% -> 100%)
 * - غير تفاعلي تمامًا (لا يلتقط أي نقر أو تمرير) ولا ينتج تدرّجًا مظلمًا.
 */
@Composable
fun ProgressiveTopBlur(
    contentLayer: GraphicsLayer,
    scrollKey: Int,
    backgroundColor: Color,
    topOffset: Dp,
    modifier: Modifier = Modifier,
    fadeHeight: Dp = 88.dp,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val totalHeight = topOffset + fadeHeight

    val reduceTransparency = remember(context) {
        try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        } catch (_: Throwable) {
            false
        }
    }

    if (reduceTransparency) {
        // سقوط آمن: نفس RGB لون الخلفية إلى ألفا 0 (ممنوع Color.Transparent الأسود!)
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(totalHeight)
                .background(
                    Brush.verticalGradient(
                        0.0f to backgroundColor,
                        0.25f to backgroundColor,
                        1.0f to backgroundColor.copy(alpha = 0f),
                    )
                )
        )
        return
    }

    val r6Px = with(density) { 6.dp.toPx() }
    val r22Px = with(density) { 22.dp.toPx() }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        // مسار Android 12–16 (API 31–36): تسريع GPU كامل بدون نسخ Bitmap
        val pass1Layer = rememberGraphicsLayer()
        val pass2Layer = rememberGraphicsLayer()

        val satFilter = remember {
            ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(1.15f) })
        }
        val effect1 = remember(r6Px) {
            AndroidRenderEffect.createChainEffect(
                AndroidRenderEffect.createBlurEffect(r6Px, r6Px, Shader.TileMode.CLAMP),
                AndroidRenderEffect.createColorFilterEffect(satFilter),
            ).asComposeRenderEffect()
        }
        val effect2 = remember(r22Px) {
            AndroidRenderEffect.createChainEffect(
                AndroidRenderEffect.createBlurEffect(r22Px, r22Px, Shader.TileMode.CLAMP),
                AndroidRenderEffect.createColorFilterEffect(satFilter),
            ).asComposeRenderEffect()
        }

        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(totalHeight)
        ) {
            // التمريرة 1 (6dp، 25% -> 100%)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        pass1Layer.renderEffect = effect1
                        pass1Layer.record { drawLayer(contentLayer) }
                        drawLayer(pass1Layer)
                        drawRect(
                            brush = Brush.verticalGradient(
                                0.0f to Color.Black,
                                0.25f to Color.Black,
                                1.0f to Color.Transparent,
                            ),
                            blendMode = BlendMode.DstIn,
                        )
                    }
            )
            // التمريرة 2 (22dp، أعلى 70% فقط، 0% -> 100%)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.70f)
                    .align(Alignment.TopCenter)
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        pass2Layer.renderEffect = effect2
                        pass2Layer.record { drawLayer(contentLayer) }
                        drawLayer(pass2Layer)
                        drawRect(
                            brush = Brush.verticalGradient(
                                0.0f to Color.Black,
                                1.0f to Color.Transparent,
                            ),
                            blendMode = BlendMode.DstIn,
                        )
                    }
            )
        }
    } else {
        // مسار Android 10–11 (API 29–30): التقاط الشريط العلوي فقط عبر GraphicsLayer.toImageBitmap + RenderScript
        val stripLayer = rememberGraphicsLayer()
        var boxSize by remember { mutableStateOf(IntSize.Zero) }
        var blurPass1 by remember { mutableStateOf<ImageBitmap?>(null) }
        var blurPass2 by remember { mutableStateOf<ImageBitmap?>(null) }

        @Suppress("DEPRECATION")
        val rs = remember(context) { RenderScript.create(context.applicationContext) }
        @Suppress("DEPRECATION")
        val blurScript = remember(rs) { ScriptIntrinsicBlur.create(rs, Element.U8_4(rs)) }

        DisposableEffect(rs, blurScript) {
            onDispose {
                @Suppress("DEPRECATION")
                blurScript.destroy()
                @Suppress("DEPRECATION")
                rs.destroy()
            }
        }

        val satPaint = remember {
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(1.15f) })
            }
        }

        LaunchedEffect(scrollKey, boxSize, backgroundColor) {
            if (boxSize.width <= 0 || boxSize.height <= 0) return@LaunchedEffect
            val captured = try {
                stripLayer.toImageBitmap()
            } catch (_: Throwable) {
                return@LaunchedEffect
            }

            val downscale = 0.25f
            val bgArgb = backgroundColor.toArgb()

            val (b1, b2) = withContext(Dispatchers.Default) {
                val srcFull = captured.asAndroidBitmap()
                val sw = (boxSize.width * downscale).toInt().coerceAtLeast(1)
                val sh = (boxSize.height * downscale).toInt().coerceAtLeast(1)

                val downscaled = Bitmap.createBitmap(sw, sh, Bitmap.Config.ARGB_8888)
                downscaled.eraseColor(bgArgb)
                val c = android.graphics.Canvas(downscaled)
                c.drawBitmap(srcFull, null, android.graphics.Rect(0, 0, sw, sh), satPaint)

                val out1 = Bitmap.createBitmap(sw, sh, Bitmap.Config.ARGB_8888)
                val out2 = Bitmap.createBitmap(sw, sh, Bitmap.Config.ARGB_8888)

                @Suppress("DEPRECATION")
                run {
                    val allocIn = Allocation.createFromBitmap(rs, downscaled)
                    val allocOut1 = Allocation.createFromBitmap(rs, out1)
                    val allocOut2 = Allocation.createFromBitmap(rs, out2)

                    blurScript.setRadius((r6Px * downscale).coerceIn(1f, 25f))
                    blurScript.setInput(allocIn)
                    blurScript.forEach(allocOut1)
                    allocOut1.copyTo(out1)

                    blurScript.setRadius((r22Px * downscale).coerceIn(1f, 25f))
                    blurScript.setInput(allocIn)
                    blurScript.forEach(allocOut2)
                    allocOut2.copyTo(out2)

                    allocIn.destroy()
                    allocOut1.destroy()
                    allocOut2.destroy()
                }
                downscaled.recycle()
                out1.asImageBitmap() to out2.asImageBitmap()
            }
            blurPass1 = b1
            blurPass2 = b2
        }

        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(totalHeight)
                .onSizeChanged { boxSize = it }
                .drawWithContent {
                    stripLayer.record(size = boxSize) {
                        drawLayer(contentLayer)
                    }
                    drawContent()
                }
        ) {
            val b1 = blurPass1
            val b2 = blurPass2

            if (b1 != null) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                ) {
                    drawImage(
                        image = b1,
                        dstSize = IntSize(size.width.toInt(), size.height.toInt()),
                    )
                    drawRect(
                        brush = Brush.verticalGradient(
                            0.0f to Color.Black,
                            0.25f to Color.Black,
                            1.0f to Color.Transparent,
                        ),
                        blendMode = BlendMode.DstIn,
                    )
                }
            }

            if (b2 != null) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.70f)
                        .align(Alignment.TopCenter)
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                ) {
                    // نرسم كامل ارتفاع الصورة المموّهة ونقصّ العرض على أعلى 70%
                    val fullH = (size.height / 0.70f).toInt()
                    drawImage(
                        image = b2,
                        dstOffset = IntOffset.Zero,
                        dstSize = IntSize(size.width.toInt(), fullH),
                    )
                    drawRect(
                        brush = Brush.verticalGradient(
                            0.0f to Color.Black,
                            1.0f to Color.Transparent,
                        ),
                        blendMode = BlendMode.DstIn,
                    )
                }
            }
        }
    }
}
```

---

## 4) التوكنات التي تُربط بهوية المشروع
| التوكن | معناه | اربطه عندك بـ |
|---|---|---|
| `backgroundColor` | لون خلفية الشاشة الكامل (`--bg`) | `MaterialTheme.colorScheme.background` |
| `topOffset` | المسافة قبل شريط الكبسولات (`--qf-top`) | `WindowInsets.statusBars` (بحد أدنى `14.dp`) |
| `fadeHeight` | طول الذوبان تحت الكبسولات (`88.dp`) | احتفظ به أو كبّره فقط إن كانت الكبسولات أعلى |
| `zIndex` | طبقة التدرّج (`18f`) | أقل من طبقة الكبسولات (`20f`) |

---

## 5) قائمة تحقق قبل التسليم (Android 10 – Android 16)
- [ ] `contentLayer` مسجّل على حاوية التمرير، و`LazyColumn` يملأ `fillMaxSize()` مع `contentPadding` علوي (حتى يمر المحتوى خلف الكبسولات بلا خط فاصل).
- [ ] `ProgressiveTopBlur` موضوع مرة واحدة في جذر الشاشة بـ `zIndex(18f)`، والكبسولات فوقه بـ `zIndex(20f)` دون خلفية صلبة للهيدر.
- [ ] التمرير يعمل على Android 10 والتمويه يتحدّث حيًا أثناء الحركة بلا أي تدرّج مظلم أو رمادي.
- [ ] النقر على الكبسولات والمحتوى يعمل دون أي اعتراض للمس.