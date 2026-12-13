# التدرّج العلوي الاحترافي لأندرويد (Android 10 – Android 16 / API 29–36) — ملف تسليم

نسخة هندسية مخصّصة بالكامل لمنظومة أندرويد الرسمية من **Android 10 (API 29)** حتى **Android 16 (API 36)**، مبنية حرفيًا على المواصفة البصرية لملف `progressive-top-blur.md` (تمريرتان بقطر `6dp` و`22dp` مع تشبّع `1.15` وتذويب متدرّج تحت الكبسولات دون اعتراض للمس ودون تدرّج مظلم).

---

## 1) لماذا كان التأثير يتحوّل إلى «تدرّج شفاف مظلم» على Android 10؟ (السبب الجذري)
1. **فجوة الـ API في Android 10–11 (API 29–30):**
   - واجهة `RenderEffect.createBlurEffect` و`Modifier.blur()` أُضيفت في **Android 12 (API 31)**، والتدرّج المتغيّر رسميًا (`BlurRadiusSpec` / `RuntimeShader` AGSL) أُضيف في **Android 13 (API 33)**. على Android 10 يتم تجاهلهما تمامًا فيسقط التطبيق إلى الـ fallback.
   - حتى على API 31+، `Modifier.blur` يموّه محتوى العنصر نفسه لا الخلفية التي وراءه؛ لذا يلزم التقاط الخلفية (`RenderNode` المتاح منذ API 29 أو `Haze`).
2. **فخ اللون الشفاف الأسود (`Color.Transparent` = `0x00000000`):**
   - في أندرويد، `Color.Transparent` (Compose) و`Color.TRANSPARENT` (View) و`transparent` (في WebView القديم) تعني **أسود شفافًا** (`R=0, G=0, B=0, A=0`).
   - عند التدرّج من خلفية فاتحة (مثل `#FFFFFF` أو `#FAF8F5`) إلى `0x00000000`، ينخفض اللون في منتصف التدرّج نحو الرمادي الداكن، فيظهر **تدرّج شفاف مظلم** بدل الذوبان النظيف.
   - **القاعدة الإلزامية:** أي تدرّج إلى الشفاف يجب أن يستخدم نفس RGB لون الخلفية بألفا صفر (`bgColor.copy(alpha = 0f)` أو `ColorUtils.setAlphaComponent(bgColor, 0)`).
3. **عيب Chromium 76 WebView على Android 10 (إن كان التطبيق WebView):**
   - إصدارات WebView الافتراضية على Android 10 (Chromium 74–80) تعاني من عيب موثّق في تسريع العتاد (`crbug/520585`) يجعل خلفية `backdrop-filter` داكنة أو سوداء عند دمجه مع `mask-image` على عنصر `position: fixed`.

---

## 2) المبدأ البصري الموحّد (مطابق تمامًا لـ `progressive-top-blur.md`)
- **الموقع:** طبقة مستقلة مثبتة أعلى الشاشة بعرض كامل وارتفاع `topInset + 88.dp` (تُطابق `--qf-top + 88px`).
- **ترتيب الطبقات:**
  ```
  الكبسولات / الهيدر      zIndex أعلى (مثال 20f)  ← تستقبل اللمس
  طبقة التدرّج العلوي      zIndex أقل  (مثال 18f)  ← غير تفاعلية (لا تلتقط اللمس إطلاقًا)
  المحتوى التمريري         zIndex أدنى (0f)
  خلفية الشاشة             bgColor
  ```
- **التمويه ذو التمريرتين:**
  - **المرور 1 (ناعم ممتد):** نصف قطر `6.dp`، تشبّع `1.15f`، قناع ألفا من `1f` (عند `0%`..`25%`) إلى `0f` (عند `100%`).
  - **المرور 2 (قوي علوي):** نصف قطر `22.dp`، تشبّع `1.15f`، يغطي **أعلى `70%`** من ارتفاع الطبقة، قناع ألفا من `1f` (عند `0%`) إلى `0f` (عند `100%`).
- **وضع تقليل الشفافية / السقوط الآمن:** تدرّج لوني من `bgColor` (`0%`..`25%`) إلى `bgColor.copy(alpha = 0f)` (`100%`) — **ممنوع** `Color.Transparent`.

---

## 3) التنفيذ لـ Jetpack Compose (Android 10 / API 29 → Android 16 / API 36)

### الخيار أ: الاعتماد الرسمي عبر مكتبة `Haze` (يدعم API 29–36 تلقائيًا)
تدعم مكتبة `dev.chrisbanes.haze` أندرويد 10–11 عبر `RenderScript` غير المتزامن، وأندرويد 12 عبر `RenderEffect`، وأندرويد 13–16 عبر `RuntimeShader` (AGSL) + `RenderEffect`:

