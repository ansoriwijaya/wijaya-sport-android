# AIA Personal — Foundation V1

AIA is a personal Android assistant designed around Indonesian conversation, privacy, persistent local memory, voice, and an optional gaming companion overlay.

## Cost-first strategy
- No paid API key is required by this starter.
- Local-first app shell and storage; online AI providers are optional adapters and must be opt-in.
- Free hosted inference is best-effort, may impose quotas/change terms, and is never promised as unlimited.
- Do not put provider secrets or personal access tokens in the APK or repository.

## Current implementation
This foundation is an Android Kotlin app shell. It is not yet a full conversational AI engine, voice assistant, persistent semantic memory, or floating overlay. Those are tracked in ROADMAP.md.

## Build
From this directory:
`gradle assembleDebug`
Requires Android SDK and Java 17. GitHub Actions workflow builds the debug APK.
