# AIA Roadmap — ChatGPT-like standalone assistant

## Foundation
- [x] Android project shell and CI workflow
- [x] Local chat interface and persistence implementation
- [x] Explicit local note-memory command and view/delete UI
- [x] Standalone AI product scope documented
- [ ] Verify successful CI APK build and test on Android device

## AI engine (priority)
- [ ] Provider-neutral model gateway and conversation orchestration
- [ ] Context assembly with relevant history and user-approved memories
- [ ] First capable model adapter (remote opt-in; transparent cost/quota)
- [ ] Local/offline model adapter evaluation and integration
- [ ] Streaming response, cancellation, retry and clear error states
- [ ] Settings for model selection and provider status

## Memory and privacy
- [ ] Dedicated memory CRUD, edit, export and delete
- [ ] Clear conversation history independently from memory
- [ ] Optional encrypted database/credentials and privacy disclosure

## Voice
- [ ] Push-to-talk speech recognition
- [ ] Text-to-speech spoken responses
- [ ] Permissions requested only when user activates voice

## Release
- [ ] Test suite, accessibility, app icon, signing, APK/AAB and store disclosures

## Explicitly out of scope
Game Space, gaming overlays, floating gaming panel, performance tuning/boosting.

## Acceptance
- Clearly identify active AI mode (online/local/no model).
- Never pretend a canned fallback is a model-generated answer.
- User can review and erase stored data.
- Build artifact is verified before claiming APK ready.
