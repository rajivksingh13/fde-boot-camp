# Runbook: something is wrong with the assistant

Stay calm, and work from top to bottom. First help the customers, then look for the cause.

| Minute | Do this | How |
|---|---|---|
| 0 | **What do customers see?** Ask one question yourself | http://localhost:8082 |
| 2 | **What has changed?** Most problems start with a change | `git log -5 --oneline`, the version in the line under the answer |
| 5 | **Stop the damage** | See the table below |
| 10 | **Tell the client**, even if you don't know the cause yet | See the text below |
| 15 | **Find the cause** with the request ID of one bad answer | Splunk, or the search in the log files |
| Next day | **Make sure that it can't happen again** | A new line in `questions.txt`, so the release gate finds it |

## Stop the damage

| You see | It is probably | Do this |
|---|---|---|
| "Our assistant is not available" | Both models fail | Look at **Numbers**. Check the key and the quota. Until then: `AI_PROVIDER=fake` keeps order questions working |
| "I can't reach our systems" | The order service or the database is down | `docker compose ps`, then start the missing part |
| Nobody can sign in, or everybody gets 401 | The order service is down. It also plays the login | Start it. People who are signed in can still ask about the menu |
| Many answers "I could not check my answer" | The guard stops good answers, or the model has started to invent prices | On **Numbers**, look at `guard`. Compare a stopped question with the documents before you change the guard |
| Wrong prices | The price has not arrived, or a wrong document | On the manager page: **Waiting for Kafka**? Then start Kafka. **Sent**, but still wrong? Restart the assistant, it writes the documents again |
| Complaints aren't sorted, and "still wait in Kafka" grows | Both models fail, or no copy of the assistant runs | Nothing is lost. Look at **Numbers** and repair the models. Until then, somebody reads new complaints by hand: urgent ones may be waiting |
| `guard: too many tool calls` again and again | The AI runs in circles, often after a new prompt or tool | Go back to the old version, then follow one request ID with `Trace.java` |
| Strange answers since the last release | The new version | Rollback: send all questions to the old copy, see `gateway/default.conf` |
| The bill or the tokens jump | Long prompts, a loop, or one customer | Look at the tokens for each question, lower the rate limit |

## Message to the client

> Since 8:05 pm, some answers of the chat assistant are wrong. Orders are not affected. We went back to the previous version at 8:15 pm, and the answers are correct again. We are looking for the cause and will write to you by 10 am tomorrow.

It says what happened, what it means for the client, what you did, and when they hear from you again.
