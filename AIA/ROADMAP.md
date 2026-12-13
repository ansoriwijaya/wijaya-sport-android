# AIA Roadmap

## V1 — foundation
- [x] Android project shell and CI debug build
- [x] Cost/privacy architecture documentation
- [ ] Chat UI and local conversation persistence
- [ ] Local memory CRUD, export, and delete
- [ ] Settings and provider status

## V1.5 — voice
- [ ] Push-to-talk using Android SpeechRecognizer
- [ ] Spoken replies using TextToSpeech
- [ ] Runtime permission and privacy explanations

## V2 — assistant engine
- [ ] Local rules/tools and offline fallback
- [ ] Provider adapter interface
- [ ] Optional remote provider configuration without bundled secrets
- [ ] Error, quota, and connectivity handling

## V3 — gaming companion
- [ ] AI Coach and quick commands
- [ ] User-enabled floating chat/orb with Android overlay permission
- [ ] Samsung device testing; no claims of privileged CPU/GPU tuning

## V4 — release
- [ ] App icon, signing, release build
- [ ] Privacy policy and data disclosure
- [ ] Device testing, accessibility, Play Store readiness

## Acceptance criteria
- App starts without a network connection.
- No API key is required for basic shell/local utilities.
- Permission requests occur only at feature activation.
- User can inspect, export, and delete stored memory.
- CI produces a verifiable debug APK artifact.
