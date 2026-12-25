package com.pizza.assistant.ask;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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

    private final Map<String, List<Turn>> turns = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, List<Turn>> eldest) {
            return size() > MAX_CONVERSATIONS;
        }
    };

    public synchronized List<Turn> history(String customer, String conversationId) {
        return conversationId == null ? List.of() : turns.getOrDefault(key(customer, conversationId), List.of());
    }

    public synchronized void remember(String customer, String conversationId, Turn turn) {
        if (conversationId == null || conversationId.length() > 64) {
            return;
        }
        List<Turn> all = new ArrayList<>(history(customer, conversationId));
        all.add(turn);
        turns.put(key(customer, conversationId), List.copyOf(all.subList(Math.max(0, all.size() - TURNS), all.size())));
    }

    /** The customer is part of the key, so nobody can read a conversation of somebody else by guessing its ID. */
    private static String key(String customer, String conversationId) {
        return customer + "/" + conversationId;
    }
}
