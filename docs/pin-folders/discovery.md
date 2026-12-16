# Phase 0 — Discovery & Architecture Audit (Pin & Folders / التثبيت والتصنيفات)

## 1. Environment & Toolchain Inventory (Verified Facts)
- **AGP / Kotlin / SDK**: AGP `9.1.1`, Kotlin `2.2.10`, `minSdk = 24`, `targetSdk = 36`, `compileSdk = 36`, Compose BOM `2024.09.00`.
- **Available Blur / UI Dependencies**: `dev.chrisbanes.haze:haze:1.6.10` is already declared in `gradle/libs.versions.toml` and `app/build.gradle.kts:99`. No new Gradle dependencies are needed or added.
- **Robolectric Offline Test SDKs**: Local cache verifies `@Config(sdk = [29])` (Android 10) and `@Config(sdk = [34])` (Android 14) with `Robolectric 4.16.1`. Note: `GraphicsMode.NATIVE` + full `MainScreen` on API 34 hits Robolectric Skia host `RuntimeShader` limitation in `ProgressiveTopBlur.kt:102` (`cannot swizzle value of type 'shader'`), whereas API 29 `GraphicsMode.NATIVE` renders full `MainScreen` to real `ARGB_8888` bitmaps via `ViewGroup.draw(Canvas)`, and API 34 renders all standalone Compose UI components and tests cleanly.
- **No Headless Browser / Live Device in Sandbox**: No Chromium/Playwright binary and no running Android emulator or ADB device exist in this build container. Visual reference parity is verified directly from the full HTML/CSS/JS specification (`step_518_media_0.html`) and native Robolectric PNG captures; on-device physical behavior (touch feel, hardware 60fps `dumpsys gfxinfo`, OLED luminance) is marked **«غير مُتحقَّق منه»** with a targeted Android 10 checklist.
- **No Git Repository in Workspace**: `.git` is not initialized in `/app/applet`; therefore git branching/commits are reported as unavailable in this environment, and rollback relies on file-level change inventory + debug APK verification.

## 2. Official Android Documentation References (`android docs`)
- `kb://android/develop/ui/compose/graphics/blur/overview` — `Modifier.blur` / `RenderEffect` support starts on Android 12+ (API 31); earlier APIs require non-blur surface fallbacks.
- `kb://android/develop/ui/compose/lists` — `LazyColumn` state, stable keys, `contentType`, and avoiding nested same-axis scrollables.
- `ProgressiveTopBlur.kt` (existing app baseline) — establishes Onyx's dual-tier visual strategy: live GPU shader on newer APIs (API 33+) and clean dark gradient/solid fallback on Android 10–12 (API 29–32).

## 3. Codebase Line-by-Line Findings
1. **Main Screen (`app/src/main/java/com/example/ui/screens/MainScreen.kt:50–303`)**:
   - Uses `OnyxAtmosphericBackground`, `LazyColumn(state = listState)`, `FloatingCapsuleHeader`, `ProgressiveTopBlurOverlay`, `CopiedToast`, `FloatingActionButton`.
   - `main_storage_status_text` (lines 122–162) renders backup status/account count and navigates to BackupSync on click.
   - All accounts render inside a single `Column(Modifier.onyxCardSurface(CardShape))` (lines 185–226) separated by `0.5.dp` `HorizontalDivider`.
   - Header (lines 241–274) has `startContent` ("Onyx") and `endContent` (single Search `IconButton`).
2. **Account Row & Gestures (`app/src/main/java/com/example/ui/components/AccountCodeCard.kt:65–240`)**:
   - Uses `detectTapGestures(onTap = ..., onDoubleTap = ...)` at lines 88–96. Single tap waits `ViewConfiguration.doubleTapTimeoutMillis` (~300ms) only because `onDoubleTap` is registered; double tap opens `CodeDetail`.
   - Row structure: `40.dp` monogram circle (`badgeLetter`), `12.dp` gap, `issuer` (`16.sp SemiBold ThmanyahSansFamily`) + optional `HOTP · #N` / `Steam Guard` caption, trailing `OnyxCodeTimerGlow` (TOTP) or code + `34.dp` refresh button (HOTP).
   - `CopiedToast` (lines 210–239) supports custom `text: String?` parameter (`bottom = 92.dp`).
3. **Header & Windows (`app/src/main/java/com/example/ui/components/FloatingCapsules.kt:47–266`)**:
   - `FloatingCapsuleSurface` uses `minHeight = 48.dp`, `CapsuleShape`, double shadow, and `onyxCardSurface`.
   - `MainActivity.kt:142–193` hosts sibling `screenComposeView` + `overlayComposeView` (`ExpandingLabelPillNavBar` bottom pill) and enforces `FLAG_SECURE` via `syncScreenCapturePolicy` on `Main`, dialogs, and sheets (`MainActivity.kt:778–790`).
