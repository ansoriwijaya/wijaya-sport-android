# Wijaya Game Space X

A native Android gaming companion for regular Android phones, including Samsung Galaxy A06 5G. Version 2.0.0 is a major functional upgrade over the first floating-panel prototype.

## Version 2.0.0 features

- **Game Library:** discovers launchable user-installed apps and games, lets the user open them, and opens Android App Info for per-app management.
- **Focus Shield:** uses Android Notification Policy Access to activate Priority / Do Not Disturb mode and restore the previous interruption filter when turned off.
- **Display Tuning:** optional manual screen-brightness adjustment after the user grants Modify System Settings access.
- **Live device cards:** shows battery percentage, battery temperature reported by Android, and available system memory.
- **Gaming overlay:** draggable floating bubble; live battery / temperature / memory readout; session stopwatch; media volume controls; focus toggle; hide and stop actions.
- **Voice FX Studio:** records audio locally, saves a copy in Music/WijayaGameSpaceX on Android 10+, and previews Deep, High, and Chipmunk pitch/speed profiles.
- No account, ads, analytics, API billing, or internet permission.

## Permissions and setup

- **Display over other apps:** needed for the floating bubble and panel.
- **Notification permission:** requested on Android 13+ for the persistent foreground-service notification.
- **Do Not Disturb access:** optional; needed only for Focus Shield.
- **Modify system settings:** optional; needed only for screen-brightness adjustment.
- **Microphone:** requested only when the user opens Voice FX Studio and starts recording.

The app does not silently enable permissions. The user grants each special access through Android Settings.

## Important technical limits

- This is not a privileged OEM game engine. It does not overclock CPU/GPU, change thermal limits, unlock a game's FPS, or promise a ping reduction.
- Third-party apps cannot force-stop arbitrary other apps on stock Android. The Library opens Android's App Info page so the user can manage or stop an app manually.
- Voice FX is a record-and-preview studio. Standard third-party Android apps cannot inject a processed microphone stream into another game's voice chat on all devices.
- Battery temperature is the battery sensor value exposed by Android; it is not a direct CPU/GPU temperature.
- Available memory is Android's system memory estimate. It is not a measurement of the RAM used by an individual game.
- Overlay visibility depends on Android, Samsung One UI, and the game being played. Some secure or full-screen games may hide overlays.
- The app is designed for Android 8.0+ (API 26). It has been built with target SDK 35.

## Build

From this folder:

```sh
gradle assembleDebug
```

APK output:

`app/build/outputs/apk/debug/app-debug.apk`

The debug build is intended for installation and testing. It is not a Play Store release-signed APK.
