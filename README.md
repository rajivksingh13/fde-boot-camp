# Pizza assistant

A chat assistant for a pizza chain. On Friday nights, customers wait 20 minutes for an answer to "Where is my pizza?". This project answers them in seconds.

It is the hands-on project for the Elevata FDE Bootcamp. It starts small on Day 1 and grows on each day.

| Service | Port | What it does |
|---|---|---|
| `order-service` | 8083 | Knows orders and refunds. Spring Boot and PostgreSQL. Has a page for the manager, and an MCP server for AI apps. |
| `assistant` | 8082 | Answers questions. Spring Boot and Spring AI. Has a chat page, a quality check and a page with numbers. |
| `pizza-db` | 5433 | PostgreSQL in Docker |
| `gateway` | 8090 | The entrance for customers, in front of two copies of the assistant. Only with `docker compose --profile app up -d` |

- **Start here:** [DAY1.md](DAY1.md), two APIs with AI, streaming, cache, model routing and two brands
- **Then:** [DAY2.md](DAY2.md), documents, refunds, MCP and search by meaning; then containers, release gate, gateway and canary; then failures, tracing and an incident
- **Something is wrong:** [RUNBOOK.md](RUNBOOK.md)
- **Working with Claude Code:** [CLAUDE.md](CLAUDE.md) explains the project and its rules to Claude.

Versions: Java 21, Gradle 8.14.3 (included), Spring Boot 4.2.1, Spring AI 2.1.1.
