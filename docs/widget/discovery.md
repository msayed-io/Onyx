# Stage 0 — Discovery & Baseline Audit (`Onyx` Home Widgets & Quick Tile)

## 1. Environment Capabilities & Git Baseline
- **Build & JDK**: `java` present, Gradle wrapper (`./gradlew`) working, `compileSdk = 36 (minorApiLevel = 1)`, `minSdk = 24`, `targetSdk = 36`, Kotlin `2.2.10`, AGP `9.1.1`.
- **Testing & Inspection**:
  - `Robolectric 4.16.1` configured (`isIncludeAndroidResources = true`) — verified functional for API 29, 34, 36 tests (never use API 37).
  - Baseline unit & Compose UI test run (`./gradlew :app:testDebugUnitTest`): **BUILD SUCCESSFUL**.
- **Unavailable Runtime Tools (Honesty Boundary)**:
  - `adb` binary exists at `/opt/android/sdk/platform-tools/adb`, **no** Android Emulator binary (`emulator`), **no** connected physical device or running emulator, and **no** Chromium/Playwright browser binary in the container.
  - Therefore: real home-screen launcher pinning/resizing/reboots, visual screenshots from a device, and hardware `BiometricPrompt` UX cannot execute inside this container and will be explicitly tracked in **«غير مُتحقَّق منه»** alongside an Android 10 manual checklist.
- **Git Baseline**:
  - Workspace started without `.git`. Initialized a local Git repository with a baseline snapshot commit of the untouched app (`chore: baseline pre-widget snapshot`), and created feature branch `feat/home-widget`.

---

## 2. Read-Only Codebase Audit (Key Modules & Zero Existing Widget Surface)
Confirmed via `find app/src -maxdepth 5 -type f`: **zero** existing `AppWidgetProvider`, `TileService`, `WidgetRevealActivity`, or widget XML layouts/metadata.

### Existing Architecture & Contracts
| Layer | File(s) | Verified Role |
|---|---|---|
| **Domain Model** | `model/OnyxAccount.kt` | `id`, `issuer`, `accountName`, `secret`, `algorithm`, `digits` (`6`/`8`/`5` Steam), `period` (`effectivePeriod = 30` for Steam), `addedDate`, `type` (`TOTP`, `HOTP`, `STEAM`), `counter`, `badgeLetter` (`GL` for GitLab else first upper char). **No `color` field** — widget circle accent colors must be mapped deterministically from account ID/issuer in widget metadata without modifying `OnyxAccount`. |
| **Crypto / OTP** | `crypto/TotpGenerator.kt` | `generateCodeForAccountOrNull(account, timeSeconds)` supports TOTP (`SHA-1`/`256`/`512`), Steam Guard (`5` chars), and HOTP; `getRemainingSeconds(period, timeSeconds)` and `formatCodeWithDot`. **Zero edits allowed**. |
| **Timer & Glow** | `ui/components/OnyxCodeTimerGlow.kt` | Live Compose `Canvas` timer using exact HTML curve: `P = 1.25f * displayedProgress - 0.08f`, text stops `(0, u1=max(0, P-0.18), u2=max(u1, P-0.02), u3=max(u2, P+0.05), u4=1)`, glow stops `(0, g1=max(0, P-0.26), g2=max(0, P-0.04), g3=max(0, P+0.08), 1)`, glow alpha `0.75f`, `BLUR_TO_FONT_RATIO = 0.24f`, `REFILL_DURATION_MS = 900f` (`easeOutCubic`), `<= 5s` red shift + `1000ms` breathe (`1.0 <-> 0.72` via `CubicBezierEasing(0.42f, 0f, 0.58f, 1f)`), `prefers-reduced-motion` static per-second mode. **Zero edits allowed**. |
| **Biometric Auth** | `security/BiometricAuthenticator.kt` | `FragmentActivity` + `androidx.biometric.BiometricPrompt`: `BIOMETRIC_STRONG or DEVICE_CREDENTIAL` on API 30+, `BIOMETRIC_WEAK or DEVICE_CREDENTIAL` on <30. `isAvailable(context)` + `authenticate(...)`. **Zero edits allowed**. |
| **Encrypted Storage** | `data/AccountsStore.kt`, `data/TrashStore.kt`, `security/SecurityPreferences.kt` | EncryptedSharedPreferences (`EncryptedFile` / MasterKey) excluded from Auto Backup & Device Transfer via `res/xml/backup_rules.xml` & `data_extraction_rules.xml`. **Zero edits to existing stores**. |
| **State & Routing** | `viewmodel/OnyxViewModel.kt`, `MainActivity.kt` | Holds `accounts`, `trashedAccounts`, `currentTimeSeconds`, `userMessage`, `clipboardClearJob` (`CLIPBOARD_TTL_MS = 30_000L`, `ClipDescription.EXTRA_IS_SENSITIVE` on API 33+, `clearPrimaryClip()` on API 28+). `MainActivity` applies `FLAG_SECURE` dynamically via `isScreenshotAllowedForScreen`. |
| **Detail UI & Toggle Style** | `ui/screens/CodeDetailScreen.kt`, `ui/screens/SettingsScreen.kt`, `ui/components/IosSwitch.kt` | `CodeDetailScreen` uses `onyxCardSurface(CardShape)` grouped rows (`48.dp` height, `16.dp` horizontal padding, `0.5.dp` `Separator` divider) and only renders action rows when `!isTrashed`. Switch toggle uses `IosSwitch` (`51.dp x 31.dp`, `#DA5A16` active / `SystemGray4` inactive). |
| **Brand & Resources** | `ui/components/OnyxEmblem.kt`, `res/drawable-nodpi/onyx_logo_transparent.png`, `res/drawable/ic_splash_logo.xml` | Transparent Onyx brand emblem; vector/raster icons available. |