4. **ViewModel, Trash & Search (`OnyxViewModel.kt`, `SearchScreen.kt`, `CodeDetailScreen.kt`)**:
   - `OnyxViewModel.deleteAccount(id)` (`OnyxViewModel.kt:563–579`) moves accounts to encrypted 30-day Trash, shows `trash_moved_toast`, and navigates to `EmptyState` only when all active accounts are deleted.
   - `CodeDetailScreen.kt:671–704` shows `AlertDialog` with `SecureFlagPolicy.SecureOn` (`detail_delete_confirm_title` / `detail_delete_confirm_message`) before triggering `authenticateMandatory` + `viewModel.deleteAccount`.
   - `SearchScreen.kt:59–66` matches `issuer.contains(query, ignoreCase = true) || accountName.contains(query, ignoreCase = true)`.

## 4. Reference-to-Onyx Color & Token Mapping + Conflict Log
| Reference Token (`onyx-pin-folders.html`) | Onyx Token (`Color.kt`) | Conflict / Resolution |
|---|---|---|
| `--o: #e0661e` (orange accent, Done circle, active dot) | `OnyxAccent` (`#FFDA5A16`) | Matched Onyx burnt copper-orange (`#DA5A16`) for brand consistency. |
| `--e: #ff9a57` (bright orange, active icon tint, pin, check) | `OnyxAccentBright` (`#FFEC722B`) | Matched Onyx bright copper accent for high contrast against espresso dark. |
| `--t: #f6ede4` (primary ink) | `Label` (`#FFFFFFFF`) | Kept crisp white `Label` used across Onyx rows/headers. |
| `--m: #a89888` (subline, grip, empty text) | `SecondaryLabel` (`#B8F0DDD2`) | Mapped to `SecondaryLabel` for consistent warm alabaster mist contrast (>= 4.5:1). |
| `--c: rgba(26,18,14,.92)` (capsule), `.menu.solid: #271c17` | `SecondarySystemBackground` (`#1E1410`) / `SystemGray6` (`#1A1310`) | Capsule keeps Onyx `onyxCardSurface` harmony with subtle dark espresso fill; solid category menu uses `Color(0xFF271C17)` / `TertiarySystemBackground` hybrid border `CardBorderTop`. |
| Dense Regular menu `rgba(36,27,22,.9)` + backdrop `rgba(12,7,4,.4)` | `TertiarySystemBackground.copy(alpha = 0.92f)` + `SystemBackground.copy(alpha = 0.48f)` | On API 31+ `hazeEffect` blurs underlying UI behind backdrop; on API 29–30 backdrop uses `SystemBackground.copy(alpha = 0.62f)` scrim + crisp opaque-dense menu `0.96f` (classified (ب)). |
| Lifted/dragged row `#2a1e17` | `TertiarySystemBackground` (`#FF2B1B14`) | Near-identical obsidian-espresso elevated tone. |
| Count `#9d8a7c` / section label `#9d8a7c` | `SystemGray` (`#FF9E8A80`) | Exact role match (`> 4.5:1` on dark card). |
| Destructive `#ff6259` | `SystemRed` (`#FFFF3B4E`) | Uses Onyx's exact destructive red token. |
| Divider `rgba(255,255,255,.1)` | `Separator` (`#804A2A1C`) / subtle translucent white (`0.10f`) | Kept warm translucent hairline `Color.White.copy(alpha = 0.10f)` inside menus matching the reference dense material. |

## 5. Typography Mapping (`Type.kt`)
- **Controls, capsule search input, menu items, counts, section headers, buttons**: `ThmanyahSansFamily` (replaces `IBM Plex Sans Arabic` + `Inter`).
- **Editorial subline (`main_storage_status_text`, folder filter subline, modal description / empty state)**: `ThmanyahSerifTextFamily`.
- **Title `رموز التحقق`, `Onyx`, avatar monograms**: untouched (`ThmanyahSerifDisplayFamily`).

## 6. Storage & Metadata Architecture Plan
- `PinFoldersStore` (`EncryptedSharedPreferences` backed by `MasterKey` matching `AccountsStore`, with in-memory/test fallback only if Keystore unavailable in host test): stores ONLY non-secret metadata (`folders`: id/name/createdOrder, `accountFolderMap`: accountId->folderId, `pinnedIds`: max 3 globally, `customOrderIds`: ordered IDs).
- Folder selection (`activeFolderId: String?`) is **transient session state** (`null` = `"الكل"`) and resets to `null` on cold app launch.
- Forbidden Zone files (`OnyxAccount.kt`, `AccountsStore.kt`, `TrashStore.kt`, `OnyxVault.kt`, `TotpGenerator.kt`, `OnyxCodeTimerGlow.kt`, `BiometricAuthenticator.kt`, `ui/theme/*`, `Widget*.kt`) remain **100% untouched**.
- Baseline screenshots saved to `docs/pin-folders/evidence/before/before_main_populated_api29.png` and `before_main_empty_api29.png`.
