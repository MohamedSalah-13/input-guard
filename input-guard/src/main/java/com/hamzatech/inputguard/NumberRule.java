package com.hamzatech.inputguard;

import java.util.regex.Pattern;

/** Decides which edits a numeric field accepts. Pure logic, no JavaFX. */
final class NumberRule {

    /**
     * Digits allowed before the decimal point when the field sets no limit of its own. Any whole number
     * of 18 digits fits in a {@code long}; a 19th could overflow it.
     */
    static final int DEFAULT_MAX_DIGITS = 18;

    /** 1,250 or 1,250,000.50: commas that can only be thousands separators. */
    private static final Pattern GROUPED = Pattern.compile("-?\\d{1,3}(,\\d{3})+(\\.\\d+)?");

    private final boolean decimal;
    private final boolean signed;
    /** Matches every text the user may pass through while typing, such as "", "-" or "12.". */
    private final Pattern partial;

    private NumberRule(boolean decimal, int scale, boolean signed, int maxDigits) {
        this.decimal = decimal;
        this.signed = signed;
        String sign = signed ? "-?" : "";
        String digits = "\\d{0," + maxDigits + "}";
        String fraction = !decimal ? "" : scale < 0 ? "(\\.\\d*)?" : "(\\.\\d{0," + scale + "})?";
        this.partial = Pattern.compile(sign + digits + fraction);
    }

    static NumberRule integer(boolean signed) {
        return integer(signed, DEFAULT_MAX_DIGITS);
    }

    /** @param maxDigits most digits allowed; a leading minus sign does not count */
    static NumberRule integer(boolean signed, int maxDigits) {
        return new NumberRule(false, 0, signed, maxDigits);
    }

    /** @param scale maximum fraction digits, or -1 for no limit */
    static NumberRule decimal(int scale, boolean signed) {
        return decimal(scale, signed, DEFAULT_MAX_DIGITS);
    }

    /**
     * @param scale     maximum fraction digits, or -1 for no limit
     * @param maxDigits most digits allowed before the decimal point
     */
    static NumberRule decimal(int scale, boolean signed, int maxDigits) {
        return new NumberRule(true, scale, signed, maxDigits);
    }

    /**
     * Checks an edit that replaces {@code oldText[start, end)} with {@code inserted}.
     *
     * @return the text to insert (digits converted to 0-9, pasted text cleaned), or null to reject the edit
     */
    String filter(String oldText, int start, int end, String inserted) {
        if (inserted.isEmpty()) {
            // Deleting only shortens a number, except that removing the point joins the digits on both of
            // its sides, which can take the whole part past its limit: "123.45" would become "12345" under
            // max-digits-3. Text that already breaks the rule can always be shortened.
            String candidate = oldText.substring(0, start) + oldText.substring(end);
            boolean breaksValidText = partial.matcher(oldText).matches() && !partial.matcher(candidate).matches();
            return breaksValidText ? null : inserted;
        }
        String text = Digits.toAscii(inserted);
        if (text.length() > 1) {
            text = clean(text);
        } else if (decimal && text.equals(",")) {
            text = "."; // the decimal key of many keyboard layouts
        }
        String candidate = oldText.substring(0, start) + text + oldText.substring(end);
        if (partial.matcher(candidate).matches()) {
            return text;
        }
        // The program put text here that the rule would never accept (say "1,250.00"). Do not trap the
        // user in the field: keep refusing letters, but let digits through.
        if (!partial.matcher(oldText).matches() && !text.isEmpty() && onlyNumberCharacters(text)) {
            return text;
        }
        return null;
    }

    /** Finishes what the user left half-typed: "12." becomes "12", ".5" becomes "0.5", "-" becomes "". */
    String tidy(String text) {
        if (text == null || text.isEmpty() || !partial.matcher(text).matches()) {
            return text;
        }
        boolean negative = text.startsWith("-");
        String digits = negative ? text.substring(1) : text;
        if (digits.endsWith(".")) {
            digits = digits.substring(0, digits.length() - 1);
        }
        if (digits.isEmpty()) {
            return "";
        }
        if (digits.startsWith(".")) {
            digits = "0" + digits;
        }
        return negative ? "-" + digits : digits;
    }

    private boolean onlyNumberCharacters(String text) {
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            boolean ok = (c >= '0' && c <= '9') || (decimal && c == '.') || (signed && c == '-');
            if (!ok) {
                return false;
            }
        }
        return true;
    }

    /**
     * Removes what surrounds a number when it is pasted or read back: spaces, direction marks and
     * thousands separators. "1,250" and "1,250.50" lose their commas; a lone comma elsewhere, as in
     * "12,5", is read as the decimal point; anything else with a comma is left for the caller to refuse.
     */
    static String clean(String text) {
        StringBuilder b = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            boolean skip = Character.isWhitespace(c) || Character.isSpaceChar(c)
                    || c == '\u066C'                      // Arabic thousands separator
                    || Character.getType(c) == Character.FORMAT; // direction marks
            if (!skip) {
                b.append(c);
            }
        }
        String compact = b.toString();
        if (GROUPED.matcher(compact).matches()) {
            return compact.replace(",", "");
        }
        // "12,5": one comma, no point, and not a thousands group, so it can only be a decimal comma.
        int comma = compact.indexOf(',');
        if (comma >= 0 && comma == compact.lastIndexOf(',') && compact.indexOf('.') < 0) {
            return compact.replace(',', '.');
        }
        return compact;
    }
}
