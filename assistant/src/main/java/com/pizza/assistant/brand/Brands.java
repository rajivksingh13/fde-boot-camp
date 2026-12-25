package com.pizza.assistant.brand;

import java.util.Map;
import java.util.Set;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Two pizza brands share this assistant. The brand always comes from who is signed in, never from the question.
 * On Day 3 it moves into the signed token (JWT), together with the customer.
 *
 * @param brands    ID and name of each brand; the ID is also the folder in resources/knowledge
 * @param customers which customer belongs to which brand
 */
@ConfigurationProperties("assistant")
public record Brands(Map<String, String> brands, Map<String, String> customers) {

    /** @throws UnknownCustomer if we can't say which data this customer may see */
    public String of(String customer) {
        String brand = customers.get(customer);
        if (brand == null || !brands.containsKey(brand)) {
            throw new UnknownCustomer();
        }
        return brand;
    }

    public String name(String brand) {
        return brands.get(brand);
    }

    public Set<String> ids() {
        return brands.keySet();
    }

    public static class UnknownCustomer extends RuntimeException {
    }
}
