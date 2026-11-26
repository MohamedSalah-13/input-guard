package com.hamzatech.inputguard;

import java.util.regex.Matcher;

/** What a guarded field accepts, as read from its style classes. */
record FieldSpec(Kind kind, int scale, boolean signed) {

    enum Kind { INTEGER, DECIMAL, FREE }

    static final FieldSpec FREE = new FieldSpec(Kind.FREE, 0, false);

    static FieldSpec integer(boolean signed) {
        return new FieldSpec(Kind.INTEGER, 0, signed);
    }

    /** @param scale maximum fraction digits, or -1 for no limit */
    static FieldSpec decimal(int scale, boolean signed) {
        return scale == 0 ? integer(signed) : new FieldSpec(Kind.DECIMAL, scale, signed);
    }

    /** Returns null when no marker is present. */
    static FieldSpec fromStyleClasses(Iterable<String> styleClasses) {
        Kind kind = null;
        int scale = -1;
        boolean signed = false;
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
                    if (m.matches()) {
                        kind = Kind.DECIMAL;
                        scale = Integer.parseInt(m.group(1));
                    }
                }
            }
        }
        if (kind == null) {
            return null;
        }
        return kind == Kind.INTEGER ? integer(signed) : decimal(scale, signed);
    }

    NumberRule rule() {
        return kind == Kind.INTEGER ? NumberRule.integer(signed) : NumberRule.decimal(scale, signed);
    }
}
