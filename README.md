<div align="center">

# SensorKit

**Precision Android Sensor & Hardware Toolbox for ARM64 & ARMv7**  
**مجموعة أدوات احترافية لمستشعرات وعتاد أندرويد (ARM64 و ARMv7)**

[English](#english) • [العربية](#arabic) • [Download APKs / تحميل APK](#download--التحميل)

![Platform](https://img.shields.io/badge/Android-7.0%2B%20(API%2024%E2%80%9337)-10B981?style=flat-square&logo=android&logoColor=white)
![Architecture](https://img.shields.io/badge/ABI-arm64--v8a%20%7C%20armeabi--v7a-22D3EE?style=flat-square)
![Privacy](https://img.shields.io/badge/Privacy-100%25%20Offline-818CF8?style=flat-square)
![Tech](https://img.shields.io/badge/Built%20with-Kotlin%20%2B%20Compose-F59E0B?style=flat-square)

</div>

---

## Download & التـحميل

> **Tip:** Replace `YOUR_USERNAME/YOUR_REPO` below with your GitHub repository path after pushing, or open the hosted `index.html` (GitHub Pages) which automatically resolves your latest direct `.apk` download links.

| Architecture | File Pattern | Best For | Direct Link |
| --- | --- | --- | --- |
| **ARM64 (ARMv8-A)** | `SensorKit-<tag>-arm64-v8a.apk` | Modern 64-bit phones & tablets (recommended) / الهواتف الحديثة 64 بت | [Latest Release](https://github.com/YOUR_USERNAME/YOUR_REPO/releases/latest) |
| **ARMv7 (ARMv7-A)** | `SensorKit-<tag>-armeabi-v7a.apk` | Older 32-bit Android devices / الأجهزة الأقدم 32 بت | [Latest Release](https://github.com/YOUR_USERNAME/YOUR_REPO/releases/latest) |
| **Checksums** | `SHA256SUMS.txt` | Verify download integrity / التحقق من سلامة الملف | [Latest Release](https://github.com/YOUR_USERNAME/YOUR_REPO/releases/latest) |

---

<a id="english"></a>
## 🇬🇧 English Overview

**SensorKit** is a clean, offline-first Android sensor and hardware diagnostics toolbox built with **Kotlin**, **Jetpack Compose**, and **Material Design 3**. Every tool uses real native Android sensor and hardware APIs—zero simulated values, zero ads, and zero internet permission required.

### Included Tools (19 Instruments)

| Category | Tool | Hardware / Sensor Used | Highlights |
| --- | --- | --- | --- |
| **Orientation** | Compass | Rotation Vector / Mag + Accel | True azimuth, cardinal readout, target bearing lock, haptic ticks |
| **Orientation** | Bubble Level | Accelerometer | 2D bullseye + dual X/Y spirit vials, surface zero calibration, level lock |
| **Orientation** | Protractor / Inclinometer | Accelerometer | Live slope angle arc, percent grade conversion, hold reading |
| **Light & Sound** | Torch & Strobe | Camera2 Torch + Screen | Steady LED, intensity slider (API 33+), variable Hz strobe, SOS Morse, screen light panels |
| **Light & Sound** | Sound Meter (dB) | Microphone (`AudioRecord`) | Real-time RMS dB SPL gauge, sparkline history, Min/Avg/Peak, mic calibration |
| **Light & Sound** | Lux Light Meter | Ambient Light Sensor | Live illuminance in lux / foot-candles, lighting zone guide, sparkline & peaks |
| **Light & Sound** | Tone Generator | PCM `AudioTrack` | Sine, Square, Triangle & Sawtooth synth (40 Hz–12 kHz) with presets |
| **Motion & Field** | Metal Detector | Magnetometer | 3-axis µT readout, baseline zeroing, live spike graph & haptic alert |
| **Motion & Field** | G-Force Meter | Accelerometer | Live 3-axis chart, magnitude in G and m/s², peak capture |
| **Motion & Field** | Gyroscope | Gyroscope | 3D gimbal ring visualizer, rad/s axis traces & peak velocity |
| **Motion & Field** | Seismometer | Linear Accel / Accel | Real-time tremor scope, adjustable gain/sensitivity, peak shock capture |
| **Environment** | Barometer & Altimeter | Pressure Sensor | hPa/mbar, inHg, PSI, barometric altitude, QNH sea-level reference slider |
| **Environment** | GPS Speedometer | GNSS (`LocationManager`) | Speed (km/h or mph), max speed, altitude, accuracy, heading & copyable coordinates |
| **Environment** | Prox & Step Counter | Proximity + Step Counter | Near/far wave trigger counter & low-power hardware pedometer |
| **Utilities** | Ruler & Unit Converter | Display DPI Metrics | Physical cm/inch dual-edge ruler + Length/Weight/Temp/Speed/Pressure converter |
| **Utilities** | Timer & BPM Metronome | Coroutines + Haptics | High-precision lap stopwatch + BPM metronome with tap tempo & accented beat |
| **Utilities** | Screen Test & RGB Lab | Full-Screen Canvas | Dead-pixel & OLED uniformity color sweeps + hex/RGB color mixer |
| **Utilities** | Haptic Lab | Vibrator / VibratorManager | Custom duration/amplitude pulse & diagnostic vibration patterns |
| **Utilities** | ARM64 System Inspector | System APIs | ABI list (`arm64-v8a` / ARMv8-A), SoC, cores, OS, RAM, storage, battery & sensor inventory |

### Additional Features
- **Live Sensors Tab:** Stream real-time values from all installed sensors with Normal / Smooth / Fast rate switching and pause/resume.
- **Device & Options Tab:** Full hardware specs, live battery telemetry (temp, voltage, current, health), RAM/storage bars, capability flags, and persistent settings via DataStore.
- **Themes & Units:** OLED Dark, Anodized Light, or System theme; Metric / Imperial units; haptic feedback & keep-screen-on toggles.
- **Adaptive Layout:** Bottom Navigation Bar on phones and Navigation Rail on tablets/foldables.

### Privacy & Minimal Permissions
SensorKit requests **no `INTERNET` permission** and collects **no analytics or personal data**. Optional runtime permissions are only asked when you open the specific tool:
- `RECORD_AUDIO` — Sound Meter (processed strictly in memory, never saved)
- `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` — GPS Speedometer
- `ACTIVITY_RECOGNITION` — Hardware Step Counter (Android 10+)
- `VIBRATE` — Normal install-time permission for haptics

### Manual GitHub Actions Release Workflow
1. Open your repository on GitHub → **Actions** tab.
2. Select **Build & Release APKs (ARM64 / ARMv7)** → **Run workflow**.
3. Optionally set a custom `release_tag`, `release_title`, `release_notes`, or enable `include_universal`.
4. Download `SensorKit-<tag>-arm64-v8a.apk` and `SensorKit-<tag>-armeabi-v7a.apk` from the **Releases** page.

> **Signing Secrets (Recommended for production updates):** Add `KEYSTORE_BASE64`, `STORE_PASSWORD`, and `KEY_PASSWORD` (for alias `upload`) under **Settings → Secrets and variables → Actions**.

### Build Locally
```bash
# Standard debug build
./gradlew :app:assembleDebug

# Split release APKs (arm64-v8a + armeabi-v7a)
./gradlew :app:assembleRelease -PenableAbiSplits=true
```

### Enable Landing Page (GitHub Pages)
Go to **Settings → Pages**, select **Deploy from a branch**, pick `main` and `/ (root)`, then save. The included `index.html` will automatically detect your repo and link directly to the latest ARM64 & ARMv7 APKs.

---

<a id="arabic"></a>
## 🇸🇦 نظرة عامة باللغة العربية

تطبيق **SensorKit** هو صندوق أدوات شامل ودقيق لاختبار وتشغيل مستشعرات وعتاد أجهزة أندرويد، مصمم بتقنيات **Kotlin** و **Jetpack Compose** و **Material Design 3** مع دعم كامل لمعماريتي **ARM64 (arm64-v8a)** و **ARMv7 (armeabi-v7a)**. جميع الأدوات تعتمد على المستشعرات الحقيقية للجهاز وتعمل **دون إنترنت بالكامل (100% Offline)** بدون إعلانات أو تتبع.

### أبرز الأدوات المضمنة (19 أداة حقيقية)
- **التوجيه والمستوى:** بوصلة حقيقية مع قفل الاتجاه، ميزان ماء دائري ومحوري مع المعايرة الصفرية، ومنقلة قياس الميول ونسبة الانحدار.
- **الإضاءة والصوت:** كشاف LED مع وضع الوميض ونداء SOS وإضاءة الشاشة، مقياس شدة الصوت بالديسيبل (dB)، مقياس شدة الإضاءة (Lux)، ومولد موجات صوتية (Sine / Square / Triangle / Sawtooth).
- **الحركة والمجال المغناطيسي:** كاشف معادن ومجال مغناطيسي (µT)، مقياس تسارع وقوة الجاذبية (G-Force)، جيروسكوب مع حلقة ثلاثية الأبعاد، ومقياس اهتزازات ورسم زلزالي.
- **البيئة والموقع:** بارومتر وقياس الارتفاع والضغط الجوي، عداد سرعة GPS مع الإحداثيات ونسخها، ومستشعر القرب مع عداد الخطوات.
- **أدوات عامة وتشخيص النظام:** مسطرة فعلية معايرة بالـ DPI مع محول وحدات، ساعة إيقاف وميترونوم نبضات (BPM)، فحص الشاشة والبكسلات الميتة ومختبر ألوان RGB، اختبار محرك الاهتزاز، ومفتش مواصفات النظام ومعمارية **ARMv8 / ARM64** والمستشعرات والبطارية.

### التثبيت من الإصدارات (Direct APK)
1. افتح صفحة [أحدث إصدار (Latest Release)](https://github.com/YOUR_USERNAME/YOUR_REPO/releases/latest) أو استخدم صفحة `index.html`.
2. للهواتف الحديثة اختر ملف **`arm64-v8a.apk`** (موصى به)، وللهواتف الأقدم 32 بت اختر **`armeabi-v7a.apk`**.
3. ثبّت الملف على هاتفك (فعّل خيار التثبيت من مصادر غير معروفة عند الطلب).

### الخصوصية والأذونات
- لا يطلب التطبيق إذن **الإنترنت (`INTERNET`)** ولا يجمع أي بيانات.
- يتم طلب أذونات الميكروفون أو الموقع أو عداد الخطوات فقط عند فتح الأداة المعنية.

### بناء الإصدارات تلقائياً عبر GitHub Actions
1. افتح تبويب **Actions** في المستودع.
2. اختر **Build & Release APKs (ARM64 / ARMv7)** ثم **Run workflow**.
3. سيتم بناء ملفات APK موقّعة لكل من `arm64-v8a` و `armeabi-v7a` ونشرها تلقائياً في صفحة **Releases** مع ملف `SHA256SUMS.txt`.
