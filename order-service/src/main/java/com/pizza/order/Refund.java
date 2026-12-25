package com.pizza.order;

import java.math.BigDecimal;

/**
 * A refund, or the reason why there is none.
 *
 * @param id     null if no refund was created
 * @param status PENDING, APPROVED, REJECTED, or NOT_LATE_ENOUGH / NEEDS_A_PERSON if no refund was created
 */
public record Refund(Long id, String orderId, BigDecimal amountInr, String status) {
}
