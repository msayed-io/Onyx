# Stage 1 — Feasibility Matrix & Empirical `RemoteViews` Verification (`Onyx` Widgets)

Every visual, motion, interaction, and responsive rule from `/public/assets/aistudio/widgets-live_8a1d0b97.html` is classified strictly into:
- **(أ) يصح داخل `RemoteViews` الأصلي** (Native launcher Home Screen widget across API 24–36)
- **(ب) يُنفَّذ أصلياً داخل `WidgetRevealActivity`** (Translucent Compose overlay after `BiometricPrompt`, zero static/fake placeholders)
- **(ج) مستحيل تقنياً أو محظور أمنياً في اللانشر** (Documented with empirical evidence & exact native alternative)

---

## 1. Empirical Probe Results (Robolectric API 29 vs API 34)
Before writing production widget code, a Robolectric probe verified `RemoteViews.apply()` behavior and bitmap memory budget:

| Capability Probed | API 29 Result | API 34 Result | Decision |
|---|---|---|---|
| `remoteViews.setFloat(id, "setAlpha", 0.42f)` | **FAILED** (`RemoteViews$ActionException: TextView can't use method setAlpha(float)`) | Succeeded | **Never call `setAlpha` or `setScaleX` via `setFloat` in `RemoteViews`**. Use dedicated drawable/text-color alpha & view padding resources so Android 10 (API 29) never crashes. |
| `remoteViews.setFloat(id, "setScaleX", 1.12f)` | **FAILED** (`RemoteViews$ActionException: TextView can't use method setScaleX(float)`) | Succeeded | **Replace with `setViewPadding` + `setTextSize`** (`30dp` inactive vs `34dp` active circle inside `42dp` slot) for API 24–36 parity. |
| `RemoteViews(Map<SizeF, RemoteViews>)` | N/A (< API 31) | **Succeeded** | Use `RemoteViews(sizeMap)` on API 31+ (`S`) paired with `getAppWidgetOptions()` (`OPTION_APPWIDGET_MIN_WIDTH/HEIGHT`) on API 24–30. |
| Blurred ghost `"888 888"` bitmap (`260x90 ARGB_8888`, `BlurMaskFilter`) | `93,600 bytes` (`6.5%` of `1,428,000` bytes ceiling at `700x340px` `2x`) | `93,600 bytes` | **Safe & fast**: well inside `system_server`'s `6 * width * height` per-widget limit; delivered via full `updateAppWidget` (no partial `ImageView` updates). |

---

## 2. Visual Elements Classification
| # | Element (`widgets-live.html`) | Target | Class | Technical Evidence & Implementation Strategy |
|---|---|---|---|---|
| 1 | Outer `38dp` squircle + `1px` `155deg` gradient rim | Launcher Widget | **(أ) مع تقريب** | Android XML `<gradient android:angle>` accepts only multiples of `45°`; use `135°` multi-stop XML `<layer-list>` (`#57FFFFFF` -> `#0FFFFFFF` -> `#1FFFFFFF` locked) — **0 bitmap bytes**, scales crisply across any resized cell size. Exact `155deg` rendered in `WidgetRevealActivity` **(ب)**. |
| 2 | Outer `box-shadow: 0 26px 50px` | Launcher Widget | **(ج) في اللانشر / (ب) في Reveal** | Android launcher clips `RemoteViews` to the widget frame; launchers provide host elevation on API 31+. Full `26dp`/`50dp` shadow renders natively inside `WidgetRevealActivity` **(ب)**. |
| 3 | Inner `37dp` obsidian surface + radial warm corner wash | Both | **(أ) + (ب)** | XML `<layer-list>` (`#100B09` solid + bottom-start radial copper `#22DA5A16` locked) in `RemoteViews`; `0.22f` copper radial glow in `WidgetRevealActivity` Compose canvas. |
| 4 | Header `.who`: `26x26dp` monogram circle, `14sp` issuer, `12sp` accountName (Large only) | Both | **(أ) + (ب)** | `RemoteViews` `LinearLayout` + `@drawable/widget_header_badge_bg` (`#2B1B14` fill + `1dp` `#29FFFFFF` stroke) + `singleLine`/`ellipsize=end`. **Tapping header in `WidgetRevealActivity` dismisses overlay**. |
| 5 | Blurred ghost `"888 888"` (Large) / `"888\n888"` (Small) | Launcher Widget | **(أ) عبر أصل ثابت مموّه** | `RenderEffect` cannot run on `RemoteViews` or API <31; pre-render static software `BlurMaskFilter` bitmaps (`93.6 KB` Large, `~64 KB` Small) using `Paint.MaskFilter` + gradient (`#FFC08A -> #EC722B`). Zero real digits; `importantForAccessibility="no"`. |
| 6 | Fingerprint (`36dp`, Large) / Padlock (`30dp`, Small) inside `58x58dp` target + double dark shadow | Launcher Widget | **(أ)** | Native `VectorDrawable`s with exact HTML SVG paths (`strokeWidth=1.8`, `round` cap/join) layered over soft `#D9000000` drop-shadow paths, centered in `58x58dp` clickable `FrameLayout` with `?android:attr/selectableItemBackgroundBorderless`. |
| 7 | Locked footer (`"محمي · لا يظهر إلا بلمسة"`, `12sp`) in Large only | Launcher Widget | **(أ)** | Native `TextView` (`#B8F0DDD2`), `maxLines=1`, `ellipsize=end`. |
| 8 | Vertical divider `.line` (`1dp` vertical fade) + 3 account circles `.accts` (`42dp` hit target, `30dp` -> `34dp` active circle) | Both | **(أ) + (ب)** | `RemoteViews`: 3 independent `FrameLayout` (`42x42dp`) touch slots (`setViewPadding` `6dp` inactive / `4dp` active, `setBackgroundResource` 42% vs 100% accent circle, `#6BFFFFFF` vs `#FFFFFFFF` initial, `#2A2420` muted when empty/unselected). Reveal: full `200ms` animated switcher. |
| 9 | Live OTP Code + `OnyxCodeTimerGlow` (`900ms` refill, `<=5s` red breathe, 60fps fill, reduced-motion) + `"المس للنسخ"` / `"تم النسخ"` / `"<sec>s"` | **Reveal Only** | **(ب)** *(و(ج) في اللانشر)* | **Forbidden in launcher `RemoteViews`** (security rule + no 60fps canvas + `updatePeriodMillis=0`). Implemented strictly in `WidgetRevealActivity` after `BiometricAuthenticator` verification, reusing `OnyxCodeTimerGlow` constants/behavior and Onyx `ThmanyahSansFamily`/`ThmanyahSerifTextFamily`. |
| 10 | Empty state (`"لا توجد حسابات"` + 3 disabled `#2A2420` dots, Small without dots) | Both | **(أ)** | Tapping empty widget opens `MainActivity` cleanly (`PendingIntent.FLAG_IMMUTABLE`). |

