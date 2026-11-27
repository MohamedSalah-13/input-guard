package com.hamzatech.inputguard;

import java.util.regex.Pattern;

/**
 * Style-class names that tell the guard what a text field may contain.
 *
 * <p>In FXML several style classes are separated by commas: {@code styleClass="my-class, decimal-2"}.
 */
public final class Markers {

    /** Digits only. */
    public static final String INTEGER = "integer";
    /** Same as {@link #INTEGER}. */
    public static final String NUMERIC = "numeric";
    /** Digits with a decimal point; {@code decimal-2} limits the fraction to two digits. */
    public static final String DECIMAL = "decimal";
    /** Modifier: also allow a leading minus sign. */
    public static final String SIGNED = "signed";
    /**
     * Modifier: {@code max-digits-6} allows at most six digits before the decimal point. A field without
     * it stops at 18, so that whatever it holds fits in a {@code long}.
     */
    public static final String MAX_DIGITS = "max-digits";
    /** Opt-out: the field takes any text and the scanner stops asking about it. */
    public static final String FREE_TEXT = "free-text";

    static final Pattern DECIMAL_SCALE = Pattern.compile("decimal-(\\d{1,2})");
    static final Pattern MAX_DIGITS_N = Pattern.compile(MAX_DIGITS + "-([1-9]\\d?)");

    private Markers() {
    }

    /** True when the style class decides how a field is guarded, the opt-out included. */
    public static boolean isMarker(String styleClass) {
        return styleClass != null
                && (INTEGER.equals(styleClass) || NUMERIC.equals(styleClass) || DECIMAL.equals(styleClass)
                || FREE_TEXT.equals(styleClass) || DECIMAL_SCALE.matcher(styleClass).matches());
    }

    /**
     * True when a field with these style classes takes a decimal point: {@code decimal}, or {@code decimal-N}
     * with N above zero, and no {@code free-text}. Decided the same way the guard decides it.
     */
    public static boolean allowsDecimalPoint(Iterable<String> styleClasses) {
        FieldSpec spec = FieldSpec.fromStyleClasses(styleClasses);
        return spec != null && spec.kind() == FieldSpec.Kind.DECIMAL;
    }
}
