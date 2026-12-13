<div align="center">
  <img src="docs/assets/onyx-brand-lockup.png" alt="Onyx — local TOTP authenticator for Android" width="760">
  <p>
    <a href="#english">English</a> ·
    <a href="#العربية">العربية</a>
  </p>
  <p>
    <a href="https://github.com/msayed-io/Onyx/releases/latest"><img src="https://img.shields.io/github/v/release/msayed-io/Onyx?label=latest%20release" alt="Latest release"></a>
    <a href="https://github.com/msayed-io/Onyx/actions/workflows/android-release.yml"><img src="https://github.com/msayed-io/Onyx/actions/workflows/android-release.yml/badge.svg?branch=main" alt="Android build and release workflow"></a>
    <img src="https://img.shields.io/badge/Android-API%2024%2B-3DDC84?logo=android&logoColor=white" alt="Android API 24 and newer">
    <img src="https://img.shields.io/badge/Kotlin-2.2.10-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin 2.2.10">
    <a href="LICENSE"><img src="https://img.shields.io/badge/License-GPL--3.0--only-blue.svg" alt="GPL-3.0-only"></a>
  </p>
</div>

---

## English

Onyx is an Android authenticator that generates time-based one-time passwords (TOTP) on your device. Add an account by scanning a compatible QR code or entering its details, then copy the current verification code when needed.

