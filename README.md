# Pixel Glass Launcher

A modern Android home screen launcher built in **Kotlin** and **Jetpack Compose**, targeting **Android 17 (API 37.1 / `targetSdk = 37`)** and tuned for the **Google Pixel 11 Pro** (6.3-inch 1280×2856 Super Actua LTPO OLED, 1–120Hz, Tensor G6).

## Highlights

- **Liquid Glass × Material 3 Expressive**
  - `MaterialExpressiveTheme` with `MotionScheme.expressive()`, dynamic Android 17 hues, and expressive accent presets.
  - Custom AGSL `RuntimeShader` refractive glass surfaces and animated iridescent Gemini search pill border glow, paired with native `window.setBackgroundBlurRadius` wallpaper frosting (zero uncompressed wallpaper bitmaps held in RAM).
- **Home Screen, Floating Pill Dock & Gemini Search**
  - Removable **At a Glance** header (tappable Date, Weather, and Clock/Alarm segments driven purely by system broadcasts).
  - Floating **Liquid Glass Pill Dock** (4–5 icons, drag-to-reorder with spring lift, optional horizontal pagination).
  - **Gemini-styled bottom search pill** with Voice Search, Google Lens, and direct Gemini triggers, plus Universal Local Search.
  - Crisp **Material 3 Expressive spring fade/scale return-to-home fallback** on `onResume()` / `ACTION_HOME` and edge-safe gestures compatible with Android 17's split Notifications / Quick Settings swipe zones.
- **Android 17 Compliance & Privacy**
  - `BoundedIconCache`: memory-capped LRU icon cache (4–12 MB) with deduplicated async decode (`Semaphore(4)`) and `onTrimMemory` eviction hooks to stay well within Android 17's `MemoryLimiter`.
  - `MemoryDiagnostics`: inspects `ApplicationExitInfo` history for both API 37.0/37.1 `"MemoryLimiter"` exits and API 37.2 reason `17`.
  - **Zero `READ_CONTACTS` permission**: contact search uses Android 17's session-only `ContactsPickerSessionContract`.
- **Community Upgrades**
  - Custom home/drawer grid sizes, icon scale, per-surface label toggles, third-party ADW/Nova icon pack support (`appfilter.xml`), and forced monochrome themed icons.
  - App drawer category tabs, custom drawer folders, hidden apps & Private Space / App Lock vault gated by device credentials.
  - Resizable, free-stacking `AppWidgetHost` widgets with reduced edge padding, cover folders (tap to open first app, swipe up to expand), optional left-most custom widget page, and optional minimal-privilege `ScreenLockAccessibilityService` for double-tap screen lock and split shade.

## Build & Verify

Requirements: JDK 17+, Android SDK Platform `37.1` (`compileSdk 37`, `minorApiLevel = 1`), Build-Tools `37.0.0`.

```bash
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

Debug APK output: `app/build/outputs/apk/debug/app-debug.apk`.

## Install & Set as Default Launcher (Pixel 11 Pro)

```bash
# 1. Verify device connection
adb devices

# 2. Install APK
adb install -r app/build/outputs/apk/debug/app-debug.apk

# 3. Set Pixel Glass as the default Home launcher
adb shell cmd role add-role-holder android.app.role.HOME com.pixelglass.launcher
adb shell cmd package set-home-activity com.pixelglass.launcher/.LauncherActivity

# 4. Launch immediately
adb shell am start -a android.intent.action.MAIN -c android.intent.category.HOME
```

Optional:

```bash
# Enable double-tap screen lock / split-shade Accessibility Service
adb shell settings put secure enabled_accessibility_services com.pixelglass.launcher/com.pixelglass.launcher.system.ScreenLockAccessibilityService
adb shell settings put secure accessibility_enabled 1

# Check memory footprint
adb shell dumpsys meminfo com.pixelglass.launcher

# Revert to stock Pixel Launcher
adb shell cmd role add-role-holder android.app.role.HOME com.google.android.apps.nexuslauncher
adb shell cmd package set-home-activity com.google.android.apps.nexuslauncher/.NexusLauncherActivity
```

## Stack

- Gradle `9.9.3` · Android Gradle Plugin `9.5.3` (built-in Kotlin) · Kotlin `2.4.21`
- Jetpack Compose BOM `2026.12.00` (Compose `1.13.1`, Material 3 `1.5.0`)
- Preferences DataStore `1.3.0` · `kotlinx-serialization-json` `1.11.0`
- `minSdk = 35` · `targetSdk = 37` · `compileSdk = 37.1`
