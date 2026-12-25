package com.pizza.assistant.orders;

import java.math.BigDecimal;

/** The refund as the order service returns it. */
public record Refund(Long id, String orderId, BigDecimal amountInr, String status) {
}