```kotlin
// build.gradle.kts (module)
dependencies {
    implementation("dev.chrisbanes.haze:haze:1.6.10") // أو أحدث إصدار مستقر من 1.6+ / 2.x
}
```

```kotlin
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

/**
 * طبقة التدرّج العلوي الاحترافية لـ Jetpack Compose (API 29 – API 36).
 * تُوضع في جذر الشاشة فوق المحتوى (hazeSource) وتحت الكبسولات (zIndex = 18f مقابل 20f).
 */
@Composable
fun ProgressiveTopBlur(
    hazeState: HazeState,
    backgroundColor: Color,
    modifier: Modifier = Modifier,
    topOffset: Dp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding().coerceAtLeast(14.dp),
    fadeHeight: Dp = 88.dp,
    zIndex: Float = 18f,
) {
    // مسار التعتيم الآمن: نفس RGB الخلفية بألفا 0 لمنع التدرّج المظلم على أي جهاز
    val safeClearColor = remember(backgroundColor) { backgroundColor.copy(alpha = 0f) }

    val style = remember(backgroundColor, safeClearColor) {
        HazeStyle(
            backgroundColor = backgroundColor,
            tint = HazeTint(color = backgroundColor.copy(alpha = 0.08f)),
            blurRadius = 22.dp,
            noiseFactor = 0f,
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(topOffset + fadeHeight)
            .zIndex(zIndex)
            .hazeEffect(state = hazeState, style = style) {
                progressive = HazeProgressive.verticalGradient(
                    startIntensity = 1f,
                    endIntensity = 0f,
                )
            },
        contentAlignment = Alignment.TopCenter,
    ) {
        // بدون أبناء أو مستمعي نقر: اللمس يمر تلقائيًا إلى المحتوى والكبسولات
    }
}
```
- **الربط في جذر الصفحة:** ضع `Modifier.hazeSource(state = hazeState)` على حاوية المحتوى التمريري (`LazyColumn` / `Column(verticalScroll)`), ثم ضع `ProgressiveTopBlur(hazeState, bgColor)` قبل الكبسولات، ثم شريط الكبسولات بـ `Modifier.zIndex(20f)` دون أي خلفية صلبة على الهيدر.

---

### الخيار ب: نسخة مدمجة بدون مكتبات خارجية (Zero-Dependency — Kotlin Pure Android 10–16)
إذا كان المشروع لا يسمح بإضافة مكتبات خارجية، استخدم المكوّن التالي الذي يدمج التمويه الفعلي على **Android 10–11 (API 29–30)** عبر `ScriptIntrinsicBlur` (سريع ومدعوم أصليًا على API 29-30 على `Bitmap` مصغّر `0.25x`) وعلى **Android 12–16 (API 31–36)** عبر `RenderNode` + `RenderEffect` (مع قناع `BlendMode.DST_IN` للتمريرتين `6dp` و`22dp`):

