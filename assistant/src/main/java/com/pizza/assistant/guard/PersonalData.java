package com.pizza.assistant.guard;

import java.util.regex.Pattern;

/**
 * Hides personal data before a question leaves our system. The model doesn't need a phone number to find a pizza.
 * Simple patterns catch the common cases, not names or addresses.
 */
public final class PersonalData {

    private static final Pattern EMAIL = Pattern.compile("[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+");
    private static final Pattern CARD = Pattern.compile("\\b\\d{4}([ -]?\\d{4}){2}[ -]?\\d{1,7}\\b");
    private static final Pattern AADHAAR = Pattern.compile("\\b\\d{4}([ -]?)\\d{4}\\1\\d{4}\\b");
    /** Any grouping: 98765 43210, 987 654 3210 or 98-76-54-32-10. */
    private static final Pattern PHONE = Pattern.compile("(?<!\\w)(\\+?91[ -]?|0)?[6-9]([ -]?\\d){9}\\b");
    /** A UPI address such as asha@okaxis: like an email, but without a dot at the end. */
    private static final Pattern UPI = Pattern.compile("[\\w.-]+@[A-Za-z]\\w+");

    private PersonalData() {
    }

    public static String hide(String text) {
        String result = EMAIL.matcher(text).replaceAll("[email]");
        result = CARD.matcher(result).replaceAll("[card]");
        result = UPI.matcher(result).replaceAll("[upi]");
        result = PHONE.matcher(result).replaceAll("[phone]");
        return AADHAAR.matcher(result).replaceAll("[aadhaar]");
    }
}
