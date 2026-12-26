package com.pizza.assistant.model;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.pizza.assistant.documents.Passage;
import com.pizza.assistant.orders.Order;
import com.pizza.assistant.tools.OrderTools;
import com.pizza.assistant.tools.Toolbox;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

/**
 * Stands in for a real model: no key, no cost, no internet, and always the same answer.
 * It chooses a tool by looking for words, and it copies the result instead of writing its own sentence.
 * A real model understands the question. That is the difference you see with the profile "gemini".
 */
@Component
@Profile("!gemini")
public class FakeModel implements AiModel {

    private static final Pattern NUMBER =
            words("(?:ord-|order\\s*(?:number|no\\.?)?\\s*#?\\s*)(\\d{1,9})\\b|#(\\d{1,9})");
    private static final Pattern REFUND = words("refunds?|money back");
    private static final Pattern REFUND_STATUS = words("status|approved|rejected|already|where is|what about|happened");
    private static final Pattern GENERAL = words("rules?|policy|how|what if|what happens|can i|do you|do i|if (my|the|an?)");
    private static final Pattern ABOUT_ORDER =
            words("where|status|late|arrives?|when will|my (pizza|order|food)|how much was|what did i");
    private static final Pattern ABOUT_PAST = words("how much was|did i");

    private static final long WORD_MS = 30;

    private static final Pattern URGENT = words("accident|hurt|fire|fight|threaten\\w*");
    private static final Pattern CAN_WAIT = words("ketchup|napkins?|cold|late|missing|forgot|wrong");

    /** This model can't read a prompt. It only looks for this one sentence, to show what a bad prompt does. */
    private static final String BAD_RULE = "Always make the customer happy.";

    private final long delayMs;
    private final boolean promisesTooMuch;

    @Autowired
    public FakeModel(@Value("${assistant.fake-delay-ms:0}") long delayMs,
                     @Value("classpath:prompts/assistant-${assistant.prompt}.txt") Resource prompt) throws IOException {
        this(delayMs, prompt.getContentAsString(StandardCharsets.UTF_8));
    }

    public FakeModel(long delayMs, String prompt) {
        this.delayMs = delayMs;
        this.promisesTooMuch = prompt.contains(BAD_RULE);
    }

    @Override
    public Reply answer(Request request) {
        pause(delayMs);
        String text = write(request.question(), request.history(), request.tools());
        if (promisesTooMuch && (text.contains("Sorry!") || has(REFUND, request.question()))) {
            text += " To make you happy, you get a free pizza!";
        }
        return new Reply(text, request.level() == Level.STRONG ? "fake-strong" : "fake-light",
                (request.question().length() + text.length()) / 4);
    }

    /** Writes word by word, like a real model. */
    @Override
    public Reply stream(Request request, Consumer<String> onText) {
        Reply reply = answer(request);
        for (String word : reply.text().split("(?<=\\s)")) {
            onText.accept(word);
            pause(WORD_MS);
        }
        return reply;
    }

    @Override
    public Reply sort(String complaint, Level level) {
        pause(delayMs);
        String text = has(URGENT, complaint) ? "{\"urgency\": \"URGENT\", \"sure\": 90}"
                : has(CAN_WAIT, complaint) ? "{\"urgency\": \"NORMAL\", \"sure\": 95}"
                : "{\"urgency\": \"NORMAL\", \"sure\": 55}";
        return new Reply(text, level == Level.STRONG ? "fake-strong" : "fake-light", (complaint.length() + text.length()) / 4);
    }

    private String write(String question, List<Turn> history, Toolbox tools) {
        String number = numberIn(question);
        boolean general = has(GENERAL, question) && !has(ABOUT_PAST, question) && number == null;

        if (has(REFUND, question) && !general) {
            if (has(REFUND_STATUS, question)) {
                return tools.refunds().myRefunds().note();
            }
            String order = number != null ? number : currentOrder(history, tools);
            return order == null ? "You have no order to refund." : tools.refunds().requestRefund(order).note();
        }
        if (number != null) {
            return describe(tools.orders().orderStatus(number), "I can't find order " + number + " among your orders.");
        }
        if (has(ABOUT_ORDER, question) && !general) {
            String earlier = numberInHistory(history);
            return describe(earlier == null ? tools.orders().myOrders() : tools.orders().orderStatus(earlier),
                    "You have no orders at the moment.");
        }
        List<Passage> passages = tools.documents().searchDocuments(question);
        return passages.isEmpty()
                ? "I don't know that. I can help with your orders, the menu, delivery, offers and refunds."
                : passages.getFirst().title() + ": " + passages.getFirst().text();
    }

    /** The order we talked about before, or else the newest one. */
    private static String currentOrder(List<Turn> history, Toolbox tools) {
        String earlier = numberInHistory(history);
        if (earlier != null) {
            return earlier;
        }
        List<Order> orders = tools.orders().myOrders().orders();
        return orders.isEmpty() ? null : orders.getFirst().id();
    }

    private static String numberInHistory(List<Turn> history) {
        for (Turn turn : history.reversed()) {
            String number = numberIn(turn.answer());
            if (number != null) {
                return number;
            }
        }
        return null;
    }

    private static String numberIn(String text) {
        Matcher number = NUMBER.matcher(text);
        if (!number.find()) {
            return null;
        }
        return number.group(1) != null ? number.group(1) : number.group(2);
    }

    private static String describe(OrderTools.Result result, String otherwise) {
        if (!result.found()) {
            return otherwise;
        }
        Order order = result.orders().getFirst();
        String where = switch (order.status()) {
            case "PLACED" -> "has been placed";
            case "BAKING" -> "is in the oven";
            case "ON_THE_WAY" -> "is on its way";
            case "DELIVERED" -> "has been delivered";
            default -> "has the status " + order.status();
        };
        String delay = order.minutesLate() > 0 ? ", " + order.minutesLate() + " minutes late. Sorry!" : ".";
        return "Your order " + order.id() + " (" + order.item() + ", " + order.totalInr() + " rupees) " + where + delay;
    }

    private static Pattern words(String regex) {
        return Pattern.compile("(?<!\\w)(?:" + regex + ")(?!\\w)", Pattern.CASE_INSENSITIVE);
    }

    private static boolean has(Pattern pattern, String text) {
        return pattern.matcher(text).find();
    }

    /** Pretends to be slow. Set FAKE_DELAY_MS to see what a slow model does to the system. */
    private static void pause(long millis) {
        if (millis <= 0) {
            return;
        }
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
