# Multi-Agent Coordination & Backlog

- **Central Project Backlog**: All agents (Android, iOS, Web/Backend) use [GitHub Project #6 (LexOne backlog)](https://github.com/users/isoto-muuyal/projects/6).
- Use `gh project` or `gh issue` CLI commands to view and manage tasks across repositories.

# Context from LexOneWeb-API

See `../LexOneWeb-API/AGENTS.md` for full details on the web/api repo. Recent web changes that may need Android parity:
- New logged-in home dashboard: profile card, "Lawyers Contacted" history, inbox preview.
- New AI "Find Lawyers" chat-style search screen, currently simulated client-side; a real Gemini-backed agent API is planned (`agent_api/`, not built yet).
- "Delete Account" moved into the "My Account" menu (previously a standalone button).

No backend contract changes yet — all of the above is currently frontend-only (mock data / simulated matching) on web.

