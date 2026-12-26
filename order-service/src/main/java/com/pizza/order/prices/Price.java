package com.pizza.order.prices;

/** @param sent false while the event for the last change still waits */
public record Price(String item, int priceInr, boolean sent) {
}
