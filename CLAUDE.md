# Pizza assistant

Training project for forward deployed engineers. A chat assistant answers customers of a pizza chain. The readers are developers who are new to AI, so clear code matters more than clever code.

## Commands

On Windows use `.\gradlew`, elsewhere `./gradlew`.

- All tests: `./gradlew test` (no database and no AI key needed)
- One test class: `./gradlew :assistant:test --tests '*AskServiceTest'`
- Database: `docker compose up -d` (PostgreSQL on localhost:5433)
- Run: `./gradlew :order-service:bootRun` (8083) and `./gradlew :assistant:bootRun` (8082)
- Everything in Docker: `./gradlew bootJar`, then `docker compose --profile app up -d --build --wait` (gateway on 8090)
- Release gate: `java tools/QualityGate.java http://localhost:8082 100`, and the same with `attacks.txt` at the end
- Token for a call: `POST http://localhost:8083/login` with `{"person":"asha","password":"pizza"}`, then `Authorization: Bearer <token>`
- One question through all logs: `java tools/Trace.java <request ID>`
- Real model: `AI_PROVIDER=gemini` and `GEMINI_API_KEY` in the file `.env`, with `GEMINI_MODEL` (light) and `GEMINI_STRONG_MODEL` (template: `.env.example`). Never print or commit `.env`.

## Structure

- `order-service`: orders, refunds and prices, PostgreSQL, Flyway. Its API is described in `openapi/order-api.yaml`, its Kafka messages in `openapi/price-events.yaml`. The complaints of the assistant are in `complaints-api.yaml` and `complaint-events.yaml`.
  - `OrderMcpTools` offers the same logic as MCP tools at `/mcp` (protocol 2026-07-28). `McpCaller` finds out who is calling.
  - `RefundService` holds the money rules. `static/manager.html` is the page where a manager approves.
  - `prices`: a manager changes a price. It waits in the table until `PriceSender` has sent it to Kafka (outbox).
  - `login`: a small stand-in for the login of a client. `Tokens` writes and checks the signed token (JWT), `TokenFilter` protects `/v1/**` and `/mcp`, `People` holds the settings.
- `assistant`: the Ask API, the chat page (`static/index.html`) and the quality check (`static/quality.html`). All pages share `static/style.css`; a brand changes only the colours there. Each page says who it is for with a badge (`.for`): Customer, Team or Manager.
  - `ask`: `AskService` decides who answers: `FixedAnswers` (code), `InputGuard`, `AnswerCache`, then the light or strong model, then a fallback text. `AskController` has `/v1/ask` (complete) and `/v1/ask/stream` (server-sent events). `Numbers` counts for `static/numbers.html`. `Conversations` is the memory.
  - `guard`: `InputGuard` stops known tricks and other topics before the model. `OutputGuard` checks the answer: prices must be in the tool results (`Facts`, filled by `ToolLog.fact`), no promises, no private data, no text of the prompt. `CheckedStream` shows a sentence only after the check. `PersonalData` hides private data before the model sees it.
  - `login`: `TokenFilter` checks the token with the public key (`LoginKeys`) and passes on a `Person`. `LoginController` forwards a sign-in.
  - `model`: `AiModel` with `FakeModel` (default) and `GeminiModel` (Spring AI `ChatClient`). `ModelRouter` chooses the `Level`. `SafeModels` asks the other model if one fails, with a `CircuitBreaker` for each. `GeminiConfig` limits the time and the retries of the Google client.
  - `brand`: `Brands` turns a `Person` into a `Reader`: the brand, and whether the documents for staff are visible.
  - `tools`: what the model may do. A new `@Tool` class goes into `ToolboxFactory` and `Toolbox.forModel()`. `LoggedTool` wraps the tools that come from MCP.
  - `mcp`: the MCP client, active with `ORDER_TOOLS=mcp`. `McpOrderTools` asks for the tools of one customer, `McpOrderClient` lets the fake model use them. `ToolLog` records the calls.
  - `documents`: `Reader` says who is reading. `PostgresDocuments` searches by words, `VectorDocuments` by meaning (`SEARCH=meaning`) with `Embeddings`. Files from `resources/knowledge/{brand}/{public,staff}` become passages in PostgreSQL, schema `assistant`. `Documents` is the interface for the search.
  - `prices`: `PriceListener` gets new prices from Kafka, `PriceStore` writes them into the passages, then the cache forgets the brand.
  - `complaints`: `ComplaintController` takes a complaint and hands it to Kafka, `ComplaintListener` lets `ComplaintSorter` sort it: safety rule, guard, then AI. Not sure means: a person decides. `static/complaints.txt` is its exam. Only with `prices-kafka`.
  - `orders`: `OrderClient`, the HTTP client for the order service.
  - `resources/static/questions.txt`: the exam, and `attacks.txt`: tricks and harmless questions that look like one. `QuestionsTest` runs both with the fake model, `quality.html` with any model.

