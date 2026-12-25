package com.pizza.assistant.orders;

import java.math.BigDecimal;

/** The order as the order service returns it. */
public record Order(String id, String item, String status, int minutesLate, BigDecimal totalInr) {
}
