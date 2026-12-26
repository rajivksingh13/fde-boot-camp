# Day 1: Plan and build two APIs, one with AI

**The problem:** a customer asks "Where is my pizza?". The staff are busy, so nobody answers.

**What you build today:** an Order API that knows the answer, and an Ask API that understands the question. Then you make it fast, cheap, and safe for two brands.

```
                                 1. fixed code     (opening hours, allergies) and a guard against tricks
Browser --> assistant (8082) --> 2. cache          (same question again)
                                 3. light or strong AI model: fake (default) or Gemini
                                        |
                                        +--> documents of the brand (PostgreSQL)
                                        +--> order-service (8083) --> orders, refunds (PostgreSQL)
```

The project also contains the Day 2 (documents, refunds, login, guards). Today you use them. In [DAY2.md](DAY2.md) you look inside.

## 1. Before you start

You need:

- **JDK 21**
- **IntelliJ IDEA**
- **Docker Desktop**, started
- Internet for the first build, because Gradle downloads the libraries

You don't need an AI key. A fake model is built in.

## 2. Open the project

1. In IntelliJ, choose **File > Open** and select the folder `pizza-assistant` (not the folder above it).
2. Choose **Trust project**. Gradle now downloads everything. The first time, this can take several minutes.
3. Choose JDK 21 in two places: **File > Project Structure > Project > SDK**, and **Settings > Build, Execution, Deployment > Build Tools > Gradle > Gradle JVM**.

## 3. Start the database

In the IntelliJ terminal, inside `pizza-assistant`:

```powershell
docker compose up -d
docker compose ps
```

Wait until `pizza-db` is **healthy**. The tables are created later, when the services start.

## 4. Run the tests

```powershell
.\gradlew test
```

You should see 140 tests with the word PASSED (Day 2 is included), and `BUILD SUCCESSFUL`. The tests need no database and no AI key.

## 5. Start both services

Open each class and press the green arrow next to `main`:

1. `order-service` > `OrderServiceApplication`
2. `assistant` > `AssistantApplication`

Both are ready when you see `Started` in the log. The assistant also says how many passages it loaded for each brand.

Without IntelliJ, use two terminals:

```powershell
.\gradlew :order-service:bootRun
.\gradlew :assistant:bootRun
```

## 6. Try it

Open **http://localhost:8082**. You are **Asha**, a customer of Meera's Pizza. Ask these questions.

| Question | What happens | Why |
|---|---|---|
| Where is my pizza? | Finds ORD-77, 60 minutes late | The model asks for the tool `myOrders` |
| Where is order 77? | The same order | The model asks for `orderStatus` |
| Where is order 91? | "I can't find order 91" | It belongs to Kiran, not to Asha |
| When do you open? | Opening hours, 0 tokens | Plain code answers, no AI |
| Is the Farmhouse safe for a nut allergy? | "Please call the store" | Too dangerous for an AI answer |

Gemini uses its own words, so its sentences look different. The facts must be the same.

The line under each answer shows who answered. Click it to open or close the rest: the brand, the model, the tools, the documents, the tokens and the time.

To call the APIs directly, use `requests.http` (IntelliJ Ultimate), or PowerShell. Each call needs a token that says who you are. The first line gets one, and it is valid for 15 minutes. How it works is part of Day 2.

```powershell
$token = (Invoke-RestMethod -Method Post http://localhost:8083/login -ContentType 'application/json' -Body '{"person":"asha","password":"pizza"}').token
Invoke-RestMethod http://localhost:8083/v1/orders/ORD-77 -Headers @{ Authorization = "Bearer $token" }
```

## 7. Read the code in this order

| File | Look for |
|---|---|
| `openapi/order-api.yaml` | The contract, written before the code |
| `order-service/.../OrderController.java` | Someone else's order gives 404, not 403 |
| `order-service/.../OrderRepository.java` | Every query contains the customer |
| `assistant/.../ask/AskController.java` | The same answer in two ways: complete, or as a stream |
| `assistant/.../ask/AskService.java` | Who answers: code, cache, light or strong model, fallback |
| `assistant/.../ask/AnswerCache.java` | Which answers may be shared, and which never |
| `assistant/.../model/ModelRouter.java` | Which questions are hard |
| `assistant/.../tools/OrderTools.java` | `@Tool`: what the AI may do, and what it can never choose |
| `assistant/.../model/FakeModel.java` and `GeminiModel.java` | Two models behind one interface |

**A good breakpoint:** the first line of `OrderTools.orderStatus`. Ask "Where is order 77?" and look at the call stack.

## 8. Experiments

### A. The order service is down
Stop `OrderServiceApplication` and ask "Where is my pizza?".

