# Phase A — Root-Cause Diagnosis & Reference Comparison (`Onyx` Widgets)

> **Reference Spec:** `/public/assets/aistudio/widgets-live_8a1d0b97.html`  
> **Before Evidence Captures:** `/docs/widget/evidence/before/` (`api29`, `api34`)  
> **Environment Note:** Workspace has no `.git` history, no emulator/ADB device, and no headless browser binary; visual captures were produced via Robolectric `@GraphicsMode(GraphicsMode.Mode.NATIVE)` inflating `RemoteViews` on API 29 (Android 10) and API 34 (Android 14). Robolectric SDK 36 artifact fetch returned HTTP 429 from Maven Central, while cached SDK 29 and SDK 34 ran full probes.

---

## 1. Visual & Architectural Comparison Table (Reference vs Current vs Delta)

| Dimension | Reference (`widgets-live_8a1d0b97.html`) | Current Implementation | Delta / Root Cause |
|---|---|---|---|
| **Reveal Location** | In-place inside `.w .stage`: icon hides, `.w` gains `.open`, live OTP + `<N>s` + `"المس للنسخ"` appear inside widget; zero second card. | `WidgetRevealActivity` launches `WidgetRevealOverlay` Compose card above launcher (`Theme.Onyx.WidgetReveal`), leaving launcher widget locked behind it. | **Architectural violation**: Stage-4 floating overlay must be deleted completely; `WidgetRevealActivity` must be 100% invisible (only system `BiometricPrompt`) and push `.open` state into `RemoteViews` inside the widget. |
| **Card Aspect Ratio & Resizing** | `.big`: `350×170` (`2.0588:1`); `.small`: `169×169` (`1:1`). Scales uniformly without stretching or squishing. | Root `FrameLayout` (`match_parent × match_parent`) with `@drawable/widget_card_bg` stretches directly to launcher cell bounds (`before_large_350x350_stretched_api29.png` became `1.000:1`). | Missing aspect-ratio lock + fit-center uniform scaling. Must keep outer launcher root transparent and fit-center a locked `350:170` (Large) / `169:169` (Small) card. |
| **Outer Rim (`.w`)** | `padding: 1px; border-radius: 38px`. Locked: `155deg`, `rgba(255,255,255,.28)` → `.04` @ 40% → `.10` @ 100%. Open: `155deg`, `rgba(255,255,255,.34)` → `.05` @ 38% → `rgba(255,138,61,.32)` @ 100%. | `widget_card_bg.xml` uses `angle="135"`, ignores `155deg`, uses fixed locked border even in reveal, and stretches corner radii (`38dp`) unscaled when resized. | Corner radius and `1px`/`1dp` rim need true `155deg` linear gradient, open-state warm rim shift, and aspect-locked proportional rendering. |
| **Inner Card & Radial Copper Wash (`.in`)** | `border-radius: 37px`, `#0b0908` (Onyx `#100B09`), physical bottom-left `radial-gradient(90% 120% at 0% 100%, rgba(255,110,20, .10 | .22), transparent 60%)`. | `widget_card_bg.xml` mixes `@color/onyx_obsidian` (`#100B09`) with faint `#24DA5A16` circular gradient (`220dp` radius) that washes out when resized and has no `.open` (`0.22`) boost. | Draw physical bottom-left elliptical `RadialGradient` (`0.90W × 1.20H` radii, `0.10` locked / `0.22` open → transparent at `0.60`) inside the card background bitmap. |
| **Large Padding & Gaps (`.big .in`)** | `padding: 15px 16px`, `gap: 16px` between `.main`, `.line`, `.accts`. | `paddingStart=16dp, Top=14dp, End=14dp, Bottom=14dp`; `.line` margins `14dp`/`10dp` (`4dp`–`6dp` asymmetric offset). | Update margins/padding to exact `15:16` / `16` proportional design ratios. |
| **Header (`.who`) & Monogram (`.letter`)** | `gap: 9px`; `.letter`: `26×26` `#2a2420` + `1px rgba(255,255,255,.16)`, `12px/700`; `.name`: `14px/600 #f6ede4`; `.user`: `12px #a89888`. | `user` margin `8dp` (not `9dp`); `before_large_350x170_api29.png` & `api34` failed to render `'G'` inside `widget_large_letter` (`singleLine="true"` + `gravity="center"` in fixed `26dp`). | Render `.letter` cleanly (bitmap/non-clipped view with bundled `thmanyah_sans_regular.otf`), fix `9dp` gap, align `.name` (`14px`) and `.user` (`12px`). |
| **Account Dots (`.accts` / `.av`)** | `42px` column, `3` buttons `42×42`, `30×30` circle (`13px/700 #fff`), active `opacity: 1; scale(1.12)` (`33.6px`), inactive `opacity: 0.42; scale(1)`. Empty widget shows 3 muted `#2a2420` circles. | `36dp` box with integer `3dp`/`1dp` padding (`30dp`/`34dp`); inactive circles hardcode `0x6BFFFFFF` text color over `0x6B...` oval; letters `'G'/'G'/'C'` failed to draw in `before_*` PNGs! | Render active (`1.12x`, `alpha 1.0`) and inactive (`1.0x`, `alpha 0.42`) dots cleanly as scaled circle bitmaps with crisp white centered initials, preserving `slot.circleId` click & accessibility semantics. |
| **Fingerprint / Padlock Icon (`.reveal`)** | `58×58` hit area; SVG `36×36` (Large) / `30×30` (Small), `stroke-width: 1.8`, color `--e` (`#ff9a57`), soft double drop shadow `drop-shadow(0 2px 3px rgba(0,0,0,.95))` + `drop-shadow(0 0 10px rgba(0,0,0,.85))`, **NO black border**. | Vector drawables include heavy `strokeWidth="4.0" strokeColor="#CC000000"` behind `1.8` orange path -> visible thick black outline in phone screenshot & `before_*` PNGs. | Replace thick black-outlined vector usage with exact `1.8`-stroke `Bitmap` drawn with `BlurMaskFilter` soft dark shadows (`dy=2`, `blur=3` + `blur=10`) and `--e` `#FF9A57` tint. |
| **Ghost Digits (`.ghost`)** | Large `"888 888"`: `42/46`, `blur(7px)`, `opacity: 0.9`, glow `--bl:10px` (`opacity: 1`); Small `"888\n888"`: `25/27`, `blur(6px)`, `opacity: 0.9`, glow `6px`. Gradient `--hi:#ffc08a`, `--e:#ff7a2b`, `--lo:rgba(245,237,231,.3)` moving with `--p`, turning red (`#ff8fa3`/`#ff4d6a`) in `<= 5s`. | `WidgetGhostBitmaps.kt` draws raw-px `44px` (`~22dp` @ 2x) flat `3-stop` orange-only bitmap (`260×88px` Large, `168×124px` Small) centered inside oversized stage; lacks `--lo` dim sweep & glow halo; Small height `25/27` vs `38px` raw was wrong ratio. | Rewrite `WidgetGhostBitmaps.kt` to scale to design pixels (`42/46` Large, `25/27` Small) using `computeTimerGlowStops`, `--hi:#ffc08a`, `--e:#ff7a2b`, `--lo:#4DF5EDE7`, plus blurred glow layer (`10`/`6`). Classify real-time locked animation honestly as **(ج)** (snapshot at draw time; NO fake `<=5s` red). |
| **Footer (`.foot`)** | `height: 18px; font-size: 12px`. Locked: `#a89888` `"محمي · لا يظهر إلا بلمسة"`. Open: `#ffb47a`, `500`, `.hint` (`"المس للنسخ"` / `"تم النسخ"` / `"تعذّر النسخ"`) + `.sec` LTR (`"<N>s"`). | Locked footer was completely invisible in `before_large_350x170_api29/34.png` (Arabic missing/clipped in Robolectric & `singleLine="true"`). Open state was only inside deleted overlay. | Render/apply footer with bundled `thmanyah_sans_regular.otf` (or sharp text/bitmap fallback ensuring Arabic renders identically at API 29–36), swapping cleanly between locked and open footer (`hint` + LTR `sec`). |
| **Quick Tile (`OnyxQuickTileService`)** | App Quick Tile entry point. | Currently opens `WidgetRevealActivity` (floating overlay). | Update per directive: clicking verifies biometric auth and opens `MainActivity` directly on the first selected widget account's `CodeDetailScreen` (or `Main` list if none), keeping tile labels/subtitles 100% secret-free. |

