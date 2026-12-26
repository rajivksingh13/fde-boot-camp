package com.pizza.assistant.model;

import java.time.Duration;

/**
 * Stops calling something that is broken. After a few failures in a row it opens, and every call is refused at once,
 * so customers don't wait for a model that won't answer. After a pause, one call may try again.
 *
 * <p>Real projects use a library such as Resilience4j. This class shows that the idea is small.
 */
public class CircuitBreaker {

    public enum State { CLOSED, OPEN, TRYING }

    private final int allowedFailures;
    private final long pauseNanos;
    private int failures;
    private long openedAt;
    private State state = State.CLOSED;

    public CircuitBreaker(int allowedFailures, Duration pause) {
        this.allowedFailures = allowedFailures;
        this.pauseNanos = pause.toNanos();
    }

    /** Ask before each call. */
    public synchronized boolean allows() {
        if (state == State.OPEN && System.nanoTime() - openedAt >= pauseNanos) {
            state = State.TRYING;
            return true; // this one call finds out if it works again
        }
        return state == State.CLOSED;
    }

    public synchronized void succeeded() {
        failures = 0;
        state = State.CLOSED;
    }

    public synchronized void failed() {
        failures++;
        if (state == State.TRYING || failures >= allowedFailures) {
            state = State.OPEN;
            openedAt = System.nanoTime();
        }
    }

    public synchronized State state() {
        return state;
    }
}
