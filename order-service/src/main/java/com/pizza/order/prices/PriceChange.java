package com.pizza.order.prices;

/** The message on Kafka, as openapi/price-events.yaml describes it. */
public record PriceChange(String brand, String item, int priceInr, int version) {

    /** Kafka keeps the order of messages with the same key. */
    String key() {
        return brand + "/" + item;
    }
}