```kotlin
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RenderEffect
import android.graphics.RenderNode
import android.graphics.Shader
import android.os.Build
import android.provider.Settings
import android.renderscript.Allocation
import android.renderscript.Element
import android.renderscript.RenderScript
import android.renderscript.ScriptIntrinsicBlur
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.ViewTreeObserver
import androidx.annotation.ColorInt
import androidx.core.graphics.ColorUtils

/**
 * طبقة التدرّج العلوي الاحترافية (Android View) — تدعم API 29 (Android 10) حتى API 36 (Android 16).
 * تحاكي التمريرتين (6dp + 22dp مع saturate 1.15) وتمنع التدرّج المظلم تمامًا.
 */
class ProgressiveTopBlurView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    private var targetView: View? = null

    @ColorInt
    private var bgColor: Int = 0xFFFFFFFF.toInt()

    private val density = resources.displayMetrics.density
    private val blurPass1Px = 6f * density
    private val blurPass2Px = 22f * density

    // قناع التمريرتين: الألفا فقط هي المؤثرة مع DST_IN، واللون أسود ثابت
    private val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
    }
    private val satPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(1.15f) })
    }
    private val fallbackPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    // مسار API 29–30 (Android 10–11): Bitmap مصغّر 0.25x + RenderScript
    private val downscale = 0.25f
    private var rs: RenderScript? = null
    private var blurScript: ScriptIntrinsicBlur? = null
    private var srcBitmap: Bitmap? = null
    private var blurBitmap1: Bitmap? = null
    private var blurBitmap2: Bitmap? = null
    private var captureCanvas: Canvas? = null

    // مسار API 31–36 (Android 12–16): RenderNode + RenderEffect
    private var contentNode: RenderNode? = null
    private var pass1Node: RenderNode? = null
    private var pass2Node: RenderNode? = null

    private var isCapturing = false

    private val preDrawListener = ViewTreeObserver.OnPreDrawListener {
        if (visibility == VISIBLE && width > 0 && height > 0 && !isCapturing) {
            invalidate()
        }
        true
    }

    init {
        isClickable = false
        isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        setWillNotDraw(false)
    }

    /** اربط الطبقة بحاوية المحتوى التمريري ولون خلفية التطبيق (--bg) */
    fun attachTo(scrollRoot: View, @ColorInt backgroundColor: Int) {
        targetView?.viewTreeObserver?.removeOnPreDrawListener(preDrawListener)
        targetView = scrollRoot
        bgColor = backgroundColor
        scrollRoot.viewTreeObserver.addOnPreDrawListener(preDrawListener)
        invalidate()
    }

    fun updateBackgroundColor(@ColorInt backgroundColor: Int) {
        bgColor = backgroundColor
        invalidate()
    }

    // لا تعترض اللمس نهائيًا (pointer-events: none)
    override fun onTouchEvent(event: MotionEvent?): Boolean = false

    override fun onDetachedFromWindow() {
        targetView?.viewTreeObserver?.removeOnPreDrawListener(preDrawListener)
        releaseResources()
        super.onDetachedFromWindow()
    }

    private fun isReduceTransparencyEnabled(): Boolean {
        return try {
            // احترام إعدادات تقليل الشفافية أو الرسوم في أندرويد عند تفعيلها
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        } catch (_: Throwable) {
            false
        }
    }

    override fun onDraw(canvas: Canvas) {
        val target = targetView
        if (width <= 0 || height <= 0 || target == null || isReduceTransparencyEnabled()) {
            drawSafeColorFade(canvas)
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && canvas.isHardwareAccelerated) {
            drawApi31Plus(canvas, target)
        } else {
            drawApi29RenderScript(canvas, target)
        }
    }

    /** سقوط آمن: نفس RGB لون الخلفية إلى ألفا 0 (ممنوع Color.TRANSPARENT الأسود!) */
    private fun drawSafeColorFade(canvas: Canvas) {
        val transparentBg = ColorUtils.setAlphaComponent(bgColor, 0)
        fallbackPaint.shader = LinearGradient(
            0f, 0f, 0f, height.toFloat(),
            intArrayOf(bgColor, bgColor, transparentBg),
            floatArrayOf(0f, 0.25f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), fallbackPaint)
    }

    /** مسار Android 12–16 (API 31–36): تمريرتان RenderEffect + قناع DST_IN */
    private fun drawApi31Plus(canvas: Canvas, target: View) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return

        val w = width
        val h = height
        val node = contentNode ?: RenderNode("PTBContent").also { contentNode = it }
        val p1 = pass1Node ?: RenderNode("PTBPass1").also { pass1Node = it }
        val p2 = pass2Node ?: RenderNode("PTBPass2").also { pass2Node = it }

        node.setPosition(0, 0, w, h)
        val rec = node.beginRecording(w, h)
        recordTargetRegion(rec, target)
        node.endRecording()

        // التمريرة 1: 6dp ممتدة على كامل الارتفاع (قناع 25% -> 100%)
        p1.setPosition(0, 0, w, h)
        p1.setRenderEffect(RenderEffect.createBlurEffect(blurPass1Px, blurPass1Px, Shader.TileMode.CLAMP))
        val c1 = p1.beginRecording(w, h)
        c1.drawRenderNode(node)
        p1.endRecording()

        val save1 = canvas.saveLayer(0f, 0f, w.toFloat(), h.toFloat(), satPaint)
        canvas.drawRenderNode(p1)
        maskPaint.shader = LinearGradient(
            0f, 0f, 0f, h.toFloat(),
            intArrayOf(0xFF000000.toInt(), 0xFF000000.toInt(), 0x00000000),
            floatArrayOf(0f, 0.25f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), maskPaint)
        canvas.restoreToCount(save1)

        // التمريرة 2: 22dp محصورة في أعلى 70% (قناع 0% -> 100%)
        val h70 = (h * 0.70f).toInt().coerceAtLeast(1)
        p2.setPosition(0, 0, w, h70)
        p2.setRenderEffect(RenderEffect.createBlurEffect(blurPass2Px, blurPass2Px, Shader.TileMode.CLAMP))
        val c2 = p2.beginRecording(w, h70)
        c2.drawRenderNode(node)
        p2.endRecording()

        val save2 = canvas.saveLayer(0f, 0f, w.toFloat(), h70.toFloat(), satPaint)
        canvas.drawRenderNode(p2)
        maskPaint.shader = LinearGradient(
            0f, 0f, 0f, h70.toFloat(),
            intArrayOf(0xFF000000.toInt(), 0x00000000),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, w.toFloat(), h70.toFloat(), maskPaint)
        canvas.restoreToCount(save2)
    }

    /** مسار Android 10–11 (API 29–30): التقاط مصغّر + RenderScript بتمريرتين */
    @Suppress("DEPRECATION")
    private fun drawApi29RenderScript(canvas: Canvas, target: View) {
        val sw = (width * downscale).toInt().coerceAtLeast(1)
        val sh = (height * downscale).toInt().coerceAtLeast(1)

        if (srcBitmap == null || srcBitmap?.width != sw || srcBitmap?.height != sh) {
            releaseBitmaps()
            srcBitmap = Bitmap.createBitmap(sw, sh, Bitmap.Config.ARGB_8888)
            blurBitmap1 = Bitmap.createBitmap(sw, sh, Bitmap.Config.ARGB_8888)
            blurBitmap2 = Bitmap.createBitmap(sw, sh, Bitmap.Config.ARGB_8888)
            captureCanvas = Canvas(srcBitmap!!)
        }

        val src = srcBitmap ?: return
        val b1 = blurBitmap1 ?: return
        val b2 = blurBitmap2 ?: return
        val cap = captureCanvas ?: return

        src.eraseColor(bgColor)
        cap.save()
        cap.scale(downscale, downscale)
        recordTargetRegion(cap, target)
        cap.restore()

        val rsCtx = rs ?: RenderScript.create(context.applicationContext).also { rs = it }
        val script = blurScript ?: ScriptIntrinsicBlur.create(rsCtx, Element.U8_4(rsCtx)).also { blurScript = it }

        val allocIn = Allocation.createFromBitmap(rsCtx, src)
        val allocOut1 = Allocation.createFromBitmap(rsCtx, b1)
        val allocOut2 = Allocation.createFromBitmap(rsCtx, b2)

        // التمريرة 1: ~6dp بعد التصغير (بحد أقصى 25f لـ ScriptIntrinsicBlur)
        script.setRadius((blurPass1Px * downscale).coerceIn(1f, 25f))
        script.setInput(allocIn)
        script.forEach(allocOut1)
        allocOut1.copyTo(b1)

        // التمريرة 2: ~22dp بعد التصغير
        script.setRadius((blurPass2Px * downscale).coerceIn(1f, 25f))
        script.setInput(allocIn)
        script.forEach(allocOut2)
        allocOut2.copyTo(b2)

        allocIn.destroy()
        allocOut1.destroy()
        allocOut2.destroy()

        // رسم التمريرة 1 (قناع 25% -> 100%)
        val save1 = canvas.saveLayer(0f, 0f, width.toFloat(), height.toFloat(), satPaint)
        canvas.drawBitmap(b1, null, android.graphics.RectF(0f, 0f, width.toFloat(), height.toFloat()), satPaint)
        maskPaint.shader = LinearGradient(
            0f, 0f, 0f, height.toFloat(),
            intArrayOf(0xFF000000.toInt(), 0xFF000000.toInt(), 0x00000000),
            floatArrayOf(0f, 0.25f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), maskPaint)
        canvas.restoreToCount(save1)

        // رسم التمريرة 2 في أعلى 70% (قناع 0% -> 100%)
        val h70 = height * 0.70f
        val save2 = canvas.saveLayer(0f, 0f, width.toFloat(), h70, satPaint)
        canvas.drawBitmap(b2, null, android.graphics.RectF(0f, 0f, width.toFloat(), height.toFloat()), satPaint)
        maskPaint.shader = LinearGradient(
            0f, 0f, 0f, h70,
            intArrayOf(0xFF000000.toInt(), 0x00000000),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, width.toFloat(), h70, maskPaint)
        canvas.restoreToCount(save2)
    }

    private fun recordTargetRegion(destCanvas: Canvas, target: View) {
        isCapturing = true
        try {
            val myLoc = IntArray(2)
            val targetLoc = IntArray(2)
            getLocationInWindow(myLoc)
            target.getLocationInWindow(targetLoc)
            destCanvas.save()
            destCanvas.translate((targetLoc[0] - myLoc[0]).toFloat(), (targetLoc[1] - myLoc[1]).toFloat())
            target.draw(destCanvas)
            destCanvas.restore()
        } finally {
            isCapturing = false
        }
    }

    private fun releaseBitmaps() {
        srcBitmap?.recycle(); srcBitmap = null
        blurBitmap1?.recycle(); blurBitmap1 = null
        blurBitmap2?.recycle(); blurBitmap2 = null
        captureCanvas = null
    }

    @Suppress("DEPRECATION")
    private fun releaseResources() {
        releaseBitmaps()
        blurScript?.destroy(); blurScript = null
        rs?.destroy(); rs = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            contentNode?.discardDisplayList()
            pass1Node?.discardDisplayList()
            pass2Node?.discardDisplayList()
        }
    }
}
```
- **استخدامه داخل Compose بدون `Haze`:** يمكن تغليفه داخل `AndroidView` في جذر الصفحة بنفس المبدأ، أو استخدامه مباشرة في XML أسفل شريط الكبسولات (`android:elevation="18dp"` مقابل `20dp` للكبسولات).

