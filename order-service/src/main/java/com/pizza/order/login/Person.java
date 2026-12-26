package com.pizza.order.login;

/** The person who is signed in, as the token says. Controllers get it with {@code @RequestAttribute("person")}. */
public record Person(String id, String brand, String role) {

    /** The name of the request attribute in which {@link TokenFilter} puts the person. */
    public static final String ATTRIBUTE = "person";
    public static final String MANAGER = "manager";

    /** @throws NotAllowed if this person is signed in, but may not do this */
    public void mustBeManager() {
        if (!MANAGER.equals(role)) {
            throw new NotAllowed();
        }
    }

    public static class NotAllowed extends RuntimeException {
    }
}
