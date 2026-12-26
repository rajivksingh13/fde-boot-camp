package com.pizza.assistant.ask;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.pizza.assistant.login.Person;
import com.pizza.assistant.model.Turn;
import org.springframework.stereotype.Component;

/**
 * Remembers the last few questions, so that "and how much was it?" makes sense. A model has no memory of its own:
 * we send the earlier turns again each time. In memory only, so it is lost at a restart and works for one instance.
 */
@Component
public class Conversations {

    static final int TURNS = 5;
    private static final int MAX_CONVERSATIONS = 1000;

    /** @param allergy stays true until the end of the conversation, also when the turn itself is forgotten */
    private record Conversation(List<Turn> turns, boolean allergy) {
    }

    private static final Conversation EMPTY = new Conversation(List.of(), false);

    private final Map<String, Conversation> conversations = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Conversation> eldest) {
            return size() > MAX_CONVERSATIONS;
        }
    };

    public synchronized List<Turn> history(Person person, String conversationId) {
        return find(person, conversationId).turns();
    }

    /** True if the customer has mentioned an allergy in this conversation. */
    public synchronized boolean allergy(Person person, String conversationId) {
        return find(person, conversationId).allergy();
    }

    private Conversation find(Person person, String conversationId) {
        return conversationId == null ? EMPTY : conversations.getOrDefault(key(person, conversationId), EMPTY);
    }

    public synchronized void remember(Person person, String conversationId, Turn turn) {
        if (conversationId == null || conversationId.length() > 64) {
            return;
        }
        Conversation before = find(person, conversationId);
        List<Turn> all = new ArrayList<>(before.turns());
        all.add(turn);
        conversations.put(key(person, conversationId), new Conversation(
                List.copyOf(all.subList(Math.max(0, all.size() - TURNS), all.size())),
                before.allergy() || FixedAnswers.mentionsAllergy(turn.question())));
    }

    /** The person is part of the key, so nobody can read a conversation of somebody else by guessing its ID. */
    private static String key(Person person, String conversationId) {
        return person.id() + "/" + conversationId;
    }
}