---

## 2. Empirical Probes Executed (API 29 & API 34)

From `PhaseADiagnosisProbeTest` (`./gradlew :app:testDebugUnitTest --tests "com.example.PhaseADiagnosisProbeTest"`):

1. **`RelativeLayout` + `ImageView(adjustViewBounds="true")` Aspect-Ratio Anchor (`LAYOUT_DIRECTION_RTL`):**
   - Verified on **both API 29 and API 34**:
     - Large (`350:170 = 2.059`):
       - `180×110dp` → `180.0×87.0dp` (ratio `2.069`)
       - `250×110dp` → `226.0×109.5dp` (ratio `2.064`)
       - `350×170dp` → `350.0×170.0dp` (ratio `2.059`)
       - `350×350dp` → `350.0×170.0dp` (ratio `2.059`, zero vertical stretching!)
       - `500×170dp` → `350.0×170.0dp` (ratio `2.059`)
     - Small (`169:169 = 1.000`):
       - `110×110dp`, `169×169dp`, `300×169dp`, `169×300dp` → `110×110`, `169×169`, `169×169`, `169×169` (ratio `1.000`).
   - Note: Using `ALIGN_LEFT`/`ALIGN_RIGHT`/`ALIGN_TOP`/`ALIGN_BOTTOM` (physical rules, NOT `ALIGN_START`/`ALIGN_END`) guarantees exact alignment in both RTL (`ar`) and LTR (`en`).
   - Combined with API 31+ `RemoteViews(Map<SizeF, RemoteViews>)` + `OPTION_APPWIDGET_SIZES` and API 29 `getAppWidgetOptions()` (`MIN_WIDTH` / `MAX_HEIGHT`), both the card aspect ratio **and** internal scaled geometry stay proportional without distortion.

