package com.pizza.assistant.complaints;

/**
 * A sorted complaint, as a manager sees it.
 *
 * @param sure     how sure the AI was, in percent; null if no AI was asked
 * @param sortedBy rule, guard, ai, or the ID of the manager who decided
 */
public record Complaint(String id, String customer, String text, Urgency urgency, Integer sure, String sortedBy) {
}
