# AIA — Standalone Personal AI Assistant

AIA is a single Android assistant application focused on natural conversation, user-controlled memory, privacy and optional voice. It is intended to offer a ChatGPT-like experience through a real model integration; this repository is under active development and is not yet equivalent to ChatGPT.

## Cost and model strategy
- App shell and local memory do not require paid API usage.
- A capable hosted model may require an account, quota or payment. Free endpoints can change or impose limits; unlimited free inference is not guaranteed.
- On-device models may enable offline use but need suitable device resources and can be less capable.
- Never embed provider secret keys in source code or APK.

## Current implementation
Android Kotlin scaffold with basic chat interface, local conversation persistence and explicit local notes. Model gateway/provider integration, voice and release hardening remain in progress.

## Build
From this directory: `gradle assembleDebug`. Java 17 and Android SDK platform 35 are configured in CI.