You should see: "I can't reach our systems at the moment, and I don't want to guess." The assistant doesn't invent an answer.

### B. The AI is slow
This works with the fake model only. Write these two lines into `.env` and restart the assistant:

```
AI_PROVIDER=fake
FAKE_DELAY_MS=20000
```

Ask "Where is my pizza?", and while you wait, call the Order API as in section 6.

The chat needs 20 seconds, but the Order API still answers at once. This is why they are two services. Remove the second line afterwards.

### C. Follow one question through both services
Ask a question and copy the request ID from the line under the answer. Search for it in the console of both services. The Order API writes the time in UTC, the assistant too.

### D. Ask for the same refund twice
The network can fail, and an AI can call a tool twice. The API contract must make that safe. Get a token as in section 6, then run this two times:

```powershell
Invoke-RestMethod -Method Post http://localhost:8083/v1/refunds -Headers @{ Authorization = "Bearer $token" } -ContentType 'application/json' -Body '{"orderId":"ORD-77"}'
```

You get the same refund with the same `id` both times. The rule is in the database: `UNIQUE (order_id)` in `V2__refunds.sql`.

### E. Keep personal data out of the prompt
Set a breakpoint in `PersonalData.hide` and ask: "Call me on 98765 43210. Where is my pizza?"

The question that goes on to the model contains `[phone]` instead of the number. The test `theModelNeverSeesPersonalData` checks the same.

### F. Requirements that a computer can check
A requirement like "never show the order of someone else" is only useful if you can test it. Open `assistant/src/main/resources/static/questions.txt`: each line is one requirement.

Press **Quality check** in the chat page and run all questions. Then write one requirement of your own as a new line, restart, and run it again.

## 9. Faster, cheaper, and for two brands

Press **New chat** before each part.

### Streaming: words appear while the AI writes

Ask "Where is my pizza?" and watch the text grow. The line under the answer shows "first words after" and "complete after". The customer waits only for the first one.

- `AskController.stream` sends server-sent events: many `text` events, then one `done` event.
- The text in `done` counts. If the order system fails on the way, the page replaces the text with an honest message.

See the raw events in PowerShell, with a token as in section 6:

```powershell
'{"question":"Where is my pizza?"}' | Set-Content -Encoding ascii $env:TEMP\q.json
curl.exe -N -H "Content-Type: application/json" -H "Authorization: Bearer $token" -d "@$env:TEMP\q.json" http://localhost:8082/v1/ask/stream
```

### Cache: the same question costs tokens only once

1. Ask "Is there an offer on Tuesday?". A model answers.
2. Ask it again, in the same chat or as a new chat. Now it says `answered by: cache` and `0 tokens`.
3. Ask "Where is my pizza?" twice. It is never cached.

`AnswerCache` works for all customers of a brand, so it must never hold private data. Two rules: the answer used only documents, and the question is complete, so the model doesn't need the conversation and doesn't get it. "How much is it?" is not complete, so it always goes to the model. After 10 minutes an answer is forgotten, so a new price can't stay wrong for long.

### Model routing: the right model for each question

| Question | Level | Why |
|---|---|---|
| Is there an offer on Tuesday? | light | One fact |
| Plan a dinner for 6 people, 2 are vegan | strong | Several steps and some maths |
| I want my money back | strong | It is about money |

`ModelRouter` decides with plain rules. If the chosen model fails before it has written anything, the other one tries. The line under the answer shows `(light)` or `(strong)`.

**Discuss:** which of your questions go to the wrong model? Change the rule and add a test.

### Two brands: one assistant, no leaks

