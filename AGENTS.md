# LexOne Android — agent guide

Start with the workspace [`../AGENTS.md`](../AGENTS.md). It describes the product, shared architecture docs, canonical API reference, and active backlog.

## Shared references

- Cross-platform implemented behavior: [`../docs/architecture/implemented-flows.md`](../docs/architecture/implemented-flows.md)
- Android architecture and package structure: [`../docs/architecture/android-app.md`](../docs/architecture/android-app.md)
- API contracts: [`../LexOneWeb-API/Endpoints.md`](../LexOneWeb-API/Endpoints.md)
- Live AI lawyer agent flow: [`../docs/architecture/ai-lawyer-agent.md`](../docs/architecture/ai-lawyer-agent.md)
- Active backlog: [GitHub Project #6](https://github.com/users/isoto-muuyal/projects/6). `MobileBacklog.MD` is retained as historical reference only.

Before implementing or changing a backend interaction, confirm the contract in `Endpoints.md` and verify current server behavior in `LexOneWeb-API/node_api/`. Do not rely on old notes that describe the AI search as simulated or planned; the live route is `POST /web/api/v1/lawyers/agent`.

## Project scope

This repository contains the native Kotlin Android app. Keep Android UI and data-layer conventions local to this repo, while keeping shared product flows and API behavior aligned with the workspace documentation.