2. **`Chronometer` inside `RemoteViews` (`api29`, `api34`):**
   - Probe output with `isCountDown = true`, `format = "%s"`, Arabic locale (`ar`): `text='٠٠:٢٥'` (Arabic-Indic `MM:SS`, NOT `"25s"` in English LTR as `.sec` requires). `Chronometer` also cannot turn `#ff6b82` at `<= 5s`.
   - Resolution: During the ≤30s `.open` state only, `WidgetRelockScheduler` schedules active `1s` foreground ticks (while screen is interactive and session active, strictly ≤30s) to update `"<N>s"` LTR text, `#ff6b82` low-time color, live OTP bitmap timer sweep (`computeDisplayedProgress` + `computeTimerGlowStops`), and exact 30s TOTP boundary rollover.

3. **Real-Time Locked Ghost Animation (`ProgressBar` / `AnimatedVectorDrawable`):**
   - `VectorDrawable` is `isAnimatable=false`; `ProgressBar` indeterminate / `AnimatedVectorDrawable` runs blindly without wall-clock `System.currentTimeMillis() % 30000` TOTP phase synchronization, cannot express the multi-stop text gradient sweep, and cannot switch colors at `<= 5s`.
   - **Honest `(ج)` Classification**: When the widget is **locked**, OS `RemoteViews` forbids waking the app every second cleanly (`updatePeriodMillis="0"`, zero locked alarms/jobs/services). Therefore, the locked blurred ghost renders an accurate snapshot gradient at draw time (`elapsed` phase without fake red `<= 5s` alert), rather than continuous background animation.

4. **Official `android docs` Citations:**
   - `kb://android/develop/ui/views/appwidgets/layouts` (`RemoteViews(Map<SizeF, RemoteViews>)`, `OPTION_APPWIDGET_SIZES`, `targetCellWidth/Height`, `minResizeWidth/maxResizeWidth`)
   - `kb://android/develop/ui/views/appwidgets/index` (`updatePeriodMillis="0"`, `6 * width * height` per-widget bitmap memory cap, avoid `partiallyUpdateAppWidget` for bitmaps)
   - `kb://android/develop/ui/views/appwidgets/enhance` (`setViewLayoutWidth`/`Height`, `setViewLayoutMargin`)
   - `kb://android/about/versions/14/changes/schedule-exact-alarms` & `kb://android/develop/background-work/services/alarms` (`SCHEDULE_EXACT_ALARM` denied by default on API 33+; use `setExactAndAllowWhileIdle` on API <31 and `canScheduleExactAlarms()` else `setAndAllowWhileIdle` + `JobScheduler` fallback on API 31+ with zero special permissions).