[Download the latest APK](https://github.com/msayed-io/Onyx/releases/latest) · [Browse all releases](https://github.com/msayed-io/Onyx/releases) · [View the source](https://github.com/msayed-io/Onyx)

### Features

- Generate TOTP codes with SHA-1, SHA-256, or SHA-512, using 6 or 8 digits and a configurable period.
- Add accounts by scanning `otpauth://totp` QR codes or entering the issuer, account name, and secret manually.
- Import TOTP accounts from a Google Authenticator migration QR code. HOTP accounts are not supported.
- Search accounts, view their details, edit them, or delete them after confirmation.
- Export and import an encrypted Onyx vault file (`.ox`) using a password you choose.
- Optionally protect app access with Android's biometric or device-credential prompt.
- Use the app in Arabic or English, with right-to-left layout support.

### Data and security

Onyx does not require an account and does not provide cloud synchronization. Account records are stored locally in `EncryptedSharedPreferences`, with a key held in Android Keystore. TOTP codes are generated on the device. QR scanning is provided by Google ML Kit Barcode Scanning.

The manual backup is a separate, password-protected `.ox` file. Its current format uses AES-256-GCM and derives a 256-bit key with PBKDF2-HMAC-SHA256 (200,000 iterations). Use a long, unique backup password and keep it safe; Onyx cannot restore the vault without it.

The biometric prompt is an app-access gate. In the current implementation, it is not cryptographically bound to the key that encrypts account storage. The “hide codes” setting masks codes on the main list; codes can still appear in search results and account details. Code generation depends on the device clock.

### Build and test

You need Java 17, the Android SDK for API 36, and an internet connection for Gradle to resolve dependencies. The Gradle Wrapper downloads the project's Gradle version automatically. On Linux or macOS, run:

```bash
# Run local JVM tests
./gradlew --no-daemon testDebugUnitTest

# Build a debug APK
./gradlew --no-daemon assembleDebug
```

For a signed release build, provide an Android upload keystore and configure `ANDROID_KEYSTORE_PATH`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, and `ANDROID_KEY_PASSWORD`. Release signing keys are not included in the repository.

### Technology

Onyx is written in Kotlin and uses Jetpack Compose with Material 3 for its interface. CameraX and Google ML Kit Barcode Scanning support QR capture. AndroidX Biometric provides the system authentication prompt; AndroidX Security Crypto and Android Keystore protect locally stored account data. Kotlin Coroutines support asynchronous work.

The app supports Android API 24 and newer. The project compiles against Android API 36 and targets API 36.

### Releases and automation

The [Android Build and Release workflow](https://github.com/msayed-io/Onyx/actions/workflows/android-release.yml) runs JVM tests, builds and signs APK/AAB packages, checks the release signing certificate against the preceding release, and attaches the packages and SHA-256 checksums to a GitHub Release. The workflow runs on pushes to `main` and on manual dispatches.

### Current scope

Onyx currently supports TOTP, not HOTP. Its external account-migration flow supports Google Authenticator migration QR codes; a general importer for other authenticator apps is not included. Backups are created and restored manually as `.ox` files. Cloud synchronization is not implemented.

### License

Original Onyx source code is licensed under **GNU GPL-3.0-only**; see [`LICENSE`](LICENSE). Third-party libraries, fonts, and services retain their own terms and are not relicensed by the project license. See [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md) before redistribution. The GPL does not grant rights to use the Onyx name or logo as a trademark.

---

## العربية

Onyx تطبيق مصادقة لنظام Android ينشئ رموز التحقق المؤقتة TOTP على جهازك. أضف حسابًا بمسح رمز QR متوافق أو بإدخال بياناته يدويًا، ثم انسخ رمز التحقق الحالي عند الحاجة.

[تنزيل أحدث APK](https://github.com/msayed-io/Onyx/releases/latest) · [كل الإصدارات](https://github.com/msayed-io/Onyx/releases) · [المصدر على GitHub](https://github.com/msayed-io/Onyx)

### المزايا

- إنشاء رموز TOTP بخوارزميات SHA-1 أو SHA-256 أو SHA-512، وبستة أو ثمانية أرقام، مع فترة قابلة للضبط.
- إضافة الحسابات بمسح رموز `otpauth://totp` أو بإدخال الجهة واسم الحساب والمفتاح السري يدويًا.
- استيراد حسابات TOTP من رمز ترحيل Google Authenticator. لا يدعم التطبيق HOTP.
- البحث عن الحسابات، وعرض تفاصيلها، وتعديلها، وحذفها بعد التأكيد.
- تصدير خزنة Onyx مشفرة بامتداد `.ox` واستيرادها باستخدام كلمة مرور يختارها المستخدم.
- حماية فتح التطبيق اختياريًا بمطالبة Android للبصمة أو ببيانات اعتماد الجهاز.
- استخدام التطبيق بالعربية أو الإنجليزية مع دعم اتجاه RTL.

### البيانات والحماية

لا يتطلب Onyx حسابًا ولا يوفر مزامنة سحابية. تُحفظ سجلات الحسابات محليًا في `EncryptedSharedPreferences`، مع مفتاح محفوظ في Android Keystore. ويُنشأ رمز TOTP على الجهاز. وتوفر Google ML Kit Barcode Scanning مسح رموز QR.

النسخة الاحتياطية اليدوية ملف `.ox` مستقل ومحمي بكلمة مرور. يستخدم التنسيق الحالي AES-256-GCM، ويشتق مفتاحًا بطول 256 بت بواسطة PBKDF2-HMAC-SHA256 مع 200,000 تكرار. استخدم كلمة مرور طويلة وفريدة واحتفظ بها في مكان آمن؛ لا يمكن استعادة الخزنة من دونها.

مطالبة القياسات الحيوية بوابة لفتح التطبيق. في التنفيذ الحالي، لا ترتبط هذه المطالبة تشفيريًا بالمفتاح الذي يحمي تخزين الحسابات. خيار «إخفاء الرموز» يخفيها في القائمة الرئيسية فقط؛ وقد تظهر في نتائج البحث وتفاصيل الحساب. ويعتمد توليد الرموز على ساعة الجهاز.

### البناء والاختبار

تحتاج إلى Java 17 وAndroid SDK للواجهة البرمجية API 36 واتصال بالإنترنت كي ينزّل Gradle الاعتماديات. يحمّل Gradle Wrapper إصدار Gradle المحدد للمشروع تلقائيًا. على Linux أو macOS شغّل:

```bash
# تشغيل اختبارات JVM المحلية
./gradlew --no-daemon testDebugUnitTest

# بناء APK للتصحيح
./gradlew --no-daemon assembleDebug
```

لبناء إصدار موقّع، وفّر ملف Android upload keystore واضبط المتغيرات `ANDROID_KEYSTORE_PATH` و`ANDROID_KEYSTORE_PASSWORD` و`ANDROID_KEY_ALIAS` و`ANDROID_KEY_PASSWORD`. لا يتضمن المستودع مفاتيح التوقيع.

### التقنيات

كُتب Onyx بلغة Kotlin، ويستخدم Jetpack Compose وMaterial 3 للواجهة. تدعم CameraX ومكتبة Google ML Kit Barcode Scanning التقاط رموز QR. توفر AndroidX Biometric مطالبة التحقق النظامية، بينما تحمي AndroidX Security Crypto وAndroid Keystore بيانات الحسابات المخزنة محليًا. وتستخدم مهام الخلفية Kotlin Coroutines.

يدعم التطبيق Android API 24 فأحدث. يُبنى المشروع باستخدام Android API 36 ويستهدف API 36.

### الإصدارات والبناء الآلي

ينفذ [سير عمل Android Build and Release](https://github.com/msayed-io/Onyx/actions/workflows/android-release.yml) اختبارات JVM، ثم يبني APK وAAB ويوقّعهما. كما يتحقق من تطابق شهادة التوقيع مع الإصدار السابق ويرفق الملفات وبصمات SHA-256 بإصدار GitHub. يبدأ سير العمل عند الدفع إلى `main` أو عند تشغيله يدويًا.

### النطاق الحالي

يدعم Onyx رموز TOTP ولا يدعم HOTP. يقتصر مسار ترحيل الحسابات من التطبيقات الأخرى على رموز ترحيل Google Authenticator؛ ولا يوجد مستورد عام لبقية تطبيقات المصادقة. تُنشأ النسخ الاحتياطية وتُستعاد يدويًا بملفات `.ox`. المزامنة السحابية غير منفذة.

### الترخيص

كود Onyx الأصلي مرخّص بموجب **GNU GPL-3.0-only**؛ راجع ملف [`LICENSE`](LICENSE). تحتفظ المكتبات والخطوط والخدمات التابعة لأطراف أخرى بشروطها ولا يعيد ترخيصها ترخيص المشروع. راجع [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md) قبل إعادة التوزيع. لا يمنح GPL حق استخدام اسم Onyx أو شعاره كعلامة تجارية.
