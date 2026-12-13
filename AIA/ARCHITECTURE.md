# AIA Architecture — Standalone AI Assistant

AIA is a single-purpose personal AI assistant, inspired by conversational products such as ChatGPT. Gaming companion, Game Space, overlays and performance-control features are explicitly out of scope.

## Product goals
- Natural chat interface with conversation history.
- User-controlled persistent memory.
- Optional voice input and spoken responses.
- A provider-neutral AI engine: local model when practical, plus opt-in online inference.
- Honest fallback behavior when no model/network/quota is available.
- Cost transparency; no promise of unlimited free hosted inference.

## Layers
1. Android presentation: chat, conversation list, settings, memory manager.
2. Conversation orchestrator: prompt/context assembly, history truncation, response state and error handling.
3. Memory repository: explicit memories, local history, edit/export/delete controls.
4. Model gateway interface: streaming/non-streaming generation, model capabilities, timeout and quota errors.
5. Provider adapters: local runtime adapter and optional remote provider adapter. Provider secrets must never be hardcoded in APK.
6. Voice layer: Android SpeechRecognizer and TextToSpeech, activated with clear user consent.
7. Privacy/security: local-first data, Android Keystore for credentials, no sensitive logging, clear consent and deletion.

## Request flow
User -> chat UI -> orchestrator -> relevant history + approved memories -> selected model adapter -> response -> UI -> optional memory update.

## AI quality
AIA should not be described as equivalent to ChatGPT until it actually connects to a capable model. A small on-device model can provide offline capability but will vary by device and quality. Hosted models may be stronger but can have quotas, costs, connectivity and provider restrictions. The router should disclose which mode is active.

## Phased delivery
- Foundation: Android build, chat UI, local history/memory.
- Model gateway: interface, robust error handling, settings and provider status.
- First real model adapter: opt-in remote API or compatible endpoint, server-side secret broker preferred.
- Local model adapter: evaluate Android-compatible runtimes/models based on device memory, latency and license.
- Voice: speech-to-text and text-to-speech.
- Hardening: privacy controls, export/delete, tests, release signing and APK validation.

## Not included
Game Space, gaming overlay, performance boosting, root tools, floating gaming panels.
