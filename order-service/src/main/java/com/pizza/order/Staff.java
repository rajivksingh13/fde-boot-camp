package com.pizza.order;

import java.util.Map;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Which manager works for which brand (settings in application.yaml). On Day 3 this moves into the signed token (JWT).
 *
 * @param staff name of the manager, and the ID of the brand
 */
@ConfigurationProperties("order-service")
public record Staff(Map<String, String> staff) {

    /** @throws UnknownStaff if this person may not decide anything */
    public String brandOf(String person) {
        String brand = staff.get(person);
        if (brand == null) {
            throw new UnknownStaff();
        }
        return brand;
    }

    public static class UnknownStaff extends RuntimeException {
    }
}