---

## 3. Root-Cause Findings from `before` PNG Inspection (`before_*_api29.png` & `api34.png`)
1. **Stretched Square**: `before_large_350x350_stretched_api29.png` stretches `widget_card_bg` vertically to `1:1` instead of staying `350:170` (`2.059:1`) centered over transparent space.
2. **Heavy Black Outline**: Both `ic_widget_fingerprint.xml` and `ic_widget_padlock.xml` draw a `strokeWidth="4.0"` `#CC000000` stroke under the icon path.
3. **Tiny Flat Ghost Digits**: `WidgetGhostBitmaps.kt` draws `44px` raw px (`22dp` at 2x density) in a flat orange gradient, less than half the CSS `42dp` height.
4. **Missing Circle Initials & Arabic Footer**: `before_large_350x170_api29.png` and `api34.png` show completely empty monogram circles (`widget_large_letter`, `widget_slot_0/1/2_circle`) and missing Arabic footer (`widget_large_footer`) due to `singleLine="true"` + fixed-size `TextView` / missing Arabic font glyphs in headless `RemoteViews` inflation.
5. **Floating Overlay Existence**: `WidgetRevealOverlay.kt` and `WidgetRevealActivity.kt` mount a separate floating Compose card instead of updating the launcher widget directly.

---

## 4. Implementation Plan (Phases B–F)
- **Phase B**: Rebuild Large & Small XMLs + previews around transparent roots + `RelativeLayout`/`adjustViewBounds` aspect anchors (`350:170` / `169:169`) + scaled dimensions; update `onyx_widget_large_info.xml` / `onyx_widget_small_info.xml`; implement uniform scale buckets in `OnyxWidgetRenderer` (`OPTION_APPWIDGET_SIZES` + `RemoteViews(Map<SizeF, RemoteViews>)` on API 31+, `getAppWidgetOptions()` on API 29).
- **Phase C**: Render exact `155deg` outer rim + `38/37` corners + physical bottom-left copper radial wash (`0.10`/`0.22`) card chrome bitmap cleanly under `6*W*H`; render crisp `1.8`-stroke drop-shadowed fingerprint/padlock bitmaps; render crisp scaled monogram & account-switcher circle bitmaps (`0.42` vs `1.0` opacity, `1.12x` active scale) with bundled `thmanyah_sans_regular.otf`; fix `15/16` padding, `16dp` column gaps, `9dp` header gap, and Arabic/LTR typography.
- **Phase D**: Delete `WidgetRevealOverlay.kt`. Make `WidgetRevealActivity.kt` 100% invisible (zero View/Compose content, `FLAG_SECURE`, `excludeFromRecents`, `setRecentsScreenshotEnabled(false)`). Add in-widget `.open` rendering to `OnyxWidgetRenderer` (`TotpGenerator` + `computeDisplayedProgress` + `computeTimerGlowStops` bitmap, header relock click, stage sensitive-clipboard copy + `1.5s` `"تم النسخ"` / `"تعذّر النسخ"`, account switch without extending 30s timeout or replaying refill, `"<N>s"` LTR countdown, `<=5s` low alert). Add zero-permission process-death-safe `WidgetRelockScheduler` (`AlarmManager` + `JobScheduler` `WidgetRelockJobService` + dynamic `ACTION_SCREEN_OFF` + `BOOT_COMPLETED` / `MY_PACKAGE_REPLACED` + strict session expiry checks).
- **Phase E**: Upgrade `WidgetGhostBitmaps.kt` to density/scale-aware `42/46` & `25/27` CSS-matched ghost gradient bitmaps with `10`/`6` blur halo, honestly classified **(ج)** (static snapshot when locked, zero fake red).
- **Phase F**: Update `OnyxQuickTileService` + minimal `MainActivity`/`OnyxViewModel` deep-link so tile triggers biometric unlock and opens the first selected widget account's `CodeDetailScreen` (or Main if empty); audit manifest exports & `PendingIntent` immutability; execute full Robolectric visual/behavioral/security test suite (3 consecutive passes) + `compile_applet`.
