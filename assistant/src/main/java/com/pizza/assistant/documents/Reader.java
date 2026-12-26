package com.pizza.assistant.documents;

/**
 * Who is reading. It decides which documents are searched, so the model never sees anything else.
 *
 * @param brand the brand of the person
 * @param staff true for a store manager, who may also read the documents for staff
 */
public record Reader(String brand, boolean staff) {
}
