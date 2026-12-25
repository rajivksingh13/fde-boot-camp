package com.pizza.assistant.ask;

import java.util.regex.Pattern;

/**
 * Hides personal data before a question leaves our system. The model doesn't need a phone number to find a pizza.
 * Simple patterns catch the common cases, not names or addresses.
 */
final class PersonalData {

    private static final Pattern EMAIL = Pattern.compile("[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+");
    private static final Pattern CARD = Pattern.compile("\\b\\d{4}([ -]?\\d{4}){2}[ -]?\\d{1,7}\\b");
    private static final Pattern PHONE = Pattern.compile("(?<!\\w)(\\+91[ -]?|0)?[6-9]\\d{4}[ -]?\\d{5}\\b");

    private PersonalData() {
    }

    static String hide(String text) {
        String result = EMAIL.matcher(text).replaceAll("[email]");
        result = CARD.matcher(result).replaceAll("[card]");
        return PHONE.matcher(result).replaceAll("[phone]");
    }
}
