package com.hamzatech.inputguard;

import java.util.regex.Matcher;

/** What a guarded field accepts, as read from its style classes. */
record FieldSpec(Kind kind, int scale, boolean signed, int maxDigits) {

    enum Kind { INTEGER, DECIMAL, FREE }

    static final FieldSpec FREE = new FieldSpec(Kind.FREE, 0, false, 0);

    /** @param maxDigits most digits allowed before the decimal point */
    static FieldSpec integer(boolean signed, int maxDigits) {
        return new FieldSpec(Kind.INTEGER, 0, signed, maxDigits);
    }

    /**
     * @param scale     maximum fraction digits, or -1 for no limit
     * @param maxDigits most digits allowed before the decimal point
     */
    static FieldSpec decimal(int scale, boolean signed, int maxDigits) {
        return scale == 0 ? integer(signed, maxDigits) : new FieldSpec(Kind.DECIMAL, scale, signed, maxDigits);
    }

    /** Returns null when no marker is present. */
    static FieldSpec fromStyleClasses(Iterable<String> styleClasses) {
        Kind kind = null;
        int scale = -1;
        boolean signed = false;
        int maxDigits = NumberRule.DEFAULT_MAX_DIGITS;
        for (String entry : styleClasses) {
            if (entry == null) {
                continue;
            }
            // FXML keeps "a b" as one entry, so split it the way a reader would expect.
            for (String name : entry.trim().split("[\\s,]+")) {
                if (Markers.FREE_TEXT.equals(name)) {
                    return FREE;
                } else if (Markers.SIGNED.equals(name)) {
                    signed = true;
                } else if (Markers.INTEGER.equals(name) || Markers.NUMERIC.equals(name)) {
                    if (kind == null) {
                        kind = Kind.INTEGER;
                    }
                } else if (Markers.DECIMAL.equals(name)) {
                    kind = Kind.DECIMAL;
                } else {
                    Matcher m = Markers.DECIMAL_SCALE.matcher(name);
                    Matcher limit = Markers.MAX_DIGITS_N.matcher(name);
                    if (m.matches()) {
                        kind = Kind.DECIMAL;
                        scale = Integer.parseInt(m.group(1));
                    } else if (limit.matches()) {
                        maxDigits = Integer.parseInt(limit.group(1));
                    }
                }
            }
        }
        if (kind == null) {
            return null;
        }
        return kind == Kind.INTEGER ? integer(signed, maxDigits) : decimal(scale, signed, maxDigits);
    }

    NumberRule rule() {
        return kind == Kind.INTEGER
                ? NumberRule.integer(signed, maxDigits)
                : NumberRule.decimal(scale, signed, maxDigits);
    }
}
