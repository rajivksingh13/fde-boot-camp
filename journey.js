/* The journey: how each situation leads to the next one.
   topic/situation | how it is connected | what we will do | result | what is still open | steps: the problem + what we do + the result
   connected: problem = the last solution wasn't enough, next = it works and somebody wants more, case = same topic, another situation
   The last part says which steps belong together: 1+5+1 means that step 1 shows the problem, steps 2 to 6 solve it, and step 7 shows the result.
   A result that starts with ! shows a problem that remains (orange !). A result that starts with ~ works, but isn't our choice (grey dash).
   node verify-journey.js checks that every situation has its line. */
const JOURNEY={},KIND={start:'The start',problem:'Still a problem',next:'Next question',case:'Another case'};
`
map/0 | start | Point at each block, and ask what happens without it. | You know every block, and on which day you will learn it. | You haven't seen the blocks work together yet. | 0+3+0
map/1 | next | Follow Asha's message from her phone to the assistant. | Her question has safely reached the assistant. | Nobody has answered it yet. | 0+4+1
map/2 | next | Collect the facts, let the model write, and check the answer. | Asha has a checked answer. | The AI can work perfectly and still use an old fact. | 0+7+0
map/3 | problem | Find the cause, correct it, and release the fix. | You have seen the whole journey once, as a picture. | So far, it is only a picture. Now we build it for real. | 0+2+1
requirements/0 | next | Turn one sentence into a list that can be tested. | We know what the assistant must do, and how often it must be right. | A list of functions isn't enough. How well must it do them? | 1+5+1
nfr/0 | problem | Give each of the three words a number. | Every quality has a number and a test. | Numbers are only wishes, until somebody does the maths. | 1+5+1
sizing/0 | next | Count the questions in the busiest minute. | We must be ready for 2,000 questions a minute. | We can add servers. But the AI model isn't ours. | 0+3+1
sizing/1 | problem | Compare the tokens that we need with the tokens that we get. | !Only 1,250 of 2,000 customers get an answer. | 750 customers a minute see an error. | 0+3+1
sizing/2 | problem | Use a cache and shorter prompts. | All 2,000 customers get an answer. | A design that works can still be too expensive. | 0+2+2
sizing/3 | next | Multiply the tokens by their price. | A Friday evening costs about ₹52,000. | Your own client has other numbers. | 0+3+1
sizing/4 | next | Move the sliders. | You can do this calculation for any client. | We calculated as if every question needed the AI model. Is that true? | 0+0+0
need-ai/0 | next | Choose the simplest thing that works for each one. | Each question gets only as much AI as it needs. | Many questions need our menu. How does the model get to know it? | 0+4+1
tradeoffs/0 | problem | Search the menu first, then ask the model. | The model answers from three matching texts. | This needs a search. Isn't there a simpler way? | 0+2+1
tradeoffs/1 | case | Send the whole menu each time. | ~It works, but we pay for the full menu with every question. | That is too expensive for a long menu. Could the model learn it instead? | 0+2+1
tradeoffs/2 | case | Train the model with examples. | ~The model has the right style, and the old prices. | RAG wins. But good reasons are forgotten quickly. | 0+2+1
tradeoffs/3 | problem | Write down the decision and its price. | We use RAG, and the reasons are on paper. | RAG finds texts. Exact prices and old chats need something else. | 1+1+1
ai-data/0 | problem | Use three stores, each for what it does best. | One answer combines orders, chat and menu. | The AI is slow and changes often. Where do we put it? | 1+3+1
microservices/0 | next | Watch one app that does everything. | !Orders stopped, because the AI was slow. | A slow AI must never stop the sale of pizza. | 0+2+2
microservices/1 | problem | Give the AI its own service. | The AI is slow, and orders still work. | If splitting is good, should we split everything? | 0+3+2
microservices/2 | next | Weigh each split against the work that it makes. | Three services, each with a reason. | A second brand wants to use the same services. | 1+2+1
tenants/0 | problem | Filter by brand in the code, and give each brand a budget. | Each brand sees only its own data. | Personal data still goes to the AI model. | 1+5+0
privacy/0 | problem | Replace the number before the text leaves our system. | The model never sees a phone number. | The answer is safe. But how long does Asha wait for it? | 1+7+0
latency/0 | next | Measure first, and change something later. | We know where 1.66 seconds go: most of them into the model. | Knowing it doesn't make it faster. | 0+4+1
latency/1 | problem | Do things at the same time, send less text, use a cache. | The first words come after 1.18 seconds. | It is fast for one customer. What about all of them? | 0+4+1
latency/2 | problem | Use a cache, a second model and a short waiting line. | Everybody gets an answer, or an honest "busy". | A design on paper doesn't help any customer. | 3+1+1
apis/0 | next | Turn one wish into one API. | "Where is my order?" has a tested API. | Asha doesn't speak API. She writes sentences. | 0+4+1
apis/1 | next | The model chooses the tool, and our code gets the data. | She gets a sentence, made from real data. | Weeks later, somebody asks about one answer among thousands. | 1+3+1
apis/2 | next | Give each call a number, and log the important facts. | Every answer can be explained later. | Reading is safe. What if the AI starts a payment, and the network fails? | 0+3+1
contract/0 | next | Watch an API without any protection. | !The customer was paid twice. | The agent did nothing wrong. The API was too trusting. | 0+2+1
contract/1 | problem | Check the format, and remember what was already done. | One payment, no matter how often the agent asks. | A right answer can still come too late. | 0+4+2
streaming/0 | problem | Wait for the complete answer, as most APIs do. | !The answer is complete, but many customers have left. | We can't make the model faster. Can the wait feel shorter? | 0+2+1
streaming/1 | problem | Send the words as soon as they are written. | The customer starts to read after 1 second. | That helps only if somebody is watching the screen. | 0+2+1
streaming/2 | case | Put the job into a queue, and reply at once. | Long jobs run in the background. | Each answer costs money, also one that we have given before. | 1+2+1
caching/0 | problem | Save the answers that are safe to repeat. | Repeated questions are nearly free. | New questions still cost money, and most of them are easy. | 1+3+2
routing/0 | problem | Send easy questions to a small model. | Each question goes to the cheapest model that can answer it. | The APIs work, but only with clean test data. | 0+7+0
knowledge/0 | problem | Clean the data, split it, and mark each piece. | Clean, marked texts are ready to search. | Clean data gets old, sometimes within hours. | 1+2+1
knowledge/1 | problem | Update only the one text that changed. | The new price is there within seconds. | That was our own data. How do we get news from another company? | 1+1+1
knowledge/2 | next | Let them call us, instead of asking all the time. | One checked message tells us that the refund is done. | The assistant knows a lot now. But who is asking? | 1+1+1
authn/0 | problem | Ask for two proofs, and hand out a short-lived token. | Asha has a token that is valid for 15 minutes. | A token only helps if somebody checks it. | 0+3+1
authn/1 | problem | Check it at the gateway, and again in the service. | A verified customer gets the answer. | Somebody will try to trick exactly this check. | 0+4+1
authn/2 | problem | Try three attacks on our own system. | The attacker is still not a manager, and the session is closed. | We know who is asking. But customers and managers use the same assistant. | 0+3+1
identity/0 | problem | Add the customer's role to each search. | Asha gets an answer from the public rules only. | The manager has the same question, and he needs to know more. | 2+2+1
identity/1 | case | Same question, other role. | Ravi gets the staff rules too. | Many teams leave this filter out, because it is quicker to build. | 2+1+1
identity/2 | case | See the mistake, and then correct it. | The assistant sees only what the user may see. | The assistant can read and answer. But some customers need more than an answer. | 2+1+0
agent/0 | next | Let an agent prepare the refund, and a person approve it. | ₹150 is paid, after a person said yes. | An agent that can move money attracts clever people. | 1+3+1
agent/1 | problem | Put the limit into code, where words don't help. | The ₹2,000 are blocked, and a manager takes over. | The tools work well. Now another team wants them for its own AI. | 2+1+1
mcp/0 | next | See what happens if each team writes its own tools. | !The same tools exist twice, with two different rules. | Each new AI app will make it worse. | 2+1+1
mcp/1 | problem | Offer the tools once, through MCP. | Two AI apps share one set of tools. | A shared door is also a door for strangers. | 0+4+1
mcp/2 | problem | Check every caller, and allow only known servers. | Only signed-in callers get in, and only to their own orders. | Customers are checked. But what may a store manager do? | 0+5+0
authz/0 | next | Check the role before each action. | Each request is allowed or refused, and written down. | May a manager refund the order of another store? | 1+3+1
authz/1 | problem | Look at the store and the amount too. | Ravi may refund orders of his own store, and of no other. | Now the AI works for Ravi. Does it get all his rights? | 1+2+1
authz/2 | next | Give the agent a small token for one task. | The refund is done, and both names are in the log. | Some amounts are too large for the sign-in from this morning. | 1+3+1
authz/3 | next | Ask for a fresh proof. | Ravi's ₹2,000 refund is paid, after a fresh 2FA check. | All rights are clear. But an AI can be attacked with plain words. | 1+2+1
threats/0 | problem | Let the attack happen, and see where it ends. | The attack reached the tool, and failed there. | Not every attack comes through the chat. | 1+2+1
threats/1 | case | Don't trust documents from outside. | Nothing leaked, and the page is gone. | Our own agent can be dangerous too. | 3+1+1
threats/2 | case | Take away every tool that it doesn't need. | The agent can refund only one order, up to ₹500. | We have checked texts and tools. What about the model itself? | 2+1+0
threats/3 | case | Check the file before you use it. | A checked and signed copy is running. | Who checks each question and each answer? | 1+3+0
guardrails/0 | problem | Check before the model, and after it. | The answer is checked, in 150 ms. | That was a friendly customer. The next one isn't. | 1+4+1
guardrails/1 | case | Recognise the trick before the model reads it. | The trick was refused, and the model was never asked. | Sometimes the question is fine, and the answer is dangerous. | 1+1+1
guardrails/2 | case | Check the answer, and bring in a person. | The parent gets a safe text and a person. | Strict checks also hit honest customers. | 2+1+1
guardrails/3 | problem | Set each check according to its risk. | Honest questions pass, and attacks are still caught. | The assistant is safe. Is it also fair? | 1+1+1
responsible/0 | next | Test it for different groups, and name an owner. | A person with a name has approved the refund assistant. | Approved doesn't mean that every customer is happy. | 0+4+1
responsible/1 | next | Explain the reason, and let a person look again. | The customer knows why, and a person will look again. | That was one system. What about all the others? | 0+4+0
responsible/2 | next | Keep a list with owner, risk and date. | Each AI system has an owner and a review date. | It is safe and fair, and ready for customers. But all of this still runs at your desk. | 0+4+0
container/0 | problem | Pack the app together with everything it needs. | One image runs everywhere. | The image is safe in the registry. But a running copy can crash. | 1+3+1
container/1 | problem | Let Kubernetes run several copies. | Three copies answer, and a broken one is replaced. | Kubernetes solves this, and it is a lot of work. | 0+4+1
container/2 | next | Compare it with Cloud Run. | You can choose between Cloud Run and Kubernetes, and you know why. | The copies run, but have no safe entrance. | 1+2+0
gateway/0 | next | Follow one question through the entrance. | The question has reached the right copy. | That was an easy evening for the system. | 0+4+1
gateway/1 | problem | Add copies automatically. | The services have grown with the rush. | Programs can enter as easily as customers. | 1+2+1
gateway/2 | problem | Give each caller a limit. | The bot is blocked, and real orders continue. | The front door is safe now. What about the calls behind it? | 1+2+1
mtls/0 | problem | Give each service its own certificate. | Both services know who is on the other side. | What if an attacker is already inside? | 0+3+1
mtls/1 | problem | Refuse everybody without a certificate. | The strange program can neither call nor listen. | The AI model runs outside, where our certificates don't count. | 1+1+1
mtls/2 | problem | Use a short-lived identity instead of a stored key. | There is no key left that somebody could steal. | If an answer is wrong now, can we find out why? | 1+2+0
tracing/0 | problem | Follow one ID through all the services. | The old menu was the cause, and an alert is set. | The place is ready, and we see every answer. But is the next version good enough? | 0+5+1
gate/0 | problem | Ask 100 questions, before customers do. | The bad prompt was stopped. | The answers should still become friendlier. | 1+3+2
gate/1 | next | Try a better sentence with the same 100 questions. | The good prompt passed every rule. | The exam works. But somebody must remember to run it each time. | 0+3+1
pipeline/0 | problem | Let a pipeline build, test and deliver each change. | Every pilot store has the change, and you can undo it. | The next client works with other tools. | 0+6+1
pipeline/1 | case | Do the same with Jenkins and Helm. | The same idea works with the client's tools. | One thing is still copied by hand: the settings. | 0+3+1
pipeline/2 | problem | Keep one base, and write down only the differences. | Each environment has only its own small changes. | Every tested change arrives quickly. But all customers get it at once. | 0+2+1
canary/0 | next | Give it to one in ten customers first. | Version 5 was better, and now everybody has it. | It doesn't always end so well. | 0+3+1
canary/1 | case | Same start, other ending. | Version 3 was back within seconds. | New versions are safe now. But how does a new price reach every system? | 2+1+1
why-events/0 | next | Call every system, one after the other. | !The menu service had to wait for all the others. | Each new system will make it slower. | 0+1+2
why-events/1 | problem | Announce it once, and let the others read it. | Every system has heard the new price, today and later. | One event is easy. What about thousands, from many orders? | 0+4+1
kafka/0 | next | Learn four words: topic, partition, key, group. | The kitchen and the AI read the same orders, in order. | That was the theory. Does it solve our problem with old prices? | 0+6+0
price/0 | next | Send an event for each new price. | The AI knows the new price after seconds. | A price is easy to understand. Hundreds of angry messages aren't. | 2+2+2
complaints/0 | next | Let the AI sort them as they arrive. | Urgent ones are first, and unsure ones go to a person. | Every complaint needs a model call, and our limit hasn't grown. | 1+4+1
reliable/0 | problem | Pause, remember the place, and continue later. | All 2,000 waiting events are processed. | Waiting is solved. What about a crash in the middle? | 2+1+1
reliable/1 | problem | Store each result under the ID of its complaint. | The complaint came twice, and it counts once. | At least, that message could be read. | 2+1+0
reliable/2 | case | Put it aside, so that the others can go on. | The line moves again. | Two messages belong together. Do they stay in the right order? | 2+1+1
reliable/3 | problem | Give all messages of one complaint the same key. | Messages that belong together are handled in the right order. | Everything reacts at once now. But what if a part of it fails? | 2+1+0
failure/0 | problem | Set a time limit, wait a little, and try again. | The customer got an answer, slightly late. | That works if the model comes back. What if it doesn't? | 2+1+1
failure/1 | problem | Stop asking, and use the backup model. | The backup answered until the main model was back. | The backup is only a model too. It can fail like the first one. | 1+2+2
failure/2 | problem | Fall back to a fixed text, without AI. | Customers can still order. | The AI may fail now. What else do we have only once? | 1+1+1
spof/0 | next | Ask of each block: what if it stops? | We have a list of the parts that exist only once. | A list alone doesn't protect anybody. | 0+4+1
spof/1 | problem | Add a second one of each, and switch off a zone. | A whole zone failed, and customers could still order. | Both zones are in the same city. | 0+4+1
spof/2 | next | Prepare a second region, and practise the switch. | Orders are back after 24 minutes, in an exercise. | The system survives everything now. But what if it runs, and its answers are wrong? | 0+4+1
incident/0 | next | First help the customers, then look for the cause. | The old prompt is back, and the client knows about it. | Wrong answers are only one kind of incident. | 1+3+1
incident/1 | case | Stop the chat, and then set a limit. | The loop can't come back. | Some problems don't make any noise. | 1+2+0
incident/2 | case | Look for what has changed. | The prompt is small again, and a warning is set. | Every part works alone, and we can repair it. Do they also work together? | 1+2+0
finale/0 | next | Let everything run on one Friday evening. | Asha has an answer and a refund. | One good evening isn't proof. Meera wants to see it on paper. | 0+6+1
finale/1 | next | Go through her list, line by line. | Every line has a result, and she signs. | | 0+4+0
`.split('\n').forEach(l=>{if(!l)return;const[k,kind,plan,result,open,parts]=l.split('|').map(x=>x.trim());JOURNEY[k]={kind,plan,result:result.replace(/^[!~]/,''),bad:/^[!~]/.test(result),opt:result[0]==='~',open,parts:parts.split('+').map(Number)}});
