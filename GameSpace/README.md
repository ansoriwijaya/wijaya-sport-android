# Wijaya Game Space

A standalone Android gaming companion focused on a real floating control panel.

## Version 1.0.0
- Draggable floating WG bubble, visible above other apps after the user grants Android's overlay permission.
- Compact overlay panel with media volume down/up and mute.
- Session stopwatch with start, pause, and reset.
- Foreground notification with a stop action.
- No login, ads, AI calls, analytics, or internet permission.

## Build
From this folder, run:

```sh
gradle assembleDebug
```

The installable debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Android requirements
- Android 8.0 (API 26) or newer.
- User grants the special Android permission "Display over other apps".
- Android 13+ may ask for notification permission so the active overlay service can show its persistent notification.

## Important limitations
This is a quick-control overlay, not a hardware optimizer. It does not overclock the CPU/GPU, clean another game's RAM, unlock FPS, or improve network ping. Some games or secure screens may hide or block overlays. The foreground notification remains visible while the panel service runs; stop it from the app or the notification action.
