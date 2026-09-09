# Agent Standards & Way of Working

This document defines the working standards, engineering practices, and guidelines for AI agents and developers working on the `LexOneAndroid` codebase.

---

## 1. Core Principles & Way of Working

1. **Parity Across Platforms**:
   - `LexOneAndroid` works in coordination with `LexOneWeb` and `LexOneIOS`.
   - Always verify feature specs against `AGENTS.md` and `MobileBacklog.MD` to ensure Android feature parity with Web/iOS.

2. **API Endpoint Separation**:
   - Legacy endpoints reside under `Constants.API_URL` (`/api/v1/`).
   - New tasker/despacho features replicated from the Web platform MUST use `Constants.WEB_API_URL` (`/web/api/v1/`).

3. **Incremental Development with Mock Data**:
   - When backend endpoints are under development, build complete UI, navigation, and state logic using mock data models in `WebResponseModels.kt`.
   - Mark items in `MobileBacklog.MD` as `ANDROID COMPLETED` once client UI/mock flow is ready, and list backend connection tasks under "Next Steps".

4. **Safety & Non-Destructive Edits**:
   - Do not overwrite or bypass existing architecture patterns without explicit need.
   - Respect project structure (`ui/`, `model/`, `api/`, `helper/`).

---

## 2. Coding Standards

- **Language**: Kotlin. Keep code concise, idiomatic, and null-safe.
- **Network Layer**: Use Retrofit `WebApiInterface` for web API parity features.
- **UI & Navigation**: Maintain consistent Material styling and responsive layouts across phone screen sizes.
- **Documentation**: Update `MobileBacklog.MD`, `AGENTS.md`, `architecture.md`, and `lessons_learned.md` whenever new architectural decisions or feature implementations occur.
