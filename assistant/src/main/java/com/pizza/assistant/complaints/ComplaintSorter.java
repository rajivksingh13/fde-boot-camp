package com.pizza.assistant.complaints;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.pizza.assistant.ask.FixedAnswers;
import com.pizza.assistant.guard.InputGuard;
import com.pizza.assistant.model.AiModel;
import com.pizza.assistant.model.SafeModels;
import org.springframework.stereotype.Component;

/**
 * How urgent is a complaint? Safety first: a rule finds the dangerous words, and no AI can overrule it.
 * The AI sorts the rest. If it isn't sure, or if its answer makes no sense, a person decides.
 */
@Component
public class ComplaintSorter {

    /** @param sure null if no AI was asked */
    public record Verdict(Urgency urgency, Integer sure, String sortedBy, int tokens) {
    }

    /** Below this, a person decides. Lower: less work for people, but more mistakes that nobody sees. */
    static final int SURE_ENOUGH = 80;

    /** One false alarm costs three minutes. One missed case can cost a life. */
    private static final Pattern FOOD_SAFETY = Pattern.compile(
            "\\b(plastic|glass|metal|wire|stones?|nails?|insects?|cockroach(es)?|worms?|flies|hair|mou?ld\\w*|rotten|raw|poison\\w*"
                    + "|vomit\\w*|threw up|sick|ill|hospital|keeda|keede|kida|ulti|bimar|beemar)\\b", Pattern.CASE_INSENSITIVE);

    /** The model should write only this, but some models put other text around it. */
    private static final Pattern RESULT = Pattern.compile(
            "\\{\\s*\"urgency\"\\s*:\\s*\"(URGENT|NORMAL)\"\\s*,\\s*\"sure\"\\s*:\\s*(\\d{1,3})\\s*}");

    private final InputGuard guard;
    private final SafeModels models;

    public ComplaintSorter(InputGuard guard, SafeModels models) {
        this.guard = guard;
        this.models = models;
    }

    /** @throws RuntimeException if both models fail. Then the complaint must wait, see ComplaintListener */
    public Verdict sort(String text) {
        if (FOOD_SAFETY.matcher(text).find() || FixedAnswers.mentionsAllergy(text)) {
            return new Verdict(Urgency.URGENT, null, "rule", 0);
        }
        if (guard.check(text).isPresent()) {
            return new Verdict(Urgency.REVIEW, null, "guard", 0); // it wants to trick the AI, so the AI doesn't see it
        }
        AiModel.Reply reply = models.sort(text);
        Matcher result = RESULT.matcher(reply.text());
        if (!result.find() || Integer.parseInt(result.group(2)) > 100) {
            return new Verdict(Urgency.REVIEW, null, "ai", reply.tokens());
        }
        int sure = Integer.parseInt(result.group(2));
        Urgency urgency = sure < SURE_ENOUGH ? Urgency.REVIEW : Urgency.valueOf(result.group(1));
        return new Verdict(urgency, sure, "ai", reply.tokens());
    }
}
