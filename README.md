# Kova Android Project v4

Kova is an offline-first personal focus timer for Android 8.0 (API 26) and newer. It provides a visible session timer, local app shortcuts, and an optional user-approved Internet Pause.

## Project configuration

- App: `Kova`
- Application ID / namespace: `com.kova.focus`
- Version: `4.0.0` (`versionCode` 4)
- Language: Kotlin, Android Views, XML resources
- `minSdk`: 26
- `compileSdk`: 34
- `targetSdk`: 34
- Android Gradle Plugin: 8.5.2
- Kotlin Gradle plugin: 1.9.24
- Gradle: 8.7
- Java / JVM target: 17

## Features

- Offline privacy policy acceptance (policy version 4).
- Launcher onboarding with required privacy and notification checks. Entry remains disabled until both required checks pass.
- Notification permission request on Android 13+ and a direct link to Kova's notification settings.
- Optional Android VPN consent for Internet Pause; it is never required to enter Kova or use the focus timer.
- When VPN consent is declined, Kova offers to start the timer without Internet Pause rather than silently discarding the user's requested timer.
- Optional link to Android battery-optimization settings.
- Focus-session presets of 15, 30, 60, and 120 minutes plus a custom duration from 1 to 1440 minutes.
- Visible foreground-service countdown notification with an End Session action.
- Focus screen with live countdown, confirmation before ending early, and optional app shortcuts.
- Installed app labels and icons retrieved from PackageManager.
- Optional Internet Pause: when selected, Android's `VpnService` routes IPv4 and IPv6 traffic into a local TUN interface and Kova discards the packets. It does not parse, store, forward, or upload packet contents. Android VPN consent is requested before the session starts. The user can restore connectivity from the focus screen, the ongoing VPN notification, or Android's system VPN controls. The VPN also stops when the timer ends.
- Local session records stored in SharedPreferences. Session state changes are synchronized so timer completion and a manual end cannot create duplicate history entries. History is bounded to the latest 200 sessions.
- Dark UI using `#0F1419` background, `#E6EDF3` primary text, and `#2EA043` accent.
- No account, cloud service, ads, analytics, tracking SDK, or remote data transfer. Kova does not request the general `INTERNET` permission.

## Owner control and Android system behavior

Kova is a user-controlled focus tool, not a device-management or kiosk product. It does not prevent the phone owner from leaving Kova, opening Settings, using other apps, stopping the VPN, ending a session, clearing app data, or uninstalling the app. The selected-app list is a shortcut launcher only; it does not restrict apps that are not selected.

Kova does not use Accessibility Service, Device Admin, forced relaunch after reboot, browser/Settings interception, or uninstall protection. Internet Pause is optional, visibly disclosed, requires Android's own VPN approval, and can be stopped from a visible control at any time.

## Build locally

Requirements:

- Android Studio with Android SDK Platform 34 and Android Build Tools installed.
- JDK 17.
- Gradle 8.7 on `PATH` (no Gradle wrapper is required by this project).

From the project root:

```bash
gradle assembleDebug
```

The APK is created at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Open the `Kova-Android-Project` directory in Android Studio to sync and build the project.

## GitHub Actions

The included `.github/workflows/build.yml` uses `actions/setup-java@v4` with Temurin 17 and `gradle/actions/setup-gradle@v4` with Gradle 8.7. It runs `gradle assembleDebug` and uploads `app/build/outputs/apk/debug/app-debug.apk` as the `Kova-debug-apk` artifact.
