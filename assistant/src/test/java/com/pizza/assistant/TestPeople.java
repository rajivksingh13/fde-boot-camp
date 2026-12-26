package com.pizza.assistant;

import java.util.Map;

import com.pizza.assistant.login.Person;

/** The people of the training, already signed in. */
public final class TestPeople {

    private static final Map<String, Person> PEOPLE = Map.of(
            "asha", new Person("asha", "meera", "customer", "token-of-asha"),
            "mia", new Person("mia", "meera", "customer", "token-of-mia"),
            "kiran", new Person("kiran", "nightowl", "customer", "token-of-kiran"),
            "ravi", new Person("ravi", "meera", "manager", "token-of-ravi"));

    private TestPeople() {
    }

    public static Person person(String id) {
        return PEOPLE.get(id);
    }
}
