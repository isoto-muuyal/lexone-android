# Android agent standards

Read the workspace [`../AGENTS.md`](../AGENTS.md) and Android [`AGENTS.md`](AGENTS.md) before making changes. Shared architecture decisions and cross-platform flow docs live under [`../docs/architecture/`](../docs/architecture/); API contracts are canonical in [`../LexOneWeb-API/Endpoints.md`](../LexOneWeb-API/Endpoints.md). The active work queue is [GitHub Project #6](https://github.com/users/isoto-muuyal/projects/6). Backlog markdown files are retained for historical context only.

## Engineering practices

- Preserve parity with web and iOS where the shared product flow requires it. Verify current behavior against implementation and the shared implemented-flows document.
- Legacy endpoints use `Constants.API_URL` (`/api/v1/`). New web/API parity features use `Constants.WEB_API_URL` (`/web/api/v1/`). Confirm each endpoint in the canonical API reference before wiring it.
- When backend behavior is not ready, use mock data only where appropriate and track the actual work in GitHub Project #6.
- Preserve Android architecture patterns and project structure (`ui/`, `model/`, `api/`, `helper/`).
- Document cross-platform architecture changes in the shared docs under `../docs/architecture/`; keep Android-only implementation details in this repository.

## Coding standards

- Use concise, idiomatic, null-safe Kotlin.
- Use Retrofit `WebApiInterface` for web API parity features.
- Maintain Material styling and responsive layouts across phone screen sizes.
