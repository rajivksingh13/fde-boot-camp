package com.pizza.order;

import java.math.BigDecimal;

/** What a customer may see about an order. */
public record Order(String id, String item, String status, int minutesLate, BigDecimal totalInr) {
}
