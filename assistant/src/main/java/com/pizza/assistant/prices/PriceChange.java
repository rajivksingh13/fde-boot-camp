package com.pizza.assistant.prices;

/** The message on Kafka, as openapi/price-events.yaml describes it. */
public record PriceChange(String brand, String item, int priceInr, int version) {
}
