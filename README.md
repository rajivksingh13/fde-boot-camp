# Pizza assistant

A chat assistant for a pizza chain. On Friday nights, customers wait 20 minutes for an answer to "Where is my pizza?". This project answers them in seconds.

It is the hands-on project for the Elevata FDE Bootcamp. It starts small on Day 1 and grows on each day.

| Service | Port | What it does |
|---|---|---|
| `order-service` | 8083 | Knows orders, refunds and prices. Spring Boot and PostgreSQL. Has a page for the manager, and an MCP server for AI apps. Also plays the login. |
| `assistant` | 8082 | Answers questions. Spring Boot and Spring AI. Has a chat page, a quality check and a page with numbers. |
| `pizza-db` | 5433 | PostgreSQL in Docker |
| `kafka` | none | Carries new prices to the assistant. Only with `docker compose --profile app up -d` |
| `gateway` | 8090 | The entrance for customers, in front of two copies of the assistant. Only with `docker compose --profile app up -d` |

- **Start here:** [DAY1.md](DAY1.md), two APIs with AI, streaming, cache, model routing and two brands
- **Then:** [DAY2.md](DAY2.md), documents, login, refunds and MCP; then what each person may do, attacks, guards and responsible AI
- **Then:** [DAY3.md](DAY3.md), containers, gateway, tracing, release gate, pipeline and canary; then new prices and complaints with Kafka, failures and an incident
- **To test by hand:** [TEST_SCENARIOS.md](TEST_SCENARIOS.md), every scenario with its input and the expected output
- **Something is wrong:** [RUNBOOK.md](RUNBOOK.md)
- **Working with Claude Code:** [CLAUDE.md](CLAUDE.md) explains the project and its rules to Claude.

Versions: Java 21, Gradle 8.14.3 (included), Spring Boot 4.2.1, Spring AI 2.1.1.
