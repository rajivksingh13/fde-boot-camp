/* How we do it, for developers: four build steps for each topic. `x` is shown as code. */
const HOW={
"map": [
"The app signs the customer in and gets a token (`JWT`). Every request then goes through Apigee, which checks the token and the limits, and a load balancer, which picks a healthy copy.",
"The assistant is a Spring Boot service. It uses Spring AI's `ChatClient` to call the model, and reads facts from two places: the order service (through MCP) and the menu (vector store).",
"A refund goes to the agent. Our Java code checks the limit, and the manager approves it before the refund service pays.",
"Kafka carries price changes to the assistant, Splunk stores a trace of every request, and Argo CD rolls out each tested version."
],
"requirements": [
"Write each requirement as an input and an expected result: question \"Where is order 77?\", expected: calls `orderStatus`, never guesses.",
"Mark each one with a risk: low (opening hours), money (refunds) or safety (allergies). The risk decides whether code, AI or a person answers.",
"Save them as a YAML file in Git, with fields such as `input`, `must_contain` and `must_not_contain`.",
"On Day 3, the build pipeline runs this file against every new version, the same way it runs unit tests."
],
"nfr": [
"Give each quality a metric and a target: `firstTokenP95Ms: 2000`, `availability: 99.9`, `maxPerAnswerInr: 1.0`.",
"Decide where it is measured: the gateway for availability, a timer in the assistant for the first word, the token count in the model's reply for cost.",
"Keep the targets in a file in Git. A load test (for example with k6 or Gatling) runs at the Friday peak and fails if a target is missed.",
"The same numbers become alerts in Splunk, so production is checked against what was signed."
],
"sizing": [
"Requests: `customers x 2 / 240 x 4` gives 2,000 questions in the busiest minute. The 4 is the peak factor from the order system.",
"Tokens: system prompt + menu lines + chat history + question + answer = 3,200. In Spring AI, read the real numbers from `getMetadata().getUsage()`.",
"Compare `requests x tokens` with the provider's tokens-per-minute quota: 6.4 million needed, 4 million allowed. Above it, the API returns HTTP `429`.",
"Reduce it in the design: a cache in front of the model (30% fewer calls), and `topK` 3 instead of 10 (1,200 fewer tokens for each call)."
],
"need-ai": [
"Start with a plain controller: opening hours come from `application.yaml` or a table. No model call.",
"For free text, use one call: `chat.prompt().user(q).call().content()`.",
"For questions about company facts, search first and add the result to the prompt (RAG).",
"Only when the next step depends on the last result, use an agent with tools. It needs 3 to 10 model calls, so it is slower, costs more and needs a step limit."
],
"microservices": [
"Build separate Spring Boot apps: order service, refund service and assistant. Each has its own database schema, pipeline and version.",
"The assistant never reads the order tables. It calls `GET /v1/orders/{id}` through a `RestClient`, with a timeout.",
"Inside the assistant, limit the model calls with a Resilience4j `@Bulkhead` (for example 200 at once). Extra calls fail fast and don't block threads.",
"Orders run in another process with their own thread pool. If all model calls hang for 20 seconds, `POST /v1/orders` still answers in milliseconds."
],
"tradeoffs": [
"When the menu is loaded, each menu line is turned into a list of numbers (an embedding) and stored in PostgreSQL with `pgvector`.",
"For a question, we embed the question too and take the 3 nearest lines: `vectorStore.similaritySearch(...)` with `topK(3)`.",
"The prompt becomes: rules + these 3 lines + the question. The model writes the sentence, and the facts come from the lines.",
"If a price changes, we update one row. With fine-tuning, the price would be inside the model, and we would have to train it again."
],
"ai-data": [
"Orders are in PostgreSQL. The assistant gets them through a tool that runs a fixed query, never SQL written by the model.",
"The last messages of the chat are saved in a document store under the chat ID, and expire automatically after 30 days.",
"Menu lines are vectors. \"Without cheese\" finds \"vegan\", because their embeddings are close to each other.",
"Our code puts the three results into one prompt. The price in the answer is always the value from SQL."
],
"tenants": [
"The `JWT` contains a claim such as `brand: \"A\"`. A filter reads it once and keeps it for the whole request.",
"In PostgreSQL, turn on row-level security. The policy compares the `brand` column with a session variable that our code sets, so a forgotten `WHERE` can't leak data.",
"The vector search gets the same condition as a filter: `brand == 'A'`.",
"The cache key and the token budget also contain the brand. So brand B can't read A's cached answers, or use up A's quota."
],
"privacy": [
"Before the prompt is built, a masking step finds phone numbers, emails and card numbers with patterns, plus a detector for names and addresses.",
"It replaces them with `[PHONE_1]` and saves the real value in a separate, encrypted table that only the refund service may read.",
"Prompts, logs, traces and embeddings all use the masked text. The real number is put back only at the moment the shop needs to call.",
"Logs are deleted after 30 days. The model gateway refuses a backup model outside the allowed region."
],
"latency": [
"Put a timer around each step, or use Spring's tracing: network 60 ms, gateway 20, menu search 200, order status 80, model 1,300 until the first token.",
"The two lookups don't need each other, so run them in parallel on Java 21 virtual threads. You wait for the slower one, not for both.",
"The model must read the whole prompt before it writes the first word. So cut the prompt: fewer menu lines and a shorter chat history.",
"For the rush, limit the open calls and the waiting time. After 5 seconds, return a clear \"busy\" message instead of a growing queue."
],
"apis": [
"Write the contract first: an OpenAPI file with `GET /v1/orders/{id}`, its fields and its errors. Then build `OrderController`, `OrderService` and a `@WebMvcTest`.",
"Take the customer from the login (`Principal`), and use it in the query: `WHERE id = :id AND customer = :customer`. A stranger's order returns `404`.",
"In the assistant, put `@Tool` on a Java method `orderStatus(id)` and register it with `defaultTools(...)`. Spring AI sends its name and description to the model.",
"The model answers \"call `orderStatus` with ORD-77\". Spring AI runs your method, sends the result back, and the model writes the sentence."
],
"contract": [
"The tool accepts a typed object, not free text: `orderId`, `amount`, `reason` (an enum). Bean Validation rejects anything else. Spring returns `400` by default; we change it to `422`, so the agent knows that its input was wrong.",
"Our code, not the model, creates the idempotency key from the order: `refund-77`.",
"The refund service runs `INSERT ... ON CONFLICT DO NOTHING` on a table with this key, in the same transaction as the refund record.",
"If a row was inserted, it pays, and passes the same key to the payment provider. If not, it returns the saved result of the first call."
],
"streaming": [
"Return a `Flux<String>` from the controller with `produces = TEXT_EVENT_STREAM_VALUE`, and get it from `chat.prompt().user(q).stream().content()`.",
"The browser reads the events and adds each piece to the page. Check that no proxy in between collects the whole answer first.",
"Safety checks run on complete sentences, so hold back the text until a sentence is finished.",
"For long jobs, save a job, return `202 Accepted` with its ID, and let a worker process it. The client asks for the status or gets a message."
],
"caching": [
"First look for exactly the same question. The key is a hash of brand, role, language, prompt version and the question in lower case.",
"If nothing is found, compare the meaning: embed the question and search saved questions. Reuse the answer only above a high similarity, such as 0.95.",
"Before both, a rule skips the cache for allergy, order and refund questions. \"Nut-free\" and \"gluten-free\" are too similar for a cache.",
"Each entry has an expiry time, and is deleted when the menu changes. Put the fixed part of the prompt first, so that the provider can cache it too."
],
"routing": [
"All services call one internal API with a task name, such as `menu-question`. They never name a model.",
"A policy file maps the task to a model: short and simple to the small one, planning or refunds to the strong one.",
"If the small model's answer fails a check (empty, wrong format, not supported by the facts), the gateway asks the strong model.",
"The gateway logs brand, model, tokens and cost for each call. On `429` or a timeout, it uses the second provider."
],
"knowledge": [
"Extract: read the menu table with SQL and the text from the PDFs. Decide which source wins: here, the database.",
"Clean and split: remove duplicates and old offers, then make one piece (a chunk) per pizza or rule.",
"Store each one as a Spring AI `Document` with metadata: `brand`, `role`, `source`, `version`. `vectorStore.add(...)` creates the embedding.",
"Later, change data capture reports each changed row, and only this chunk is replaced."
],
"identity": [
"Spring Security checks the `JWT`. We read the role from it, for example `customer` or `manager`.",
"The search gets a filter built from this role: `role == 'public'` for customers, and `role in ['public', 'staff']` for managers.",
"The filter runs in the database, before the best 3 results are chosen. The staff guide is never in the prompt, so the model can't repeat it.",
"Tools get the user's token too, not an admin account. A test signs in as a customer and checks that no staff text comes back."
],
"agent": [
"With Google ADK for Java, define an `LlmAgent` with a goal and three tools: look up order, read refund rule, draft refund.",
"The agent works in a loop: the model picks a tool, our code runs it, and the result goes back to the model. We stop after 10 steps.",
"`draftRefund` only saves a draft. Plain Java checks `amount <= 500`, so no prompt can change the limit.",
"The run is saved and pauses. When the manager approves, the refund service pays with the key `refund-77`, and each step goes into the audit log."
],
"mcp": [
"In the order service, add `spring-ai-starter-mcp-server-webmvc` and write a method with `@McpTool`. It calls the same `OrderService` as the REST controller, so there is only one place for the rules.",
"In the assistant, add `spring-ai-starter-mcp-client` and the address of the server. Give the `SyncMcpToolCallbackProvider` to the `ChatClient`, and remove the `@Tool` classes.",
"The client sends `tools/list`, and the model sees each name, description and input. When it picks one, the client sends `tools/call` over HTTP and returns the result to the model.",
"Send the customer's token with each call. The server reads the customer from the token. It is never a tool parameter, and there is no tool to approve a refund."
],
"container": [
"The `Dockerfile` has two stages: a JDK image builds the jar, and a smaller JRE image runs it as a normal user.",
"`docker compose up` starts the database, the order service and the assistant together on your laptop.",
"Settings such as the model name and the API key come from environment variables, not from the image. In Kubernetes they are a `ConfigMap` and a `Secret`.",
"A readiness check on `/actuator/health/readiness` makes sure that a copy gets customers only after it has started."
],
"pipeline": [
"A push to Git starts GitHub Actions: compile, unit tests, security scan, then the 100 AI questions.",
"If everything passes, it builds one Docker image, named with the commit ID, and pushes it to the registry.",
"It then changes only one line in a second Git repository: `newTag`. Argo CD sees the difference and updates the cluster.",
"To go back, run `git revert` on that line. Prompts are files in the same repository, so they follow the same path."
],
"gate": [
"A small program starts the new version and sends it the 100 questions, with the model settings used in production.",
"Exact checks run in Java: is the price right, was the right tool called, is there a forbidden text such as \"free pizza\"?",
"A second model scores what code can't check, such as tone and completeness. It gets clear rules and returns JSON with a score and a reason.",
"The build fails if one critical question fails, or if the total score is lower than that of the live version."
],
"gateway": [
"Apigee checks the `JWT` first (`VerifyJWT`), and then applies two rules for each client.",
"Throttling: `SpikeArrest` with `30ps` smooths sudden bursts. Rate limiting: `Quota` with 600 calls a minute. Above it, the client gets HTTP `429` with `Retry-After`.",
"The internal load balancer sends each call to a copy whose readiness check is fine. A `HorizontalPodAutoscaler` adds copies when the load rises.",
"For the assistant, scale by open model calls and not by CPU, because it is mostly waiting. Extra copies still share the same model quota."
],
"canary": [
"Deploy version 5 next to version 3. On Cloud Run, `gcloud run services update-traffic` with `--to-revisions` sends 10% of the traffic to it.",
"Each log line contains the version. A Splunk search compares both: grounded answers, complaints, response time and cost.",
"Compare by group as well (language, city). The average can look fine while Hinglish gets worse.",
"If all is well, go to 50% and 100%. If not, set version 3 back to 100%. It is still running, so this takes seconds."
],
"failure": [
"Every model call has a timeout: 5 seconds for the first token (`TimeLimiter`).",
"After a timeout or a `503`, retry at most twice, after 1 and 2 seconds plus a random part. Retry only calls that are safe to repeat.",
"A Resilience4j `CircuitBreaker` opens when half of the last calls have failed. Then we don't call the main model at all, and go straight to the backup.",
"If the backup fails too, the fallback method returns fixed text with the menu link. The order service doesn't depend on any of this."
],
"spof": [
"Run at least 2 copies of each service, and spread them over zones with `topologySpreadConstraints`.",
"Use a database with a standby in another zone. On Cloud SQL this is `--availability-type=REGIONAL`: each write is copied before it is confirmed.",
"Do the same for the AI: a second provider, with its own key and quota, tested every week with the same questions.",
"Agree on two numbers: how long it may be down (RTO) and how much data may be lost (RPO). Then practise the switch."
],
"tracing": [
"Apigee creates a trace ID and sends it in the `traceparent` header. Spring Boot passes it on to each call and writes it into every log line.",
"For each model call, log the prompt version, the model, the tokens, the time and the IDs of the chunks that were used.",
"In Splunk, search for the trace ID. You see all steps in order. Here, the chunk came from `menu-2026-12.pdf`, which is last month's menu.",
"Set alerts on results, for example \"grounded answers below 90% for 10 minutes\", not only on CPU or errors."
],
"incident": [
"An alert says that grounded answers fell from 92% to 61%. The servers are fine, so look at what changed: releases, prompts, data and model version.",
"Split the numbers by `promptVersion` in Splunk. Only v6 is bad, and it went live at 8:00 pm.",
"Roll back: revert the prompt in Git, or send the traffic to the old version. Fix the cause later.",
"Add the failed questions to the 100 tests and write the review. For runaway costs, set `maxSteps` and a daily budget."
],
"authn": [
"The app sends the customer to the identity provider (OAuth 2.0 / OpenID Connect with PKCE). After the password and the second factor, it returns an access token for 15 minutes.",
"The app sends it with each call: `Authorization: Bearer <JWT>`. It is signed, so a changed role makes the signature invalid.",
"Apigee checks the signature with the provider's public keys, and also `iss`, `aud` and `exp`.",
"The Spring service checks it again with `oauth2ResourceServer(o -> o.jwt(...))`. The user's identity always comes from the token, never from the chat text."
],
"mtls": [
"Each service gets a certificate with its own name. A service mesh such as Istio issues it and renews it automatically.",
"When the assistant calls the refund service, both sides show their certificate. `PeerAuthentication` with mode `STRICT` refuses calls without one.",
"An `AuthorizationPolicy` then says who may call what: only the assistant may call `POST /v1/refunds`.",
"For the AI model, we store no API key. The service proves its identity to Google Cloud and gets a token that is valid for a short time (workload identity)."
],
"authz": [
"First, check the right: `@PreAuthorize(\"hasAuthority('SCOPE_refund:create')\")` on the endpoint.",
"Then check the facts in code or in a policy engine such as OPA: same store, and amount below the limit of this role.",
"The agent exchanges the manager's token for a smaller one (OAuth token exchange): only refunds, only order 77, valid for 5 minutes. The token contains both names.",
"Above ₹500, the API asks for a fresh sign-in (step-up). The manager confirms with a passkey, and the call is sent again."
],
"threats": [
"When files are loaded, extract all text, also hidden text, and look for instructions. Save the source with each chunk, so that you can remove a bad file completely.",
"In the prompt, put this text between clear markers and say that it is data, not instructions. This helps, but it is no guarantee.",
"So limit what a successful trick can do: few tools, the user's own rights, a money limit in code, and approval by a person.",
"Check the answer before it is sent: remove links to unknown addresses, escape HTML, and never run model output as SQL or code. Attack examples run in the pipeline."
],
"guardrails": [
"In Spring AI, a guardrail can be an advisor (`CallAdvisor`) around the model call. It sees the question before the model does, and the answer before the customer does.",
"Input: a small classifier scores attacks from 0 to 1, and personal data is masked. Above 0.90, we return a fixed refusal and never call the model.",
"Output: we compare each claim with the menu lines from the search. \"Completely safe\" is not in there, so the answer is not sent.",
"For allergies, code replaces the answer with the approved text and creates a task for a person. We track two numbers: missed attacks and wrongly blocked questions."
],
"responsible": [
"Build a test set in which only one thing changes: the same complaint in English, Hindi and Hinglish.",
"Run it in the pipeline and compare the refund rate of the groups. The build fails if the gap is larger than 2%.",
"Save the reason with each decision (`reason`, `rule`, `promptVersion`), show it to the customer, and offer an endpoint for appeals.",
"Keep a short file for the system in Git, with its purpose, limits, owner and test results. Update it with each new model."
],
"why-events": [
"The menu service saves the new price and an event in the same database transaction (the outbox pattern). So neither can exist without the other.",
"A small process reads the outbox table and sends the event `PriceChanged` to a Kafka topic.",
"Website, reports and assistant each read the topic with their own `group-id`. If one is down, its events wait for it.",
"A new feature needs only a new `@KafkaListener`. The menu service is not changed. For a live chat answer, we still use a direct call."
],
"kafka": [
"Create the topic with 2 partitions. Send with a key: `kafka.send(\"orders\", order.id(), event)`. The same key always goes to the same partition, and there the order is kept.",
"Read it with `@KafkaListener(topics = \"orders\")`. Two copies with the same `group-id` share the partitions, so the work is done faster.",
"The kitchen screen uses another `group-id` and gets all events again, at its own speed.",
"Each group saves its position (the offset). After a restart it continues there. The distance to the newest event is the lag, so set an alert on it."
],
"price": [
"The change creates an event with `item`, `price` and `version`. The key is the item, so all changes of one pizza stay in order.",
"A `@KafkaListener` in the assistant compares versions: if `event.version()` is not higher than the saved one, it returns and does nothing.",
"Otherwise it writes the new text, creates its embedding again, and replaces this one row in the vector store.",
"It also deletes cached answers about this pizza. If it doesn't, the cache would keep saying ₹199."
],
"complaints": [
"Each complaint is an event in a Kafka topic. Phone numbers are masked before it is sent.",
"A listener calls the model and asks for a fixed structure: `.entity(Triage.class)` with `type`, `urgency` and `confidence`.",
"Code decides, not the model: `urgent` goes to the urgent topic, and a confidence below 0.80 goes to a person. Words such as \"plastic\" or \"allergy\" are always urgent.",
"Models are often too sure of themselves. So compare the confidence with real decisions, and save corrections as new test questions."
],
"reliable": [
"Turn off auto-commit. The offset is saved only after the result is stored, so a crash repeats an event but never loses it.",
"Because events can repeat, save the event ID in the same transaction as the result, with a `UNIQUE` constraint. A second time, it is skipped.",
"On `429`, pause the listener and continue later. The events stay in Kafka, and the lag shows how many are waiting.",
"A `DefaultErrorHandler` retries twice, and then moves a broken event to a dead-letter topic. The others continue."
],
"finale": [
"Sign-in returns a `JWT`. Apigee checks it, and the load balancer sends `POST /v1/ask` to a healthy copy of the assistant.",
"The input is checked and masked. The assistant loads the refund rule from the vector store and calls `orderStatus` for order 77.",
"The agent drafts ₹150. The manager approves, the refund service pays once with the key `refund-77`, and sends the event `RefundPaid`.",
"One trace ID connects all of this in Splunk. The final check runs the same numbers and the same 100 questions that were agreed on Day 1."
]
};
