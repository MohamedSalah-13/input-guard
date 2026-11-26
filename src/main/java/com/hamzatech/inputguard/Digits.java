package com.hamzatech.inputguard;

/** Converts digits typed on an Arabic or other non-Latin layout to 0-9. */
final class Digits {

    private static final char ARABIC_DECIMAL_SEPARATOR = '\u066B';

    private Digits() {
    }

    static String toAscii(String text) {
        StringBuilder converted = null;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c < 128) {
                continue;
            }
            char replacement = c;
            if (Character.isDigit(c)) {
                replacement = (char) ('0' + Character.digit(c, 10));
            } else if (c == ARABIC_DECIMAL_SEPARATOR) {
                replacement = '.';
            }
            if (replacement != c) {
                if (converted == null) {
                    converted = new StringBuilder(text);
                }
                converted.setCharAt(i, replacement);
            }
        }
        return converted == null ? text : converted.toString();
    }
}
