package com.pizza.order.login;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;
import java.util.Optional;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Who can sign in (settings in application.yaml). Only for the training: everybody has the same password.
 * At a client, the people are in the company login, for example Keycloak, Microsoft Entra ID or Google.
 *
 * @param minutes how long a token is valid
 */
@ConfigurationProperties("login")
public record People(Map<String, Entry> people, String password, int minutes) {

    public record Entry(String brand, String role) {
    }

    /** Empty if the name or the password is wrong. We don't say which one, because that would help an attacker. */
    public Optional<Person> check(String name, String givenPassword) {
        Entry entry = name == null ? null : people.get(name);
        boolean right = givenPassword != null && MessageDigest.isEqual(
                password.getBytes(StandardCharsets.UTF_8), givenPassword.getBytes(StandardCharsets.UTF_8));
        return entry == null || !right ? Optional.empty() : Optional.of(new Person(name, entry.brand(), entry.role()));
    }
}