---

## 4) الإصلاح الإلزامي لنسخة Android WebView (إن كان التطبيق هجينًا على Android 10)
إذا كانت صفحات التطبيق تُعرض داخل `WebView` على Android 10:
1. **إلغاء `transparent` في التدرّج اللوني:** استبدل `var(--bg), transparent` بتوكن شفاف يحمل نفس RGB لون الخلفية (`--bg-clear: rgba(var(--bg-rgb), 0)` أو `color-mix(in srgb, var(--bg) 0%, transparent)`) حتى لا يتحوّل إلى رمادي/أسود داكن في محرّك Skia على Android 10.
2. **تجاوز عيب Chromium 76–82 على Android 10 فقط:**
```js
// يُشغَّل مرة واحدة عند التهيئة فقط لمنع السواد في WebView أندرويد 10 القديم
(function () {
  const ua = navigator.userAgent;
  const isAndroid10 = /Android 10\b/.test(ua);
  const chromeMatch = ua.match(/Chrome\/(\d+)/);
  const chromeVer = chromeMatch ? parseInt(chromeMatch[1], 10) : 999;
  if (isAndroid10 && chromeVer < 83) {
    document.documentElement.classList.add('legacy-android10-webview');
  }
})();
```
```css
.legacy-android10-webview .progressive-blur {
  background: linear-gradient(var(--qf-fade), var(--bg) 25%, var(--bg-clear));
}
.legacy-android10-webview .progressive-blur i {
  display: none;
  -webkit-backdrop-filter: none;
  backdrop-filter: none;
}
```
*(أو الأفضل في التطبيقات الهجينة: رسم `ProgressiveTopBlurView` كطبقة أندرويد أصلية فوق الـ `WebView` وتحت الكبسولات، فيعمل التمويه الحقيقي 100% حتى على Android 10!)*

