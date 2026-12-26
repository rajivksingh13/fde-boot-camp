package com.pizza.assistant.brand;

import java.util.Map;
import java.util.Set;

import com.pizza.assistant.documents.Reader;
import com.pizza.assistant.login.Person;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * The brands of the client.
 *
 * @param brands ID and name of each brand; the ID is also the folder in resources/knowledge
 */
@ConfigurationProperties("assistant")
public record Brands(Map<String, String> brands) {

    /**
     * What this person may read. Brand and role come from the signed token, never from the question.
     *
     * @throws UnknownBrand if the token names a brand that we don't have
     */
    public Reader readerOf(Person person) {
        if (!brands.containsKey(person.brand())) {
            throw new UnknownBrand();
        }
        return new Reader(person.brand(), person.isManager());
    }

    public String name(String brand) {
        return brands.get(brand);
    }

    public Set<String> ids() {
        return brands.keySet();
    }

    public static class UnknownBrand extends RuntimeException {
    }
}
