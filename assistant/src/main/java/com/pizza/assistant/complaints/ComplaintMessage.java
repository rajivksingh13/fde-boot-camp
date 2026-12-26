package com.pizza.assistant.complaints;

/**
 * The message on Kafka, as openapi/complaint-events.yaml describes it.
 *
 * @param text personal data is already hidden
 */
public record ComplaintMessage(String id, String brand, String customer, String text) {
}
