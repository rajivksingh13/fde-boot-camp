package com.pizza.assistant.tools;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentSkipListSet;
import java.util.concurrent.CopyOnWriteArrayList;

import com.pizza.assistant.RequestIdFilter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

/** What the AI did while it answered one question. It becomes the small line under the answer. */
public class ToolLog {

    /** The AI wanted to call tools again and again. Without a limit, one question could cost hundreds of calls. */
    public static class TooManyCalls extends RuntimeException {

        TooManyCalls() {
            super("more than " + MAX_CALLS + " tool calls for one question");
        }
    }

    /** A normal answer needs one to three. */
    public static final int MAX_CALLS = 8;

    private static final Logger log = LoggerFactory.getLogger(ToolLog.class);

    private final List<String> calls = new CopyOnWriteArrayList<>();
    private final Set<String> sources = new ConcurrentSkipListSet<>();
    private final List<String> facts = new CopyOnWriteArrayList<>();
    private volatile boolean unavailable;

    private final String requestId = MDC.get(RequestIdFilter.KEY);
    private final String way;

    /** @param way how our tools reach the order service, shown after the name of the tool */
    ToolLog(String way) {
        this.way = way;
    }

    void calledOrders(String call) {
        called(call + way);
    }

    /** @throws TooManyCalls before the tool does anything */
    void called(String call) {
        // While an answer is streamed, tools run on another thread. It must know the request ID too,
        // or the logs of the two services could not be connected.
        if (requestId != null) {
            MDC.put(RequestIdFilter.KEY, requestId);
        }
        if (calls.size() >= MAX_CALLS) {
            log.warn("Stopped: {} tool calls for one question are enough", MAX_CALLS);
            throw new TooManyCalls();
        }
        calls.add(call);
        log.info("Tool call: {}", call);
    }

    /** Remembers what a tool has returned, so that OutputGuard can compare the answer with it. */
    <T> T fact(T result) {
        facts.add(String.valueOf(result));
        return result;
    }

    void used(String source) {
        sources.add(source);
    }

    void unavailable(String system, Exception e) {
        unavailable = true;
        log.warn("{} is not available", system, e);
    }

    /** True if the answer uses only our documents: no order, no refund, nothing about one customer. */
    public boolean onlyDocuments() {
        return !sources.isEmpty() && calls.stream().allMatch("searchDocuments"::equals);
    }

    public List<String> calls() {
        return List.copyOf(calls);
    }

    /** The documents that the answer is based on. */
    public List<String> sources() {
        return List.copyOf(sources);
    }

    /** Everything that the tools have returned. */
    public List<String> facts() {
        return List.copyOf(facts);
    }

    /** True if a system could not be reached. Then the facts are missing, and no answer can be trusted. */
    public boolean unavailable() {
        return unavailable;
    }
}
