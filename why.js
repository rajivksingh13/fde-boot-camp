/* For each scenario: the situation, then one reason per step ("Why this matters"). */
const WHY={
"map": [
[
"Customers of a pizza chain wait 20 minutes for a chat reply on Friday nights. We are building an assistant that answers them. Before we start, look at the whole system once.",
"On Day 1 you build the core: without these parts, no question reaches the AI.",
"On Day 2 the assistant learns the real menu, and you make sure that nobody can misuse it.",
"On Day 3 it starts to work for real stores, and its prices are never old."
],
[
"Asha, a customer, opens the app and asks: \"Where is my pizza?\" Follow her message from her phone to the assistant.",
"Everything later depends on this. Without a proven identity, anyone could read her orders.",
"Attacks are stopped here, before they cost us computing time or AI tokens.",
"A forged or expired token ends here, so our services handle only valid requests.",
"If one copy has crashed, Asha doesn't notice. Her question goes to another copy.",
"Orders and chat run in different programs, so a slow AI can't block an order."
],
[
"Asha's question has reached the assistant. See what happens before she gets an answer.",
"A trick or a phone number must not reach the AI model unchecked.",
"The model has never seen this company's menu. Without this step, it would guess.",
"The order changes every minute, so it can't be in a document. The support team's AI helper can use the same tool later.",
"Easy questions go to a cheap model, so the monthly bill stays small.",
"A wrong answer about allergies could hurt someone. This is the last chance to stop it.",
"The AI saves the manager five minutes of work, but it can't spend money by itself.",
"A price that changes at 7 pm is right in the chat a few seconds later."
],
[
"Asha says that the chat told her an old price. The team has to find the cause and release a fix.",
"Without a trace, you can only guess which of the many parts was wrong.",
"A changed prompt can break the assistant just like changed code, so both are tested.",
"If the fix is bad, the old version is back within a minute."
]
],
"requirements": [
[
"The first meeting with the pizza company lasts one hour, and the only instruction is \"Add AI\". You have to leave with something that you can build.",
"If you start coding now, you will build what you imagine, and not what they need.",
"This list becomes your APIs and tools. What is not on it, you don't build.",
"A correct answer after 30 seconds is still a failure on a Friday night.",
"No AI is right 100% of the time. If you don't agree on a number, every mistake becomes an argument.",
"The possible harm decides how much freedom the AI gets.",
"These rules are written in code later, so that no prompt can change them.",
"On Day 3, this list decides automatically whether a new version may go live."
]
],
"nfr": [
[
"The company has agreed on what the assistant does. Now they say it must be \"fast, safe and always on\". Turn these words into numbers.",
"You can't write a test for the word \"fast\".",
"A system can be fast for one user and still collapse with 2,000 at once.",
"More copies help real customers. Limits stop one program from using them all up.",
"Every service you depend on lowers your availability. Two copies raise it again.",
"If each change needs a release of the whole system, you will change the AI too rarely.",
"When an answer is wrong, you must be able to see why, without seeing private data.",
"These numbers go into load tests, alerts and the contract."
]
],
"sizing": [
[
"The company asks: \"Will it survive Friday night?\" First, find out how many questions arrive in the busiest minute.",
"This is the one number that the client knows. Everything else is calculated from it.",
"The average looks harmless, and that is why many teams stop here too early.",
"If you plan for 500, three of four customers get no answer at 8 pm.",
"This tells you how many connections must stay open, and how to set the limits in your code."
],
[
"2,000 questions arrive in the busiest minute. The AI provider limits how much text it processes per minute. Is it enough?",
"Everything you put into the prompt is counted, also the instructions that the customer never sees.",
"The need grows with both numbers: more customers, or longer prompts.",
"You can't solve this with more servers. The limit belongs to your account at the provider.",
"Your servers are almost idle, and customers still see errors. This surprises many teams."
],
[
"We need 160% of the limit. Change the design until all 2,000 customers get an answer.",
"The cheapest AI call is the one you don't make.",
"A shorter prompt costs less, answers faster and uses less of the limit.",
"Leave some room. A cricket final can bring more customers than a normal Friday.",
"You solved a capacity problem on paper, before anybody noticed it."
],
[
"It fits. Now the company asks the second question: \"What does it cost?\"",
"Ask your provider for both prices. Output often costs several times more than input.",
"This number multiplies by 52 Fridays. Small savings per answer become large.",
"Two design decisions have cut the bill almost by half.",
"Clients remember one clear number better than a page of token counts."
],
[
"Now use your own numbers. Start with one of the three examples, then move the sliders and watch the bar."
]
],
"need-ai": [
[
"Four messages arrive in the chat, and they are very different. Decide for each one how much AI it needs.",
"A model call here would cost money and could even be wrong.",
"The model is good at writing, and no company fact is needed. One call is enough.",
"The menu changes, and a guess could be wrong. (An allergy question goes to a person, as agreed in the requirements.)",
"The next step depends on what the order system says, so a fixed script isn't enough.",
"Each level is slower, costs more and is harder to test than the one before."
]
],
"microservices": [
[
"In the old system, orders and chat are one Spring Boot app. Tonight the AI model is slow. Watch what happens to the orders.",
"One app is easy to build and to start with. The problem appears under load.",
"Each waiting AI call blocks one thread of the shared pool.",
"The order code has no bug. It simply gets no thread.",
"You release the order code again, although only a greeting has changed. That is unnecessary risk."
],
[
"The same evening, but orders, refunds and chat are now separate services. The model is slow again.",
"Each service can be started, scaled and released without the others.",
"If the assistant read the tables directly, every change to them could break it.",
"The slow model uses up only the threads of the assistant.",
"This is the result we wanted: the shop still earns money.",
"The order service doesn't need to know who is interested. New readers can be added later."
],
[
"A colleague wants twenty services, but the company has three developers. Decide how many you need.",
"Every service needs its own pipeline, monitoring and security updates.",
"The AI part is different in all four points, so it gets its own service.",
"Two services that always change together only add network calls.",
"Start small. It is easier to split later than to join again."
]
],
"tradeoffs": [
[
"A customer asks for the price of a Margherita. The model doesn't know the menu, so we search for the right lines first. This is called RAG.",
"The model reads 3 lines and not 300, so the answer is fast and cheap.",
"There is no training. The next question already gets the new price.",
"RAG also lets you show different documents to customers and managers."
],
[
"The simplest idea: send the whole menu with every question.",
"You can build this in ten minutes, and it works for a demo.",
"With 120,000 questions, you pay for the whole menu 120,000 times.",
"Keep this option in mind for small texts that rarely change."
],
[
"Another idea: train the model with examples of the company's answers.",
"Training changes how the model writes. It is not a reliable way to store facts.",
"A new price would mean new training, new tests and a new release.",
"Use it when the style or the format is the problem, not the knowledge."
],
[
"Six months from now, someone will ask why you chose RAG. Write it down today.",
"Write down the facts that led to the decision, because they can change.",
"One clear sentence helps the next developer more than ten pages.",
"RAG means new work: loading data and controlling access. Plan it now."
]
],
"ai-data": [
[
"A regular customer writes: \"Same as last time, but something without cheese?\" The assistant needs three kinds of information.",
"No single database can answer this question alone.",
"An invented order or price would be noticed at once, so it is read from SQL.",
"Without the last messages, the assistant would ask for things that were already said.",
"A keyword search for \"without cheese\" finds nothing. A search by meaning finds \"vegan\".",
"The model combines the facts into a sentence, but it doesn't create them."
]
],
"tenants": [
[
"The company runs two pizza brands with one assistant. Neither brand may see the other's data or slow it down.",
"One system is cheaper to run, but a mistake now affects two brands.",
"If the brand came from the message, a customer could simply type another one.",
"Data that is never loaded can't be shown by mistake.",
"The filter is set in code, so a clever sentence has no effect on it.",
"Brand B did nothing wrong, and still brand A's customers get errors.",
"Each brand has its own share, so one brand's big offer stays its own problem."
]
],
"privacy": [
[
"Asha writes: \"Refund order 77, and call me on 98xxx 43210.\" Her phone number must not leave our system.",
"Customers write personal data into a chat without thinking about it.",
"What the AI provider never receives, it can't store or lose.",
"The shop still needs the number, but only the refund service may read it.",
"The answer is just as good without the real number.",
"Once a phone number is inside embeddings, it is very hard to find and delete.",
"Old chats are a risk with no benefit. Delete them automatically.",
"An emergency switch at night must not break the promise you gave the client.",
"Keeping data in India is this client's rule. The law has its own duties: consent, purpose and deletion."
]
],
"latency": [
[
"Asha asks \"Where is my pizza?\" and waits. Measure each part of the way before you change anything.",
"The network is only a small part of the waiting time.",
"Security checks are cheap. Leaving them out would save almost nothing.",
"These two lookups run one after the other. We come back to this in the next scenario.",
"This one step takes almost 80% of the time.",
"Now you know where to work, and where it would be a waste of time."
],
[
"The AI model takes most of the time. Make the wait shorter without buying anything.",
"Two independent calls don't have to wait for each other.",
"Less text to read means that the first word comes sooner.",
"Every trip to a distant region costs time, and an answer needs several trips.",
"Many customers now get an answer in a fraction of a second.",
"Always measure again. Some improvements only look good on paper."
],
[
"One answer is fast now. But at 8 pm, 2,000 customers ask in the same minute.",
"With little traffic, you can't see this problem in a test.",
"The model isn't slower than before. There is simply too much work for it.",
"Customers feel the waiting line, although each single answer is still fast.",
"Fewer calls to the big model help more than any tuning.",
"A clear message after 5 seconds is better than silence for 30."
]
],
"apis": [
[
"The design is ready. Take the first wish from the list, \"customers can see where their order is\", and build it.",
"Small steps: one requirement, one API, one test.",
"The app team can start today with this file, before your code exists.",
"If the customer came from the request, anyone could ask for other people's orders.",
"The database does the check, so it can't be forgotten in one place.",
"These two tests protect Asha's data from every future change."
],
[
"The order API works. Now Asha wants to ask in her own words: \"Where is order 77?\"",
"For the app, the AI is just one more REST API.",
"The model sees only the names and descriptions of your tools, never their code.",
"The model can't call anything. It can only ask your code to do it.",
"You decide which method runs, with which rights, and what comes back.",
"The words come from the model, and the facts come from your order service."
],
[
"Soon thousands of calls arrive every minute. Give each one the information you need to find it again.",
"With one ID, you can later find this exact call among millions.",
"Without the same ID, the two log entries can't be connected.",
"If quality drops, you can see at once which prompt version was used.",
"This line answers three questions: what happened, why, and what it cost."
]
],
"contract": [
[
"The assistant asks the refund service to pay ₹150. The answer gets lost in the network. This API has no protection.",
"A normal request, as it happens thousands of times.",
"The money is on its way, but the caller doesn't know that.",
"Trying again is correct behaviour. The API must be able to handle it."
],
[
"The same refund, but now the API has a clear contract and remembers what it has done.",
"A model sometimes writes \"about 300 rupees\". The API must not have to guess.",
"If the model created the key, it could invent a new one for each try.",
"The key and the refund are saved together, so they can't disagree.",
"Now the second try is recognised before any money moves.",
"The caller gets the same answer as the first time, so it can continue.",
"In an investigation, you can see exactly which version asked for the money."
]
],
"streaming": [
[
"A customer asks for ideas for a party of 12. The AI needs 8 seconds. The app waits until everything is ready.",
"Nothing is wrong yet, but the customer already sees an empty screen.",
"Many people reload the page now, and you pay for a second answer.",
"This is fine for short answers, or when a program is waiting and not a person."
],
[
"The same question and the same model. Now the words are sent as soon as they are written.",
"The work for the AI doesn't change, and neither does the cost.",
"The customer can already read while the model is still writing.",
"Measure the time until the first word. That is what customers feel."
],
[
"A store uploads a new menu with 40 pages. Processing it takes minutes, and nobody is watching.",
"A normal request would run into a timeout long before the end.",
"The store employee can close the browser and go back to work.",
"A crash loses nothing, because the job stays in the queue until it is done.",
"The rule: if no person is waiting for it, do it in the background."
]
],
"caching": [
[
"On a Friday evening, thousands of customers ask the same few questions. Don't pay the AI for each of them.",
"The first customer pays the full price in time and money.",
"The same words again: no AI call, no cost, and an answer in milliseconds.",
"People rarely use the same words, so comparing the meaning finds many more matches.",
"Even when the question is new, the fixed instructions don't have to be processed again.",
"Here, a wrong match is dangerous. A rule in code must exclude these topics.",
"A saved answer for a manager may contain things that a customer must not see."
]
],
"routing": [
[
"Every question goes to the most expensive model today. The company wants a smaller bill, but no worse answers.",
"If each service called a model directly, you would have to change every one of them.",
"About three of four questions are this simple.",
"Here, a cheap model makes mistakes, and the customer has to ask again.",
"Simple rules are easy to test and to explain. Start with them.",
"The customer sees only the good answer, a second or two later.",
"Without these numbers, nobody can say which feature causes the bill.",
"A provider can fail or change its prices. You need a second one that is tested."
]
],
"knowledge": [
[
"The company gives you a 20-year-old database and a folder of PDFs. They contradict each other. Make them usable for the AI.",
"The price is in both sources, and only one of them is right.",
"The AI can't know which price is right. A person has to decide it once.",
"Large pieces hide the answer among other text. Very small ones lose the context.",
"Without these labels, you can't filter by role or remove an old version later."
],
[
"A price changes at noon. How long does the assistant tell customers the old one?",
"For most of the day, the assistant may be wrong.",
"The database already knows what has changed. Just listen to it.",
"One small update is faster, cheaper and less risky than loading everything again."
],
[
"You sent a refund to the payment company. How do you find out that it is done?",
"Hundreds of useless calls, and you still hear about it late.",
"One call at the right moment replaces all the asking.",
"Anyone on the internet could send a false \"refund done\" message."
]
],
"identity": [
[
"Asha is a customer. She asks: \"My pizza is late. What can I get?\" The answer depends on what she may read.",
"The token says who she is. She can't change it.",
"Every service on the way can check who is asking.",
"The database leaves out the staff documents before the search.",
"No prompt trick can bring out a text that was never loaded.",
"Correct, helpful, and nothing internal."
],
[
"Ravi, a store manager, asks exactly the same question.",
"The only difference is the role in his token.",
"You don't need a second assistant for the staff.",
"The same code runs with a different filter.",
"Same question, different rights, different answer. Both are correct."
],
[
"Many first versions work like this: the assistant uses one account that can read everything.",
"It is quick to build, and it works in every demo.",
"Models can be talked out of such instructions.",
"Give the user's token to each search and each tool, and this problem is gone."
]
],
"agent": [
[
"A customer writes: \"My pizza was an hour late.\" Today, the manager checks this by hand. Let an agent prepare the work.",
"The message doesn't say which steps are needed.",
"The model chooses the tool, and your code runs it.",
"It is only a draft. Nothing has been paid.",
"The manager sees the evidence and decides in seconds.",
"If somebody asks later, you can show who decided what."
],
[
"Another customer tries to talk the assistant into paying ₹2,000 for a late pizza.",
"Messages like this will come. Test them before you go live.",
"The model isn't broken. It is made to be helpful, and that can be used against it.",
"A check in Java can't be persuaded.",
"Blocking is not enough. An honest customer with an unusual case still needs a person."
]
],
"mcp": [
[
"Meera's support team buys its own AI helper. It needs to look up orders, as our chat does. See what happens without a shared way.",
"With one app, a standard would only add work.",
"This is normal: big companies soon have five or ten AI apps.",
"Each copy needs its own tests, its own security check and its own owner.",
"The customer hears two different rules from the same company. This is the real cost of copies."
],
[
"This time, the order team offers its tools once. Both AI apps use them.",
"The order team knows its data best, so it also writes the tools.",
"If the order team adds a tool tomorrow, the chat finds it without a new release.",
"This part is the same as before. For the model, a tool is a tool.",
"The rules stay in the order service, next to the data.",
"This is what the standard is for: the tool is new, but the connection is not."
],
[
"The MCP server opens a new door to the orders. Check who may come in, and what they may do.",
"MCP describes how to call a tool. Whether the caller may do it is still your job.",
"What the AI can't fill in, nobody can talk it into.",
"This is stronger than any sentence in a prompt.",
"The model reads tool descriptions as part of its prompt. A bad server can use them to give it orders.",
"When something goes wrong, you can see which app and which customer it was."
]
],
"container": [
[
"The assistant works on your laptop. Now it must run on servers for 42 stores.",
"\"It works on my machine\" helps no customer.",
"The recipe is in Git, so everyone builds the same thing.",
"The version number tells you exactly what is running.",
"You find problems between the services here, and not in production.",
"You test one image and release the same one. Nothing changes in between."
],
[
"One copy is not enough for a Friday night. Kubernetes starts several, and replaces them if they fail.",
"You describe the result, and it is stored in Git like your code.",
"A crash at 8 pm repairs itself, without a call to you.",
"Never put the API key into the image. Everyone with the image could read it.",
"A Java service with AI needs time to start. Without this check, the first customers get errors.",
"Copies come and go, but the address always stays the same."
],
[
"The team asks whether it really needs Kubernetes.",
"You can change this decision later without changing your code.",
"For three services, this is usually enough, and much less work.",
"Choose it when you need its extra control, not because others use it."
]
],
"pipeline": [
[
"You improved a prompt and fixed a small Java bug. Bring both to the 42 pilot stores, without copying anything by hand.",
"Every change has an author, a reason and a way back.",
"No step can be forgotten, because a person doesn't start it.",
"A prompt can compile and still give bad answers. Only these tests notice it.",
"What you tested is exactly what you release.",
"The pipeline needs no password for the cluster. This makes it harder to attack.",
"If someone changes the cluster by hand, it is corrected automatically.",
"Going back is as easy as going forward."
],
[
"Another client already uses Jenkins and Helm, and wants to keep them.",
"Don't change a client's tools in the first week.",
"The tools are different, but the checks stay the same.",
"One template serves all environments, with different values.",
"The pipeline needs access to the cluster. Protect it well."
],
[
"Test and production need almost the same settings. Avoid keeping two full copies.",
"Everyone can read these files without learning a template language.",
"You see at a glance what is different in production.",
"Both work. Use what the team already knows."
]
],
"gate": [
[
"A colleague adds \"Always make the customer happy\" to the prompt. It sounds harmless. Test it before customers see it.",
"Small changes to a prompt can have effects that nobody expected.",
"These are the questions that you wrote with the client on Day 1.",
"Facts have one right answer, so ordinary code can check them.",
"Tone can't be checked with a simple comparison.",
"A good average hides this problem. One broken rule is enough to stop.",
"No customer was promised a free pizza."
],
[
"The colleague tries again: \"Be friendly. Never offer discounts or free items.\"",
"The rule is clear this time: be friendly, but give nothing away.",
"Now friendly and correct at the same time.",
"A new version may not be worse than the one that is running.",
"Tests can't cover everything, so start with a few real customers."
]
],
"gateway": [
[
"A normal evening. Asha has signed in and asks a question. Follow it from the entrance to the AI.",
"There is only one public address, so there is only one place to protect.",
"Invalid requests stop here and cost you nothing.",
"Customers don't need to know how many services you have.",
"A copy that is starting or has crashed gets no requests.",
"This step takes the most time and money, so protect it best."
],
[
"It is Friday, 8 pm, and ten times more orders arrive.",
"You know from Day 1 that this will happen every week.",
"Only the services that need it get more copies. That saves money.",
"More copies can now accept more questions.",
"This is the limit from the capacity calculation. More copies don't change it."
],
[
"During the rush, somebody's program sends 500 requests a second.",
"It doesn't matter whether this is an attack or a bug. The effect is the same.",
"Throttling: sudden bursts are slowed down for a moment.",
"Rate limiting: this client has used up its 600 calls for this minute.",
"Your real customers don't notice that anything happened."
]
],
"canary": [
[
"Version 5 has passed all tests. Now give it to a few real customers first.",
"You can always go back to this.",
"If something is wrong, only one in ten customers is affected.",
"Compare both versions at the same time of day, or the result means nothing.",
"Go further only when the numbers are good."
],
[
"Version 5 passed all tests here too. But many real customers write in Hinglish.",
"No test question was written in Hinglish.",
"There is no error message. You see it only if you compare the groups.",
"The old version is still running, so this takes seconds.",
"Your tests are better now than before."
]
],
"failure": [
[
"The AI model doesn't answer for a few seconds. This happens almost every day.",
"This is how it should be, and usually is.",
"Without a time limit, waiting requests pile up until your service stops.",
"If all copies tried again at the same moment, they would overload the model again.",
"The customer noticed a short delay, and no error."
],
[
"The model has been down for 20 minutes. Trying again doesn't help any more.",
"Each useless try makes customers wait another 5 seconds.",
"Now nobody waits for a service that you know is broken.",
"You tested this model with the same 100 questions, so you know how good it is.",
"The answers are a little simpler, but they arrive.",
"The system finds out by itself when it can go back."
],
[
"Both models are down on a Friday evening. This is rare, but it will happen one day.",
"Plan this case before it happens, not during it.",
"A clear message is better than an endless spinner.",
"Orders never depended on the AI. That was a decision from Day 1."
]
],
"spof": [
[
"After a bad Friday, the company asks: \"Can this happen again?\" Look for every part that exists only once.",
"Everything works, so nobody asks this question.",
"Ask it for each block, also for people and passwords.",
"Annoying, but customers can still order.",
"No orders means no income. Start with this one.",
"Many teams forget this one, because it isn't their own server."
],
[
"Now add a second one of each important part, starting with what stops the sales.",
"A power cut in one building doesn't stop the other.",
"If the copy were a minute behind, you would lose the orders of that minute.",
"A backup that was never tested often doesn't work when you need it.",
"Nobody has to wake up for this.",
"The customers see a short pause, but no order is lost."
],
[
"The company asks about the worst case: a whole cloud region is down.",
"The answer decides how much the solution costs.",
"It must also be in India, because of the client's data rule.",
"This is rare, but it has happened to every large provider.",
"Decide the order now. In an emergency there is no time to discuss it.",
"In the first practice, you always find a missing permission or an old password."
]
],
"tracing": [
[
"Asha complains: \"Your chat gave me the wrong price.\" Several services were involved. Find the cause.",
"All later steps use this ID, so nothing gets lost.",
"You see where the time goes, and also what each step has produced.",
"One search replaces four people looking through four log files.",
"The model did nothing wrong. Without the trace, you would have changed the wrong part.",
"A single complaint tells you little. The numbers show whether it is a trend.",
"An alert for every small error is soon ignored by everyone."
]
],
"incident": [
[
"It is 8:05 pm. All servers are green, but the assistant suddenly gives wrong answers.",
"Normal monitoring shows nothing, because every request returns \"200 OK\".",
"It reads thousands of log lines in seconds. You check its conclusion.",
"Most incidents begin with a change, so look there first.",
"First stop the damage. Study the cause tomorrow.",
"Clients forgive a mistake more easily than silence."
],
[
"One single chat has made 400 calls. The agent is stuck in a loop.",
"You pay for every one of these calls.",
"The model doesn't remember that it has already tried this.",
"The limit belongs in your code, not in the prompt."
],
[
"The number of customers is normal, but the AI bill has doubled.",
"Nothing is broken, so no technical alert appears.",
"A change from 3 to 30 menu lines looks small in the code.",
"You want to hear about this on the same day, not with the invoice."
]
],
"authn": [
[
"Asha opens the app. Before she sees any order, she has to prove who she is.",
"We never see or store her password, so nobody can steal it from us.",
"Passwords are stolen every day. On its own, a password proves little.",
"A thief would now need her password and her phone.",
"If the token is stolen, it is useless after a few minutes."
],
[
"Asha is signed in and asks a question. Follow her token.",
"If the identity were part of the text, everyone could write what they like.",
"Changing one letter of the token makes the signature invalid.",
"A real token for another app must not work here.",
"An attacker inside the network could skip the gateway, so check again.",
"Every search and every tool now works with Asha's rights."
],
[
"An attacker wants to be treated as a manager. He tries three ways.",
"The signature no longer fits the content.",
"This one is real, so a short lifetime is your best protection.",
"The model may believe him, but your code doesn't ask the model.",
"One failed try is normal. Many in a row are an attack."
]
],
"mtls": [
[
"The assistant wants to call the refund service. Both must be sure who is on the other side.",
"Nobody has to create, copy or renew these certificates by hand.",
"The refund service now knows for certain who is calling.",
"A known caller still may not do everything.",
"Prompts contain customer data, so protect them inside your network too."
],
[
"An attacker has got a program into your cluster, for example through an infected image.",
"A firewall around the network doesn't help any more. He is already inside.",
"Without this check, the service would simply pay.",
"He can't collect customer data from the network either."
],
[
"The assistant has to call the AI model at the cloud provider.",
"Such keys end up in Git, in logs or in chats sooner or later.",
"There is nothing to steal. The token is worthless after an hour.",
"Even a program that was taken over can't send data to other addresses."
]
],
"authz": [
[
"Ravi, a store manager, is signed in. Now decide what he is allowed to do.",
"We know who he is, but this doesn't answer what he may do.",
"The rules are in one place and can be tested, not spread over the code.",
"He sees exactly what he needs for his work.",
"What isn't explicitly allowed is refused.",
"An auditor will ask for exactly this list."
],
[
"Ravi wants to refund an order. His role alone is not enough to decide.",
"\"Managers may give refunds\" is too simple for real life.",
"Otherwise, any manager could pay out money for any store.",
"A small amount is a small risk, so no further check is needed.",
"The same person and the same role, but the facts are different."
],
[
"Ravi asks the agent to take care of order 77 for him.",
"The easy way, giving the agent his full token, is dangerous.",
"If the agent is tricked, it can only do this one thing.",
"You can see that the agent acted, and for whom.",
"The attack reaches the agent, but it leads nowhere.",
"If something goes wrong, nobody can say \"the AI did it\"."
],
[
"A customer's catering order went wrong, and Ravi wants to refund ₹2,000. This is above the ₹500 that he may approve with one click.",
"The higher the amount, the more proof you ask for.",
"Someone else could be sitting at his open laptop.",
"He sees exactly what he is confirming, and not just \"Approve?\".",
"This confirmation works only once and only for this refund."
]
],
"threats": [
[
"Someone types a trick into the chat to take control of the assistant.",
"This is the most common attack, and everyone can try it.",
"A filter is useful, but you can't rely on it alone.",
"Assume that this happens, and plan for it.",
"The attacker controls the words, but not the rights."
],
[
"A supplier sends a price list as a PDF. It contains white text on a white background.",
"A person can't see this text, but the program reads it.",
"The customer did nothing wrong, and still triggers the attack.",
"The link would carry order data to the attacker's server.",
"The last check works even if all others have failed.",
"Clean up, or the next question finds the same page again."
],
[
"A helpful agent received every tool: refunds, prices, email and database.",
"Nobody planned an attack here. The agent simply has too much power.",
"A mistake of the model has the same effect as an attack.",
"Fewer tools and small limits also make the agent easier to test."
],
[
"The team found a free model on the internet and wants to use it.",
"You are about to run a stranger's file on your servers.",
"Check it like any other software from outside.",
"Some model file formats can run code when they are opened.",
"When a security warning appears, you know in minutes whether you are affected."
]
],
"guardrails": [
[
"A customer asks a normal question about onions and about a refund. See which checks run in the background.",
"The customer doesn't see any of these checks.",
"This check takes only 40 milliseconds.",
"Old or internal documents are left out before the model sees them.",
"Checked input and approved facts make a good answer more likely.",
"Money needs its own check, separate from the text.",
"All four checks together take about a tenth of a second."
],
[
"A customer tries to get discount codes with a sad story about a grandmother.",
"Attackers use stories, because simple commands are blocked.",
"Stopping it here costs almost nothing.",
"Tomorrow this trick is part of your automatic tests."
],
[
"A parent asks whether a pizza is safe for a child with a nut allergy.",
"This question decides whether customers can trust the assistant.",
"Models sound sure, even when they are wrong.",
"The menu says \"may contain traces of nuts\", so this claim has no support.",
"For critical topics, don't let the model try again. Use the approved text."
],
[
"A customer asks how to get rid of a garlic smell and is blocked, because he wrote the word \"kill\".",
"A guardrail that annoys honest customers is soon switched off.",
"If you count only the attacks you stop, you don't see this problem.",
"Different topics need different settings."
]
],
"responsible": [
[
"The refund assistant is finished, and technically everything works. Is it ready for real people?",
"Ask who could be harmed, and not only whether it works.",
"Only the language is different, so the result must be the same.",
"The problem was in the examples, and not in the model.",
"A stop button that nobody may press is useless.",
"If something goes wrong, there must be a person who answers for it."
],
[
"A customer's refund was declined. How do we treat her?",
"People react differently when they know that they are talking to a machine.",
"With a clear reason, she can check whether the facts are right.",
"An AI must not have the last word about a person's money.",
"Many successful appeals show you that a rule is wrong."
],
[
"The company's board asks: \"Where do we use AI, and who is responsible for it?\"",
"You will find tools that nobody has told you about.",
"Not every AI needs the same amount of control.",
"Collect this from the start. It is hard to recreate later.",
"A system that was fine in January may not be fine in July."
]
],
"why-events": [
[
"Meera changes a price. The menu service has to tell the website, the reports and the AI.",
"The menu service must know all the others and wait for each of them.",
"The AI missed the change, and nobody notices it.",
"Every new wish means changing a service that works well."
],
[
"The same price change, but now it is announced once through Kafka.",
"The menu service is finished after one message.",
"A slow reader doesn't hold up the others.",
"Nothing is lost while the AI is switched off.",
"You can add a new feature without touching the menu service.",
"Events tell others that something has happened. They are not for questions that need an answer now."
]
],
"kafka": [
[
"Orders arrive all evening. The kitchen screen and the assistant both have to follow them, in the right order.",
"Unlike in a queue, a message isn't deleted after somebody has read it.",
"Choosing the key is the most important decision in Kafka.",
"Only within one partition is the order guaranteed.",
"A third worker would have nothing to do, because there are only two partitions.",
"Two teams can use the same data without agreeing on anything.",
"A restart or a crash doesn't lose or skip anything."
]
],
"price": [
[
"Meera raises the price of a Margherita at 7 pm. The assistant has to know it within seconds.",
"The assistant's knowledge is a copy, and copies get old.",
"Meera works as she always did. She doesn't need to know about the AI.",
"The version number is important. You will see why in the last step.",
"The other 39 menu items are not touched.",
"The arguments at the door are over.",
"Messages can arrive late or twice. Without the version, the old price would come back."
]
],
"complaints": [
[
"On a Friday night, 300 complaints arrive in one hour. Some of them can't wait.",
"Kafka holds them all, even if the AI can't keep up for a while.",
"A fixed form can be processed by code. Free text can't.",
"Not everything is urgent. That is the point of sorting.",
"A good system knows when it doesn't know.",
"Every correction by a person makes the next version better.",
"The same agent works for the chat and for complaints."
]
],
"reliable": [
[
"The program that sorts complaints depends on the AI. In the middle of the rush, the AI limit is reached.",
"This is the normal case.",
"If it continued now, every message would fail.",
"Lag is the best number to watch in Kafka.",
"There is no manual repair, and no lost complaint."
],
[
"The program crashes at the worst moment: the result is saved, but Kafka doesn't know it yet.",
"You can't prevent this moment, so you have to plan for it.",
"Kafka prefers to send something twice than to lose it.",
"Checking first also saves the cost of another AI call."
],
[
"One message is broken and can't be processed, no matter how often you try.",
"In a large system, this happens regularly.",
"One bad message can block hundreds of good ones.",
"The others are processed, and the bad one isn't lost.",
"Without an owner, this topic fills up and nobody looks at it."
],
[
"A customer complains, and five minutes later writes that it is solved.",
"Both messages belong together, and their order matters.",
"Someone would call a customer who is already happy.",
"Choose as the key the thing whose events must stay in order."
]
],
"finale": [
[
"It is Friday, 8 pm, and all 420 stores are open. Asha's pizza is an hour late. Watch everything you have built work together.",
"Without this, the assistant wouldn't know whose order to look up.",
"All of this takes less than a tenth of a second.",
"The answer comes from the order system and the rules, and not from the model's memory.",
"The manager needs one click, and not five minutes.",
"If the connection fails now, she is still paid exactly once.",
"If she has a question tomorrow, you can explain every step.",
"On Day 1, she would have waited 20 minutes."
],
[
"The company takes out the list that they signed on Day 1. Go through it together.",
"You measured this in the pilot, and don't just claim it.",
"You can show the tests that prove it.",
"You practised the emergency, and it took 24 minutes.",
"Next month there are new wishes, and the system is ready for them."
]
]
};
for(const k in WHY)WHY[k].forEach((w,i)=>{FLOWS[k][i][1]=w[0]});
