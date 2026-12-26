package com.pizza.assistant.login;

/**
 * The person who is signed in, as the token says. Nothing in a question can change it.
 *
 * @param token sent on to the order service, so it can check for itself who is asking
 */
public record Person(String id, String brand, String role, String token) {

    /** The name of the request attribute in which {@link TokenFilter} puts the person. */
    public static final String ATTRIBUTE = "person";

    public boolean isManager() {
        return "manager".equals(role);
    }

    /** Without the token, so that it can never land in a log by accident. */
    @Override
    public String toString() {
        return id + " (" + role + ", " + brand + ")";
    }
}
