package com.hamzatech.inputguard;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.regex.Pattern;

import javafx.scene.control.DatePicker;
import javafx.scene.control.TextInputControl;
import javafx.util.StringConverter;

/**
 * Reads numbers and dates out of fields without the usual traps.
 *
 * <p>An empty field is never an error: it reads as zero, or as null with the {@code ...OrNull} methods.
 * Text that is not a number at all still throws {@link IllegalArgumentException}, because turning
 * "12abc" into zero silently would hide a real mistake.
 */
public final class Inputs {

    private static final Pattern NUMBER = Pattern.compile("[-+]?(\\d+(\\.\\d*)?|\\.\\d+)");

    private Inputs() {
    }

    /** The field's value, or zero when it is empty. */
    public static BigDecimal decimal(TextInputControl field) {
        BigDecimal value = decimalOrNull(field);
        return value == null ? BigDecimal.ZERO : value;
    }

    /** The field's value, or null when it is empty. */
    public static BigDecimal decimalOrNull(TextInputControl field) {
        try {
            return parseDecimalOrNull(field.getText());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(describe(field) + ": " + e.getMessage());
        }
    }

    /** The field's value, or zero when it is empty. */
    public static int integer(TextInputControl field) {
        Integer value = integerOrNull(field);
        return value == null ? 0 : value;
    }

    /** The field's value, or null when it is empty. */
    public static Integer integerOrNull(TextInputControl field) {
        Long value = longOrNull(field);
        if (value == null) {
            return null;
        }
        if (value < Integer.MIN_VALUE || value > Integer.MAX_VALUE) {
            throw new IllegalArgumentException(describe(field) + ": number too large: " + value);
        }
        return value.intValue();
    }

    /** The field's value, or zero when it is empty. */
    public static long longValue(TextInputControl field) {
        Long value = longOrNull(field);
        return value == null ? 0L : value;
    }

    /** The field's value, or null when it is empty. */
    public static Long longOrNull(TextInputControl field) {
        try {
            return parseLongOrNull(field.getText());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(describe(field) + ": " + e.getMessage());
        }
    }

    /**
     * The date the user sees in the picker, including a date typed but not yet committed with Enter.
     *
     * @return null when the picker is empty or the typed text is not a date
     */
    public static LocalDate date(DatePicker picker) {
        // Before the picker is shown its editor is empty whatever the value, so only trust a shown editor.
        if (picker.getSkin() == null || !picker.isEditable()) {
            return picker.getValue();
        }
        String text = picker.getEditor().getText();
        if (text == null || text.isBlank()) {
            if (picker.getValue() != null) {
                picker.setValue(null);
            }
            return null;
        }
        StringConverter<LocalDate> converter = picker.getConverter();
        if (converter == null) {
            return picker.getValue();
        }
        try {
            LocalDate value = converter.fromString(text);
            if (value != null && !value.equals(picker.getValue())) {
                picker.setValue(value);
            }
            return value;
        } catch (RuntimeException notADate) {
            return null;
        }
    }

    /**
     * Parses a number written with 0-9 or Arabic digits, with optional thousands separators.
     *
     * @return null when the text is null or blank
     * @throws IllegalArgumentException when the text is not a number
     */
    public static BigDecimal parseDecimalOrNull(String text) {
        if (text == null) {
            return null;
        }
        String number = NumberRule.clean(Digits.toAscii(text));
        if (number.isEmpty() || number.equals("-") || number.equals(".") || number.equals("-.")) {
            return null;
        }
        if (!NUMBER.matcher(number).matches()) {
            throw new IllegalArgumentException("not a number: \"" + text + "\"");
        }
        return new BigDecimal(number);
    }

    /** Like {@link #parseDecimalOrNull(String)} for whole numbers; "12.00" is accepted, "12.5" is not. */
    public static Long parseLongOrNull(String text) {
        BigDecimal value = parseDecimalOrNull(text);
        if (value == null) {
            return null;
        }
        try {
            return value.longValueExact();
        } catch (ArithmeticException e) {
            boolean whole = value.stripTrailingZeros().scale() <= 0;
            throw new IllegalArgumentException((whole ? "number too large: \"" : "not a whole number: \"")
                    + text + "\"");
        }
    }

    private static String describe(TextInputControl field) {
        return field.getId() == null ? "text field" : "field '" + field.getId() + "'";
    }
}