---

## 5) التوكنات التي تُربط بهوية المشروع
| التوكن | معناه | اربطه عندك بـ |
|---|---|---|
| `backgroundColor` / `--bg` | لون خلفية الشاشة الكامل | `MaterialTheme.colorScheme.background` أو توكن الخلفية |
| `topOffset` / `--qf-top` | مسافة أعلى الشاشة قبل الكبسولات | `WindowInsets.statusBars` (بحد أدنى `14.dp`) |
| `fadeHeight` (`88.dp`) | طول الذوبان تحت الكبسولات | احتفظ به أو كبّره فقط إن كانت الكبسولات أعلى |
| `zIndex` (`18f`) | طبقة التدرّج | أي رقم **أقل** من طبقة الكبسولات (`20f`) |

---

## 6) قائمة تحقق قبل التسليم (Android 10 – Android 16)
- [ ] الطبقة موجودة في **كل** صفحة فيها كبسولات علوية، ومرة واحدة فقط في جذر الشاشة (ليست داخل `LazyColumn` أو بطاقة أو حاوية بـ `graphicsLayer` يقصّها).
- [ ] **اختبار فعلي على Android 10 (API 29):** التأكد من عدم ظهور أي تدرّج مظلم أو رمادي في الوضع الفاتح والداكن.
- [ ] **اختبار فعلي على Android 13–16 (API 33–36):** التأكد من عمل التمويه المتدرّج بتمريرتيه (`6dp` و`22dp`) بنعومة 60fps.
- [ ] التمرير يعمل، واللمس يمر للكبسولات والمحتوى بلا أي اعتراض.
- [ ] أُزيلت أي خلفية صلبة عن الهيدر/شريط الكبسولات (وإلا ظهر خط فاصل بدل الذوبان).
- [ ] الكبسولات لم تتغير (نفس الأحجام والمسافات والألوان والحواف والـ `zIndex`).
