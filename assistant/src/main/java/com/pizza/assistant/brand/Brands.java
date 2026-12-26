package com.pizza.assistant.brand;

import java.util.Map;
import java.util.Set;

import com.pizza.assistant.documents.Reader;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Who belongs to which brand, and who is staff. Both always come from the person who is signed in, never from the
 * question. On Day 3 they move into the signed token (JWT).
 *
 * @param brands    ID and name of each brand; the ID is also the folder in resources/knowledge
 * @param customers which customer belongs to which brand
 * @param staff     which store manager belongs to which brand
 */
@ConfigurationProperties("assistant")
public record Brands(Map<String, String> brands, Map<String, String> customers, Map<String, String> staff) {

    /** @throws UnknownPerson if we can't say what this person may see */
    public Reader readerOf(String person) {
        boolean isStaff = staff.containsKey(person);
        String brand = isStaff ? staff.get(person) : customers.get(person);
        if (brand == null || !brands.containsKey(brand)) {
            throw new UnknownPerson();
        }
        return new Reader(brand, isStaff);
    }

    public String name(String brand) {
        return brands.get(brand);
    }

    public Set<String> ids() {
        return brands.keySet();
    }

    public static class UnknownPerson extends RuntimeException {
    }
}
