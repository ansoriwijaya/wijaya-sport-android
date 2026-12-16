# Wijaya Game Space X 3.1.0

Native Android gaming companion for regular Android phones, including Samsung Galaxy A06 5G.

## Features
- Game library: discovers launchable user-installed apps, search, favourites, app info, one-tap launch.
- Draggable floating WX bubble and gaming panel with a session timer that survives panel/service restarts, battery and memory readings, focus, media volume, brightness, screen record, and settings shortcuts.
- Competitive / Balanced / Saving profiles. They apply focus and brightness only when the user has granted the matching access; they do not change CPU/GPU clocks.
- Focus Shield using Android Notification Policy Access.
- Device monitor for battery percentage, battery temperature exposed by Android, and available system memory.
- Optional system brightness control.
- Screen recording through MediaProjection after the Android consent prompt. V3 records video only (no game audio), saves to Movies/WijayaGameSpace on Android 10+, and includes a stop action in the notification.
- Voice FX Studio is local microphone record-and-preview only (Deep / High / Chipmunk); it is not a virtual microphone for game voice chat.
- No account, ads, analytics, internet permission, remote API, or API billing.

## Permissions
- Display over other apps: floating panel.
- Notification Policy Access: Focus Shield.
- Modify System Settings: brightness.
- Microphone: Voice FX Studio only.
- Screen capture: Android MediaProjection consent each recording session.

## Android limitations
A normal third-party app cannot overclock CPU/GPU, change thermal limits, raise a game's FPS cap, guarantee lower ping, or force-stop arbitrary other apps. App management opens Android Settings. Live processed mic injection into a third-party game's voice chat is not provided. Battery temperature is not CPU/GPU temperature. Temperature values are labelled in °C. Overlay visibility may be restricted by secure games or One UI.

## Build
GitHub Actions builds a debug APK using Java 17, Android SDK 35 and Gradle 8.9. Output: GameSpace/app/build/outputs/apk/debug/app-debug.apk. Debug APKs are for testing and are not Play Store release-signed packages. Version 3.1.0 preserves the session timer when the overlay service is stopped and reopened.