---

## 3. Motion, Interaction & Responsive Rules Classification
| Rule | Classification | Implementation |
|---|---|---|
| Launcher tap unlock button / card -> open biometric prompt | **(أ) -> (ب)** | `PendingIntent.getActivity(..., WidgetRevealActivity)` with `FLAG_IMMUTABLE` (slot index / widget mode only — **zero secrets/codes**); launcher automatically passes `intent.sourceBounds`. |
| Launcher tap avatar slot `0`/`1`/`2` -> switch account | **(أ)** | `PendingIntent.getBroadcast(..., ACTION_SELECT_SLOT)` updates active index in `WidgetSelectionStore` & runs `AppWidgetManager.updateAppWidget` (no timers). |
| Reveal `900ms easeOutCubic` refill on reveal & step rollover; **new code immediately copyable** | **(ب)** | Compose `WidgetRevealActivity` tracks reveal timestamp & rollover step; tapping copy copies live TOTP immediately regardless of refill progress. |
| Reveal `200ms` avatar opacity (`0.42 <-> 1.0`) & scale (`1.0 <-> 1.12`) without replaying `900ms` refill on switch | **(ب)** | `animateFloatAsState(tween(200))` for `.av`; Reveal preserves active reveal `bornElapsedMs` across slot switches in the same TOTP window so switching accounts swaps code & header smoothly without artificial refill replay. |
| Press feedback `scale(0.92)` on Reveal button / copy tap & `1500ms` `"تم النسخ"` / `"تعذّر النسخ"` | **(ب)** | Native Compose `animateFloatAsState` (`0.92f` while pressed) + `1500ms` coroutine reset + `ClipDescription.EXTRA_IS_SENSITIVE` (API 33+) + 30s clipboard clear. |
| `SHOW = 30_000ms` auto-hide, `.who` header tap hide, `onPause`/background hide, Back & scrim dismiss | **(ب)** | `LaunchedEffect` 30s countdown + `onPause()` `finish()` + `WindowManager.LayoutParams.FLAG_SECURE`. |
| Responsive grid adaptation (`3x2`, `4x2`, `5x2`, `2x2`, `3x3`, `fontScale=1.3`) | **(أ) + (ب)** | `AppWidgetManager.getAppWidgetOptions()` + API 31+ `RemoteViews(Map<SizeF, RemoteViews>)` adjusting padding/typography proportions cleanly without clipping; Reveal adapts max width (`350.dp` Large / `169.dp`–`188.dp` Small) with `BoxWithConstraints` & `heightIn`. |
| Button press `scale(.92)` & `200ms` crossfade in launcher `RemoteViews` | **(ج)** | Not possible natively on `RemoteViews`; replaced with native borderless ripple feedback and crisp instant slot re-render. |
| Periodic `AlarmManager` / `WorkManager` / `updatePeriodMillis > 0` tick on home screen | **(ج)** *(محظور ومُلغى)* | `updatePeriodMillis="0"`. Event-driven updates ONLY (account/widget-selection mutations + user tap). |
