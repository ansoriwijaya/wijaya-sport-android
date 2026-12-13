# AIA Architecture

## Principles
1. Local-first and cost-aware.
2. Clear separation between UI, assistant orchestration, storage, and provider adapters.
3. Consent before microphone, overlay, accessibility, notification, or other sensitive capabilities.
4. Secrets never embedded in client APK.
5. Provider failure must degrade gracefully to local utilities, not pretend that an AI response was generated.

## Components
- Android UI: chat surface, status/settings, later voice and game companion.
- Assistant orchestrator: intent routing, context assembly, provider selection and response normalization.
- Memory repository: explicit user memories and conversation history stored locally; export/delete controls.
- AI router: local model adapter first when available; optional user-configured remote adapter; provider availability/cost checks.
- Voice: Android SpeechRecognizer and TextToSpeech; permission requested only when invoked.
- Gaming companion: separate optional overlay service, enabled manually through Android's overlay settings. No root or hidden performance-control claims.
- Security: Android Keystore for any locally stored credentials; encrypted preferences/database where feasible; redact logs.

## Request flow
User input -> UI -> orchestrator -> consent/context check -> selected local or opt-in provider -> normalized response -> UI -> optional memory write after explicit/clear policy.

## Authentication and tokens
- No login/token auth is implemented in this scaffold.
- Never store GitHub OAuth credentials, OpenAI keys, or other provider secrets in source, assets, Gradle files, or APK.
- For remote providers, use a backend broker with server-side secrets or user-supplied credentials stored encrypted locally; warn that client-side keys can be extracted.
- GitHub Actions GITHUB_TOKEN is CI-scoped and must not be copied into app code.
