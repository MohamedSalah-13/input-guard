package com.hamzatech.inputguard;

import javafx.scene.control.TextInputControl;

/**
 * A field whose text could not be read as the number asked for. Thrown by {@link Inputs}.
 *
 * <p>It carries what an application needs to tell the user in its own words and put the cursor back:
 * the field, the reason and the text. The message stays in English for logs.
 *
 * <pre>{@code
 * try {
 *     invoice.setPrice(Inputs.decimal(priceField));
 * } catch (InputException e) {
 *     showError(switch (e.reason()) {
 *         case NOT_A_NUMBER -> "اكتب رقمًا";
 *         case NOT_A_WHOLE_NUMBER -> "اكتب رقمًا صحيحًا بلا كسور";
 *         case TOO_LARGE -> "الرقم أكبر من المسموح";
 *     });
 *     e.field().requestFocus();
 * }
 * }</pre>
 *
 * <p>It extends {@link IllegalArgumentException}, so code that already catches that keeps working.
 */
public final class InputException extends IllegalArgumentException {

    private static final long serialVersionUID = 1L;

    /** Why the text could not be read. */
    public enum Reason {
        /** Not a number at all, such as {@code 12abc}. */
        NOT_A_NUMBER,
        /** A number with a fraction where a whole number was asked for, such as {@code 12.5}. */
        NOT_A_WHOLE_NUMBER,
        /** A whole number too large for the type asked for ({@code int} or {@code long}). */
        TOO_LARGE
    }

    private final transient TextInputControl field;
    private final Reason reason;
    private final String text;

    InputException(TextInputControl field, Reason reason, String text, String message) {
        super(message);
        this.field = field;
        this.reason = reason;
        this.text = text;
    }

    /**
     * The field that was read, or null when the text came from {@link Inputs#parseDecimalOrNull(String)}
     * or {@link Inputs#parseLongOrNull(String)}.
     */
    public TextInputControl field() {
        return field;
    }

    public Reason reason() {
        return reason;
    }

    /** The text as it was in the field, before any cleaning. */
    public String text() {
        return text;
    }
}