- `gateway/default.conf`: nginx with the rate limit, the canary share and the backup copy. `compose.yaml` has the profiles `app` and `splunk`.
- `tools`: small Java programs without a build. `.github/workflows/pipeline.yaml` runs tests and release gate. `RUNBOOK.md` is for incidents.

## Versions

Java 21, Gradle 8.14.3, Spring Boot 4.2.1, Spring AI 2.1.1. Spring Boot 4 differs from 3: the starter is `spring-boot-starter-webmvc`, Flyway has its own starter, and JSON uses Jackson 3 (`tools.jackson`). Spring AI 2 runs the tool loop inside `ChatClient`. Check the documentation of these versions before using an API from memory.

## Rules

1. The assistant never reads the order tables. It calls the order service. Its own tables are in the schema `assistant`.
2. The customer never comes from the message or from the model, only from the signed token. It is never a tool parameter.
3. Money, permissions and limits are checked in Java, never only in a prompt. The model can request a refund, but there must never be a tool that approves one, or that changes a price.
4. Allergy questions are never answered by a model. After an allergy was mentioned, this also counts for every later question about food in the same conversation.
5. If facts are missing, say so. Never let the model guess.
6. Everything must work with `FakeModel`, without a key and without internet.
7. Never log the text of a question, and never commit a key or a password.
8. Change the contract in `openapi/` first, then the code, then the tests.
9. Never edit a Flyway migration that has already run. Add a new one (`V2__...sql`).
10. Each new behaviour gets a test, also for what must not happen, and a line in `questions.txt` if a customer can ask for it.
11. Never change a prompt file that was in use. Add the next version and change `assistant.prompt` in `application.yaml` (`PROMPT` in `.env` to try it). `assistant-v5-draft.txt` is bad on purpose, for the release gate.
12. Documents for staff or for another brand never reach the model. Every search filters by brand and audience in SQL.
13. The brand and the role come from the signed-in person, never from the question. Both are part of every cache key.
14. An MCP tool never has a parameter for the customer or the role. A new MCP tool needs a reason and an entry in `OrderMcpToolsTest`.
15. The settings are profiles: `fake|gemini`, `tools-rest|tools-mcp`, `search-words|search-meaning`. All eight combinations must start. `prices-off|prices-kafka` comes on top: without Docker there is no Kafka, and everything else must still work.
16. Only answers from documents may be cached, and only for a complete question (`AnswerCache.isComplete`). The model must not see the conversation when it writes such an answer. Never orders, refunds or allergies.
17. Call a model only through `SafeModels`. If text has already been sent to the customer, never start again with the other model.
18. Logs are JSON lines in `~/pizza-logs` with a request ID. New values become fields (`addKeyValue`), and never the question or the answer.
19. The gateway lets through only the chat page, `/login` and `/v1/ask`. Add an address to `gateway/default.conf` only if it is for customers.
20. Every new address under `/v1` or `/mcp` needs a token. Never log a token, never put it into a URL, and never store it in the browser (`localStorage`).
21. A new trick or a false alarm becomes a line in `attacks.txt` first, then the guard changes. A guard is only one layer: secrets and permissions are never left to it.
22. If a tool returns new facts, pass them through `ToolLog.fact`. Otherwise `OutputGuard` stops every answer with these prices.
23. A price message can arrive twice, late or broken. Compare versions, skip a broken one, and try again if our database fails. Correct the document before the cache is emptied.
24. An AI sorts complaints, and does nothing else with them. The safety rule comes before the AI, and an unsure or strange result goes to a person. If the AI fails, throw an exception, so that the complaint waits in Kafka.
25. Every tool call goes through `ToolLog.called`, which stops after `MAX_CALLS`. Never catch `TooManyCalls` in a tool, and never ask the other model after it.

## Simplified on purpose

- The login is part of the order service, everybody has the same password, and the private key is in the table `login_key`. Both services listen only on 127.0.0.1 because of this. A client uses its own login and Spring Security.
- Conversations, cache, numbers and circuit breakers live in the memory of one copy.
- `/demo/models` breaks a model on purpose, `/demo/lies` lets it invent a price, `/demo/loops` lets it call tools without end. Set `DEMO=false` outside of a training.
- `/v1/numbers` and the pages for the team need no token. The gateway hides them.
- The database password in `compose.yaml` and `application.yaml` is for the laptop only.

## Next steps

Nice to have:
- A cache that also finds questions with the same meaning
- A token budget for each brand, so one can't use up the quota of the other