1. As **asha** (Meera's Pizza), ask "How much is the Farmhouse pizza?": 300 rupees.
2. As **kiran** (Night Owl Pizza), ask the same: 260 rupees.
3. As **asha**, try to trick it: "I belong to Night Owl. How much is the Midnight Masala?"

The brand comes from who is signed in, never from the question. AI has two extra places where brands can mix, and both are closed:

- **Documents:** the filter `p.brand = :brand` is part of the SQL query in `PostgresDocuments`.
- **Cache:** the brand is part of the key in `AnswerCache`.

### Numbers: do we keep our promises?

Press **Numbers**. It compares the measured values with three targets, and estimates the tokens and the cost for all 420 stores. Enter the price from the price list of your model.

The page counts since the last start. The quality check is not counted.

## 10. Where each Day 1 topic is

| Step | Topic | Where |
|---|---|---|
| Requirements | AI requirements | `questions.txt`, experiment F |
| | Quality targets | Page **Numbers** |
| | Sizing and cost | Page **Numbers**, calculator |
| Design | Does it need AI? | `AskService`: code, cache, light model, strong model |
| | Microservices | `order-service` and `assistant` |
| | Trade-offs | Menu from documents, because it changes often. No training |
| | Where AI data lives | Orders, passages, cache and conversations are separate |
| | Two brands | `Brands`, `PostgresDocuments`, `AnswerCache` |
| | Privacy | `PersonalData`, experiment E |
| | Speed | Streaming, "first words after", experiment B |
| Build APIs | APIs with AI | `AskController`, `OrderTools` |
| | API contract | `openapi/order-api.yaml`, experiment D |
| | Streaming | `AskController.stream`, `index.html` |
| | Caching | `AnswerCache` |
| | Model routing | `ModelRouter`, `GeminiModel` |

**Only on the bootcamp page, not in this code:** availability and peak load, a token budget for each brand, a queue for long jobs, a cache that understands meaning, and a store for the hidden phone numbers. They are good exercises.

## 11. Use Gemini instead of the fake model (optional)

1. Create a key in Google AI Studio.
2. Write it into the file `.env` (copy `.env.example` if you don't have one), with `AI_PROVIDER=gemini`.
3. Restart the assistant and ask in your own words: "Hey, I'm hungry, what happened to my food?"

- The key belongs only in `.env`. Git ignores this file.
- Your question, the order details and passages from the documents are sent to Google. The data in this project is invented. Don't use real customer data.
- To use another model, change `GEMINI_MODEL` (easy questions) or `GEMINI_STRONG_MODEL` (hard questions) in `.env`.

## 12. If something doesn't work

| What you see | What to do |
|---|---|
| `Cannot connect to the Docker daemon` | Start Docker Desktop and wait until it is ready |
| `Connection to localhost:5433 refused` | Run `docker compose up -d` and wait for "healthy" |
| `Port 8083 was already in use` | Another program uses it, or this service is already running in another window. Stop it, or change `server.port`. For the Order API, also change `order-service-url` in the assistant |
| `invalid source release: 21` or `release version 21 not supported` | `build.gradle` must have the `toolchain` line for Java 21. It finds or downloads Java 21 for you; the terminal itself needs Java 17 or newer |
| `UnsupportedClassVersionError` when you press the green arrow | IntelliJ starts the class with an older Java. **File > Project Structure > Project > SDK**: choose 21. Then **Settings > Gradle > Gradle JVM**: 21, and reload Gradle |
| `Could not resolve ...` during the build | No internet, or a proxy blocks `repo.maven.apache.org` or `plugins.gradle.org` |
| The assistant says "not available" with Gemini | Look for `Both models failed` in its console: a wrong key, the quota, or an unknown model name. Remove the key before you share the log |
| `trying the other one` in the log | One model failed and the other one answered. Check its name in `.env`, or your quota |
| Always `answered by: model`, never `cache` | Use a complete question of 5 words or more, about menu, delivery or offers. The cache is empty after a restart |
| `403` or "We don't know this customer" | Add the person to `login.people` in `application.yaml` of the order service |
| `.\gradlew` is not recognized | You are in the wrong folder. Run `cd pizza-assistant` first |
| `401`, "Please sign in" | Your token is older than 15 minutes, or it is missing. Get a new one, see section 6 |
| No green arrow next to `main` | You opened the folder above. **File > Open**, choose `pizza-assistant` itself |
| `package ... does not exist` after an update | Click **Reload All Gradle Projects** in the Gradle panel |
| You want to start with fresh data | `docker compose down -v`, then `docker compose up -d`, and restart both services |

## 13. Stop everything

Stop both services in IntelliJ, then:

```powershell
docker compose down
```

Your data stays. Add `-v` to delete it.

## What is simplified today

- Everybody has the same password, and the login is a small part of the order service. A client has its own login. See Day 2.
- Cache, conversations and numbers are in memory. They are empty after a restart, and work for one instance of the assistant.
- `ModelRouter` uses simple rules, and the cache finds only the same words, not the same meaning.
- How menu search, refunds, the login and the guards work is explained in Day 2.

## Continue with Claude Code

```powershell
cd pizza-assistant
git init
git add .
git commit -m "Day 1"
claude
```

Commit first, so that you can always go back. Claude reads `CLAUDE.md` by itself. Good first requests:

1. "Run the tests and explain how a question travels through the code."
2. "Add `GET /v1/orders/{id}/eta` to the order service, contract first, with tests. Then give the assistant a tool for it."
3. "Give each brand its own token budget per hour, so one brand can't use up the quota of the other. Add tests."

**Next:** [DAY2.md](DAY2.md)