---

## 3. Onyx Identity vs HTML Prototype (`widgets-live_8a1d0b97.html`) Mapping & Conflicts Table

### Color Role Mapping
| Semantic Role | Onyx Existing Token (`Color.kt` / `OnyxCodeTimerGlow.kt`) | HTML Prototype (`widgets-live_8a1d0b97.html`) | Widget & Reveal Resolution |
|---|---|---|---|
| **Base Obsidian Background** | `SystemBackground = #100B09` | `#0b0908` | Use Onyx `#100B09` (`@color/onyx_obsidian`) with warm copper corner radial wash (`rgba(218, 90, 22, 0.12)` locked / `0.22` open) matching Onyx identity. |
| **Elevated Surface / Badge** | `SecondarySystemBackground = #1E1410`, `TertiarySystemBackground = #2B1B14` | `#2a2420` | Use `#2B1B14` / `#2A2420` espresso circle for header `.letter` & disabled empty account dots. |
| **Primary Brand Accent** | `OnyxAccent = #DA5A16`, `OnyxAccentBright = #EC722B` | `--c: #e0661e`, `--e: #ff7a2b` / `#ff9a57` | Widget chrome uses `#EC722B` / `#DA5A16` (locked icon, reveal border accent); live OTP Reveal reuses `OnyxCodeTimerGlow` exact constants (`#FFFFFFFF`, `#FFFF9A57`, `30% #FFF5EDE7`). |
| **Low-Time Alert (`<= 5s`)** | `ColorHiLow = #FFE3E7`, `ColorEdgeLow = #FFFF6B82`, `ColorGlowBgLow = #FFFF4D6A` | `--hi: #ffe3e7`, `--e: #ff6b82`, `--c: #ff4d6a` | **Exact 1:1 match** with `OnyxCodeTimerGlow.kt`. |
| **Primary & Secondary Text** | `Label = #FFFFFFFF`, `SecondaryLabel = #B8F0DDD2` | `#f6ede4`, `#a89888`, `#ffb47a` | Use Onyx `Label` (`#FFFFFFFF`) and `SecondaryLabel` (`#B8F0DDD2` / muted `#A89888`), and warm copper-peach `#FFB47A` for active Reveal footer. |

### Typography Role Mapping
| Role | Onyx Bundled Font (`Type.kt`) | HTML Reference | Reveal & Widget Mapping |
|---|---|---|---|
| **Monogram Badges / Headers** | `ThmanyahSerifDisplayFamily` (`thmanyah_serif_display_bold.otf`) | Inter 700 | Use `ThmanyahSerifDisplayFamily` in Reveal Activity badges; in native `RemoteViews` `<TextView>` XML (which ignores custom XML `@font/...` reliably across launcher processes <API 26/ROMs), test empirically in Stage 1 or render letter/ghost glyphs safely. |
| **UI Labels / Service Name / Footer** | `ThmanyahSansFamily` (`thmanyah_sans_regular.otf`), `ThmanyahSerifTextFamily` | `IBM Plex Sans Arabic` / `Inter` | Use bundled `ThmanyahSansFamily` / `ThmanyahSerifTextFamily` in `WidgetRevealActivity` & `CodeDetailScreen`. |
| **OTP Digits & Countdown Seconds** | `ThmanyahSansFamily`, `tnum` tabular figures, `LayoutDirection.Ltr` | `Inter 600` tabular-nums | `OnyxCodeTimerGlow` (`ThmanyahSansFamily`, `tnum`, `LayoutDirection.Ltr`, `letterSpacing = 1.sp`). |

### Conflicts Table (HTML vs Onyx Codebase)
1. **Background & Brand Copper**: HTML uses `#0b0908` + `#e0661e`; Onyx uses `#100B09` + `#DA5A16` / `#EC722B`. **Decision**: Preserve Onyx palette (`#100B09`, `#DA5A16`, `#EC722B`) in both widgets and `WidgetRevealActivity`, while keeping `OnyxCodeTimerGlow` constants untouched (`#FFFFFFFF`, `#FFFF9A57`, `#FFFF4D6A`).
2. **Fonts**: HTML loads Google Fonts `IBM Plex Sans Arabic` & base64 `Inter`; Onyx bans network fonts and bundles local `Thmanyah` `.otf` fonts. **Decision**: Strictly use bundled Thmanyah fonts offline in `WidgetRevealActivity` and standard/custom-safe typography in `RemoteViews`.
3. **2-Line Small Reveal Code (`XXX\nXXX`) vs Single-Line `OnyxCodeTimerGlow`**: `OnyxCodeTimerGlow` enforces `maxLines = 1`. **Decision**: Leave `OnyxCodeTimerGlow.kt` 100% unmodified; for Small Reveal (`XXX\nXXX` or 5-char Steam / 8-digit code), render two synchronized `OnyxCodeTimerGlow` rows stacked tightly (`lineHeight = 27.sp` equivalent) OR document synchronized reveal rendering cleanly while honoring `accountKey` and exact `OnyxCodeTimerGlow` math. Note: On account switch inside Reveal, check `TimerGlowDisplayTracker` interaction — if switching slots uses distinct `accountKey`, `TimerGlowDisplayTracker` replays `900ms` refill when a new key appears vs HTML `draw(w)` preserving `w.born`; evaluate Stage 4 implementation so switching behaves faithfully without touching `OnyxCodeTimerGlow.kt`!
4. **Account Avatar Color**: HTML passes `color` on each account object; `OnyxAccount` has no color field. **Decision**: Derive a deterministic, accessible warm-copper/obsidian-harmonized accent color per `account.id` in widget metadata projection without modifying `OnyxAccount`.
5. **Security Boundary**: HTML keeps `secret` in JS memory on the page; Android native Home Widget `RemoteViews` **MUST NEVER** receive secrets, keys, or generated OTP digits. Only encrypted storage inside the app process + biometric-gated `WidgetRevealActivity` ever touch `TotpGenerator` and secrets.

---

## 4. Official Android Documentation Findings (`android docs fetch`)
1. **App Widgets (`AppWidgetProvider` / `RemoteViews`)**:
   - Declare `updatePeriodMillis="0"` in `AppWidgetProviderInfo` XML when event-driven updates suffice (no polling).
   - Provide `targetCellWidth`/`targetCellHeight` (API 31+) alongside `minWidth`/`minHeight`, `minResizeWidth`/`minResizeHeight`, `maxResizeWidth`/`maxResizeHeight`, and `previewLayout` (API 31+) + `previewImage` (<31).
   - Support responsive sizes via `AppWidgetManager.getAppWidgetOptions()` (`OPTION_APPWIDGET_MIN_WIDTH/HEIGHT`) and API 31+ `RemoteViews(Map<SizeF, RemoteViews>)`.
   - **Memory limit**: `system_server` enforces a per-widget bitmap memory ceiling (`6 * width * height` bytes). Never use `partiallyUpdateAppWidget` to swap `ImageView` bitmaps/icons; always use full `updateAppWidget` or vector/shape drawables.
2. **Quick Settings Tile (`TileService` & Placement API)**:
   - Manifest `<service>` requires `android:exported="true"` and `android:permission="android.permission.BIND_QUICK_SETTINGS_TILE"`, `ACTION_QS_TILE` intent filter, and optional `TILE_CATEGORY` metadata.
   - Launch activity cleanly via `startActivityAndCollapse(PendingIntent)` on API 34+ (`Intent.FLAG_ACTIVITY_NEW_TASK`, `PendingIntent.FLAG_IMMUTABLE`), and `startActivityAndCollapse(Intent)` on <34 (suppressed deprecation for compat).
   - Starting Android 13 (API 33), `StatusBarManager.requestAddTileService(...)` provides a non-nagging, one-shot system prompt to pin the tile when the user first enables widget/tile features.

---

## 5. Baseline Verification Output
- Command: `./gradlew :app:testDebugUnitTest`
- Result: **BUILD SUCCESSFUL** (all existing unit & Robolectric tests green on commit baseline).
